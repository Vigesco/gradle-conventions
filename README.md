# Vigesco Gradle conventions

Build a Java 21 library with `gg.vigesco.java` or a Minecraft 1.21.1 mod with `gg.vigesco.neoforge`. The NeoForge plugin applies the Java conventions and ModDevGradle.

## Build and run the example

Set `JAVA_HOME` to a JDK 21 installation. Run these commands from the checkout root.

```sh
./gradlew -p examples/neoforge-mod build
./gradlew -p examples/neoforge-mod runClient
./gradlew -p examples/neoforge-mod runServer
```

The first build downloads and compiles Minecraft. The [example](examples/neoforge-mod) produces `examples/neoforge-mod/build/libs/vigesco-example-0.1.0.jar`. Both development runs use the example's `run` directory.

The development server disables authentication. On first launch the plugin creates `run/server.properties` with `server-ip=127.0.0.1`. It preserves existing files. Check that setting before you reuse a run directory.

## Use a local checkout in a mod

1. Put the conventions checkout beside your mod repository. Use the Gradle 9.2.1 wrapper in both builds.
2. Add the included build to the mod's `settings.gradle.kts`.

	```kotlin
	pluginManagement {
		includeBuild("../gradle-conventions")
	}

	rootProject.name = "my-mod"
	```

3. Apply the plugin in `build.gradle.kts`.

	```kotlin
	plugins {
		id("gg.vigesco.neoforge")
	}
	```

4. Copy [vigesco.toml](examples/neoforge-mod/vigesco.toml) to your mod's root. Change the identity, version, description, namespace, and licence. Choose the licence for your own project.
5. Set the Java entry point's `@Mod` value to the same ID as `mod.id`. See [ExampleMod.java](examples/neoforge-mod/src/main/java/gg/vigesco/example/ExampleMod.java).
6. Remove any existing template or resource that writes `META-INF/neoforge.mods.toml`. Run `./gradlew build` in the mod repository.

For a plain library, apply `gg.vigesco.java` and Gradle's `java-library` plugin. Omit the TOML file.

## Resolve a pinned plugin through Maven

Once a version is published, use the public repository without credentials. For a local build, run `./gradlew clean publishAllPublicationsToStagingRepository` to remove older snapshots and replace the URL below with `../gradle-conventions/build/staging`.

Replace the included build in your mod's settings with these repositories. Gradle resolves plugins before it applies the conventions.

```kotlin
pluginManagement {
	repositories {
		maven("https://maven.vigesco.gg/releases") {
			content { includeGroupByRegex("gg[.]vigesco([.].*)?") }
		}
		mavenCentral()
		gradlePluginPortal()
	}
}
```

Replace the example version with a published release. Use `0.1.0-SNAPSHOT` only for local staging.

```kotlin
plugins {
	id("gg.vigesco.neoforge") version "0.1.0"
}
```

For a platform subproject, add `apply false` to the root declaration. Apply the same ID without a version in the platform build. Keep one TOML file at the root. Use a fixed release version once the conventions have a published release. A snapshot can change.

## Resolve Vigesco dependencies

For project repositories, set `vigesco.addRepository=true` in `gradle.properties`, as the example mod does. Both plugins then add `VigescoReleases`. It accepts only releases under `gg.vigesco` and its subgroups. The plugins need no Cloudflare credentials.

If you manage repositories in settings, leave the property unset. Gradle otherwise prefers project repositories and can ignore your settings. Add the filtered Maven repository above to `dependencyResolutionManagement.repositories` as well as `pluginManagement.repositories`.

## Stage a publication

Run **Stage Maven publications** on `main` for a dry run. The workflow builds version `0.0.0-dry-run.<run ID>` and uploads the implementation and both markers as `maven-staging`. Give the run ID to the [central publisher](https://github.com/Vigesco/maven). Only a protected lightweight tag such as `v0.1.0` can supply a release. The workflow strips the leading `v` and sets `releaseVersion`.

## Test changes to the plugins

Run `./gradlew build` for plugin validation and TestKit checks against a local Maven repository. Add `-PminecraftTests` to compile the standalone mod and inspect its JAR. Run the example build separately to test composite resolution.

See [configuration](docs/developers/configuration.md) for overrides and [design decisions](docs/developers/design.md) for compatibility and open questions.
