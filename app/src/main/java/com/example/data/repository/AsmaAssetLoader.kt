package com.example.data.repository

import android.content.Context
import com.example.data.db.MemorizationTrack
import com.example.data.model.AsmaName
import com.example.data.model.HadithEntry
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

class AsmaAssetLoader(private val context: Context) {
    private val moshi: Moshi = Moshi.Builder().build()

    val names: List<AsmaName> by lazy {
        loadNamesFromAssetFile("asma_ul_husna.json").sortedBy { it.gridPosition }
    }

    val prophetNames: List<AsmaName> by lazy {
        loadNamesFromAssetFile("asma_un_nabi.json").sortedBy { it.gridPosition }
    }

    val surahNames: List<AsmaName> by lazy {
        loadNamesFromAssetFile("surah_names.json").sortedBy { it.gridPosition }
    }

    val quranNames: List<AsmaName> by lazy {
        loadNamesFromAssetFile("names_of_quran.json").sortedBy { it.gridPosition }
    }

    val prophetsNames: List<AsmaName> by lazy {
        loadNamesFromAssetFile("prophets_names.json").sortedBy { it.gridPosition }
    }

    val namesById: Map<Int, AsmaName> by lazy {
        names.associateBy { it.nameId }
    }

    private val prophetNamesById: Map<Int, AsmaName> by lazy {
        prophetNames.associateBy { it.nameId }
    }

    private val surahNamesById: Map<Int, AsmaName> by lazy {
        surahNames.associateBy { it.nameId }
    }

    private val quranNamesById: Map<Int, AsmaName> by lazy {
        quranNames.associateBy { it.nameId }
    }

    private val prophetsNamesById: Map<Int, AsmaName> by lazy {
        prophetsNames.associateBy { it.nameId }
    }

    val hadiths: List<HadithEntry> by lazy {
        loadHadithsFromAssets().sortedBy { it.id }
    }

    fun getNamesForTrack(track: MemorizationTrack): List<AsmaName> = when (track) {
        MemorizationTrack.ALLAH_NAMES -> names
        MemorizationTrack.PROPHET_NAMES -> prophetNames
        MemorizationTrack.SURAH_NAMES -> surahNames
        MemorizationTrack.QURAN_NAMES -> quranNames
        MemorizationTrack.PROPHETS_NAMES -> prophetsNames
    }

    fun getNamesByIdForTrack(track: MemorizationTrack): Map<Int, AsmaName> = when (track) {
        MemorizationTrack.ALLAH_NAMES -> namesById
        MemorizationTrack.PROPHET_NAMES -> prophetNamesById
        MemorizationTrack.SURAH_NAMES -> surahNamesById
        MemorizationTrack.QURAN_NAMES -> quranNamesById
        MemorizationTrack.PROPHETS_NAMES -> prophetsNamesById
    }

    private fun loadNamesFromAssetFile(fileName: String): List<AsmaName> {
        val json = context.assets.open(fileName)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val listType = Types.newParameterizedType(List::class.java, AsmaName::class.java)
        val adapter = moshi.adapter<List<AsmaName>>(listType)
        return adapter.fromJson(json).orEmpty()
    }

    private fun loadHadithsFromAssets(): List<HadithEntry> {
        val json = context.assets.open("hadith_50.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val listType = Types.newParameterizedType(List::class.java, HadithEntry::class.java)
        val adapter = moshi.adapter<List<HadithEntry>>(listType)
        return adapter.fromJson(json).orEmpty()
    }
}
