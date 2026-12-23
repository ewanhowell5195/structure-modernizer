pluginManagement {
	repositories {
		mavenCentral()
		gradlePluginPortal()
		maven("https://maven.fabricmc.net/") { name = "Fabric" }
		maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
		maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
	}
}

plugins {
	id("dev.kikugie.stonecutter") version "0.10.1"
	id("dev.kikugie.loom-back-compat") version "0.4.3"
	id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

fun before(version: String, other: String): Boolean {
	val a = version.split(".").map(String::toInt)
	val b = other.split(".").map(String::toInt)
	return ((0 until maxOf(a.size, b.size)).map { a.getOrElse(it) { 0 } - b.getOrElse(it) { 0 } }.firstOrNull { it != 0 } ?: 0) < 0
}

stonecutter {
	create(rootProject) {
		val node = Regex("""\[(\w+)\."([^"]+)"]""")
		val table = Regex("""\[(\w+|"[^"]+")]""")
		for (line in settingsDir.resolve("stonecutter.properties.toml").readLines().map { it.trim() }.filter { it.startsWith("[") }) {
			val match = node.matchEntire(line)
			if (match != null) {
				val (loader, version) = match.destructured
				val script = if (loader == "neoforge" && before(version, "1.20.4")) "neogradle" else loader
				version("$version-$loader", version).buildscript("build.$script.gradle.kts")
			} else if (!table.matches(line)) {
				throw GradleException("stonecutter.properties.toml table $line is not [<loader>], [\"<minecraft>\"] or [<loader>.\"<minecraft>\"]")
			}
		}
		vcsVersion = "26.4.1-fabric"
	}
}

rootProject.name = "structure-modernizer"
