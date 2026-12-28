# Publishing

| Artifact | Where | Gradle plugin |
|---|---|---|
| `io.github.filipdal.composeplaystoreassets:compose-play-store-assets` (AAR) | Maven Central (Central Portal, namespace `io.github.filipdal`) | `com.vanniktech.maven.publish` |
| `io.github.filipdal.composeplaystoreassets:compose-play-store-assets-renderer` (AAR) | Maven Central | `com.vanniktech.maven.publish` |
| Plugin `io.github.filipdal.composePlayStoreAssets` | Gradle Plugin Portal | `com.gradle.plugin-publish` |

All three use `GROUP` and `VERSION_NAME` from the root `gradle.properties`. The shared POM metadata
(URL, license, developer, SCM) is in the same file as `POM_*` properties; each library module sets
`POM_NAME` and `POM_DESCRIPTION` in its own `gradle.properties`. The libraries publish a sources jar
and a Dokka javadoc jar; `com.gradle.plugin-publish` adds both jars for the plugin.

## Credentials

Credentials and signing keys never go into this repository. Set them as environment variables (CI)
or in `~/.gradle/gradle.properties` (your machine). An environment variable
`ORG_GRADLE_PROJECT_<name>` is the same as the Gradle property `<name>`.

| Gradle property (`~/.gradle/gradle.properties`) | Environment variable | Used for |
|---|---|---|
| `mavenCentralUsername` | `ORG_GRADLE_PROJECT_mavenCentralUsername` | Central Portal user token, username part |
| `mavenCentralPassword` | `ORG_GRADLE_PROJECT_mavenCentralPassword` | Central Portal user token, password part |
| `signingInMemoryKey` | `ORG_GRADLE_PROJECT_signingInMemoryKey` | ASCII-armored GPG private key (Maven Central requires signatures) |
| `signingInMemoryKeyId` | `ORG_GRADLE_PROJECT_signingInMemoryKeyId` | Optional: short key id, for a subkey |
| `signingInMemoryKeyPassword` | `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword` | Passphrase of that key |
| `gradle.publish.key` | `GRADLE_PUBLISH_KEY` | Gradle Plugin Portal API key |
| `gradle.publish.secret` | `GRADLE_PUBLISH_SECRET` | Gradle Plugin Portal API secret |

Signing is enabled only when `signingInMemoryKey` is set, so local builds and `publishToMavenLocal`
work without a key.

The GitHub release workflow imports the armored key into a temporary GnuPG home, checks
that it can sign, and enables Gradle's GnuPG signer with `-PuseReleaseGpg=true`.

## Release

1. Set `VERSION_NAME` in `gradle.properties` (one version for all three artifacts).
2. Check the public API: `./gradlew check` runs `apiCheck` (see below).
3. Libraries: `./gradlew publishToMavenCentral`, then release the deployment at
   <https://central.sonatype.com/publishing/deployments> (or use `publishAndReleaseToMavenCentral`).
4. Plugin: `./gradlew :compose-play-store-assets-gradle-plugin:publishPlugins`.

### From GitHub Actions

`.github/workflows/ci.yml` runs on pushes to `main` and on pull requests: `build`, the plugin's
`check` (`apiCheck` and `functionalTest`) and `:sample-app:generatePlayStoreAssets`, whose PNGs it
uploads as the `sample-play-store-assets` artifact.

Run the Release workflow manually from `main` for each phase. Keep `main` on the same release commit throughout.

1. Run `stage-central` to validate the plugin publication and stage signed AARs.
2. Review and publish the validated deployment in Central Portal.
3. Run `submit-plugin` once both AARs are publicly available.
4. After the Portal approves the plugin and a consumer resolves it from public repositories, run
   `github-release` to create the tag and release notes.

Set the following secrets in the GitHub `release` environment (Settings > Environments > release).
The environment allows deployments from `main` only. If migrating an existing setup, add all
values to the environment before deleting the corresponding repository secrets. GitHub does
not expose existing secret values.

| Secret | Passed as |
|---|---|
| `MAVEN_CENTRAL_USERNAME` | `ORG_GRADLE_PROJECT_mavenCentralUsername` |
| `MAVEN_CENTRAL_PASSWORD` | `ORG_GRADLE_PROJECT_mavenCentralPassword` |
| `SIGNING_IN_MEMORY_KEY` | `ORG_GRADLE_PROJECT_signingInMemoryKey` |
| `SIGNING_IN_MEMORY_KEY_ID` (optional) | `ORG_GRADLE_PROJECT_signingInMemoryKeyId` |
| `SIGNING_IN_MEMORY_KEY_PASSWORD` | `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword` |
| `GRADLE_PUBLISH_KEY` | `GRADLE_PUBLISH_KEY` |
| `GRADLE_PUBLISH_SECRET` | `GRADLE_PUBLISH_SECRET` |

## Public API

All three modules use Kotlin explicit API mode and track their public API in `api/<module>.api`
with the binary-compatibility-validator. `apiCheck` fails when the API differs from the dump and is
part of `check`. After an intended API change, run

```
./gradlew apiDump :compose-play-store-assets-gradle-plugin:apiDump
```

and commit the updated `.api` files. For the two Android libraries, the root `build.gradle.kts`
wires the validator's tasks itself, because the validator does not detect AGP 9's built-in Kotlin.

## Try a local build from mavenLocal

Publish all three artifacts to `~/.m2/repository`. The plugin is an included build, so name its task
explicitly:

```
./gradlew publishToMavenLocal :compose-play-store-assets-gradle-plugin:publishToMavenLocal
```

For an external app, add `mavenLocal()` to both repository blocks in its settings and apply
the versioned plugin as in step 3. Restrict local plugin resolution to the marker group
`io.github.filipdal.composePlayStoreAssets` and implementation group
`io.github.filipdal.composeplaystoreassets`. Only the latter is needed for dependencies.
Run `./gradlew :app:generatePlayStoreAssets` in the consumer.

To make the included sample use those artifacts instead of the local projects:

1. In `settings.gradle.kts`, remove `includeBuild("compose-play-store-assets-gradle-plugin")` and add
   `mavenLocal()` first to both `pluginManagement.repositories` and
   `dependencyResolutionManagement.repositories`.
2. In the root `build.gradle.kts`, remove the `subprojects { configurations.all { ... } }` block that
   substitutes the library coordinates with local projects.
3. In `sample-app/build.gradle.kts`, give the plugin a version:
   `id("io.github.filipdal.composePlayStoreAssets") version "0.1.0"` (the `VERSION_NAME` you published).
4. Run `./gradlew :sample-app:generatePlayStoreAssets`. The plugin adds the runtime library and the
   renderer from mavenLocal at its own version.
