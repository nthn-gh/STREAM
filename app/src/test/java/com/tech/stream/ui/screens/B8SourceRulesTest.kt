package com.tech.stream.ui.screens

import com.tech.stream.data.model.ScoreBand
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.ui.screens.patient.parseDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * B8 rules that need no rendering: one source for the score bands (the model), no old band names
 * anywhere, words in strings.xml, no raw timestamps, the keyboard handled, a failed load that can be retried.
 */
class B8SourceRulesTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File).first { it.isDirectory }
    private val resRoot: File = listOf("src/main/res", "app/src/main/res").map(::File).first { it.isDirectory }
    private val mainRoot: File = uiRoot.parentFile

    private fun strings(dir: String): Map<String, String> =
        Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(File(resRoot, "$dir/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2].replace("\\'", "'").replace("\\\"", "\"") }

    private fun codeLines(file: File) = file.readLines().withIndex()
        .filter { (_, l) -> l.trim().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") && !it.startsWith("import ") } }

    private val b8Files = listOf(
        "screens/patient/ProgressScreen.kt", "screens/patient/NotificationsScreen.kt",
        "screens/patient/MessagesScreen.kt", "screens/patient/ConversationScreen.kt"
    ).map { File(uiRoot, it) }

    // ------------------------------------------------------------------ one source for the score bands

    @Test
    fun theBandsAreOrderedAndTheModelsScoreComesFromThem() {
        assertEquals(listOf(90, 70, 50, 0), ScoreBand.entries.map { it.minPercent })
        listOf(100.0 to ScoreBand.EXCELLENT, 90.0 to ScoreBand.EXCELLENT, 89.9 to ScoreBand.GOOD, 70.0 to ScoreBand.GOOD,
            69.9 to ScoreBand.FAIR, 50.0 to ScoreBand.FAIR, 49.9 to ScoreBand.NEEDS_WORK, 0.0 to ScoreBand.NEEDS_WORK)
            .forEach { (percent, band) -> assertEquals("$percent", band, ScoreBand.forPercent(percent)) }
        listOf(9 to ScoreBand.EXCELLENT, 7 to ScoreBand.GOOD, 5 to ScoreBand.FAIR, 4 to ScoreBand.NEEDS_WORK).forEach { (reps, band) ->
            val item = SessionHistoryItem(repsCompleted = reps, targetReps = 10)
            assertEquals(band, item.band)
            assertEquals(band.englishName, item.score)
        }
    }

    @Test
    fun theBandNamesInStringsXmlAreTheModelsNamesInEnglishAndPresentInFilipino() {
        val en = strings("values")
        val fil = strings("values-fil")
        val keys = mapOf(
            ScoreBand.EXCELLENT to "score_excellent", ScoreBand.GOOD to "score_good",
            ScoreBand.FAIR to "score_fair", ScoreBand.NEEDS_WORK to "score_needs_work"
        )
        keys.forEach { (band, key) ->
            assertEquals(band.englishName, en.getValue(key))
            assertTrue("$key missing in Filipino", fil.getValue(key).isNotBlank())
        }
        assertEquals("the four names are different", 4, keys.values.map { fil.getValue(it) }.toSet().size)
    }

    @Test
    fun theHelpAnswerTakesItsNamesAndNumbersFromTheBandsNotFromTypedText() {
        val en = strings("values")
        listOf("values", "values-fil").forEach { dir ->
            val answer = strings(dir).getValue("faq_5_a")
            Regex("%\\d\\$[sd]").findAll(answer).map { it.value }.toSet().let {
                assertEquals("$dir: seven arguments", 7, it.size)
            }
            ScoreBand.entries.forEach { assertTrue("$dir faq_5_a must not type '${it.englishName}' or '${it.minPercent}%'", it.englishName !in answer && "${it.minPercent}%" !in answer) }
        }
        val help = File(uiRoot, "screens/patient/HelpScreen.kt").readText()
        assertTrue("Help builds the answer from ScoreBand", "ScoreBand.entries" in help && "minPercent" in help && "labelRes" in help)
        assertTrue(en.containsKey("faq_5_a"))
    }

    @Test
    fun noScreenOrComponentWritesAScoreThresholdOrABandNameOfItsOwn() {
        val thresholds = Regex(""">=?\s*(90|70|50)(\.0)?f?\b|\b(90|70|50)f\b""")
        // ui/loader is excluded: its 70 / 90 are stages of the startup animation (progress 0-100), not score bands.
        val violations = uiRoot.walkTopDown().filter { it.isFile && it.extension == "kt" && "onboarding" !in it.path && "therapist" !in it.path && "/loader/" !in it.path.replace('\\', '/') }
            .flatMap { f -> codeLines(f).filter { (_, l) -> thresholds.containsMatchIn(l) }.map { (i, l) -> "${f.name}:${i + 1}: ${l.trim()}" } }
            .toList()
        assertTrue("Thresholds belong to ScoreBand:\n" + violations.joinToString("\n"), violations.isEmpty())
    }

    @Test
    fun theOldBandNamesAreGoneEverywhere() {
        val forbidden = listOf("Try Again", "Keep Trying", "Keep trying", "Needs work")
        val files = mainRoot.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") && "/build/" !in it.path.replace('\\', '/') }.toList()
        val found = files.flatMap { f -> forbidden.filter { it in f.readText() }.map { "${f.name}: $it" } }
        assertTrue("Old band names still present:\n" + found.joinToString("\n"), found.isEmpty())
    }

    // ------------------------------------------------------------------ words, timestamps, keyboard, retry

    private val literalWord = Regex("""\b(text|label|title|message|subtitle|contentDescription)\s*=\s*"[A-Za-z]|\bText\("[A-Za-z]""")

    @Test
    fun noUserFacingEnglishIsWrittenInTheB8ScreenFiles() {
        val found = b8Files.flatMap { f ->
            codeLines(f).filter { (_, l) -> literalWord.containsMatchIn(l) }.map { (i, l) -> "${f.name}:${i + 1}: ${l.trim()}" }
        }
        assertTrue("Words belong in strings.xml (with a Filipino line):\n" + found.joinToString("\n"), found.isEmpty())
    }

    @Test
    fun noRawTimestampOrDateTextIsPrinted() {
        val bad = b8Files.flatMap { f ->
            codeLines(f).filter { (_, l) -> Regex("""createdAt\.take\(|text\s*=\s*message\.createdAt|text\s*=\s*notification\.createdAt""").containsMatchIn(l) }
                .map { (i, l) -> "${f.name}:${i + 1}: ${l.trim()}" }
        }
        assertTrue("Raw timestamps on screen:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun theChatLiftsAboveTheKeyboardAndClearsTheGestureBar() {
        val text = File(uiRoot, "screens/patient/MessagesScreen.kt").readText()
        assertTrue("imePadding on the screen", ".imePadding()" in text)
        assertTrue("navigationBarsPadding on the input bar", ".navigationBarsPadding()" in text)
    }

    @Test
    fun aNotificationsRetryStartsFromAClearedError() {
        val vm = File(mainRoot, "viewmodel/NotificationsViewModel.kt").readText()
        assertTrue("loadNotifications must clear the error when it starts", "isLoading = true, error = null" in vm)
    }

    // ------------------------------------------------------------------ the date formatter

    @Test
    fun anIsoTimestampIsReadInTheRequestedZoneAndGarbageGivesNothing() {
        val utc = parseDateTime("2026-10-10T08:17:05.456+00:00", ZoneOffset.UTC)!!
        assertEquals(8, utc.hour)
        assertEquals(17, utc.minute)
        val manila = parseDateTime("2026-10-10T08:17:05.456+00:00", ZoneId.of("Asia/Manila"))!!
        assertEquals(16, manila.hour)
        assertNull(parseDateTime("2026-10-10", ZoneOffset.UTC))
        assertNull(parseDateTime("not a date", ZoneOffset.UTC))
        assertNull(parseDateTime(null, ZoneOffset.UTC))
    }
}
