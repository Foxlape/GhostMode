package com.ghostmode.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Every translatable English string and plural must exist in each translation (and vice versa) with matching format arguments. */
class StringsLocalizationTest {

    private val en = File("src/main/res/values/strings.xml")
    private val translations = listOf("values-ru", "values-zh-rCN", "values-ar", "values-tr", "values-pl").map { File("src/main/res/$it/strings.xml") }

    @Test
    fun translationsHaveTheSameKeys() {
        val enKeys = strings(en).filterValues { it.translatable }.keys
        translations.forEach { file ->
            val keys = strings(file).keys
            assertTrue("Missing in ${file.path}: ${enKeys - keys}", (enKeys - keys).isEmpty())
            assertTrue("Missing in values (present in ${file.path}): ${keys - enKeys}", (keys - enKeys).isEmpty())
        }
    }

    @Test
    fun formatArgumentsMatch() {
        val enStrings = strings(en)
        translations.forEach { file ->
            val mismatched = strings(file).filter { (key, value) ->
                enStrings[key]?.let { formatArgs(it.text) != formatArgs(value.text) } ?: false
            }.keys
            assertTrue("Format arguments differ in ${file.path}: $mismatched", mismatched.isEmpty())
        }
    }

    @Test
    fun pluralsHaveExpectedQuantities() {
        val enKeys = plurals(en).keys
        translations.forEach { file ->
            val localePlurals = plurals(file)
            assertTrue("Missing plurals in ${file.path}: ${enKeys - localePlurals.keys}", (enKeys - localePlurals.keys).isEmpty())
            assertTrue("Extra plurals in ${file.path}: ${localePlurals.keys - enKeys}", (localePlurals.keys - enKeys).isEmpty())
            val expected = EXPECTED_PLURAL_QUANTITIES.getValue(checkNotNull(file.parentFile).name)
            localePlurals.forEach { (key, items) ->
                assertEquals("Plural quantities differ for $key in ${file.path}", expected, items.keys)
            }
        }
    }

    @Test
    fun pluralFormatArgumentsMatch() {
        val enPlurals = plurals(en)
        translations.forEach { file ->
            val localeDir = file.parentFile?.name
            plurals(file).forEach { (key, items) ->
                val expectedArgs = pluralFormatArgs(enPlurals.getValue(key).getValue("other"))
                items.forEach { (quantity, text) ->
                    val actualArgs = pluralFormatArgs(text)
                    val ok = if (localeDir == "values-ar" && quantity in ARABIC_OPTIONAL_ARG_QUANTITIES) {
                        actualArgs.isEmpty() || actualArgs == expectedArgs
                    } else {
                        actualArgs == expectedArgs
                    }
                    assertTrue("Plural format arguments differ for $key[$quantity] in ${file.path}: expected $expectedArgs, was $actualArgs", ok)
                }
            }
        }
    }

    private data class Entry(val text: String, val translatable: Boolean)

    private fun strings(file: File): Map<String, Entry> {
        assertTrue("${file.path} must exist", file.exists())
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return (0 until nodes.length).associate { index ->
            val node = nodes.item(index)
            node.attributes.getNamedItem("name").nodeValue to Entry(
                text = node.textContent,
                translatable = node.attributes.getNamedItem("translatable")?.nodeValue != "false"
            )
        }
    }

    private fun plurals(file: File): Map<String, Map<String, String>> {
        assertTrue("${file.path} must exist", file.exists())
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("plurals")
        return (0 until nodes.length).associate { index ->
            val plural = nodes.item(index) as Element
            val items = mutableMapOf<String, String>()
            val children = plural.childNodes
            for (i in 0 until children.length) {
                val child = children.item(i)
                if (child.nodeType == Node.ELEMENT_NODE && child.nodeName == "item") {
                    val quantity = child.attributes.getNamedItem("quantity").nodeValue
                    items[quantity] = child.textContent
                }
            }
            plural.getAttribute("name") to items
        }
    }

    private fun formatArgs(text: String): List<String> =
        Regex("%\\d+\\$[sd]").findAll(text).map { it.value }.sorted().toList()

    private fun pluralFormatArgs(text: String): List<String> =
        Regex("%(?:\\d+\\$)?[sd]").findAll(text).map { it.value }.sorted().toList()

    private companion object {
        val EXPECTED_PLURAL_QUANTITIES = mapOf(
            "values-ru" to setOf("one", "few", "many", "other"),
            "values-zh-rCN" to setOf("other"),
            "values-ar" to setOf("zero", "one", "two", "few", "many", "other"),
            "values-tr" to setOf("one", "other"),
            "values-pl" to setOf("one", "few", "many", "other")
        )
        val ARABIC_OPTIONAL_ARG_QUANTITIES = setOf("zero", "one", "two")
    }
}
