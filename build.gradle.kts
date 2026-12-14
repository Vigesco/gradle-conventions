plugins {
	`kotlin-dsl`
	`maven-publish`
}

group = "gg.vigesco"
version = providers.gradleProperty("releaseVersion").getOrElse("0.1.0-SNAPSHOT")

repositories {
	mavenCentral()
	gradlePluginPortal()
}

kotlin {
	jvmToolchain(21)
}

dependencies {
	implementation("net.neoforged:moddev-gradle:2.0.150")
	implementation("org.tomlj:tomlj:1.1.1")
	testImplementation(platform("org.junit:junit-bom:5.12.2"))
	testImplementation(kotlin("test-junit5"))
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

gradlePlugin {
	plugins {
		create("vigescoJava") {
			id = "gg.vigesco.java"
			implementationClass = "gg.vigesco.gradle.VigescoJavaPlugin"
		}
		create("vigescoNeoForge") {
			id = "gg.vigesco.neoforge"
			implementationClass = "gg.vigesco.gradle.VigescoNeoForgePlugin"
		}
	}
}

publishing {
	repositories {
		maven {
			name = "staging"
			url = uri(layout.buildDirectory.dir("staging"))
		}
	}
}

tasks.test {
	val minecraftTests = providers.gradleProperty("minecraftTests").isPresent
	useJUnitPlatform {
		if (!minecraftTests) excludeTags("minecraft")
	}
	if (minecraftTests) inputs.dir("examples/neoforge-mod/src")
	dependsOn("publishAllPublicationsToStagingRepository")
	inputs.dir(layout.buildDirectory.dir("staging"))
	inputs.file("examples/neoforge-mod/vigesco.toml")
	systemProperty("conventionsVersion", project.version.toString())
}
