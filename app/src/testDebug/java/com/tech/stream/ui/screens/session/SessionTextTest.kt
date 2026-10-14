package com.tech.stream.ui.screens.session

import android.content.Context
import android.content.res.Configuration
import com.tech.stream.R
import com.tech.stream.util.UserMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

/**
 * The words on the session screen, in both languages, against what the counter, the scorer and the
 * view model really say. The English sentences they produce are what is stored (session_logs.notes);
 * the screen only looks them up for display (SessionPhrases).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SessionTextTest {

    private val mainRoot: File = listOf("src/main", "app/src/main").map(::File).first { it.isDirectory }
    private val goldenFile: File = listOf("src/test", "app/src/test").map(::File).first { it.isDirectory }
        .resolve("resources/golden/ml-outputs.txt")

    private fun context(language: String): Context {
        val base = RuntimeEnvironment.getApplication()
        val config = Configuration(base.resources.configuration).apply { setLocale(Locale(language)) }
        return base.createConfigurationContext(config)
    }

    /** What the screen shows for [english], mirroring coachingText() (same lookup, same arguments). */
    private fun display(ctx: Context, english: String): String {
        val match = SessionPhrases.match(english) ?: return english
        val args: Array<Any> = match.args.map { arg ->
            when (arg) {
                is SessionPhrases.PhraseArg.Count -> arg.n
                is SessionPhrases.PhraseArg.Side ->
                    ctx.getString(if (arg.left) R.string.side_left_adj else R.string.side_right_adj)
            }
        }.toTypedArray()
        return ctx.getString(match.res, *args)
    }

    // ------------------------------------------------------------------ every sentence the engine can say

    /** Literals in the three files that are not coaching sentences (logs, debug lines, enum names). */
    private fun isNotCoaching(s: String) =
        s.startsWith("Calibrated:") || s.startsWith("resolveExerciseType") || s.startsWith("Elbow") ||
            s.startsWith("Shoulder") || s.startsWith("Wrist") || s.contains("=") || s.startsWith("Wrist above")

    private fun sentencesIn(relative: String): List<String> {
        val text = File(mainRoot, "java/com/tech/stream/$relative").readText()
        return text.lines()
            .filter { !it.trim().startsWith("//") && !it.trim().startsWith("*") && !it.trim().startsWith("/*") }
            .flatMap { line -> Regex(""""([^"\n]*)"""").findAll(line).map { it.groupValues[1] }.toList() }
            .filter { it.length >= 4 && it.first().isUpperCase() && it.contains(' ') && !isNotCoaching(it) }
            .flatMap { template -> expand(template) }
    }

    /** "Rep ${repCount + 1}! Great $armLabel arm control" becomes the left and right sentences for rep 3. */
    private fun expand(template: String): List<String> {
        if (template.contains("\${") && !Regex("""\$\{(?:repCount \+ 1|it\.label\(\)|armPose\.side\.label\(\)|it\.displayName\(\))}""").containsMatchIn(template)) {
            return emptyList() // an interpolation that is not a side or a rep number: not a coaching sentence
        }
        val withNumbers = template.replace("\${repCount + 1}", "3")
        val sides = listOf("left", "right")
        return if (Regex("""\$\{(?:it\.label\(\)|armPose\.side\.label\(\)|it\.displayName\(\))}|[$]armLabel""").containsMatchIn(withNumbers)) {
            sides.map { side ->
                withNumbers.replace(Regex("""\$\{(?:it\.label\(\)|armPose\.side\.label\(\)|it\.displayName\(\))}|[$]armLabel"""), side)
            }
        } else listOf(withNumbers)
    }

    private val engineSentences: List<String> by lazy {
        val fromSource = listOf(
            "ml/RepCounter.kt", "ml/AccuracyScorer.kt", "ml/BaselineCalibrator.kt", "viewmodel/ExerciseSessionViewModel.kt",
            "viewmodel/CalibrationMessages.kt"
        ).flatMap { sentencesIn(it) }
        val fromGolden = goldenFile.readText().lines().flatMap { line ->
            Regex("""(?:fb|cue)=([^|]+)""").findAll(line).map { it.groupValues[1] }.toList()
        }.filter { it != "null" }
        (fromSource + fromGolden +
            listOf(SessionPhrases.CALIBRATE_START, SessionPhrases.HOLD_STILL_DOTS, SessionPhrases.HOLD_STILL)
            ).distinct()
    }

    @Test
    fun theScanFindsTheSentencesItShould() {
        assertTrue("found only ${engineSentences.size}: $engineSentences", engineSentences.size >= 55)
        listOf(
            "Rep 3! Great left arm control", "Rep 3! Nice right shoulder raise", "Keep going", "Move into position",
            "Position yourself in frame", "Show your left arm and hand in frame", "Hold still..."
        ).forEach { assertTrue("scan missed \"$it\"", it in engineSentences) }
    }

    @Test
    fun everySentenceTheEngineCanSayHasAPhraseSoNothingStaysEnglishOnAFilipinoPhone() {
        val missing = engineSentences.filter { SessionPhrases.match(it) == null }
        assertTrue(
            "These sentences have no entry in SessionPhrases (add a rule and a string pair, EN + FIL):\n" +
                missing.joinToString("\n"),
            missing.isEmpty()
        )
    }

    /** Sentences where the screen deliberately says it in plainer words than the engine does (F-16). */
    private val plainWordRewrites = setOf(
        "Show your left hand for full tracking", "Show your right hand for full tracking",
        "Show your left hand for wrist tracking", "Show your right hand for wrist tracking",
        "Spread your left fingers during the wrist rotation", "Spread your right fingers during the wrist rotation",
        "Rotate your left wrist through the full range", "Rotate your right wrist through the full range"
    )

    @Test
    fun inEnglishTheScreenSaysWhatTheEngineSaysExceptWhereItIsPlainerOnPurpose() {
        val ctx = context("en")
        val changed = engineSentences.filter { display(ctx, it) != it }
        val unexpected = changed.filter { it !in plainWordRewrites && !it.startsWith("This exercise isn't tracked") }
        assertTrue("English text changed without being listed as a plain-word rewrite:\n" + unexpected.joinToString("\n"), unexpected.isEmpty())
        // the rewrites are real rewrites, and none of them keeps the jargon
        plainWordRewrites.forEach { engine ->
            if (engine in engineSentences) {
                val shown = display(ctx, engine)
                assertNotEquals(engine, shown)
                assertFalse("\"$shown\" still has jargon", Regex("(?i)tracking|rotation").containsMatchIn(shown))
            }
        }
    }

    @Test
    fun inFilipinoEverySentenceIsTranslatedKeepsItsNumbersAndNamesTheSide() {
        val ctx = context("fil")
        val en = context("en")
        engineSentences.forEach { sentence ->
            val shown = display(ctx, sentence)
            assertNotEquals("\"$sentence\" is not translated", display(en, sentence), shown)
            Regex("""\d+""").find(sentence)?.let { number ->
                if (!sentence.endsWith("...")) assertTrue("\"$shown\" lost the rep number ${number.value}", number.value in shown)
            }
            if (Regex("\\b(left|right)\\b").containsMatchIn(sentence)) {
                val side = if ("left" in sentence) "kaliwang" else "kanang"
                assertTrue("\"$shown\" does not name the side ($side)", side in shown)
            }
        }
    }

    // ------------------------------------------------------------------ the app's own error messages

    private val errorMessages = listOf(
        UserMessages.NETWORK, UserMessages.TRACKING, UserMessages.GENERIC,
        UserMessages.UNEXPECTED_RESPONSE, UserMessages.SIGN_IN_AGAIN, UserMessages.NO_ACCESS
    )

    @Test
    fun errorMessagesKeepTheirEnglishWordsAndHaveFilipinoOnes() {
        val en = context("en")
        val fil = context("fil")
        errorMessages.forEach { message ->
            val res = SessionPhrases.errorFor(message)
            assertNotNull("no string for \"$message\"", res)
            assertEquals(message, en.getString(res!!))
            assertNotEquals(message, fil.getString(res))
        }
        assertEquals(null, SessionPhrases.errorFor("Something nobody planned for"))
    }

    // ------------------------------------------------------------------ the words the session screen must not use

    private val jargon = Regex("(?i)\\b(rom|uncalibrated|landmarks?|mediapipe|synced|thresholds?|accuracy)\\b|calibrat")

    @Test
    fun theSessionStringsUsePlainWordsInBothLanguages() {
        val prefixes = listOf("session_", "coach_", "form_", "leave_", "finish_", "side_", "err_")
        listOf("values", "values-fil").forEach { dir ->
            val xml = File(mainRoot, "res/$dir/strings.xml").readText()
            Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL).findAll(xml)
                .filter { m -> prefixes.any { m.groupValues[1].startsWith(it) } }
                .forEach { m ->
                    assertFalse("$dir/${m.groupValues[1]} uses jargon: ${m.groupValues[2]}", jargon.containsMatchIn(m.groupValues[2]))
                }
        }
    }

    @Test
    fun theSessionScreenSourceHasNoEnglishWordsOrJargonOfItsOwn() {
        val files = listOf("ExerciseSessionScreen.kt", "session/SessionCameraOverlays.kt")
            .map { File(mainRoot, "java/com/tech/stream/ui/screens/$it") }
        val literalWord = Regex("""\b(text|label|title|message|subtitle|contentDescription)\s*=\s*"[A-Za-z]|\bText\("[A-Za-z]""")
        files.forEach { f ->
            f.readLines().withIndex()
                .filter { (_, l) -> l.trim().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") && !it.startsWith("import ") } }
                .forEach { (i, l) ->
                    assertFalse("${f.name}:${i + 1} writes words in code: ${l.trim()}", literalWord.containsMatchIn(l))
                    assertFalse("${f.name}:${i + 1} uses jargon: ${l.trim()}", Regex("\"[^\"]*(\\bROM\\b|Uncalibrated|landmarks|MediaPipe|synced)[^\"]*\"").containsMatchIn(l))
                }
        }
    }
}
