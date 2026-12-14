# Why the first release uses two plugins

The [NeoForge 1.21.1 ModDevGradle template](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle) pairs Gradle 9.2.1 with ModDevGradle 2.0.150 and NeoForge 21.1.268. That combination and JDK 21 define the tested baseline. Other Gradle versions and NeoForge patches remain unverified. The mod owns the NeoForge pin. The conventions own the build tooling.

A library can use Java conventions without configuring Minecraft. Both [binary plugins](https://docs.gradle.org/9.2.1/userguide/implementing_gradle_plugins_binary.html) share a build artifact and version. Their implementation dependencies stay on the build classpath. [TestKit](https://docs.gradle.org/9.2.1/userguide/test_kit.html) resolves their published markers in separate builds, so a missing marker breaks the tests.

## Why the mod declares a loader version

[ModDevGradle](https://github.com/neoforged/ModDevGradle) creates the development environment when the plugin sets the version. A Boolean such as `enabled = true` cannot select a NeoForge release. Applying the plugin selects the loader. The TOML version selects the dependency. Minecraft 1.21.1 fixes the Java baseline at 21, so the TOML file omits a second Java setting.

ModDevGradle supplies the Minecraft repositories and Mojang mappings. The consuming build can add repositories for its own dependencies. Gradle resolves plugin markers before a settings plugin can configure repositories. That leaves the initial repository or included build in the consumer's settings. The public Maven repository limits lookups to Vigesco groups. The central publisher owns release approval and storage credentials.

## What Core needs to establish

Core had no source or Gradle build during validation. Its first build needs to establish which interfaces ship as a separate API, which classes belong in each platform JAR, and which integrations are optional. A Gradle dependency alone does not embed another project's classes or resources. The generated [NeoForge descriptor](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles/) currently declares only Minecraft and NeoForge.

For shared Minecraft code, [ModDevGradle vanilla mode](https://github.com/neoforged/ModDevGradle#vanilla-mode) can compile against NeoForm without loader APIs. The [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template/blob/1.21.1/buildSrc/src/main/groovy/multiloader-loader.gradle) passes common Java sources and resources into platform tasks separately. Core needs packaging and development run tests before adopting that layout. [Fabric Loom](https://github.com/FabricMC/fabric-loom) and its remapping tasks belong in a future platform plugin.

## How the website reads documentation

The website's [source list](https://github.com/Vigesco/website/blob/main/packages/content/sources.json) maps Core's `docs/players` and `docs/developers` directories to the two sites. Its [importer](https://github.com/Vigesco/website/blob/main/packages/content/import.mjs) reads Markdown and validates paths, titles, and links. A versioned bundle needs an agreed format and a way to invoke that importer. The conventions currently leave validation and rendering to the website.
