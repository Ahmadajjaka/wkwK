package com.example.util

import androidx.annotation.DrawableRes

data class ProphetStoryPage(
  val pageNumber: Int,
  val chapterTitleAr: String,
  val bodyAr: String,
  val scriptureQuoteAr: String = "",
  val takeawayAr: String = "",
  val classicalSourceAr: String = ""
)

data class IllustratedIslamicStory(
  val id: String,
  val section: String,
  val orderIndex: Int,
  val titleAr: String,
  val subtitleAr: String,
  val summaryAr: String,
  val fullStoryAr: String,
  val lessonsAr: String,
  val sourceRef: String,
  @DrawableRes val illustrationRes: Int,
  val pages: List<ProphetStoryPage> = emptyList()
)

object ProphetsStoriesData {
  val prophets: List<IllustratedIslamicStory> by lazy {
    ProphetsPart1.items +
      ProphetsPart2.items +
      ProphetsPart3.items +
      ProphetsPart4.items +
      ProphetsPart5.items
  }
}
