@file:Suppress("unused", "UNUSED_PARAMETER")

package io.github.filipdal.composeplaystoreassets.renderer.fixtures.invalid

import androidx.compose.runtime.Composable
import io.github.filipdal.composeplaystoreassets.PlayStoreAsset

@PlayStoreAsset(name = "private_asset")
@Composable
private fun PrivateAsset() = Unit

@PlayStoreAsset(name = "needs_args")
@Composable
fun NeedsArgs(title: String, count: Int = 1, enabled: Boolean) = Unit

@PlayStoreAsset(name = "bad/name")
@Composable
fun BadName() = Unit

@PlayStoreAsset(name = "")
@Composable
fun EmptyName() = Unit

@PlayStoreAsset(name = "not_composable")
fun NotComposable() = Unit

class AssetsClass {
    @PlayStoreAsset(name = "in_class")
    @Composable
    fun InClass() = Unit
}
