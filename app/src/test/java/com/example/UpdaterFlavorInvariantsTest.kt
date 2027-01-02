package com.example

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 113, RF-1, RF-3, RF-5 y RNF-4. Invariantes de fuentes/manifiestos: el updater apagado en
 * `independent` no se puede perder en silencio. Sin Context ni Robolectric.
 */
class UpdaterFlavorInvariantsTest {

    @Test
    fun `HAS_UPDATER is true only in the full flavor`() {
        val gradle = File("build.gradle.kts").readText()
        val full = gradle.substringAfter("create(\"full\")").substringBefore("create(\"independent\")")
        val independent = gradle.substringAfter("create(\"independent\")")
        assertTrue(full.contains("buildConfigField(\"Boolean\", \"HAS_UPDATER\", \"true\")"))
        assertTrue(independent.contains("buildConfigField(\"Boolean\", \"HAS_UPDATER\", \"false\")"))
    }

    @Test
    fun `install and Shizuku manifest entries exist only in full`() {
        val mainManifest = File("src/main/AndroidManifest.xml").readText()
        val fullManifest = File("src/full/AndroidManifest.xml").readText()

        manifestEntries().forEach { entry ->
            assertFalse(sinComentariosXml(mainManifest).contains(entry), "main manifest no debe declarar $entry")
            assertTrue(sinComentariosXml(fullManifest).contains(entry), "full manifest debe declarar $entry")
        }
    }

    @Test
    fun `independent gates search deep links and updater entry points`() {
        val main = File("src/main/java/com/example/MainActivity.kt").readText()
        val updater = File("src/main/java/com/example/ui/viewmodel/UpdaterViewModel.kt").readText()
        val settings = File("src/main/java/com/example/ui/settings/SettingsApp.kt").readText()
        val activity = File("src/main/java/com/example/SettingsActivity.kt").readText()

        assertTrue(main.contains("if (BuildConfig.HAS_UPDATER)"))
        assertTrue(updater.contains("if (BuildConfig.HAS_UPDATER)"))
        assertTrue(updater.contains("if (!BuildConfig.HAS_UPDATER) return"))
        assertTrue(settings.contains("settingsCategories(BuildConfig.HAS_UPDATER)"))
        assertTrue(activity.contains("resolveSettingsDestination("))
        assertTrue(activity.contains("BuildConfig.HAS_UPDATER"))
    }

    @Test
    fun `fastlane metadata matches minSdk`() {
        val description = File("../fastlane/metadata/android/en-US/full_description.txt").readText()
        assertTrue(description.contains("Requires Android 9 or later"))
        assertFalse(description.contains("Requires Android 13"))
    }

    private fun manifestEntries(): List<String> = listOf(
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "rikka.shizuku.ShizukuProvider",
        "UpdateInstallReceiver"
    )

    /** Quita comentarios XML: el que explica por qué algo no está no debe contar. */
    private fun sinComentariosXml(text: String): String {
        val clean = text.replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertTrue(clean.length > 100, "el invariante leyó un manifiesto vacío")
        return clean
    }
}
