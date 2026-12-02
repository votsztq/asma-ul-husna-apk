package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AsmaName(
    @Json(name = "name_id") val nameId: Int,
    @Json(name = "grid_position") val gridPosition: Int,
    @Json(name = "arabic") val arabic: String,
    @Json(name = "transliteration") val transliteration: String,
    @Json(name = "aliases") val aliases: List<String>,
    @Json(name = "meaning") val meaning: String,
    @Json(name = "quran_ref") val quranRef: String,
    @Json(name = "hadith_ref") val hadithRef: String,
    @Json(name = "surah_id") val surahId: Int? = null,
    @Json(name = "revelation_type") val revelationType: String? = null,
    @Json(name = "verse_count") val verseCount: Int? = null
)
