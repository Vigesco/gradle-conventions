# Plugin configuration

## Java

`gg.vigesco.java` applies Gradle's Java plugin. It sets the Java toolchain and compiler release to 21, selects UTF-8 source encoding, and makes archive order and timestamps reproducible. The standard `java`, `JavaCompile`, and archive settings remain configurable. A library chooses its own group, version, dependencies, and publications.

## NeoForge

`gg.vigesco.neoforge` reads [vigesco.toml](../../examples/neoforge-mod/vigesco.toml) from the root of the consuming build. All fields below require nonblank strings, even when the build overrides a default.

| Key | Effect |
| --- | --- |
| `mod.id` | NeoForge mod ID and development source set registration. The ID starts with a lowercase letter and contains 2 to 64 lowercase ASCII letters, digits, or underscores. |
| `mod.name` | Descriptor display name |
| `mod.version` | Gradle project version, archive version, and descriptor version |
| `mod.description` | Descriptor description |
| `mod.license` | Descriptor licence. The plugin supplies no default. |
| `project.namespace` | Gradle project group |
| `minecraft.version` | Exact runtime requirement, currently `1.21.1` |
| `platforms.neoforge.version` | Development dependency and minimum runtime version, currently a `21.1.x` version |

Explicit Gradle values take precedence over the corresponding TOML defaults. For example, this build changes the JAR and descriptor versions together.

```kotlin
version = "0.2.0"

vigesco {
	displayName.set("Example preview")
	description.set("Preview build for local testing.")
}
```

The extension also accepts `license.set(...)`. The mod ID and platform pins come from TOML during plugin application. ModDevGradle's `neoForge` extension remains available for run customisation.

## Tasks and outputs

- `generateModDescriptor` writes `build/generated/vigesco/META-INF/neoforge.mods.toml`. The main resource set includes that directory.
- `build` compiles the main source set and packages the descriptor and classes in `build/libs`.
- `runClient` and `runServer` launch ModDevGradle's client and headless dedicated server. The server runs `initializeServerProperties` first.
- Data generation and GameTest runs require additional run configurations. The plugin does not register them.
