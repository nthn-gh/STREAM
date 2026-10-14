package com.tech.stream.ui.screens

import com.tech.stream.data.model.SessionHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Rules for the B9 screens (Profile, Settings, Help, Caregiver) and the exercise top bar that need no rendering. */
class B9SourceRulesTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File).first { it.isDirectory }
    private val resRoot: File = listOf("src/main/res", "app/src/main/res").map(::File).first { it.isDirectory }

    private val b9Files = listOf(
        "screens/patient/ProfileScreen.kt", "screens/patient/SettingsScreen.kt",
        "screens/patient/HelpScreen.kt", "screens/patient/CaregiverModeScreen.kt"
    ).map { File(uiRoot, it) }

    private fun codeLines(file: File) = file.readLines().withIndex()
        .filter { (_, l) -> l.trim().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") && !it.startsWith("import ") } }

    private fun strings(dir: String): Map<String, String> =
        Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(File(resRoot, "$dir/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2].replace("\\'", "'").replace("\\\"", "\"") }

    // ------------------------------------------------------------------ words come from strings.xml

    private val literalWord = Regex("""\b(text|label|title|message|subtitle|contentDescription)\s*=\s*"[A-Za-z]|\bText\("[A-Za-z]""")

    @Test
    fun noUserFacingEnglishIsWrittenInTheScreenFiles() {
        val found = b9Files.flatMap { f ->
            codeLines(f).filter { (_, l) -> literalWord.containsMatchIn(l) }.map { (i, l) -> "${f.name}:${i + 1}: ${l.trim()}" }
        }
        assertTrue("Words belong in strings.xml (with a Filipino line):\n" + found.joinToString("\n"), found.isEmpty())
    }

    // ------------------------------------------------------------------ F-18 / F-21 / F-22

    // Every patient-side setting below was traced: nothing reads it to decide whether to send or show
    // anything (see the B9 follow-up table in docs/ui-ux-audit-2026-10-11.md). A switch comes back only
    // when a reader exists; until then Settings shows just the version.
    private val hiddenSettingFields = listOf(
        "highContrastEnabled", "largeTextEnabled", "hapticFeedbackEnabled", "voiceGuidanceEnabled",
        "remindersEnabled", "sessionSummariesEnabled", "therapistMessagesEnabled", "weeklyReportsEnabled"
    )
    private val hiddenSetters = listOf(
        "setHighContrastEnabled", "setLargeTextEnabled", "setHapticFeedbackEnabled", "setVoiceGuidanceEnabled",
        "setRemindersEnabled", "setSessionSummariesEnabled", "setTherapistMessagesEnabled", "setWeeklyReportsEnabled"
    )

    @Test
    fun noSettingWithoutAReaderIsOnTheSettingsScreenAndTheirSettersAreNotCalledFromIt() {
        val text = codeLines(File(uiRoot, "screens/patient/SettingsScreen.kt")).joinToString("\n") { it.value }
        (hiddenSettingFields + hiddenSetters).forEach {
            assertTrue("Settings must not show or write $it (no reader, hidden until it works)", it !in text)
        }
        assertTrue("Settings no longer needs the patient ViewModel", "PatientViewModel" !in text)
        assertTrue("Switch" !in text && "ToggleRow" !in text)
        val en = strings("values").values.joinToString("\n")
        listOf("High Contrast", "Large Text", "Haptic Feedback", "Voice Guidance", "View Policy", "Exercise reminders", "Weekly reports")
            .forEach { assertTrue("'$it' must not be a shown string", it !in en) }
    }

    @Test
    fun theViewModelSettersTheHiddenTogglesUsedAreStillThere() {
        val vm = File(uiRoot, "../viewmodel/PatientViewModel.kt").readText()
        hiddenSetters.forEach { assertTrue("$it must still exist (UI only change)", it in vm) }
        val model = File(uiRoot, "../data/model/PatientProfile.kt").readText()
        listOf("reminders_enabled", "session_summaries_enabled", "therapist_messages_enabled", "weekly_reports_enabled").forEach {
            assertTrue("$it must still be a stored field", it in model)
        }
    }

    @Test
    fun noInventedFallbacksAndTheVersionIsTheBuildsOwn() {
        val text = b9Files.joinToString("\n") { f -> codeLines(f).joinToString("\n") { it.value } }
        listOf("patient@stream.app", "\"1.0.0\"", "?: \"Patient\"", "?: \"Active\"", "Coming soon", "STREAM AI Telerehab").forEach {
            assertTrue("$it must not be in the B9 screens", it !in text)
        }
        assertTrue(File(uiRoot, "screens/patient/ProfileScreen.kt").readText().contains("BuildConfig.VERSION_NAME"))
        assertTrue(File(uiRoot, "screens/patient/SettingsScreen.kt").readText().contains("BuildConfig.VERSION_NAME"))
    }

    // ------------------------------------------------------------------ Help content stays true

    @Test
    fun theHelpScoreAnswerMatchesTheRealScoringAndNamesTheRealBands() {
        val en = strings("values")
        val answer = en.getValue("faq_5_a")
        listOf("90%", "70%", "50%").forEach { assertTrue("$it missing from faq_5_a", it in answer) }
        // the real bands, from the model: 9/10 Excellent, 7/10 Good, 5/10 Fair, 4/10 below
        val bands = listOf(9 to "Excellent", 7 to "Good", 5 to "Fair", 4 to "Needs Work")
        bands.forEach { (reps, band) ->
            assertEquals(band, SessionHistoryItem(repsCompleted = reps, targetReps = 10).score)
            assertTrue("$band missing from faq_5_a", band in answer)
        }
    }

    @Test
    fun theHelpVideoAnswerSaysWhatTheCameraConsentSays() {
        val en = strings("values")
        val consent = en.getValue("camera_ask_message")
        val sentence = "Your video is not saved or shared."
        assertTrue(sentence in consent)
        assertTrue(sentence in en.getValue("faq_7_a"))
        val fil = strings("values-fil")
        val filSentence = "Hindi sine-save o ibinabahagi ang iyong video."
        assertTrue(filSentence in fil.getValue("camera_ask_message"))
        assertTrue(filSentence in fil.getValue("faq_7_a"))
    }

    @Test
    fun theHelpAnswersNameNoOutsideProducts() {
        val en = strings("values")
        (1..8).forEach { n ->
            listOf("Supabase", "MediaPipe", "database", "ROM").forEach { w ->
                assertTrue("$w in faq_${n}_a", w !in en.getValue("faq_${n}_a"))
            }
        }
    }

    // ------------------------------------------------------------------ the Exercises top bar

    @Test
    fun exercisesUsesTheSharedHeaderNotTheMaterialTopBar() {
        val text = File(uiRoot, "screens/patient/ExercisesScreen.kt").readText()
        assertTrue("ScreenHeader expected", "ScreenHeader(" in text)
        assertTrue("CenterAlignedTopAppBar should be gone", "TopAppBar" !in text)
        assertTrue("it keeps the status-bar padding the Material bar gave it", "applyStatusBarInsets = true" in text)
    }
}
