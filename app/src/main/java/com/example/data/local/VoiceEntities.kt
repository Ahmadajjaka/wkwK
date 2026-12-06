package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "voice_model_registry")
data class VoiceModelRegistryEntity(
  @PrimaryKey val modelId: String,
  val kind: String, // "ASR" | "LLM"
  val displayNameAr: String,
  val displayNameEn: String,
  val versionTag: String,
  val downloadUrl: String,
  val sizeBytes: Long,
  val requiredRamMb: Int,
  val localPath: String,
  val sha256: String,
  val isDownloaded: Boolean,
  val isActive: Boolean,
  val updatedAtMillis: Long
)

@Entity(tableName = "voice_conversation_history")
data class VoiceConversationHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sessionId: String,
  val role: String, // "user" | "assistant" | "system"
  val text: String,
  val screenContext: String,
  val intentJson: String,
  val executionStatus: String,
  val createdAtMillis: Long
)

@Entity(tableName = "voice_activity_logs")
data class VoiceActivityLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val timestampMillis: Long,
  val screenContext: String,
  val actionType: String,
  val summaryAr: String,
  val executionStatus: String,
  val confirmedByUser: Boolean
)

@Dao
interface VoiceAssistantDao {
  @Query("SELECT * FROM voice_model_registry ORDER BY requiredRamMb ASC, modelId ASC")
  fun observeModels(): Flow<List<VoiceModelRegistryEntity>>

  @Query("SELECT * FROM voice_model_registry ORDER BY requiredRamMb ASC, modelId ASC")
  suspend fun getAllModels(): List<VoiceModelRegistryEntity>

  @Query("SELECT * FROM voice_model_registry WHERE modelId = :modelId LIMIT 1")
  suspend fun getModelById(modelId: String): VoiceModelRegistryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertModels(items: List<VoiceModelRegistryEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertModel(item: VoiceModelRegistryEntity)

  @Query("UPDATE voice_model_registry SET isActive = CASE WHEN modelId = :modelId THEN 1 ELSE 0 END WHERE kind = :kind")
  suspend fun setActiveModelForKind(kind: String, modelId: String)

  @Query("SELECT * FROM voice_conversation_history ORDER BY createdAtMillis ASC LIMIT 120")
  fun observeConversationHistory(): Flow<List<VoiceConversationHistoryEntity>>

  @Query("SELECT * FROM voice_conversation_history ORDER BY createdAtMillis DESC LIMIT :limit")
  suspend fun getRecentConversationHistory(limit: Int = 20): List<VoiceConversationHistoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertConversationMessage(item: VoiceConversationHistoryEntity): Long

  @Query("DELETE FROM voice_conversation_history")
  suspend fun clearConversationHistory()

  @Query("SELECT * FROM voice_activity_logs ORDER BY timestampMillis DESC LIMIT 150")
  fun observeActivityLogs(): Flow<List<VoiceActivityLogEntity>>

  @Query("SELECT * FROM voice_activity_logs ORDER BY timestampMillis DESC LIMIT :limit")
  suspend fun getRecentActivityLogs(limit: Int = 50): List<VoiceActivityLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertActivityLog(item: VoiceActivityLogEntity): Long

  @Query("DELETE FROM voice_activity_logs")
  suspend fun clearActivityLogs()
}
