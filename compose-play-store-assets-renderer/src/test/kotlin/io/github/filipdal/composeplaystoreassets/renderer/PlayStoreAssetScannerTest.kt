package io.github.filipdal.composeplaystoreassets.renderer

import io.github.filipdal.composeplaystoreassets.renderer.fixtures.Duplicate
import io.github.filipdal.composeplaystoreassets.renderer.fixtures.Empty
import io.github.filipdal.composeplaystoreassets.renderer.fixtures.Invalid
import io.github.filipdal.composeplaystoreassets.renderer.fixtures.Valid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PlayStoreAssetScannerTest {

    private fun scan(pkg: String) = PlayStoreAssetScanner.scan(javaClass.classLoader!!, listOf(pkg))

    private fun problems(pkg: String): List<String> = try {
        scan(pkg)
        fail("Expected InvalidPlayStoreAssetsException")
        emptyList()
    } catch (e: InvalidPlayStoreAssetsException) {
        e.problems
    }

    @Test
    fun findsValidAssetsWithPreviewSizeOrDefault() {
        val assets = scan(Valid.PACKAGE).associateBy { it.name }

        assertEquals(setOf("with_preview", "without_preview", "with-defaults.v2", "in_object"), assets.keys)
        assertEquals(400 to 800, assets.getValue("with_preview").let { it.widthPx to it.heightPx })
        assertEquals(1080 to 1920, assets.getValue("without_preview").let { it.widthPx to it.heightPx })
        assertEquals(1024 to 1920, assets.getValue("with-defaults.v2").let { it.widthPx to it.heightPx })
        assertTrue(assets.getValue("with_preview").isStatic)
        assertEquals(false, assets.getValue("in_object").isStatic)
    }

    @Test
    fun duplicateNamesFail() {
        val problems = problems(Duplicate.PACKAGE)

        assertEquals(problems.toString(), 2, problems.size)
        assertTrue(problems.toString(), problems.any { "DuplicateAssetsKt.Third is private" in it })
        val duplicate = problems.single { "'same' is used more than once" in it }
        listOf("First", "Second", "Third").forEach {
            assertTrue(duplicate, duplicate.contains("DuplicateAssetsKt.$it"))
        }
    }

    @Test
    fun invalidDeclarationsAreAllReported() {
        val problems = problems(Invalid.PACKAGE)

        fun assertReported(location: String, text: String) = assertTrue(
            "No problem for $location containing '$text' in $problems",
            problems.any { location in it && text in it },
        )
        assertReported("InvalidAssetsKt.PrivateAsset", "is private")
        assertReported("InvalidAssetsKt.NeedsArgs", "parameters without default values: title, enabled")
        assertReported("InvalidAssetsKt.BadName", "'bad/name' is not a valid file name")
        assertReported("InvalidAssetsKt.EmptyName", "'' is not a valid file name")
        assertReported("InvalidAssetsKt.NotComposable", "is not a @Composable function")
        assertReported("AssetsClass.InClass", "top-level or declared in an object")
        assertEquals(problems.toString(), 6, problems.size)
    }

    @Test
    fun noAssetsFails() {
        assertEquals(listOf("No @PlayStoreAsset functions found on the classpath."), problems(Empty.PACKAGE))
    }
}
