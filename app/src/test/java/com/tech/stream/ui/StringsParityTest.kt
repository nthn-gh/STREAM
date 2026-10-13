package com.tech.stream.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Every translatable string in values/strings.xml must exist in values-fil/strings.xml (and vice
 * versa), with the same format placeholders. A new English string with no Filipino fails here, so
 * the Filipino file cannot silently fall behind.
 */
class StringsParityTest {

    private val resRoot: File = listOf("src/main/res", "app/src/main/res")
        .map(::File)
        .first { it.isDirectory }

    private class Entry(val text: String, val translatable: Boolean)

    private fun load(dir: String): Map<String, Entry> {
        val file = File(resRoot, "$dir/strings.xml")
        assertTrue("missing ${file.path}", file.isFile)
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { i ->
            val element = nodes.item(i) as Element
            element.getAttribute("name") to Entry(
                text = element.textContent,
                translatable = element.getAttribute("translatable") != "false"
            )
        }
    }

    private val english get() = load("values")
    private val filipino get() = load("values-fil")

    @Test
    fun everyTranslatableEnglishStringHasAFilipinoString() {
        val missing = english.filter { it.value.translatable }.keys - filipino.keys
        assertTrue("Missing from values-fil/strings.xml: $missing", missing.isEmpty())
    }

    @Test
    fun filipinoHasNoStringsEnglishLacks() {
        val orphans = filipino.keys - english.keys
        assertTrue("In values-fil/strings.xml but not in values/strings.xml: $orphans", orphans.isEmpty())
    }

    @Test
    fun filipinoStringsAreNotBlank() {
        val blank = filipino.filter { it.value.text.isBlank() }.keys
        assertTrue("Blank Filipino strings: $blank", blank.isEmpty())
    }

    @Test
    fun formatPlaceholdersMatch() {
        val placeholder = Regex("%(?:\\d+\\$)?[sdf]")
        val en = english
        val mismatched = filipino.filter { (name, fil) ->
            val e = en[name] ?: return@filter false
            placeholder.findAll(e.text).map { it.value }.sorted().toList() !=
                placeholder.findAll(fil.text).map { it.value }.sorted().toList()
        }.keys
        assertEquals("Placeholders differ between languages for: $mismatched", emptySet<String>(), mismatched)
    }

    private fun pluralNames(dir: String): Map<String, Set<String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(resRoot, "$dir/strings.xml"))
        val nodes = doc.getElementsByTagName("plurals")
        return (0 until nodes.length).associate { i ->
            val element = nodes.item(i) as Element
            val items = element.getElementsByTagName("item")
            element.getAttribute("name") to (0 until items.length).map { (items.item(it) as Element).getAttribute("quantity") }.toSet()
        }
    }

    @Test
    fun pluralsExistInBothLanguagesAndHaveAnOtherForm() {
        val en = pluralNames("values")
        val fil = pluralNames("values-fil")
        assertEquals("plurals differ between languages", en.keys, fil.keys)
        (en + fil).forEach { (name, quantities) -> assertTrue("$name has no 'other' form", "other" in quantities) }
    }
}
