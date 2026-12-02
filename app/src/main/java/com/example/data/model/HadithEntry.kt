package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HadithEntry(
    @Json(name = "id") val id: Int,
    @Json(name = "arabic_text") val arabicText: String,
    @Json(name = "translation") val translation: String,
    @Json(name = "source_book") val sourceBook: String,
    @Json(name = "hadith_number") val hadithNumber: String
)
