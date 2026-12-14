package gg.vigesco.gradle

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.io.TempDir
import org.tomlj.Toml
import java.io.File
import java.util.jar.JarFile
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ConsumerTest {
	@TempDir
	lateinit var consumer: File
	private val version = System.getProperty("conventionsVersion")

	@BeforeEach
	fun configureRepositories() {
		// Resolve the actual Maven markers, without TestKit's injected plugin classpath.
		consumer.resolve("settings.gradle.kts").writeText(
			"""
			pluginManagement {
				repositories {
					maven("${File("build/staging").toURI()}")
					mavenCentral()
					gradlePluginPortal()
				}
			}
			rootProject.name = "fixture"
			""".trimIndent()
		)
	}

	@Test
	fun `plain Java library publishes Java 21 bytecode without mod metadata`() {
		consumer.resolve("build.gradle.kts").writeText(
			"""
			plugins {
				id("gg.vigesco.java") version "$version"
				id("java-library")
				id("maven-publish")
			}
			group = "example"
			version = "1.0"
			publishing {
				publications.create<MavenPublication>("library") { from(components["java"]) }
				repositories.maven { url = uri("repo") }
			}
			""".trimIndent()
		)
		val source = consumer.resolve("src/main/java/Library.java")
		source.parentFile.mkdirs()
		source.writeText("public record Library(String name) {}")

		runner("publish").build()

		JarFile(consumer.resolve("repo/example/fixture/1.0/fixture-1.0.jar")).use { jar ->
			val bytecode = jar.getInputStream(jar.getJarEntry("Library.class")).readBytes()
			assertEquals(65, bytecode[7].toInt())
			assertFalse(jar.entries().asSequence().any { it.name.startsWith("gg/vigesco/") })
		}
	}

	@Test
	fun `the release repository resolves Vigesco modules and excludes unrelated groups`() {
		consumer.resolve("build.gradle.kts").writeText(
			"""
			plugins { id("gg.vigesco.java") version "$version" }
			val releases = repositories.named("VigescoReleases").get() as org.gradle.api.artifacts.repositories.MavenArtifactRepository
			check(releases.url.toString() == "https://maven.vigesco.gg/releases")
			releases.url = uri("fixtures")
			val probe by configurations.creating
			dependencies {
				add("probe", "gg.vigesco:core:1.0")
				add("probe", "gg.vigesco.api:core:1.0")
				add("probe", "gg.vigescoother:core:1.0")
			}
			val resolved = probe.resolvedConfiguration.lenientConfiguration.firstLevelModuleDependencies
			check(resolved.map { it.moduleGroup }.toSet() == setOf("gg.vigesco", "gg.vigesco.api"))
			""".trimIndent()
		)
		for (group in listOf("gg.vigesco", "gg.vigesco.api", "gg.vigescoother")) {
			val directory = consumer.resolve("fixtures/" + group.replace('.', '/') + "/core/1.0")
			directory.mkdirs()
			directory.resolve("core-1.0.pom").writeText(
				"<project><modelVersion>4.0.0</modelVersion><groupId>$group</groupId>" +
					"<artifactId>core</artifactId><version>1.0</version><packaging>pom</packaging></project>"
			)
		}
		runner("help", "-Pvigesco.addRepository=true").build()
	}

	@Test
	fun `applying the Java plugin preserves repositories managed by settings`() {
		consumer.resolve("settings.gradle.kts").appendText(
			"\n" + """
			dependencyResolutionManagement {
				repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
				repositories { maven { url = uri("fixtures") } }
			}
			""".trimIndent()
		)
		consumer.resolve("build.gradle.kts").writeText(
			"""
			plugins { id("gg.vigesco.java") version "$version" }
			dependencies { implementation("example:lib:1") }
			check(configurations.compileClasspath.get().singleFile.name == "lib-1.jar")
			""".trimIndent()
		)
		val directory = consumer.resolve("fixtures/example/lib/1")
		directory.mkdirs()
		directory.resolve("lib-1.pom").writeText(
			"<project><modelVersion>4.0.0</modelVersion><groupId>example</groupId>" +
				"<artifactId>lib</artifactId><version>1</version></project>"
		)
		directory.resolve("lib-1.jar").createNewFile()
		runner("help").build()
	}

	@Test
	fun `child plugin inherits the root pin and generates overridden metadata`() {
		consumer.resolve("settings.gradle.kts").appendText("\ninclude(\"platform\")")
		consumer.resolve("build.gradle.kts").writeText(
			"""plugins { id("gg.vigesco.neoforge") version "$version" apply false }"""
		)
		val platform = consumer.resolve("platform")
		platform.mkdir()
		platform.resolve("build.gradle.kts").writeText(
			"""
			plugins { id("gg.vigesco.neoforge") }
			version = "2.0.0"
			vigesco { displayName.set("A \"quoted\" title 🚂") }
			""".trimIndent()
		)
		copyMetadata()

		val result = runner(":platform:processResources", "tasks", "--all").build()
		assertContains(result.output, "runClient")
		assertContains(result.output, "runServer")
		val descriptor = Toml.parse(platform.resolve("build/resources/main/META-INF/neoforge.mods.toml").toPath())
		assertFalse(descriptor.hasErrors(), descriptor.errors().toString())
		val mod = descriptor.getArray("mods")!!.getTable(0)
		assertEquals("A \"quoted\" title 🚂", mod.getString("displayName"))
		assertEquals("2.0.0", mod.getString("version"))
		assertEquals("vigesco_example", mod.getString("modId"))

		val repeat = runner(":platform:processResources").build()
		assertEquals(TaskOutcome.UP_TO_DATE, repeat.task(":platform:generateModDescriptor")?.outcome)
	}

	@Test
	fun `missing license identifies the required field`() {
		consumer.resolve("build.gradle.kts").writeText(
			"""plugins { id("gg.vigesco.neoforge") version "$version" }"""
		)
		val metadata = copyMetadata()
		metadata.writeText(metadata.readLines().filterNot { it.startsWith("license") }.joinToString("\n"))

		val failure = runner("help").buildAndFail()
		assertContains(failure.output, "vigesco.toml requires a non-empty string for mod.license")
	}

	@Test
	@Tag("minecraft")
	fun `published plugin builds a standalone NeoForge mod jar`() {
		consumer.resolve("build.gradle.kts").writeText(
			"""plugins { id("gg.vigesco.neoforge") version "$version" }"""
		)
		copyMetadata()
		File("examples/neoforge-mod/src").copyRecursively(consumer.resolve("src"))

		runner("build").build()

		JarFile(consumer.resolve("build/libs/fixture-0.1.0.jar")).use { jar ->
			val files = jar.entries().asSequence().filterNot { it.isDirectory }.map { it.name }.toList()
			assertEquals(
				listOf("META-INF/MANIFEST.MF", "META-INF/neoforge.mods.toml", "gg/vigesco/example/ExampleMod.class"),
				files.sorted()
			)
			val entry = jar.getJarEntry("META-INF/neoforge.mods.toml")
			val descriptor = jar.getInputStream(entry).use { Toml.parse(it) }
			assertFalse(descriptor.hasErrors(), descriptor.errors().toString())
			val dependencies = descriptor.getArray("dependencies.vigesco_example")!!
			assertEquals("[21.1.268,)", dependencies.getTable(0).getString("versionRange"))
			assertEquals("[1.21.1]", dependencies.getTable(1).getString("versionRange"))
		}
	}

	private fun copyMetadata() = File("examples/neoforge-mod/vigesco.toml")
		.copyTo(consumer.resolve("vigesco.toml"))

	private fun runner(vararg tasks: String) = GradleRunner.create()
		.withProjectDir(consumer)
		.withArguments(*tasks, "--configuration-cache")
}
