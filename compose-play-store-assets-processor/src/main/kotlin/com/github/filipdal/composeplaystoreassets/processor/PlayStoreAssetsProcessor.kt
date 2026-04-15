package com.github.filipdal.composeplaystoreassets.processor

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.ksp.writeTo

// FQN strings — no compile-time dependency on the runtime / annotations module.
private const val PLAY_STORE_ASSET_FQN = "com.github.filipdal.composeplaystoreassets.PlayStoreAsset"
private const val COMPOSABLE_FQN = "androidx.compose.runtime.Composable"
private const val PREVIEW_FQN = "androidx.compose.ui.tooling.preview.Preview"

private const val DEFAULT_WIDTH_DP = 1080
private const val DEFAULT_HEIGHT_DP = 1920
private const val GENERATED_TEST_CLASS_NAME = "PlayStoreAssetsGeneratorTest"
private const val GENERATED_TEST_PACKAGE_NAME = "com.github.filipdal.composeplaystoreassets"

private data class AssetData(
    val assetName: String,
    val widthPx: Int,
    val heightPx: Int,
    val originalComposable: ClassName,
)

/**
 * KSP processor that scans for [@PlayStoreAsset][PLAY_STORE_ASSET_FQN] annotations and emits
 * a single `PlayStoreAssetsGeneratorTest` class with one Robolectric + Roborazzi screenshot test
 * per annotated composable.
 *
 * The processor intentionally has **no compile-time dependency** on the runtime library — it
 * references all types by their fully-qualified name so it stays a plain JVM module.
 */
class PlayStoreAssetProcessor(
    private val environment: SymbolProcessorEnvironment,
) : SymbolProcessor {

    // KSP may call process() in multiple rounds (e.g. when incremental compilation triggers a
    // re-run). The flag prevents duplicate file generation, which would cause a
    // FileAlreadyExistsException from the code generator on the second round.
    private var isFinished = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (isFinished) return emptyList()

        environment.logger.warn("PlayStoreAssets processor started")

        val symbols = resolver
            .getSymbolsWithAnnotation(PLAY_STORE_ASSET_FQN)
            .filterIsInstance<KSFunctionDeclaration>()

        if (!symbols.iterator().hasNext()) {
            environment.logger.warn("No @PlayStoreAsset functions found.")
            isFinished = true
            return emptyList()
        }

        val assetsToGenerate = mutableListOf<AssetData>()

        symbols.forEach { function ->
            if (!function.annotations.any { it.fqn == COMPOSABLE_FQN }) {
                environment.logger.error(
                    "Function ${function.simpleName.asString()} annotated with @PlayStoreAsset " +
                        "must also be a @Composable function.",
                    function,
                )
                return@forEach
            }

            val playStoreAssetAnnotation = function.annotations.first { it.fqn == PLAY_STORE_ASSET_FQN }
            val assetName = playStoreAssetAnnotation.arguments
                .first { it.name?.asString() == "name" }.value as String

            val previewAnnotation = function.annotations.firstOrNull { it.fqn == PREVIEW_FQN }

            var widthPx = DEFAULT_WIDTH_DP
            var heightPx = DEFAULT_HEIGHT_DP

            if (previewAnnotation != null) {
                val widthDp = previewAnnotation.findArgumentValue<Int>("widthDp")
                val heightDp = previewAnnotation.findArgumentValue<Int>("heightDp")
                if (widthDp != null && widthDp > 0) widthPx = widthDp
                if (heightDp != null && heightDp > 0) heightPx = heightDp
            } else {
                environment.logger.warn(
                    "No @Preview on '${function.simpleName.asString()}'. " +
                        "Defaulting to ${DEFAULT_WIDTH_DP}x${DEFAULT_HEIGHT_DP}.",
                    function,
                )
            }

            assetsToGenerate.add(
                AssetData(
                    assetName = assetName,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    originalComposable = ClassName(
                        function.packageName.asString(),
                        function.simpleName.asString(),
                    ),
                )
            )
        }

        if (assetsToGenerate.isNotEmpty()) {
            generateSingleScreenshotTestFile(assetsToGenerate)
        }

        isFinished = true
        return emptyList()
    }

    override fun finish() {
        environment.logger.warn("PlayStoreAssetProcessor: finished processing.")
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Code generation
    // ──────────────────────────────────────────────────────────────────────────

    private fun generateSingleScreenshotTestFile(assets: List<AssetData>) {
        val optIn = ClassName("kotlin", "OptIn")
        val experimentalRoborazziApi = ClassName("com.github.takahirom.roborazzi", "ExperimentalRoborazziApi")
        val runWith = ClassName("org.junit.runner", "RunWith")
        val robolectricTestRunner = ClassName("org.robolectric", "RobolectricTestRunner")
        val graphicsMode = ClassName("org.robolectric.annotation", "GraphicsMode")
        val graphicsModeMode = graphicsMode.nestedClass("Mode")
        val before = ClassName("org.junit", "Before")
        val test = ClassName("org.junit", "Test")
        val shadowUiAutomation = ClassName("org.robolectric.shadows", "ShadowUiAutomation")
        val captureRoboImage = ClassName("com.github.takahirom.roborazzi", "captureRoboImage")
        val roborazziOptions = ClassName("com.github.takahirom.roborazzi", "RoborazziOptions")
        val captureType = roborazziOptions.nestedClass("CaptureType")
        val roborazziSize = ClassName("com.github.takahirom.roborazzi", "size")
        val roborazziComposeOptions = ClassName("com.github.takahirom.roborazzi", "RoborazziComposeOptions")
        val builder = roborazziComposeOptions.nestedClass("Builder")

        val fileSpec = FileSpec.builder(GENERATED_TEST_PACKAGE_NAME, GENERATED_TEST_CLASS_NAME)
            .addAnnotation(
                AnnotationSpec.builder(optIn)
                    .addMember("%T::class", experimentalRoborazziApi)
                    .build()
            )
            .addType(
                TypeSpec.classBuilder(GENERATED_TEST_CLASS_NAME)
                    .addAnnotation(
                        AnnotationSpec.builder(runWith)
                            .addMember("%T::class", robolectricTestRunner)
                            .build()
                    )
                    .addAnnotation(
                        AnnotationSpec.builder(graphicsMode)
                            .addMember("%T.NATIVE", graphicsModeMode)
                            .build()
                    )
                    .addFunction(
                        FunSpec.builder("setup")
                            .addAnnotation(before)
                            .addStatement("%T.setAnimationScaleCompat(0f)", shadowUiAutomation)
                            .build()
                    )
                    .also { classBuilder ->
                        assets.forEach { asset ->
                            classBuilder.addFunction(
                                FunSpec.builder("capture_${asset.assetName.replace('.', '_')}")
                                    .addAnnotation(test)
                                    .addCode(
                                        """
                                        %T(
                                            filePath = "build/playStoreAssets/${asset.assetName}.png",
                                            roborazziOptions = %T(
                                                captureType = %T.Screenshot()
                                            ),
                                            roborazziComposeOptions = %T()
                                                .%T(%L, %L)
                                                .build(),
                                            content = {
                                                %T()
                                            }
                                        )
                                        """.trimIndent(),
                                        captureRoboImage,
                                        roborazziOptions,
                                        captureType,
                                        builder,
                                        roborazziSize,
                                        asset.widthPx,
                                        asset.heightPx,
                                        asset.originalComposable,
                                    )
                                    .build()
                            )
                        }
                    }
                    .build()
            )
            .build()

        fileSpec.writeTo(environment.codeGenerator, aggregating = false)
        environment.logger.warn(
            "Generated '$GENERATED_TEST_CLASS_NAME' with ${assets.size} screenshot test(s)."
        )
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────────────────

    private val KSAnnotation.fqn: String?
        get() = annotationType.resolve().declaration.qualifiedName?.asString()

    private inline fun <reified T> KSAnnotation.findArgumentValue(name: String): T? =
        arguments.firstOrNull { it.name?.asString() == name }?.value as? T
}
