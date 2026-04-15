package com.github.filipdal.composeplaystoreassets.processor

import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider

/**
 * KSP entry point. Registered in `META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider`
 * and instantiated by the KSP Gradle plugin at build time to create [PlayStoreAssetProcessor].
 */
class PlayStoreAssetsProcessorProvider : SymbolProcessorProvider {

    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor {
        return PlayStoreAssetProcessor(environment)
    }
}
