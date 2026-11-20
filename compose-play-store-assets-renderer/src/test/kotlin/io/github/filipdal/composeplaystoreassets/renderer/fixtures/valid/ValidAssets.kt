@file:Suppress("unused")

package io.github.filipdal.composeplaystoreassets.renderer.fixtures.valid

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.filipdal.composeplaystoreassets.PlayStoreAsset

@PlayStoreAsset(name = "with_preview")
@Preview(widthDp = 400, heightDp = 800)
@Composable
fun WithPreview() = Unit

@PlayStoreAsset(name = "without_preview")
@Composable
fun WithoutPreview() = Unit

@PlayStoreAsset(name = "with-defaults.v2")
@Preview(widthDp = 1024)
@Composable
internal fun WithDefaults(title: String = "Title", count: Int = 3) = Unit

object AssetsObject {
    @PlayStoreAsset(name = "in_object")
    @Composable
    fun InObject() = Unit
}
