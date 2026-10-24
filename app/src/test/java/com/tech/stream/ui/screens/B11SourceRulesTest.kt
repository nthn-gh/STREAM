package com.tech.stream.ui.screens

import com.tech.stream.R
import com.tech.stream.ui.screens.patient.Greeting
import com.tech.stream.ui.screens.patient.currentHour
import com.tech.stream.ui.screens.patient.greetingForHour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * B11 rules that need no rendering: the greeting boundaries (with a fixed clock), the empty-state and
 * retry words in both languages, empty kept apart from failed, and the one ViewModel line.
 */
class B11SourceRulesTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File).first { it.isDirectory }
    private val resRoot: File = listOf("src/main/res", "app/src/main/res").map(::File).first { it.isDirectory }
    private val mainRoot: File = resRoot.parentFile!!

    private fun strings(dir: String): Map<String, String> =
        Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(File(resRoot, "$dir/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    private fun code(path: String) = File(uiRoot, path).readLines().filter {
        val t = it.trim()
        !t.startsWith("//") && !t.startsWith("*") && !t.startsWith("/*") && !t.startsWith("import ")
    }

    // ------------------------------------------------------------------ greeting (F-40)

    private fun at(time: String): Greeting {
        val clock = Clock.fixed(LocalDate.of(2026, 10, 24).atTime(LocalTime.parse(time)).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        return greetingForHour(currentHour(clock))
    }

    @Test
    fun morningIsFiveToElevenFiftyNine() {
        assertEquals(Greeting.Evening, at("04:59:59"))
        assertEquals(Greeting.Morning, at("05:00:00"))
        assertEquals(Greeting.Morning, at("08:30:00"))
        assertEquals(Greeting.Morning, at("11:59:59"))
    }

    @Test
    fun afternoonIsTwelveToSeventeenFiftyNine() {
        assertEquals(Greeting.Afternoon, at("12:00:00"))
        assertEquals(Greeting.Afternoon, at("15:00:00"))
        assertEquals(Greeting.Afternoon, at("17:59:59"))
    }

    @Test
    fun everythingElseIsEveningIncludingMidnightAndTheSmallHours() {
        assertEquals(Greeting.Evening, at("18:00:00"))
        assertEquals(Greeting.Evening, at("23:59:59"))
        assertEquals("midnight", Greeting.Evening, at("00:00:00"))
        assertEquals(Greeting.Evening, at("03:00:00"))
    }

    @Test
    fun everyHourOfTheDayHasExactlyOneGreeting() {
        val expected = (0..23).associateWith { h ->
            when (h) { in 5..11 -> Greeting.Morning; in 12..17 -> Greeting.Afternoon; else -> Greeting.Evening }
        }
        expected.forEach { (h, g) -> assertEquals("hour $h", g, greetingForHour(h)) }
    }

    @Test
    fun theGreetingsPointAtTheThreeStringsWhichExistInBothLanguages() {
        assertEquals(R.string.home_greeting_morning, Greeting.Morning.text)
        assertEquals(R.string.home_greeting_afternoon, Greeting.Afternoon.text)
        assertEquals(R.string.home_greeting_evening, Greeting.Evening.text)
        val en = strings("values")
        val fil = strings("values-fil")
        mapOf("home_greeting_morning" to "Good morning,", "home_greeting_afternoon" to "Good afternoon,", "home_greeting_evening" to "Good evening,").forEach { (k, v) ->
            assertEquals(k, v, en[k])
            assertTrue("$k in values-fil", !fil[k].isNullOrBlank() && fil[k] != en[k])
        }
    }

    @Test
    fun homeReadsTheHourOnlyThroughTheClockHelper() {
        val home = code("screens/patient/PatientHomeScreen.kt").joinToString("\n")
        assertFalse("LocalTime.now() directly in Home", "LocalTime.now(" in home)
        assertTrue("greetingForHour(hour)" in home)
    }

    // ------------------------------------------------------------------ empty states (F-42)

    @Test
    fun theEmptyStateWordsExistInBothLanguagesAndSayWhy() {
        val en = strings("values")
        val fil = strings("values-fil")
        val expected = mapOf(
            "exercises_empty" to "Your therapist hasn\\'t assigned any exercises yet.",
            "progress_empty" to "Complete your first session to see your progress.",
            "progress_empty_action" to "Go to your exercises",
            "notifications_empty" to "You\\'re all caught up."
        )
        expected.forEach { (k, v) ->
            assertEquals(k, v, en[k])
            assertTrue("$k in values-fil", !fil[k].isNullOrBlank() && fil[k] != en[k])
        }
        listOf("exercises_none", "progress_empty_title", "progress_empty_message").forEach {
            assertFalse("$it is replaced and must not linger", it in en || it in fil)
        }
    }

    @Test
    fun onlyThePlacesThatExistGetAnActionAndNotificationsGetsNone() {
        val exercises = code("screens/patient/ExercisesScreen.kt").joinToString("\n")
        assertTrue("onAction = onMessages" in exercises && "R.string.home_messages_title" in exercises)
        val progress = code("screens/patient/ProgressScreen.kt").joinToString("\n")
        assertTrue("onAction = onOpenExercises" in progress)
        val notifications = code("screens/patient/NotificationsScreen.kt").joinToString("\n")
        assertTrue("EmptyState(" in notifications)
        val call = notifications.substringAfter("EmptyState(").substringBefore(")")
        assertFalse("Notifications empty state has no action", "onAction" in call || "actionLabel" in call)
        val nav = File(uiRoot, "screens/AppNavigation.kt").readText()
        assertTrue("onMessages = { navController.navigate(NavRoutes.CONVERSATION) }" in nav)
        assertTrue("onOpenExercises = { navController.navigate(NavRoutes.EXERCISES) }" in nav)
    }

    @Test
    fun anEmptyListAndAFailedLoadAreSeparateBranches() {
        val exercises = code("screens/patient/ExercisesScreen.kt").joinToString("\n")
        val failedAt = exercises.indexOf("assignedExercises.isEmpty() && error != null")
        val emptyAt = Regex("""(?m)^\s+assignedExercises\.isEmpty\(\) ->""").find(exercises)!!.range.first
        assertTrue("failed branch comes before the empty branch", failedAt in 0 until emptyAt)
        val progress = code("screens/patient/ProgressScreen.kt").joinToString("\n")
        assertTrue("if (error != null && sessions.isEmpty())" in progress)
        assertTrue("an error returns before the empty state is composed",
            progress.indexOf("if (error != null && sessions.isEmpty())") < progress.indexOf("EmptyState("))
    }

    // ------------------------------------------------------------------ Try again (F-43)

    @Test
    fun homeExercisesAndProgressOfferTryAgainWhereAnErrorIsShown() {
        listOf("screens/patient/PatientHomeScreen.kt", "screens/patient/ExercisesScreen.kt", "screens/patient/ProgressScreen.kt").forEach { f ->
            val text = code(f).joinToString("\n")
            assertTrue("$f has Try again", "R.string.action_try_again" in text)
            assertTrue("$f uses the shared button", "StreamButton(" in text)
        }
        val nav = File(uiRoot, "screens/AppNavigation.kt").readText()
        assertTrue("ProgressScreen is wired, not stubbed", "ProgressScreen(" in nav)
        val home = code("screens/patient/PatientHomeScreen.kt").joinToString("\n")
        assertTrue("Home and Exercises retry with the existing load", Regex("""loadPatientData\(forceRefresh = true\)""").findAll(home).count() >= 2)
        assertTrue("loadPatientData(forceRefresh = true)" in code("screens/patient/ExercisesScreen.kt").joinToString("\n"))
    }

    @Test
    fun theOneViewModelAdditionIsATinyRetryThatCallsTheExistingLoad() {
        val vm = File(mainRoot, "java/com/tech/stream/viewmodel/SessionViewModel.kt").readText()
        val body = vm.substringAfter("fun retryLoadRecentSessions() {").substringBefore("\n    }")
        val statements = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        assertEquals(listOf("_sessionState.value = _sessionState.value.copy(error = null)", "loadRecentSessions()"), statements)
        // and loadRecentSessions itself was not touched by this batch
        assertTrue("fun loadRecentSessions()" in vm)
    }

    @Test
    fun noExceptionMessageReachesTheUiOnTheChangedScreens() {
        listOf(
            "screens/patient/PatientHomeScreen.kt", "screens/patient/ExercisesScreen.kt", "screens/patient/ProgressScreen.kt",
            "screens/patient/NotificationsScreen.kt", "components/EmptyState.kt", "components/LoadingScreen.kt"
        ).forEach { f ->
            code(f).forEach { line ->
                assertFalse("$f: $line", Regex("""\.(message|localizedMessage)\b""").containsMatchIn(line))
            }
        }
        listOf("viewmodel/SessionViewModel.kt").forEach { f ->
            val vm = File(mainRoot, "java/com/tech/stream/$f").readText()
            assertFalse("raw .message in $f", Regex("""error\s*=\s*[a-z]+\.message""").containsMatchIn(vm))
        }
    }
}
