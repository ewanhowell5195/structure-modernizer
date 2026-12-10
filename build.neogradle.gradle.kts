plugins {
	id("net.neoforged.gradle.userdev") version "7.1.39"
	id("structure-modernizer.mod")
}

mod {
	resourceProperties.put("neoforge", sc.properties.getOrNull("mod.neoforge_min") ?: sc.properties["deps.neoforge"])
	resourceProperties.put("fml", "1")
}

tasks.processResources {
	inputs.property("fml1ModsToml", true)
	rename("neoforge\\.mods\\.toml", "mods.toml")
	filesMatching("META-INF/neoforge.mods.toml") {
		filter { it.replace("type = \"required\"", "mandatory = true") }
	}
	from(resources.text.fromString("""{"pack":{"description":"${sc.properties["mod.id"]}","pack_format":18}}""")) {
		rename { "pack.mcmeta" }
	}
}

runs {
	register("server") {
		runType("server")
		workingDirectory(file("run"))
		programArguments("--nogui")
		modSource(sourceSets.main.get())
	}
	register("datagen") {
		runType("data")
		workingDirectory(file("run/data"))
		programArguments.addAll(provider { listOf("--mod", sc.properties["mod.id"], "--server", "--output", mod.datagenOutput.get().asFile.absolutePath) })
		modSource(sourceSets.main.get())
	}
}

dependencies {
	implementation("net.neoforged:neoforge:${sc.properties["deps.neoforge"]}")
}
