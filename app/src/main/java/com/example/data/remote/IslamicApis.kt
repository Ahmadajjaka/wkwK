package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

// ==================== AlQuran Cloud API (Uthmani Script & Tafsir) ====================

@JsonClass(generateAdapter = true)
data class AlQuranSurahListResponse(
  val code: Int,
  val data: List<AlQuranSurahMeta> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahMeta(
  val number: Int,
  val name: String,
  val englishName: String,
  val numberOfAyahs: Int,
  val revelationType: String
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahDetailResponse(
  val code: Int,
  val data: List<AlQuranEditionSurah> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionSurah(
  val number: Int,
  val name: String,
  val ayahs: List<AlQuranAyahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
  val number: Int,
  val text: String,
  val numberInSurah: Int,
  val juz: Int = 1,
  val page: Int = 1
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahEditionsResponse(
  val code: Int = 200,
  val data: List<AlQuranAyahEditionItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahEditionItem(
  val number: Int = 0,
  val text: String = "",
  val edition: AlQuranEditionInfo? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionInfo(
  val identifier: String = "",
  val language: String = "",
  val name: String = ""
)

interface AlQuranCloudApi {
  @GET("v1/surah")
  suspend fun getSurahs(): AlQuranSurahListResponse

  @GET("v1/surah/{number}/editions/quran-uthmani,ar.muyassar")
  suspend fun getSurahWithTafsir(@Path("number") surahNumber: Int): AlQuranSurahDetailResponse

  @GET("v1/ayah/{reference}/editions/{editions}")
  suspend fun getAyahEditions(
    @Path("reference") verseKey: String,
    @Path("editions") editionsCsv: String
  ): AlQuranAyahEditionsResponse
}

// ==================== Quran.com API v4 (Audio Timestamps, Reciters & Tafsirs) ====================

@JsonClass(generateAdapter = true)
data class QuranComChapterRecitersResponse(
  @Json(name = "reciters") val reciters: List<QuranComReciterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComReciterDto(
  val id: Int,
  val name: String? = null,
  @Json(name = "arabic_name") val arabicName: String? = null,
  val style: String? = null
)

@JsonClass(generateAdapter = true)
data class QuranComChapterAudioResponse(
  @Json(name = "audio_file") val audioFile: QuranComAudioFileDto? = null
)

@JsonClass(generateAdapter = true)
data class QuranComAudioFileDto(
  val id: Long = 0L,
  @Json(name = "chapter_id") val chapterId: Int = 1,
  @Json(name = "audio_url") val audioUrl: String = "",
  val timestamps: List<QuranComTimestampDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComTimestampDto(
  @Json(name = "verse_key") val verseKey: String = "",
  @Json(name = "timestamp_from") val timestampFrom: Long = 0L,
  @Json(name = "timestamp_to") val timestampTo: Long = 0L
)

@JsonClass(generateAdapter = true)
data class QuranComTafsirByAyahResponse(
  val tafsir: QuranComTafsirPayload? = null
)

@JsonClass(generateAdapter = true)
data class QuranComTafsirPayload(
  @Json(name = "resource_id") val resourceId: Int = 0,
  @Json(name = "resource_name") val resourceName: String = "",
  val text: String = ""
)

interface QuranComApi {
  @GET("api/v4/resources/chapter_reciters?language=ar")
  suspend fun getChapterReciters(): QuranComChapterRecitersResponse

  @GET("api/v4/chapter_recitations/{reciterId}/{chapterNumber}?segments=true")
  suspend fun getChapterAudioWithSegments(
    @Path("reciterId") reciterId: Int,
    @Path("chapterNumber") chapterNumber: Int
  ): QuranComChapterAudioResponse

  @GET("api/v4/tafsirs/{tafsirId}/by_ayah/{verseKey}")
  suspend fun getTafsirByAyah(
    @Path("tafsirId") tafsirId: Int,
    @Path("verseKey") verseKey: String
  ): QuranComTafsirByAyahResponse
}

// ==================== MP3Quran.net API v3 (Authoritative Reciters & Moshafs) ====================

@JsonClass(generateAdapter = true)
data class Mp3QuranRecitersResponse(
  val reciters: List<Mp3QuranReciterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Mp3QuranReciterDto(
  val id: Int,
  val name: String,
  val moshaf: List<Mp3QuranMoshafDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Mp3QuranMoshafDto(
  val id: Int,
  val name: String,
  val server: String,
  @Json(name = "surah_total") val surahTotal: Int = 0,
  @Json(name = "surah_list") val surahList: String = ""
)

interface Mp3QuranApi {
  @GET("api/v3/reciters")
  suspend fun getReciters(@Query("language") language: String = "ar"): Mp3QuranRecitersResponse
}

// ==================== AlAdhan API v1 (Prayer Times, Hijri & Qibla) ====================

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsResponse(
  val code: Int,
  val data: AlAdhanDayData? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanDayData(
  val timings: AlAdhanTimingsDto,
  val date: AlAdhanDateWrapperDto
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsDto(
  @Json(name = "Fajr") val fajr: String = "",
  @Json(name = "Sunrise") val sunrise: String = "",
  @Json(name = "Dhuhr") val dhuhr: String = "",
  @Json(name = "Asr") val asr: String = "",
  @Json(name = "Maghrib") val maghrib: String = "",
  @Json(name = "Isha") val isha: String = ""
)

@JsonClass(generateAdapter = true)
data class AlAdhanDateWrapperDto(
  val hijri: AlAdhanHijriDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriDto(
  val date: String = "",
  val day: String = "",
  val year: String = "",
  val month: AlAdhanHijriMonthDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriMonthDto(
  val number: Int = 1,
  val en: String = "",
  val ar: String = ""
)

@JsonClass(generateAdapter = true)
data class AlAdhanQiblaResponse(
  val code: Int,
  val data: AlAdhanQiblaData? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanQiblaData(
  val direction: Double = 0.0
)

interface AlAdhanApi {
  @GET("v1/timings/{date}")
  suspend fun getTimingsByCoordinates(
    @Path("date") dateDdMmYyyy: String,
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("method") method: Int,
    @Query("school") school: Int,
    @Query("timezonestring") timeZoneString: String? = null
  ): AlAdhanTimingsResponse

  @GET("v1/timingsByCity")
  suspend fun getTimingsByCity(
    @Query("city") city: String,
    @Query("country") country: String,
    @Query("method") method: Int,
    @Query("school") school: Int
  ): AlAdhanTimingsResponse

  @GET("v1/qibla/{latitude}/{longitude}")
  suspend fun getQibla(
    @Path("latitude") latitude: Double,
    @Path("longitude") longitude: Double
  ): AlAdhanQiblaResponse
}

// ==================== FawazAhmed0 Hadith CDN ====================

interface HadithCdnApi {
  @GET("editions/{edition}.json")
  suspend fun getEditionRaw(@Path("edition") edition: String): ResponseBody
}

object NetworkClients {
  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  private val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  val alQuranCloudApi: AlQuranCloudApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.alquran.cloud/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(AlQuranCloudApi::class.java)
  }

  val quranComApi: QuranComApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.quran.com/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(QuranComApi::class.java)
  }

  val mp3QuranApi: Mp3QuranApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://mp3quran.net/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(Mp3QuranApi::class.java)
  }

  val alAdhanApi: AlAdhanApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.aladhan.com/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(AlAdhanApi::class.java)
  }

  val hadithCdnApi: HadithCdnApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/")
      .client(okHttpClient)
      .build()
      .create(HadithCdnApi::class.java)
  }

  fun verifyAudioUrl(url: String): Pair<Int, Long> {
    val request = Request.Builder()
      .url(url)
      .head()
      .build()
    okHttpClient.newCall(request).execute().use { response ->
      val length = response.header("Content-Length")?.toLongOrNull() ?: -1L
      return response.code to length
    }
  }
}
