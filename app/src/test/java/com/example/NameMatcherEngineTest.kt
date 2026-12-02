package com.example

import com.example.data.db.RecognitionOutcome
import com.example.data.model.AsmaName
import com.example.recognition.NameMatcherEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class NameMatcherEngineTest {

    private lateinit var names: List<AsmaName>
    private lateinit var engine: NameMatcherEngine

    @Before
    fun setup() {
        val jsonFile = listOf(
            File("src/main/assets/asma_ul_husna.json"),
            File("app/src/main/assets/asma_ul_husna.json")
        ).first { it.exists() }

        val moshi = Moshi.Builder().build()
        val listType = Types.newParameterizedType(List::class.java, AsmaName::class.java)
        val adapter = moshi.adapter<List<AsmaName>>(listType)
        names = adapter.fromJson(jsonFile.readText()).orEmpty()
        engine = NameMatcherEngine(names)
    }

    @Test
    fun assetContainsAll99CanonicalNamesMappedPermanently() {
        assertEquals(99, names.size)
        for (i in 1..99) {
            val name = names[i - 1]
            assertEquals(i, name.nameId)
            assertEquals(i, name.gridPosition)
            assertTrue(name.arabic.isNotBlank())
            assertTrue(name.transliteration.isNotBlank())
            assertTrue(name.meaning.isNotBlank())
            assertTrue(name.quranRef.isNotBlank())
            assertTrue(name.hadithRef.isNotBlank())
        }
    }

    @Test
    fun matchesArabicWithAndWithoutDiacritics() {
        val withTashkeel = engine.matchSingleSegment("الرَّحْمَٰنُ")
        assertEquals(RecognitionOutcome.STRONG_MATCH, withTashkeel.outcome)
        assertEquals(1, withTashkeel.matchedName?.nameId)

        val plainArabic = engine.matchSingleSegment("الصبور")
        assertEquals(RecognitionOutcome.STRONG_MATCH, plainArabic.outcome)
        assertEquals(99, plainArabic.matchedName?.nameId)

        val noArticleArabic = engine.matchSingleSegment("حق")
        assertEquals(RecognitionOutcome.STRONG_MATCH, noArticleArabic.outcome)
        assertEquals(51, noArticleArabic.matchedName?.nameId)
    }

    @Test
    fun matchesLatinTransliterationAndAliasesNonSequentially() {
        val r1 = engine.matchSingleSegment("As-Sabur")
        assertEquals(RecognitionOutcome.STRONG_MATCH, r1.outcome)
        assertEquals(99, r1.matchedName?.nameId)

        val r2 = engine.matchSingleSegment("al haqq")
        assertEquals(RecognitionOutcome.STRONG_MATCH, r2.outcome)
        assertEquals(51, r2.matchedName?.nameId)

        val r3 = engine.matchSingleSegment("Dhul Jalali wal Ikram")
        assertEquals(RecognitionOutcome.STRONG_MATCH, r3.outcome)
        assertEquals(85, r3.matchedName?.nameId)
    }

    @Test
    fun evaluatesMultipleSpokenNamesInSingleUtterance() {
        val results = engine.evaluateUtterance("Ar-Rahman Al-Haqq As-Sabur")
        val ids = results.mapNotNull { it.matchedName?.nameId }
        assertEquals(listOf(1, 51, 99), ids)
    }

    @Test
    fun rejectsUnrelatedInput() {
        val res = engine.matchSingleSegment("completely unrelated words")
        assertEquals(RecognitionOutcome.NO_MATCH, res.outcome)
    }

    @Test
    fun stripsArabicYaAndAllahPrefixesForInstantPartialMatching() {
        val yaMatch = engine.matchSingleSegment("يا رحمن")
        assertEquals(RecognitionOutcome.STRONG_MATCH, yaMatch.outcome)
        assertEquals(1, yaMatch.matchedName?.nameId)

        val allahPrefixMatch = engine.matchSingleSegment("الله الملك")
        assertEquals(RecognitionOutcome.STRONG_MATCH, allahPrefixMatch.outcome)
        assertEquals(3, allahPrefixMatch.matchedName?.nameId)

        val multiArabic = engine.evaluateUtterance("يا قدوس السلام")
        assertEquals(listOf(4, 5), multiArabic.mapNotNull { it.matchedName?.nameId })
    }

    @Test
    fun quranNamesDatasetLoadsAndMatchesAccurately() {
        val quranFile = listOf(
            File("src/main/assets/names_of_quran.json"),
            File("app/src/main/assets/names_of_quran.json")
        ).first { it.exists() }

        val moshi = Moshi.Builder().build()
        val listType = Types.newParameterizedType(List::class.java, AsmaName::class.java)
        val adapter = moshi.adapter<List<AsmaName>>(listType)
        val quranNames = adapter.fromJson(quranFile.readText()).orEmpty()
        assertEquals(36, quranNames.size)

        val quranEngine = NameMatcherEngine(quranNames)
        assertEquals(2, quranEngine.matchSingleSegment("Al-Furqan").matchedName?.nameId)
        assertEquals(4, quranEngine.matchSingleSegment("الذِّكْرُ").matchedName?.nameId)
        assertEquals(30, quranEngine.matchSingleSegment("urwah al wuthqa").matchedName?.nameId)
    }

    @Test
    fun consonantSkeletonMatchesSpellingVariations() {
        val muktadir = NameMatcherEngine.consonantSkeleton("almuqtadir")
        assertEquals("mktdr", muktadir)
        assertEquals("mktdr", NameMatcherEngine.consonantSkeleton("muktadeer"))
        assertEquals("mzm", NameMatcherEngine.consonantSkeleton("muizzm"))
        assertEquals("mntkm", NameMatcherEngine.consonantSkeleton("muntaqim"))
        assertEquals("mntkm", NameMatcherEngine.consonantSkeleton("montakim"))
    }
}
