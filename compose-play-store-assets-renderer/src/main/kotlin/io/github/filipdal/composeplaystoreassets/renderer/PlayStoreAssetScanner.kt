package io.github.filipdal.composeplaystoreassets.renderer

import io.github.classgraph.ClassGraph
import io.github.classgraph.ClassInfo
import io.github.classgraph.MethodInfo
import kotlin.metadata.declaresDefaultValue
import kotlin.metadata.jvm.KotlinClassMetadata
import kotlin.metadata.jvm.signature
import kotlin.metadata.KmFunction

/** One `@PlayStoreAsset` function found on the classpath, already validated. */
internal data class PlayStoreAssetSpec(
    val name: String,
    val className: String,
    val methodName: String,
    val methodDescriptor: String,
    val isStatic: Boolean,
    val widthPx: Int,
    val heightPx: Int,
) {
    val location: String get() = "$className.$methodName"
}

/** Thrown when `@PlayStoreAsset` declarations cannot be rendered. The message lists every problem. */
internal class InvalidPlayStoreAssetsException(val problems: List<String>) : IllegalStateException(
    "Invalid @PlayStoreAsset declarations:\n" + problems.joinToString("\n") { " - $it" }
) {
    // The message says everything; a stack trace would only add noise to the build output.
    override fun fillInStackTrace(): Throwable = this
}

/**
 * Finds `@PlayStoreAsset` functions by reading class files on the classpath (ClassGraph), so the
 * annotation only needs CLASS retention and no code is generated.
 */
internal object PlayStoreAssetScanner {

    const val PLAY_STORE_ASSET = "io.github.filipdal.composeplaystoreassets.PlayStoreAsset"
    private const val PREVIEW = "androidx.compose.ui.tooling.preview.Preview"
    private const val PREVIEW_CONTAINER = "androidx.compose.ui.tooling.preview.Preview\$Container"
    private const val COMPOSER = "androidx.compose.runtime.Composer"

    const val DEFAULT_WIDTH_PX = 1080
    const val DEFAULT_HEIGHT_PX = 1920

    private val VALID_NAME = Regex("[A-Za-z0-9][A-Za-z0-9._-]*")

    /**
     * @param classLoader loader used to read Kotlin metadata of the declaring classes.
     * @param packages package trees to scan; empty scans the whole classpath.
     * @throws InvalidPlayStoreAssetsException if any declaration is invalid.
     */
    fun scan(classLoader: ClassLoader, packages: List<String> = emptyList()): List<PlayStoreAssetSpec> {
        val problems = mutableListOf<String>()
        val assets = mutableListOf<PlayStoreAssetSpec>()
        // name -> locations, including declarations that have other problems.
        val declaredNames = mutableMapOf<String, MutableList<String>>()

        ClassGraph()
            .enableClassInfo()
            .enableMethodInfo()
            .enableFieldInfo()
            .enableAnnotationInfo()
            .ignoreClassVisibility()
            .ignoreMethodVisibility()
            .ignoreFieldVisibility()
            .apply { if (packages.isNotEmpty()) acceptPackages(*packages.toTypedArray()) }
            .scan()
            .use { result ->
                result.getClassesWithMethodAnnotation(PLAY_STORE_ASSET).forEach { classInfo ->
                    classInfo.declaredMethodInfo
                        .filter { it.hasAnnotation(PLAY_STORE_ASSET) }
                        .forEach { method ->
                            assetName(method)?.let {
                                declaredNames.getOrPut(it) { mutableListOf() } += "${classInfo.name}.${method.name}"
                            }
                            inspect(classInfo, method, classLoader, problems)?.let(assets::add)
                        }
                }
            }

        declaredNames.filterValues { it.size > 1 }.forEach { (name, locations) ->
            problems += "Asset name '$name' is used more than once: " +
                locations.joinToString() + ". Each @PlayStoreAsset name must be unique."
        }

        if (problems.isEmpty() && declaredNames.isEmpty()) {
            problems += "No @PlayStoreAsset functions found on the classpath."
        }
        if (problems.isNotEmpty()) throw InvalidPlayStoreAssetsException(problems)
        return assets.sortedBy { it.name }
    }

    private fun assetName(method: MethodInfo): String? =
        method.getAnnotationInfo(PLAY_STORE_ASSET).parameterValues.getValue("name") as? String

    private fun inspect(
        classInfo: ClassInfo,
        method: MethodInfo,
        classLoader: ClassLoader,
        problems: MutableList<String>,
    ): PlayStoreAssetSpec? {
        val location = "${classInfo.name}.${method.name}"
        val problemCount = problems.size

        val name = assetName(method)
        if (name == null || !VALID_NAME.matches(name)) {
            problems += "$location: name '$name' is not a valid file name. " +
                "Use letters, digits, '.', '_' and '-', starting with a letter or digit."
        }

        if (method.isPrivate) {
            problems += "$location is private. @PlayStoreAsset functions must not be private."
        }

        val composerIndex = method.parameterInfo.indexOfLast { it.typeDescriptor.toString() == COMPOSER }
        if (composerIndex < 0) {
            problems += "$location is not a @Composable function."
        }

        if (!method.isStatic && classInfo.getDeclaredFieldInfo("INSTANCE")?.isStatic != true) {
            problems += "$location is declared in a class. " +
                "@PlayStoreAsset functions must be top-level or declared in an object."
        }

        if (composerIndex > 0) {
            val withoutDefaults = parametersWithoutDefaults(classInfo.name, method, classLoader)
            if (withoutDefaults == null) {
                problems += "$location has parameters, and their default values could not be " +
                    "verified. Remove the parameters."
            } else if (withoutDefaults.isNotEmpty()) {
                problems += "$location has parameters without default values: " +
                    withoutDefaults.joinToString() + ". Give them defaults or remove them."
            }
        }

        if (method.hasAnnotation(PREVIEW_CONTAINER)) {
            problems += "$location has more than one @Preview. Keep one: it defines the image size."
        }
        val preview = method.getAnnotationInfo(PREVIEW)?.parameterValues
        val widthDp = (preview?.getValue("widthDp") as? Int)?.takeIf { it > 0 } ?: DEFAULT_WIDTH_PX
        val heightDp = (preview?.getValue("heightDp") as? Int)?.takeIf { it > 0 } ?: DEFAULT_HEIGHT_PX

        if (problems.size != problemCount) return null
        return PlayStoreAssetSpec(
            name = name!!,
            className = classInfo.name,
            methodName = method.name,
            methodDescriptor = method.typeDescriptorStr,
            isStatic = method.isStatic,
            widthPx = widthDp,
            heightPx = heightDp,
        )
    }

    /** Names of the Kotlin parameters without a default value, or null if metadata is missing. */
    private fun parametersWithoutDefaults(
        className: String,
        method: MethodInfo,
        classLoader: ClassLoader,
    ): List<String>? {
        val metadata = runCatching {
            Class.forName(className, false, classLoader).getAnnotation(Metadata::class.java)
        }.getOrNull() ?: return null
        val functions: List<KmFunction> = when (val km = runCatching { KotlinClassMetadata.readLenient(metadata) }.getOrNull()) {
            is KotlinClassMetadata.FileFacade -> km.kmPackage.functions
            is KotlinClassMetadata.MultiFileClassPart -> km.kmPackage.functions
            is KotlinClassMetadata.Class -> km.kmClass.functions
            else -> return null
        }
        val candidates = functions.filter { (it.signature?.name ?: it.name) == method.name }
        val function = candidates.singleOrNull()
            ?: candidates.singleOrNull { it.signature?.descriptor == method.typeDescriptorStr }
            ?: return null
        return function.valueParameters.filterNot { it.declaresDefaultValue }.map { it.name }
    }
}
