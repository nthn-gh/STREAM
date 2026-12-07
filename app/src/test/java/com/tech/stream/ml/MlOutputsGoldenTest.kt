package com.tech.stream.ml

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.handlandmarker.TestHandResults
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.util.Locale
import java.util.Optional
import kotlin.math.cos
import kotlin.math.sin

/**
 * The guard for every display-only change to the session screen: a fixed landmark fixture goes
 * through the real angle, rep-counting and scoring code and the outputs are compared, character
 * for character, with `src/test/resources/golden/ml-outputs.txt`, which was recorded BEFORE the
 * overlay work started (B6). If the overlay, the screen text or anything else on the display side
 * changes what the maths produces, this fails. A deliberate change to the maths is re-recorded with
 * `GOLDEN_RECORD=1 ./gradlew testDebugUnitTest --tests "*MlOutputsGoldenTest"` and reviewed as a diff.
 *
 * Covered: JointAngleCalculator, BaselineCalibrator-style observation, RepCounter (elbow, shoulder,
 * wrist, and the uncalibrated fallback): angle, excursion, rep count, form flag, feedback sentence,
 * peak excursion; AccuracyScorer for every completed rep.
 */
class MlOutputsGoldenTest {

    private val goldenFile: File = listOf("src/test", "app/src/test").map(::File).first { it.isDirectory }.resolve("resources/golden/ml-outputs.txt")

    private fun lm(x: Float, y: Float, visibility: Float = 1f): NormalizedLandmark =
        NormalizedLandmark.create(x, y, 0f, Optional.of(visibility), Optional.of(visibility))

    private fun rad(deg: Float) = Math.toRadians(deg.toDouble())

    private data class Frame(val pose: List<NormalizedLandmark>, val hand: HandLandmarkerResult)

    private fun hand(wx: Float, wy: Float, indexTip: Pair<Float, Float>? = null): HandLandmarkerResult {
        val points = List(21) { i -> if (i == 8 && indexTip != null) indexTip else wx to (wy - 0.01f * i) }
        return TestHandResults.fromPoints(points)
    }

    private fun pose(
        shoulder: Pair<Float, Float>, elbow: Pair<Float, Float>, wrist: Pair<Float, Float>, hip: Pair<Float, Float>
    ): List<NormalizedLandmark> {
        val list = MutableList(33) { lm(0f, 0f) }
        list[11] = lm(shoulder.first, shoulder.second)
        list[13] = lm(elbow.first, elbow.second)
        list[15] = lm(wrist.first, wrist.second)
        list[23] = lm(hip.first, hip.second)
        return list
    }

    private fun elbowFrame(degrees: Float): Frame {
        val shoulder = 0.5f to 0.3f
        val elbow = 0.5f to 0.5f
        val hip = 0.5f to 0.7f
        val wrist = (elbow.first + 0.2f * sin(rad(degrees)).toFloat()) to (elbow.second - 0.2f * cos(rad(degrees)).toFloat())
        return Frame(pose(shoulder, elbow, wrist, hip), hand(wrist.first, wrist.second))
    }

    private fun shoulderFrame(degrees: Float): Frame {
        val shoulder = 0.5f to 0.3f
        val hip = 0.5f to 0.7f
        val dx = sin(rad(degrees)).toFloat()
        val dy = cos(rad(degrees)).toFloat()
        val elbow = (shoulder.first + 0.2f * dx) to (shoulder.second + 0.2f * dy)
        val wrist = (elbow.first + 0.2f * dx) to (elbow.second + 0.2f * dy)
        return Frame(pose(shoulder, elbow, wrist, hip), hand(wrist.first, wrist.second))
    }

    private fun wristFrame(degrees: Float): Frame {
        val elbow = 0.5f to 0.4f
        val wrist = 0.5f to 0.6f
        val tip = (wrist.first + 0.1f * sin(rad(degrees)).toFloat()) to (wrist.second - 0.1f * cos(rad(degrees)).toFloat())
        return Frame(pose(0.5f to 0.2f, elbow, wrist, 0.5f to 0.8f), hand(wrist.first, wrist.second, indexTip = tip))
    }

    /** From [from] to [to] and back, three times, with holds, plus a few frames with the arm out of frame. */
    private fun sweep(from: Float, to: Float): List<Float> {
        val angles = mutableListOf<Float>()
        repeat(3) {
            repeat(4) { angles += from }
            for (i in 1..10) angles += from + (to - from) * i / 10
            repeat(3) { angles += to }
            for (i in 9 downTo 0) angles += from + (to - from) * i / 10
        }
        repeat(2) { angles += from }
        return angles
    }

    private fun baseline(angle: Float) = RepCounter.Baseline(
        angle = angle, elbowAngle = 175f, elbowHipOffset = 0f, torsoLength = 0.4f, side = RepCounter.ArmSide.LEFT
    )

    private fun StringBuilder.runExercise(
        name: String,
        type: RepCounter.ExerciseType,
        frameAt: (Float) -> Frame,
        angles: List<Float>,
        baselineAngle: Float?,
        romMin: Double?,
        romMax: Double?
    ) {
        val counter = RepCounter(type, RepCounter.ArmSide.LEFT, romMin)
        val scorer = AccuracyScorer()
        if (baselineAngle != null) {
            val rejection = counter.setBaseline(baseline(baselineAngle))
            appendLine("$name|baseline|rejection=${rejection?.message}|thresholds=${counter.currentThresholds()}")
        }
        // calibration observation of the first frame (angle, elbow angle, offset, torso length)
        val first = frameAt(angles.first())
        val observation = counter.observeForCalibration(first.pose, first.hand, 0L)
        appendLine("$name|observe|$observation")
        angles.forEachIndexed { i, a ->
            val f = frameAt(a)
            val r = counter.processLandmarks(f.pose, f.hand, timestampMs = i * 33L)
            appendLine(
                "$name|$i|in=$a|angle=${r.angle}|excursion=${r.excursion}|reps=${r.repCount}|form=${r.isCorrectForm}|" +
                    "fb=${r.feedback}|arm=${r.trackedArm}|hand=${r.handDetected}|fingers=${r.extendedFingerCount}|" +
                    "done=${r.repCompleted}|peak=${r.completedRepPeakExcursion}|cal=${r.isCalibrated}"
            )
            if (r.repCompleted) {
                val s = scorer.score(r.completedRepPeakExcursion.toDouble(), romMin, romMax)
                appendLine("$name|$i|score=${s.score}|cue=${s.cue}|meets=${s.meetsTarget}")
            }
        }
        // arm out of frame
        val lost = counter.processLandmarks(MutableList(33) { lm(0f, 0f, 0f) }, null, timestampMs = angles.size * 33L)
        appendLine("$name|lost|reps=${lost.repCount}|fb=${lost.feedback}|form=${lost.isCorrectForm}")
    }

    private fun record(): String = buildString {
        // direct angles
        listOf(
            Triple(lm(0.5f, 0.3f), lm(0.5f, 0.5f), lm(0.7f, 0.5f)),
            Triple(lm(0.2f, 0.9f), lm(0.5f, 0.5f), lm(0.9f, 0.1f)),
            Triple(lm(0.5f, 0.3f), lm(0.5f, 0.5f), lm(0.5f, 0.7f)),
            Triple(lm(0.1f, 0.1f), lm(0.1f, 0.1f), lm(0.3f, 0.3f))
        ).forEachIndexed { i, (a, b, c) ->
            appendLine("angle|$i|${JointAngleCalculator.calculateAngle(a, b, c)}")
        }
        runExercise("elbow", RepCounter.ExerciseType.ELBOW_FLEXION, ::elbowFrame, sweep(170f, 50f), 170f, 60.0, 110.0)
        runExercise("elbow_no_target", RepCounter.ExerciseType.ELBOW_FLEXION, ::elbowFrame, sweep(165f, 70f), 165f, null, null)
        runExercise("elbow_uncalibrated", RepCounter.ExerciseType.ELBOW_FLEXION, ::elbowFrame, sweep(175f, 40f), null, null, null)
        runExercise("shoulder", RepCounter.ExerciseType.SHOULDER_FLEXION, ::shoulderFrame, sweep(10f, 95f), 10f, 70.0, 100.0)
        runExercise("wrist", RepCounter.ExerciseType.WRIST_BEND, ::wristFrame, sweep(165f, 50f), 165f, 80.0, null)
    }

    @Test
    fun theMathsProducesExactlyTheRecordedOutputs() {
        val actual = record()
        if (System.getenv("GOLDEN_RECORD") == "1") {
            goldenFile.parentFile.mkdirs()
            goldenFile.writeText(actual)
            println("GOLDEN recorded: ${actual.lines().size} lines to ${goldenFile.path}")
            return
        }
        assertEquals("golden file missing; record with GOLDEN_RECORD=1", true, goldenFile.isFile)
        val expected = goldenFile.readText().replace("\r\n", "\n") // a checkout may have changed the line endings
        if (expected != actual) {
            val e = expected.lines()
            val a = actual.lines()
            val firstDiff = (0 until maxOf(e.size, a.size)).first { e.getOrNull(it) != a.getOrNull(it) }
            throw AssertionError("outputs differ from the golden file at line ${firstDiff + 1}:\n  expected: ${e.getOrNull(firstDiff)}\n  actual:   ${a.getOrNull(firstDiff)}")
        }
        assertEquals(expected.toByteArray().toList(), actual.toByteArray().toList())
    }

    /**
     * session_logs.notes is the last coaching sentence the counter produced, and the counter has no idea
     * what language the phone is in. Run the same fixture on a Filipino phone (and a few others): every
     * output, including every sentence, is byte for byte the English-phone recording. The screen
     * translates for display only (SessionTextTest); what is stored does not depend on the locale.
     */
    @Test
    fun theSameOutputsOnAFilipinoPhoneSoTheStoredNotesDoNotChange() {
        val expected = goldenFile.readText().replace("\r\n", "\n")
        val saved = Locale.getDefault()
        try {
            listOf("fil-PH", "tl", "de-DE", "ar").forEach { tag ->
                Locale.setDefault(Locale.forLanguageTag(tag))
                assertEquals("outputs changed under locale $tag", expected, record())
            }
        } finally {
            Locale.setDefault(saved)
        }
    }

    @Test
    fun theFixtureCoversWhatItClaims() {
        val text = record()
        listOf("elbow|", "shoulder|", "wrist|", "uncalibrated", "score=", "done=true", "lost|").forEach {
            assertEquals("fixture should contain $it", true, it in text)
        }
        assertEquals("every exercise completes at least three reps", true, Regex("""reps=3""").containsMatchIn(text))
    }
}
