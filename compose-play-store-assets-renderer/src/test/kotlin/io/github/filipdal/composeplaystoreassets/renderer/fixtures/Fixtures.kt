@file:Suppress("unused")

package io.github.filipdal.composeplaystoreassets.renderer.fixtures

import androidx.compose.runtime.Composable
import io.github.filipdal.composeplaystoreassets.PlayStoreAsset

// Each sub-package below is scanned on its own by PlayStoreAssetScannerTest.

object Valid {
    const val PACKAGE = "io.github.filipdal.composeplaystoreassets.renderer.fixtures.valid"
}

object Duplicate {
    const val PACKAGE = "io.github.filipdal.composeplaystoreassets.renderer.fixtures.duplicate"
}

object Invalid {
    const val PACKAGE = "io.github.filipdal.composeplaystoreassets.renderer.fixtures.invalid"
}

object Empty {
    const val PACKAGE = "io.github.filipdal.composeplaystoreassets.renderer.fixtures.empty"
}

@PlayStoreAsset(name = "not_scanned")
@Composable
fun NotScanned() = Unit
