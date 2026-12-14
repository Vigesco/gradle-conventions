package gg.vigesco.gradle

import net.neoforged.moddevgradle.dsl.NeoForgeExtension
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.*
import org.tomlj.Toml
import java.nio.file.Files
import java.nio.file.StandardOpenOption.CREATE_NEW

/** Display metadata that consumers can override without changing the development environment. */
abstract class VigescoMetadata {
	abstract val displayName: Property<String>
	abstract val description: Property<String>
	abstract val license: Property<String>
}

/** Configures a single NeoForge mod from the build's root vigesco.toml. */
class VigescoNeoForgePlugin : Plugin<Project> {
	override fun apply(project: Project) {
		val file = project.rootProject.layout.projectDirectory.file("vigesco.toml")
		val text = project.providers.fileContents(file).asText.orNull
			?: throw GradleException("Missing ${file.asFile}. Copy vigesco.toml from examples/neoforge-mod.")
		val config = Toml.parse(text)
		if (config.hasErrors()) {
			throw GradleException("Invalid vigesco.toml: ${config.errors().joinToString()}")
		}

		fun required(key: String): String {
			val value = config.get(key) as? String
			if (value.isNullOrBlank()) {
				throw GradleException("vigesco.toml requires a non-empty string for $key")
			}
			return value
		}

		val id = required("mod.id")
		val minecraft = required("minecraft.version")
		val neoForge = required("platforms.neoforge.version")
		if (!id.matches(Regex("[a-z][a-z0-9_]{1,63}"))) {
			throw GradleException("Invalid mod.id '$id' in vigesco.toml. Use 2–64 lowercase letters, digits or underscores, starting with a letter.")
		}
		if (minecraft != "1.21.1" || !neoForge.matches(Regex("""21\.1\.\d+(-beta)?"""))) {
			throw GradleException("Set minecraft.version to 1.21.1 and platforms.neoforge.version to a 21.1.x release in vigesco.toml.")
		}

		project.group = required("project.namespace")
		project.version = required("mod.version")
		val metadata = project.extensions.create<VigescoMetadata>("vigesco")
		metadata.displayName.convention(required("mod.name"))
		metadata.description.convention(required("mod.description"))
		metadata.license.convention(required("mod.license"))

		project.pluginManager.apply(VigescoJavaPlugin::class.java)
		project.pluginManager.apply("net.neoforged.moddev")
		val main = project.extensions.getByType<JavaPluginExtension>().sourceSets.getByName("main")
		project.extensions.configure<NeoForgeExtension> {
			setVersion(neoForge)
			mods.create(id) { sourceSet(main) }
			runs.create("client") { client() }
			runs.create("server") {
				server()
				programArgument("--nogui")

				// The development server disables authentication. Preserve explicit local settings.
				val properties = gameDirectory.file("server.properties")
				taskBefore(project.tasks.register("initializeServerProperties") {
					doLast {
						val file = properties.get().asFile.toPath()
						if (Files.notExists(file)) {
							Files.createDirectories(file.parent)
							Files.writeString(file, "server-ip=127.0.0.1\n", CREATE_NEW)
						}
					}
				})
			}
		}

		val version = project.provider { project.version.toString() }
		val descriptor = project.tasks.register<GenerateModDescriptor>("generateModDescriptor") {
			modId.set(id)
			modVersion.set(version)
			minecraftVersion.set(minecraft)
			neoForgeVersion.set(neoForge)
			displayName.set(metadata.displayName)
			descriptionText.set(metadata.description)
			license.set(metadata.license)
			outputDirectory.set(project.layout.buildDirectory.dir("generated/vigesco"))
		}
		main.resources.srcDir(descriptor)
	}
}
