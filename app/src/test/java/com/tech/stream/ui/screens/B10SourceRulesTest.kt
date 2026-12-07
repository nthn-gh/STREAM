package com.tech.stream.ui.screens

import com.tech.stream.ui.theme.Slate50
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * B10 rules that need no rendering: the sign-in screens carry no raw colours, every password field has
 * a labelled toggle, every field says what the keyboard's action key does, and the splash has a window
 * background that matches the app's own.
 */
class B10SourceRulesTest {

    private val uiRoot: File = listOf("src/main/java/com/tech/stream/ui", "app/src/main/java/com/tech/stream/ui")
        .map(::File).first { it.isDirectory }
    private val resRoot: File = listOf("src/main/res", "app/src/main/res").map(::File).first { it.isDirectory }

    private val authDir = File(uiRoot, "screens/auth")
    private fun authFiles() = authDir.listFiles { f -> f.extension == "kt" }!!.sortedBy { it.name }
    private fun code(file: File) = file.readLines().filter {
        val t = it.trim()
        !t.startsWith("//") && !t.startsWith("*") && !t.startsWith("/*") && !t.startsWith("import ")
    }

    private fun strings(dir: String): Map<String, String> =
        Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(File(resRoot, "$dir/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    // ------------------------------------------------------------------ colours (F-34, auth only)

    @Test
    fun noRawColourIsLeftInTheAuthScreens() {
        assertTrue(authFiles().size >= 6)
        val raw = Regex("""Color\(\s*0x|Color\.(Gray|Red|Green|Blue|Black|White|Cyan|Magenta|Yellow|DarkGray|LightGray|Transparent)\b""")
        val found = authFiles().flatMap { f -> code(f).filter { raw.containsMatchIn(it) }.map { "${f.name}: ${it.trim()}" } }
        assertEquals("raw colours in auth/:\n" + found.joinToString("\n"), emptyList<String>(), found)
    }

    // ------------------------------------------------------------------ password buttons (F-11)

    @Test
    fun noAuthScreenBuildsItsOwnIconButton() {
        // The one show / hide button is PasswordVisibilityToggle; a hand-built IconButton is how the label got lost.
        val offenders = authFiles().filter { it.name != "PasswordVisibilityToggle.kt" }
            .filter { f -> code(f).any { "IconButton(" in it } }.map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun theToggleLabelsComeFromStringResourcesAndNeverFromNull() {
        val text = File(authDir, "PasswordVisibilityToggle.kt").readText()
        assertTrue("R.string.auth_show_password" in text && "R.string.auth_hide_password" in text)
        assertFalse("contentDescription = null" in text)
        assertTrue("Role.Button" in text)
    }

    @Test
    fun everyPasswordFieldHasATogglePerField() {
        val passwordFields = mapOf("LoginScreen.kt" to 1, "RegisterScreen.kt" to 2)
        passwordFields.forEach { (name, expected) ->
            val text = File(authDir, name).readText()
            assertEquals("$name password fields", expected, Regex("""KeyboardType\.Password""").findAll(text).count())
            assertEquals("$name toggles", expected, Regex("""PasswordVisibilityToggle\(""").findAll(text).count())
        }
    }

    // ------------------------------------------------------------------ keyboard (F-37)

    @Test
    fun everyFieldOnTheThreeFormsSaysWhatTheActionKeyDoes() {
        mapOf("LoginScreen.kt" to 2, "RegisterScreen.kt" to 10, "ForgotPasswordScreen.kt" to 1).forEach { (name, fields) ->
            val lines = code(File(authDir, name))
            val inputs = lines.count { "OutlinedTextField(" in it || Regex("""\bProfileField\(""").containsMatchIn(it) }
            val ime = lines.count { "imeAction =" in it }
            assertEquals("$name fields", fields, inputs)
            assertEquals("$name fields with an imeAction", inputs, ime)
            // one Done per form (Register has one per role: the last patient field and the last therapist field)
            assertEquals("$name Done fields", if (name == "RegisterScreen.kt") 2 else 1, lines.count { "ImeAction.Done" in it })
        }
    }

    @Test
    fun theLastFieldOfEachFormSubmitsThroughTheSameRuleAsTheButton() {
        val login = File(authDir, "LoginScreen.kt").readText()
        assertTrue("enabled = canSubmit" in login && "if (canSubmit) submit()" in login && "onClick = submit" in login)
        val register = File(authDir, "RegisterScreen.kt").readText()
        assertTrue("enabled = canSubmit" in register && "if (canSubmit) submit() }" in register && "onClick = submit" in register)
        val forgot = File(authDir, "ForgotPasswordScreen.kt").readText()
        // one function holds the checks; the button and Done both call it
        assertEquals(1, Regex("""fun submit\(\)""").findAll(forgot).count())
        assertEquals(1, Regex("""Patterns\.EMAIL_ADDRESS""").findAll(forgot).count())
        assertTrue("onClick = { submit() }" in forgot && "submit()" in forgot.substringAfter("onDone"))
    }

    @Test
    fun emailFieldsUseTheEmailKeyboard() {
        listOf("LoginScreen.kt", "RegisterScreen.kt", "ForgotPasswordScreen.kt").forEach { name ->
            assertTrue("$name", "KeyboardType.Email" in File(authDir, name).readText())
        }
    }

    // ------------------------------------------------------------------ splash (F-41)

    private fun colour(name: String): String =
        Regex("""<color name="$name">#([0-9A-Fa-f]{8})</color>""").find(File(resRoot, "values/colors.xml").readText())!!.groupValues[1]

    @Test
    fun theWindowBackgroundEqualsTheAppBackground() {
        val argb = (Slate50.value shr 32).toUInt().toString(16).uppercase().padStart(8, '0')
        assertEquals(argb, colour("window_background").uppercase())
    }

    @Test
    fun bothThemesSetTheWindowBackground() {
        listOf("values", "values-night").forEach { dir ->
            val text = File(resRoot, "$dir/themes.xml").readText()
            assertTrue("$dir/themes.xml", "<item name=\"android:windowBackground\">@color/window_background</item>" in text)
        }
    }

    @Test
    fun theTemplatePurpleAndTealAreGoneAndNothingReferencedThem() {
        val colors = File(resRoot, "values/colors.xml").readText()
        assertFalse(Regex("""purple_|teal_""").containsMatchIn(colors))
        val mainRoot = resRoot.parentFile!! // .../src/main
        val sources = mainRoot.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "xml") }
        val refs = sources.filter { Regex("""R\.color\.(purple_|teal_)|@color/(purple_|teal_)""").containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertEquals(emptyList<String>(), refs)
    }

    @Test
    fun theSplashIsTheLogoLoaderAndNotABareSpinner() {
        val nav = File(uiRoot, "screens/AppNavigation.kt").readText()
        assertTrue("StartupLoaderScreen(" in nav)
        assertFalse("CircularProgressIndicator" in nav)
        val loader = File(uiRoot, "loader/StartupLoaderScreen.kt").readText()
        assertFalse("CircularProgressIndicator" in loader)
    }

    @Test
    fun theFullScreenWaitsUseTheSharedLoadingScreen() {
        listOf("screens/patient/ExercisesScreen.kt", "screens/patient/NotificationsScreen.kt").forEach { f ->
            val text = File(uiRoot, f).readText()
            assertTrue("$f uses LoadingScreen", "LoadingScreen(" in text)
            assertFalse("$f has a bare spinner", Regex("""CircularProgressIndicator\(""").containsMatchIn(text.lines().filterNot { it.trim().startsWith("import") }.joinToString("\n")))
        }
    }

    @Test
    fun theNewComponentsWriteNoEnglishAndNoColourLiterals() {
        listOf(File(uiRoot, "components/LoadingScreen.kt"), File(authDir, "PasswordVisibilityToggle.kt")).forEach { f ->
            val body = code(f)
            assertTrue("${f.name} uses stringResource", body.any { "stringResource(" in it })
            val literals = body.filter { Regex("""(text|contentDescription)\s*=\s*"[A-Za-z]""").containsMatchIn(it) }
            assertEquals("${f.name} hard-coded text: $literals", emptyList<String>(), literals)
            assertFalse(body.any { Regex("""Color\(\s*0x""").containsMatchIn(it) })
        }
    }

    // ------------------------------------------------------------------ strings

    @Test
    fun theNewStringsExistInEnglishAndFilipino() {
        val en = strings("values")
        val fil = strings("values-fil")
        mapOf("auth_show_password" to "Show password", "auth_hide_password" to "Hide password", "loading_label" to "Loading…").forEach { (key, text) ->
            assertEquals(key, text, en[key])
            assertTrue("$key missing in values-fil", !fil[key].isNullOrBlank() && fil[key] != en[key])
        }
    }
}
