package gg.vigesco.gradle

import groovy.json.JsonGenerator
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/** Writes the loader descriptor as a generated resource for both runs and JARs. */
@CacheableTask
abstract class GenerateModDescriptor : DefaultTask() {
	@get:Input abstract val modId: Property<String>
	@get:Input abstract val modVersion: Property<String>
	@get:Input abstract val displayName: Property<String>
	@get:Input abstract val descriptionText: Property<String>
	@get:Input abstract val license: Property<String>
	@get:Input abstract val minecraftVersion: Property<String>
	@get:Input abstract val neoForgeVersion: Property<String>
	@get:OutputDirectory abstract val outputDirectory: DirectoryProperty

	/** Quotes user text using the escapes shared by JSON and TOML basic strings. */
	private fun quote(value: Property<String>): String {
		// TOML rejects UTF-16 surrogate escapes. Keep supplementary characters intact.
		return JsonGenerator.Options().disableUnicodeEscaping().build()
			.toJson(value.get()).replace("\u007f", "\\u007f")
	}

	/** Creates the descriptor under META-INF. */
	@TaskAction
	fun generate() {
		val file = outputDirectory.file("META-INF/neoforge.mods.toml").get().asFile
		file.parentFile.mkdirs()
		file.writeText(
			"""
			modLoader="javafml"
			loaderVersion="[1,)"
			license=${quote(license)}

			[[mods]]
			modId=${quote(modId)}
			version=${quote(modVersion)}
			displayName=${quote(displayName)}
			description=${quote(descriptionText)}

			[[dependencies.${modId.get()}]]
			modId="neoforge"
			type="required"
			versionRange="[${neoForgeVersion.get()},)"
			side="BOTH"

			[[dependencies.${modId.get()}]]
			modId="minecraft"
			type="required"
			versionRange="[${minecraftVersion.get()}]"
			side="BOTH"
			""".trimIndent() + "\n"
		)
	}
}
