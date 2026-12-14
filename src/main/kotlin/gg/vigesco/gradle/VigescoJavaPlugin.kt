package gg.vigesco.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPlugin
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType

/** Sets the Java baseline shared by libraries and Minecraft 1.21.1 mods. */
class VigescoJavaPlugin : Plugin<Project> {
	override fun apply(project: Project) {
		project.pluginManager.apply(JavaPlugin::class.java)
		// Builds that centralise repository declarations can opt out in gradle.properties.
		if (project.providers.gradleProperty("vigesco.addRepository").orNull != "false") {
			project.repositories.maven {
				name = "VigescoReleases"
				url = project.uri("https://maven.vigesco.gg/releases")
				mavenContent {
					releasesOnly()
					includeGroupByRegex("gg[.]vigesco([.].*)?")
				}
			}
		}

		project.extensions.configure<JavaPluginExtension> {
			toolchain.languageVersion.set(JavaLanguageVersion.of(21))
		}
		project.tasks.withType<JavaCompile>().configureEach {
			options.encoding = "UTF-8"
			options.release.convention(21)
		}
		project.tasks.withType<AbstractArchiveTask>().configureEach {
			isPreserveFileTimestamps = false
			isReproducibleFileOrder = true
		}
	}
}
