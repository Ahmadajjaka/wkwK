package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookmarkItem
import com.example.data.model.HadithCollectionInfo
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.viewmodel.HadithUiState

@Composable
fun HadithScreen(
  isArabic: Boolean,
  state: HadithUiState,
  bookmarks: List<BookmarkItem>,
  onSelectCollection: (HadithCollectionInfo) -> Unit,
  onSearchChange: (String) -> Unit,
  onToggleBookmark: (String, Int, String, String) -> Unit,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = if (isArabic) "مكتبة الحديث الشريف" else "Authentic Hadith Library",
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(8.dp))

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(state.collections, key = { it.id }) { col ->
        FilterChip(
          selected = state.selectedCollection?.id == col.id,
          onClick = { onSelectCollection(col) },
          label = { Text(if (isArabic) col.titleAr else col.titleEn) }
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
      value = state.searchQuery,
      onValueChange = onSearchChange,
      modifier = Modifier.fillMaxWidth().testTag("hadith_search_field"),
      placeholder = { Text(if (isArabic) "ابحث في نصوص الأحاديث..." else "Search Hadith text...") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      trailingIcon = {
        InlineVoiceMicButton(
          tagSuffix = "hadith",
          isListeningHere = isVoiceListeningHere,
          onClick = onVoiceMicClick,
          contentDescriptionText = if (isArabic) "بحث صوتي في الحديث" else "Voice Search Hadith"
        )
      },
      singleLine = true
    )

    Spacer(modifier = Modifier.height(8.dp))
    if (state.isLoading) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    } else if (!state.errorMessage.isNullOrBlank()) {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Text(state.errorMessage)
        Spacer(modifier = Modifier.height(10.dp))
        Button(onClick = { state.selectedCollection?.let(onSelectCollection) }) {
          Text(if (isArabic) "إعادة التحميل" else "Retry")
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(state.items, key = { "${it.collectionId}_${it.hadithNumber}" }) { item ->
          val isBookmarked = bookmarks.any {
            it.refKey == "hadith_${item.collectionId}_${item.hadithNumber}"
          }
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = MaterialTheme.shapes.small
                ) {
                  Text(
                    text = item.gradeAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
                IconButton(
                  onClick = {
                    onToggleBookmark(
                      item.collectionId,
                      item.hadithNumber,
                      item.referenceAr,
                      item.textAr
                    )
                  }
                ) {
                  Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = "Bookmark Hadith",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = item.textAr,
                fontFamily = AmiriQuranFont,
                fontSize = 20.sp,
                lineHeight = 34.sp
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = item.referenceAr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
        item { Spacer(modifier = Modifier.height(76.dp)) }
      }
    }
  }
}
