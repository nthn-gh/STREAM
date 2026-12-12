package com.tech.stream.ui.screens.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * DATA RULE for the session screen: what is written to the database does not depend on the phone's
 * language. `session_logs.notes` is the last coaching sentence the counter produced, exactly as before
 * B6, in English; only the words on the screen are translated, and only where they are drawn.
 *
 * Proven from three sides: (1) the counter and scorer give the same outputs on a Filipino phone
 * (MlOutputsGoldenTest), (2) the view model and the engines cannot reach a translated string at all
 * (below), (3) the display lookup lives only in the UI layer and only returns text to be drawn (below,
 * and SessionTextTest.theStoredSentence...).
 */
class SessionNotesRuleTest {

    private val srcRoot: File = listOf("src/main/java/com/tech/stream", "app/src/main/java/com/tech/stream")
        .map(::File).first { it.isDirectory }

    private fun code(file: File) = file.readLines()
        .filter { l -> l.trim().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") } }
        .joinToString("\n")

    private val viewModel = File(srcRoot, "viewmodel/ExerciseSessionViewModel.kt")
    private val engineFiles: List<File> get() = File(srcRoot, "ml").listFiles { f -> f.extension == "kt" }!!.toList()

    @Test
    fun theNotesAreStillTheLastCoachingSentenceAsTheViewModelHoldsIt() {
        val assignments = Regex("""notes\s*=\s*([^\n,)]+)""").findAll(code(viewModel)).map { it.groupValues[1].trim() }.toList()
        assertEquals("the view model writes notes in exactly one place, from the held sentence", listOf("state.feedbackText"), assignments)
        // and the repository stores that value as it is
        val repo = code(File(srcRoot, "data/supabase/SessionRepository.kt"))
        assertTrue(repo.contains("notes = notes"))
    }

    @Test
    fun theViewModelAndTheEnginesCannotReachATranslatedString() {
        val forbidden = listOf("R.string", "getString", "stringResource", "Locale", "resources", "import com.tech.stream.R\n")
        // FeedbackEngine only speaks a sentence aloud (always in US English) and returns nothing that is stored
        val spokenOnly = setOf("FeedbackEngine.kt")
        (engineFiles + viewModel).forEach { file ->
            val text = code(file)
            forbidden.filter { !(file.name in spokenOnly && it == "Locale") }.forEach { word ->
                assertFalse("${file.name} uses \"$word\": text it produces could change with the phone's language", text.contains(word))
            }
        }
    }

    @Test
    fun theDisplayLookupExistsOnlyInTheSessionScreenCode() {
        val users = srcRoot.walkTopDown()
            .filter { it.extension == "kt" && (it.readText().contains("SessionPhrases") || it.readText().contains("coachingText(")) }
            .map { it.relativeTo(srcRoot).path.replace('\\', '/') }
            .toSet()
        assertEquals(
            setOf(
                "ui/screens/session/SessionText.kt",
                "ui/screens/session/SessionCameraOverlays.kt"
            ),
            users
        )
    }

    @Test
    fun theScreenNeverWritesWhatItDisplaysBackIntoTheState() {
        val screen = code(File(srcRoot, "ui/screens/ExerciseSessionScreen.kt"))
        assertFalse(screen.contains("setFeedback") || screen.contains("feedbackText ="))
        // The screen may attach and dispose the optional video capture without writing coaching text.
        val calls = Regex("""sessionViewModel(?:\.|::)(\w+)""").findAll(screen).map { it.groupValues[1] }.toSortedSet()
        assertEquals(
            sortedSetOf("attachVideoRecorder", "completeSession", "continueAfterReplayFailure", "continueWithStandardThresholds", "disposeReplayCapture", "disposeVideoCapture", "pauseSession", "processLandmarks", "recordPoseSample", "resumeSession", "retryCalibration", "setError", "uiState"),
            calls
        )
    }
}
