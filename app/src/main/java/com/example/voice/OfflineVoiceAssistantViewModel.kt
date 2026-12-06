package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MamoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.local.VoiceConversationHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Unified ViewModel for the shared Offline Arabic AI Voice Assistant.
 * All screen inline mics and the global 3D floating orb share this single coordinator.
 */
class OfflineVoiceAssistantViewModel(
  private val appContext: Context,
  private val db: MamoDatabase,
  private val prefsStore: UserPreferencesStore,
  val modelStorageManager: ModelStorageManager = ModelStorageManager(appContext, db.voiceAssistantDao()),
  val knowledgeEngine: LocalLlmAndKnowledgeEngine = LocalLlmAndKnowledgeEngine(db),
  val commandExecutor: VoiceCommandExecutor = VoiceCommandExecutor(db, knowledgeEngine),
  val audioCaptureManager: OfflineAudioCaptureManager = OfflineAudioCaptureManager(appContext),
  val localAsrRouter: LocalAsrRouter = LocalAsrRouter(appContext),
  val arabicTtsManager: ArabicTtsManager = ArabicTtsManager(appContext)
) : ViewModel() {

  private val dao = db.voiceAssistantDao()
  private val sessionId: String = UUID.randomUUID().toString()

  private var sessionMemory = VoiceSessionContextMemory()
  private var actionBridge: VoiceActionBridge? = null
  private var lastUserUtterance: String? = null
  private var durationTickerJob: Job? = null
  private var activeVoskModelPath: String? = null
  private var installedSystemArabicLocale: String? = null
  private var voiceCaptureFocusRequest: AudioFocusRequest? = null
  @Suppress("DEPRECATION")
  private val legacyFocusListener = AudioManager.OnAudioFocusChangeListener { }

  private val _uiState = MutableStateFlow(VoiceUiState())
  val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

  private val _fieldUpdates = MutableSharedFlow<ScreenFieldUpdateEvent>(extraBufferCapacity = 16)
  val fieldUpdates: SharedFlow<ScreenFieldUpdateEvent> = _fieldUpdates.asSharedFlow()

  init {
    val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    viewModelScope.launch(Dispatchers.IO) {
      if (!isRobolectric) delay(250L)
      val profile = modelStorageManager.inspectDeviceResources()
      val systemAvailable = localAsrRouter.isSystemOfflineRecognizerAvailable()
      _uiState.value = _uiState.value.copy(
        resourceProfile = profile,
        isOfflineSystemAsrAvailable = systemAvailable
      )
      modelStorageManager.ensureCatalogSeeded()
      withContext(Dispatchers.Main) {
        arabicTtsManager.initializeIfNeeded()
        refreshOfflineSpeechCapabilities()
      }
    }
    viewModelScope.launch {
      dao.observeModels().collect { models ->
        val activeLlm = models.firstOrNull { it.kind == "LLM" && it.isActive }
        knowledgeEngine.syncActiveLlmModel(activeLlm)
        val loadedInfo = knowledgeEngine.currentLoadedContext()

        val validVoskModels = models.filter {
          it.kind == "ASR" && it.sizeBytes > 0L && it.isDownloaded && localAsrRouter.hasValidVoskModel(it.localPath)
        }
        val chosenVosk = validVoskModels.firstOrNull { it.isActive } ?: validVoskModels.firstOrNull()
        activeVoskModelPath = chosenVosk?.localPath

        val cur = _uiState.value
        val resolvedMode = resolveOfflineEngineMode(
          hasLocalVosk = chosenVosk != null,
          isSystemArabicInstalled = cur.isSystemArabicOfflineInstalled == true,
          isSystemAsrAvailable = cur.isOfflineSystemAsrAvailable
        )
        _uiState.value = cur.copy(
          registeredModels = models,
          loadedLlmModelName = loadedInfo.displayName,
          loadedLlmContextLength = loadedInfo.contextLength,
          hasLocalVoskModel = chosenVosk != null,
          activeVoskModelName = chosenVosk?.displayNameAr,
          activeAsrEngineMode = resolvedMode
        )
      }
    }
    viewModelScope.launch {
      dao.observeConversationHistory().collect { rows ->
        val mapped = rows.map { row ->
          val ctx = runCatching { VoiceScreenContext.valueOf(row.screenContext) }
            .getOrDefault(VoiceScreenContext.HOME)
          VoiceConversationUiItem(
            id = "db_${row.id}",
            isFromUser = row.role == "user",
            text = row.text,
            screenContext = ctx,
            actionBadgeAr = if (row.executionStatus == "CONFIRM_REQUIRED") "بانتظار التأكيد" else null,
            executionStatus = row.executionStatus,
            createdAtMillis = row.createdAtMillis
          )
        }
        _uiState.value = _uiState.value.copy(messages = mapped)
      }
    }
    viewModelScope.launch {
      dao.observeActivityLogs().collect { logs ->
        _uiState.value = _uiState.value.copy(activityLogs = logs)
      }
    }
    viewModelScope.launch {
      modelStorageManager.downloadProgress.collect { progress ->
        _uiState.value = _uiState.value.copy(activeDownload = progress)
      }
    }
    viewModelScope.launch {
      audioCaptureManager.liveRmsNormalized.collect { rms ->
        if (_uiState.value.phase == VoiceAssistantPhase.LISTENING) {
          _uiState.value = _uiState.value.copy(liveRmsNormalized = rms)
        }
      }
    }
    viewModelScope.launch {
      prefsStore.settingsFlow.collect { prefs ->
        val rate = prefs.voiceTtsSpeechRate.coerceIn(0.6f, 1.6f)
        arabicTtsManager.setSpeechRate(rate)
        _uiState.value = _uiState.value.copy(
          autoSpeakEnabled = prefs.voiceAutoSpeakEnabled,
          ttsSpeechRate = rate,
          asrQualityPreset = VoiceAsrQualityPreset.fromId(prefs.voiceAsrQualityPreset),
          saveAudioRecordings = prefs.voiceSaveAudioRecordings,
          strictOfflineOnly = prefs.voiceStrictOfflineOnly
        )
      }
    }
  }

  private fun resolveOfflineEngineMode(
    hasLocalVosk: Boolean,
    isSystemArabicInstalled: Boolean,
    isSystemAsrAvailable: Boolean
  ): OfflineAsrEngineMode = when {
    hasLocalVosk -> OfflineAsrEngineMode.VOSK_OFFLINE_MODEL
    isSystemArabicInstalled -> OfflineAsrEngineMode.ANDROID_ON_DEVICE
    isSystemAsrAvailable -> OfflineAsrEngineMode.SYSTEM_OFFLINE_FALLBACK
    else -> OfflineAsrEngineMode.OFFLINE_PACK_NEEDED
  }

  fun refreshOfflineSpeechCapabilities() {
    val systemAvailable = localAsrRouter.isSystemOfflineRecognizerAvailable()
    localAsrRouter.checkArabicOnDeviceSupport { support ->
      installedSystemArabicLocale = support.installedArabicLocale
      val cur = _uiState.value
      val resolvedMode = resolveOfflineEngineMode(
        hasLocalVosk = cur.hasLocalVoskModel,
        isSystemArabicInstalled = support.hasInstalledArabicOffline,
        isSystemAsrAvailable = systemAvailable
      )
      _uiState.value = cur.copy(
        isOfflineSystemAsrAvailable = systemAvailable,
        isSystemArabicOfflineInstalled = support.hasInstalledArabicOffline,
        installedSystemArabicLocale = support.installedArabicLocale,
        canDownloadSystemArabicPack = support.isOnDeviceApiSupported &&
          !support.hasInstalledArabicOffline &&
          support.downloadableArabicLocale != null,
        activeAsrEngineMode = resolvedMode
      )
    }
  }

  fun attachActionBridge(bridge: VoiceActionBridge?) {
    actionBridge = bridge
  }

  fun publishFieldEvent(event: ScreenFieldUpdateEvent) {
    _fieldUpdates.tryEmit(event)
  }

  fun updateScreenContext(screen: VoiceScreenContext) {
    sessionMemory = sessionMemory.copy(activeScreen = screen)
    _uiState.value = _uiState.value.copy(activeScreen = screen)
  }

  fun updateMicPermission(granted: Boolean) {
    _uiState.value = _uiState.value.copy(hasMicPermission = granted)
  }

  fun openSheetForScreen(screen: VoiceScreenContext, startListeningImmediately: Boolean = false) {
    updateScreenContext(screen)
    _uiState.value = _uiState.value.copy(
      isSheetVisible = true,
      errorMessage = null,
      resourceProfile = modelStorageManager.inspectDeviceResources()
    )
    if (startListeningImmediately && _uiState.value.hasMicPermission) {
      startListening(screen)
    }
  }

  fun dismissSheet() {
    if (_uiState.value.phase == VoiceAssistantPhase.LISTENING) {
      stopListening()
    }
    _uiState.value = _uiState.value.copy(isSheetVisible = false)
  }

  fun startListening(screenOverride: VoiceScreenContext? = null) {
    val targetScreen = screenOverride ?: _uiState.value.activeScreen
    updateScreenContext(targetScreen)

    if (!_uiState.value.hasMicPermission) {
      _uiState.value = _uiState.value.copy(
        isSheetVisible = true,
        phase = VoiceAssistantPhase.ERROR,
        errorMessage = "يرجى السماح بصلاحية الميكروفون للتحدث مع المساعد الصوتي المحلي.",
        statusHintAr = "بانتظار صلاحية الميكروفون"
      )
      return
    }

    arabicTtsManager.stop()
    audioCaptureManager.stopCapture(saveFile = false)
    requestVoiceCaptureAudioFocus()
    startRecordingDurationTicker()
    _uiState.value = _uiState.value.copy(
      isSheetVisible = true,
      phase = VoiceAssistantPhase.LISTENING,
      partialTranscript = "",
      liveRmsNormalized = 0.08f,
      recordingDurationSec = 0,
      errorMessage = null,
      suggestSystemVoiceDialog = false,
      statusHintAr = "تحدث الآن بالعربية (${targetScreen.titleAr})..."
    )

    localAsrRouter.startListening(
      qualityPreset = _uiState.value.asrQualityPreset,
      voskModelPath = activeVoskModelPath,
      strictOfflineOnly = _uiState.value.strictOfflineOnly,
      preferredArabicLocale = installedSystemArabicLocale,
      onEngineResolved = { resolvedMode ->
        _uiState.value = _uiState.value.copy(activeAsrEngineMode = resolvedMode)
      },
      onPartial = { liveText ->
        _uiState.value = _uiState.value.copy(
          partialTranscript = liveText,
          phase = VoiceAssistantPhase.LISTENING
        )
      },
      onFinal = { finalText ->
        stopRecordingMonitors(saveAudio = _uiState.value.saveAudioRecordings)
        submitTextCommand(finalText)
      },
      onRms = { rms ->
        _uiState.value = _uiState.value.copy(liveRmsNormalized = rms)
      },
      onError = { errMsg, suggestDialog ->
        stopRecordingMonitors(saveAudio = false)
        val partial = _uiState.value.partialTranscript.trim()
        if (partial.length >= 3) {
          submitTextCommand(partial)
        } else {
          _uiState.value = _uiState.value.copy(
            phase = VoiceAssistantPhase.ERROR,
            errorMessage = errMsg,
            suggestSystemVoiceDialog = suggestDialog && !_uiState.value.strictOfflineOnly,
            statusHintAr = errMsg
          )
        }
      }
    )
  }

  fun stopListening() {
    localAsrRouter.stopListening()
    stopRecordingMonitors(saveAudio = _uiState.value.saveAudioRecordings)
    val partial = _uiState.value.partialTranscript.trim()
    if (partial.length >= 2) {
      submitTextCommand(partial)
    } else if (_uiState.value.phase == VoiceAssistantPhase.LISTENING) {
      _uiState.value = _uiState.value.copy(
        phase = VoiceAssistantPhase.IDLE,
        liveRmsNormalized = 0f,
        statusHintAr = "تم إيقاف الاستماع."
      )
    }
  }

  fun retryLastCommand() {
    val current = _uiState.value
    if (current.phase == VoiceAssistantPhase.ERROR && current.hasMicPermission) {
      startListening()
      return
    }
    val last = lastUserUtterance
    if (!last.isNullOrBlank()) {
      submitTextCommand(last)
    } else if (current.hasMicPermission) {
      startListening()
    }
  }

  fun submitTextCommand(text: String) {
    val clean = text.trim()
    if (clean.isBlank()) return
    lastUserUtterance = clean
    stopRecordingMonitors(saveAudio = false)
    localAsrRouter.cancel()

    _uiState.value = _uiState.value.copy(
      phase = VoiceAssistantPhase.PROCESSING,
      partialTranscript = clean,
      errorMessage = null,
      suggestSystemVoiceDialog = false,
      statusHintAr = "جاري تحليل الأمر محلياً..."
    )

    viewModelScope.launch {
      val screen = _uiState.value.activeScreen
      val envelope = knowledgeEngine.extractIntent(clean, sessionMemory.copy(activeScreen = screen))
      dao.insertConversationMessage(
        VoiceConversationHistoryEntity(
          sessionId = sessionId,
          role = "user",
          text = clean,
          screenContext = screen.name,
          intentJson = envelope.toJsonString(),
          executionStatus = "RECEIVED",
          createdAtMillis = System.currentTimeMillis()
        )
      )

      val bridge = actionBridge ?: NoOpVoiceActionBridge
      val outcome = commandExecutor.execute(
        envelope = envelope,
        session = sessionMemory.copy(activeScreen = screen),
        bridge = bridge,
        confirmedByUser = false
      )
      applyOutcome(outcome, envelope)
    }
  }

  fun confirmPendingAction() {
    val pending = _uiState.value.pendingConfirmation ?: return
    _uiState.value = _uiState.value.copy(
      phase = VoiceAssistantPhase.PROCESSING,
      pendingConfirmation = null,
      statusHintAr = "جاري تنفيذ الأمر المؤكد..."
    )
    viewModelScope.launch {
      val bridge = actionBridge ?: NoOpVoiceActionBridge
      val outcome = commandExecutor.execute(
        envelope = pending.envelope,
        session = sessionMemory.copy(activeScreen = pending.screenContext),
        bridge = bridge,
        confirmedByUser = true
      )
      applyOutcome(outcome, pending.envelope)
    }
  }

  fun cancelPendingAction() {
    val cancelledText = "تم إلغاء تنفيذ العملية بناءً على طلبك."
    _uiState.value = _uiState.value.copy(
      pendingConfirmation = null,
      phase = VoiceAssistantPhase.IDLE,
      latestReplyText = cancelledText,
      statusHintAr = cancelledText
    )
    viewModelScope.launch {
      dao.insertConversationMessage(
        VoiceConversationHistoryEntity(
          sessionId = sessionId,
          role = "assistant",
          text = cancelledText,
          screenContext = _uiState.value.activeScreen.name,
          intentJson = "{}",
          executionStatus = "CANCELLED",
          createdAtMillis = System.currentTimeMillis()
        )
      )
    }
  }

  private suspend fun applyOutcome(outcome: VoiceExecutionOutcome, envelope: VoiceIntentEnvelope) {
    sessionMemory = outcome.updatedSession
    dao.insertConversationMessage(
      VoiceConversationHistoryEntity(
        sessionId = sessionId,
        role = "assistant",
        text = outcome.replyAr,
        screenContext = outcome.updatedSession.activeScreen.name,
        intentJson = envelope.toJsonString(),
        executionStatus = outcome.status.name,
        createdAtMillis = System.currentTimeMillis()
      )
    )

    val nextPhase = when (outcome.status) {
      VoiceExecutionStatus.CONFIRM_REQUIRED -> VoiceAssistantPhase.AWAITING_CONFIRMATION
      VoiceExecutionStatus.DENIED -> VoiceAssistantPhase.ERROR
      else -> if (_uiState.value.autoSpeakEnabled) VoiceAssistantPhase.SPEAKING else VoiceAssistantPhase.IDLE
    }

    _uiState.value = _uiState.value.copy(
      phase = nextPhase,
      activeScreen = outcome.updatedSession.activeScreen,
      latestReplyText = outcome.replyAr,
      pendingConfirmation = outcome.pendingConfirmation,
      errorMessage = if (outcome.status == VoiceExecutionStatus.DENIED) outcome.replyAr else null,
      statusHintAr = outcome.replyAr
    )

    if (_uiState.value.autoSpeakEnabled) {
      arabicTtsManager.speak(outcome.replyAr, rate = _uiState.value.ttsSpeechRate) {
        if (_uiState.value.phase == VoiceAssistantPhase.SPEAKING) {
          _uiState.value = _uiState.value.copy(
            phase = if (_uiState.value.pendingConfirmation != null) {
              VoiceAssistantPhase.AWAITING_CONFIRMATION
            } else {
              VoiceAssistantPhase.IDLE
            }
          )
        }
      }
    }
  }

  fun replayReply(text: String? = null) {
    val target = (text ?: _uiState.value.latestReplyText).trim()
    if (target.isBlank()) return
    _uiState.value = _uiState.value.copy(
      phase = VoiceAssistantPhase.SPEAKING,
      latestReplyText = target,
      statusHintAr = "جاري قراءة الرد..."
    )
    arabicTtsManager.speak(target, rate = _uiState.value.ttsSpeechRate) {
      if (_uiState.value.phase == VoiceAssistantPhase.SPEAKING) {
        _uiState.value = _uiState.value.copy(phase = VoiceAssistantPhase.IDLE)
      }
    }
  }

  fun stopSpeaking() {
    arabicTtsManager.stop()
    if (_uiState.value.phase == VoiceAssistantPhase.SPEAKING) {
      _uiState.value = _uiState.value.copy(
        phase = if (_uiState.value.pendingConfirmation != null) {
          VoiceAssistantPhase.AWAITING_CONFIRMATION
        } else {
          VoiceAssistantPhase.IDLE
        },
        statusHintAr = "تم إيقاف القراءة الصوتية."
      )
    }
  }

  fun clearConversation() {
    arabicTtsManager.stop()
    viewModelScope.launch {
      dao.clearConversationHistory()
      _uiState.value = _uiState.value.copy(
        messages = emptyList(),
        partialTranscript = "",
        latestReplyText = "",
        pendingConfirmation = null,
        errorMessage = null,
        phase = VoiceAssistantPhase.IDLE,
        statusHintAr = "تم مسح المحادثة. جاهز لأمر جديد."
      )
    }
  }

  fun clearActivityLogs() {
    viewModelScope.launch {
      dao.clearActivityLogs()
    }
  }

  fun downloadModel(modelId: String) {
    viewModelScope.launch {
      modelStorageManager.downloadModel(modelId)
        .onSuccess {
          _uiState.value = _uiState.value.copy(
            statusHintAr = "تم تنزيل وتفعيل ${it.displayNameAr} محلياً ✓",
            resourceProfile = modelStorageManager.inspectDeviceResources()
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            errorMessage = err.localizedMessage ?: "تعذر تنزيل النموذج.",
            statusHintAr = err.localizedMessage ?: "تعذر تنزيل النموذج."
          )
        }
    }
  }

  fun activateModel(modelId: String) {
    viewModelScope.launch {
      modelStorageManager.activateModel(modelId)
        .onSuccess {
          _uiState.value = _uiState.value.copy(
            statusHintAr = "تم تفعيل ${it.displayNameAr} ✓"
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            errorMessage = err.localizedMessage
          )
        }
    }
  }

  fun deleteModel(modelId: String) {
    viewModelScope.launch {
      modelStorageManager.deleteModel(modelId)
      _uiState.value = _uiState.value.copy(
        resourceProfile = modelStorageManager.inspectDeviceResources(),
        statusHintAr = "تم حذف ملف النموذج وتوفير مساحة التخزين."
      )
    }
  }

  fun cancelModelDownload() {
    modelStorageManager.cancelActiveDownload()
  }

  fun updateAutoSpeak(enabled: Boolean) {
    if (!enabled) arabicTtsManager.stop()
    viewModelScope.launch {
      prefsStore.updateVoicePreferences(autoSpeakEnabled = enabled)
    }
  }

  fun updateSpeechRate(rate: Float) {
    val clean = rate.coerceIn(0.6f, 1.6f)
    arabicTtsManager.setSpeechRate(clean)
    viewModelScope.launch {
      prefsStore.updateVoicePreferences(ttsSpeechRate = clean)
    }
  }

  fun updateQualityPreset(preset: VoiceAsrQualityPreset) {
    viewModelScope.launch {
      prefsStore.updateVoicePreferences(asrQualityPreset = preset.id)
    }
  }

  fun updateSaveRecordings(save: Boolean) {
    viewModelScope.launch {
      prefsStore.updateVoicePreferences(saveAudioRecordings = save)
    }
  }

  fun updateStrictOfflineOnly(strictOffline: Boolean) {
    viewModelScope.launch {
      prefsStore.updateVoicePreferences(strictOfflineOnly = strictOffline)
    }
  }

  fun downloadRecommendedOfflineVoskModel() {
    val modelId = _uiState.value.resourceProfile.recommendedAsrModelId
    downloadModel(modelId)
  }

  fun downloadSystemArabicPack() {
    localAsrRouter.triggerSystemArabicModelDownload(
      localeTag = installedSystemArabicLocale ?: "ar-SA",
      onProgress = { msg ->
        _uiState.value = _uiState.value.copy(
          systemPackStatusMessageAr = msg,
          statusHintAr = msg
        )
      },
      onFinished = { success, msg ->
        _uiState.value = _uiState.value.copy(
          systemPackStatusMessageAr = msg,
          statusHintAr = msg,
          errorMessage = if (success) null else msg
        )
        if (success) refreshOfflineSpeechCapabilities()
      }
    )
  }

  fun buildVoiceInputSettingsIntent(): Intent = localAsrRouter.buildVoiceInputSettingsIntent()

  fun unloadOnMemoryPressure() {
    knowledgeEngine.onLowMemoryPressure()
    localAsrRouter.releaseCachedVoskModel()
    val info = knowledgeEngine.currentLoadedContext()
    _uiState.value = _uiState.value.copy(
      loadedLlmModelName = info.displayName,
      loadedLlmContextLength = info.contextLength
    )
  }

  private fun startRecordingDurationTicker() {
    durationTickerJob?.cancel()
    durationTickerJob = viewModelScope.launch {
      var secs = 0
      while (isActive) {
        delay(1000L)
        secs++
        if (_uiState.value.phase == VoiceAssistantPhase.LISTENING) {
          _uiState.value = _uiState.value.copy(recordingDurationSec = secs)
        } else {
          break
        }
      }
    }
  }

  private fun stopRecordingMonitors(saveAudio: Boolean) {
    durationTickerJob?.cancel()
    durationTickerJob = null
    audioCaptureManager.stopCapture(saveFile = saveAudio)
    abandonVoiceCaptureAudioFocus()
    _uiState.value = _uiState.value.copy(liveRmsNormalized = 0f)
  }

  private fun requestVoiceCaptureAudioFocus() {
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req = voiceCaptureFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANT)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build()
          )
          .setWillPauseWhenDucked(true)
          .build()
          .also { voiceCaptureFocusRequest = it }
        am.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        am.requestAudioFocus(
          legacyFocusListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
        )
      }
    }
  }

  private fun abandonVoiceCaptureAudioFocus() {
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        voiceCaptureFocusRequest?.let { am.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        am.abandonAudioFocus(legacyFocusListener)
      }
    }
  }

  override fun onCleared() {
    stopRecordingMonitors(saveAudio = false)
    localAsrRouter.cancel()
    localAsrRouter.releaseCachedVoskModel()
    arabicTtsManager.shutdown()
    knowledgeEngine.onLowMemoryPressure()
    super.onCleared()
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val appCtx = context.applicationContext
      return OfflineVoiceAssistantViewModel(
        appContext = appCtx,
        db = MamoDatabase.getInstance(appCtx),
        prefsStore = UserPreferencesStore(appCtx)
      ) as T
    }
  }
}

private object NoOpVoiceActionBridge : VoiceActionBridge {
  override fun navigateToScreen(screen: VoiceScreenContext) = Unit
  override fun openSurah(surahNumber: Int) = Unit
  override fun openQuranPage(pageNumber: Int) = Unit
  override fun searchQuran(query: String) = Unit
  override fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int) = Unit
  override fun turnMushafPage(direction: String): Int? = null
  override fun playQuranRecitation(surahNumber: Int, reciterNameHint: String?) = Unit
  override fun controlAudioPlayback(action: String): String = "تم استلام أمر الصوت."
  override fun switchReciter(reciterNameHint: String): String = reciterNameHint
  override fun downloadSurahAudio(surahNumber: Int, reciterNameHint: String?): String = "تم استلام أمر التنزيل."
  override fun currentPrayerState() = com.example.ui.viewmodel.PrayerQiblaUiState()
  override fun changePrayerCity(cityName: String): Boolean = false
  override fun toggleAdhanAlerts(enabled: Boolean, prayerKey: String?) = Unit
  override fun openAdhkarCategory(categoryId: String) = Unit
  override fun incrementTasbeeh(delta: Int): Long = delta.toLong()
  override fun decrementTasbeeh(delta: Int): Long = 0L
  override fun resetTasbeeh() = Unit
  override fun setCounterGoal(goal: Int) = Unit
  override fun selectHadithCollection(collectionId: String) = Unit
  override fun searchHadith(query: String) = Unit
  override fun openIslamicSection(section: String) = Unit
  override fun toggleTheme(mode: String) = Unit
  override fun toggleLanguage(lang: String) = Unit
  override fun redeemProCode(code: String) = Unit
  override fun restoreProEntitlement() = Unit
  override fun currentDailyInspiration() = com.example.data.repository.DailyInspirationSnapshot()
  override fun isVerifiedAdmin(): Boolean = false
  override fun refreshAdminDashboard() = Unit
  override fun publishAdminAnnouncement(title: String, body: String) = Unit
  override suspend fun emitFieldUpdate(event: ScreenFieldUpdateEvent) = Unit
}
