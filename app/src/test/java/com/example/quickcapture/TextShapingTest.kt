package com.example.quickcapture

import com.example.quickcapture.ai.TextShaping
import com.example.quickcapture.data.ItemConverters
import com.example.quickcapture.util.Images
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextShapingTest {

    private fun rejoin(text: String, limit: Int) = TextShaping.split(text, limit).joinToString("") { it.text }

    @Test
    fun split_putBackTogether_isExactlyTheOriginal() {
        val note = "  Shoping list\n\n- oat milk,  bred\n\t- egs\n\nCall mum tomorow.   \n"
        assertEquals(note, rejoin(note, 600))
        assertEquals(note, rejoin(note, 5))
    }

    @Test
    fun split_keepsLineBreaksAndSpacingOutOfTheProofreader() {
        val pieces = TextShaping.split("First line\n\nSecond line", 600)
        assertEquals(listOf("First line", "\n\n", "Second line"), pieces.map { it.text })
        assertEquals(listOf(true, false, true), pieces.map { it.proofread })
    }

    @Test
    fun split_doesNotProofreadPiecesWithoutLetters() {
        val pieces = TextShaping.split("---\n12 + 30 = 42\nok", 600)
        assertEquals(listOf(false, false, false, false, true), pieces.map { it.proofread })
    }

    @Test
    fun split_longLine_isCutAfterASentence_andNeverOverTheLimit() {
        val sentence = "This sentence is exactly forty chars lng. " // 42 with the space
        val line = sentence.repeat(10).trim()
        val pieces = TextShaping.split(line, 100).filter { it.proofread }

        assertTrue(pieces.size > 1)
        assertTrue(pieces.all { it.text.length <= 100 })
        assertTrue("every cut is at the end of a sentence", pieces.all { it.text.endsWith(".") })
        assertEquals(line, rejoin(line, 100))
    }

    @Test
    fun split_lineWithoutSentenceEnds_isCutAtASpace() {
        val line = List(40) { "word" }.joinToString(" ")
        val pieces = TextShaping.split(line, 30).filter { it.proofread }

        assertTrue(pieces.all { it.text.length <= 30 })
        assertTrue("no word is cut in half", pieces.all { piece -> piece.text.split(" ").all { it == "word" } })
        assertEquals(line, rejoin(line, 30))
    }

    @Test
    fun split_piecesToProofread_neverStartOrEndWithSpacing() {
        // Wide gaps between words: wherever the cut lands, the spaces stay out of the piece,
        // so trimming the model's answer cannot lose one.
        val line = List(30) { "word" }.joinToString("   ")
        val pieces = TextShaping.split(line, 25)

        assertTrue(pieces.filter { it.proofread }.all { it.text == it.text.trim() })
        assertEquals(line, rejoin(line, 25))
    }

    @Test
    fun split_neverCutsAnEmojiInHalf() {
        val smile = "\uD83D\uDE00" // one emoji, two chars
        val line = "ab" + smile.repeat(40)
        val pieces = TextShaping.split(line, 9)

        assertTrue(pieces.all { !it.text.last().isHighSurrogate() && !it.text.first().isLowSurrogate() })
        assertTrue(pieces.all { it.text.length <= 9 })
        assertEquals(line, rejoin(line, 9))
    }

    @Test
    fun proofreadLimit_isShorterForScriptsWithOneTokenPerCharacter() {
        assertEquals(600, TextShaping.proofreadLimit("en"))
        assertEquals(200, TextShaping.proofreadLimit("ja"))
        assertEquals(200, TextShaping.proofreadLimit("ko"))
    }

    @Test
    fun split_oneHugeWord_isStillCut() {
        val word = "a".repeat(250)
        val pieces = TextShaping.split(word, 100)
        assertEquals(listOf(100, 100, 50), pieces.map { it.text.length })
    }

    @Test
    fun split_emptyText_givesNothing() {
        assertTrue(TextShaping.split("", 600).isEmpty())
    }

    @Test
    fun fix_isTrustedOnlyWhenItIsAboutAsLongAsTheOriginal() {
        assertTrue(TextShaping.isPlausibleFix("I has a apple", "I have an apple"))
        assertFalse("model answered with nothing", TextShaping.isPlausibleFix("I has a apple", "  "))
        assertFalse("model dropped most of the text", TextShaping.isPlausibleFix("I has a apple and two pears", "I have"))
        assertFalse("model started writing an essay", TextShaping.isPlausibleFix("helo", "Hello! Here is the corrected text:"))
    }

    @Test
    fun summaryPoints_growWithTheNote() {
        assertEquals(1, TextShaping.summaryPoints("word ".repeat(50)))
        assertEquals(2, TextShaping.summaryPoints("word ".repeat(200)))
        assertEquals(3, TextShaping.summaryPoints("word ".repeat(500)))
    }

    @Test
    fun tidySummary_turnsModelBulletsIntoDots() {
        assertEquals("• First point\n• Second point", TextShaping.tidySummary("* First point\n\n- Second point\n"))
    }

    @Test
    fun tidySummary_ofOnePoint_hasNoBullet() {
        assertEquals("Only point", TextShaping.tidySummary("* Only point"))
        assertEquals("", TextShaping.tidySummary(" \n"))
    }
}

class PhotoStorageTest {

    @Test
    fun photoList_survivesTheDatabaseColumn() {
        val converters = ItemConverters()
        val photos = listOf("/data/photos/photo_1.jpg", "/data/photos/photo_2.jpg")
        assertEquals(photos, converters.textToPhotos(converters.photosToText(photos)))
        assertEquals(emptyList<String>(), converters.textToPhotos(converters.photosToText(emptyList())))
    }

    @Test
    fun sampleSize_neverGoesBelowTheWantedSize() {
        assertEquals(1, Images.sampleSize(1000, 800, 2048))
        assertEquals(1, Images.sampleSize(4000, 3000, 2048)) // halving would give 2000, below 2048
        assertEquals(2, Images.sampleSize(4096, 3072, 2048))
        assertEquals(4, Images.sampleSize(8192, 100, 2048))
        assertEquals(8, Images.sampleSize(4000, 3000, 320))
    }
}
