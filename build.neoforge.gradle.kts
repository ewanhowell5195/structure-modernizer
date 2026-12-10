import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
	id("net.neoforged.moddev") version "2.0.149"
	id("structure-modernizer.mod")
}

mod {
	resourceProperties.put("neoforge", sc.properties.getOrNull("mod.neoforge_min") ?: sc.properties["deps.neoforge"])
	resourceProperties.put("fml", if (sc.current.parsed >= "1.21") "4" else if (sc.current.parsed >= "1.20.5") "3" else "2")
}

neoForge {
	version = sc.properties["deps.neoforge"]

	sc.properties.getOrNull("deps.parchment")?.let { mappings ->
		parchment {
			minecraftVersion = sc.current.version
			mappingsVersion = mappings
		}
	}

	runs {
		register("server") {
			server()
			gameDirectory = file("run")
			programArgument("--nogui")
		}
		register("datagen") {
			if (sc.current.parsed >= "1.21.4") serverData() else data()
			gameDirectory = file("run/data")
			programArguments.addAll("--mod", sc.properties["mod.id"], "--server", "--output", mod.datagenOutput.get().asFile.absolutePath)
		}
	}

	mods {
		register(sc.properties["mod.id"]) {
			sourceSet(sourceSets.main.get())
		}
	}
}

if (sc.current.parsed < "1.20.5") tasks.processResources {
	inputs.property("modsToml", "mods.toml")
	rename("neoforge\\.mods\\.toml", "mods.toml")
}

tasks.named("createMinecraftArtifacts") {
	dependsOn("stonecutterGenerate")
	usesService(StonecutterTaskMutexService.create(gradle, name))
}
