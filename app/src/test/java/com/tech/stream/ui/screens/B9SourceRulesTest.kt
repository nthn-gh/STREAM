package com.tech.stream.ui.screens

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
    fun theHelpAnswerAndCameraNoticeDiscloseSeparateOptionalReplayAndVideo() {
        val en = strings("values")
        val consent = en.getValue("camera_ask_message")
        val sentence = "Camera video is saved only if you choose to share it for that session; no sound is recorded."
        assertTrue(sentence in consent)
        assertTrue(sentence in en.getValue("faq_7_a"))
        assertTrue("simplified movement skeleton" in consent)
        assertTrue("deleted after 30 days" in en.getValue("faq_7_a"))
        assertTrue("You can exercise without sharing either one" in consent)
        val fil = strings("values-fil")
        val filSentence = "Mase-save lang ang video kung pipiliin mong ibahagi ito para sa session na iyon; walang ire-record na tunog."
        assertTrue(filSentence in fil.getValue("camera_ask_message"))
        assertTrue(filSentence in fil.getValue("faq_7_a"))
        assertTrue("pinasimpleng balangkas ng galaw" in fil.getValue("camera_ask_message"))
        assertTrue("30 araw" in fil.getValue("faq_7_a"))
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
