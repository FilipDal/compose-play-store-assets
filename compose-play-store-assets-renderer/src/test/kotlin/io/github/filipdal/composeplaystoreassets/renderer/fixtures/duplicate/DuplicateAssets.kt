@file:Suppress("unused")

package io.github.filipdal.composeplaystoreassets.renderer.fixtures.duplicate

import androidx.compose.runtime.Composable
import io.github.filipdal.composeplaystoreassets.PlayStoreAsset

@PlayStoreAsset(name = "same")
@Composable
fun First() = Unit

@PlayStoreAsset(name = "same")
@Composable
fun Second() = Unit

// Invalid for another reason too; still counts as a duplicate.
@PlayStoreAsset(name = "same")
@Composable
private fun Third() = Unit
