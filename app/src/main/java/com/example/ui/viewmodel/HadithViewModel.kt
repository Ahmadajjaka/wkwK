package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MamoDatabase
import com.example.data.model.HadithCollectionInfo
import com.example.data.model.HadithDisplayItem
import com.example.data.repository.HadithRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HadithUiState(
  val collections: List<HadithCollectionInfo> = emptyList(),
  val selectedCollection: HadithCollectionInfo? = null,
  val items: List<HadithDisplayItem> = emptyList(),
  val searchQuery: String = "",
  val isLoading: Boolean = true,
  val errorMessage: String? = null
)

class HadithViewModel(private val repo: HadithRepository) : ViewModel() {

  private val _uiState = MutableStateFlow(
    HadithUiState(
      collections = repo.collections,
      selectedCollection = repo.collections.first()
    )
  )
  val uiState: StateFlow<HadithUiState> = _uiState.asStateFlow()

  private var fullLoadedList: List<HadithDisplayItem> = emptyList()

  init {
    repo.collections.firstOrNull()?.let { selectCollection(it) }
  }

  fun selectCollection(collection: HadithCollectionInfo) {
    viewModelScope.launch(Dispatchers.IO) {
      _uiState.value = _uiState.value.copy(
        selectedCollection = collection,
        isLoading = true,
        errorMessage = null,
        searchQuery = ""
      )
      repo.loadCollection(collection)
        .onSuccess { list ->
          fullLoadedList = list
          _uiState.value = _uiState.value.copy(items = list, isLoading = false)
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            isLoading = false,
            errorMessage = err.localizedMessage ?: "تعذر تحميل كتاب الحديث. يرجى التحقق من الإنترنت."
          )
        }
    }
  }

  fun updateSearch(query: String) {
    _uiState.value = _uiState.value.copy(searchQuery = query)
    val col = _uiState.value.selectedCollection ?: return
    if (query.trim().length < 2) {
      _uiState.value = _uiState.value.copy(items = fullLoadedList)
      return
    }
    viewModelScope.launch {
      val cachedMatches = repo.searchCollection(col.id, query)
      val results = cachedMatches.ifEmpty {
        fullLoadedList.filter { it.textAr.contains(query.trim()) }
      }
      _uiState.value = _uiState.value.copy(items = results)
    }
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val db = MamoDatabase.getInstance(context.applicationContext)
      return HadithViewModel(HadithRepository(db.hadithCacheDao())) as T
    }
  }
}
