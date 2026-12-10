import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
	id("net.neoforged.moddev.legacyforge") version "2.0.149"
	id("structure-modernizer.mod")
}

val refmap = "${sc.properties["mod.id"]}.refmap.json"

mod {
	resourceProperties.put("forge", sc.properties.getOrNull("mod.forge_min") ?: sc.properties["deps.forge"])
	resourceProperties.put("forge_major", sc.properties["deps.forge"].substringBefore('.'))
}

legacyForge {
	version = "${sc.current.version}-${sc.properties["deps.forge"]}"

	parchment {
		minecraftVersion = sc.current.version
		mappingsVersion = sc.properties["deps.parchment"]
	}

	runs {
		register("server") {
			server()
			gameDirectory = file("run")
			programArgument("--nogui")
		}
		register("datagen") {
			data()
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

mixin {
	add(sourceSets.main.get(), refmap)
	config("${sc.properties["mod.id"]}.mixins.json")
}

dependencies {
	annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
	compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:0.5.5")!!)
	implementation(jarJar("io.github.llamalad7:mixinextras-forge:0.5.5")!!)
}

tasks.jar {
	manifest.attributes("MixinConfigs" to "${sc.properties["mod.id"]}.mixins.json")
}

tasks.processResources {
	val refmapEntry = "\"minVersion\": \"0.8\",\n\t\"refmap\": \"$refmap\","
	inputs.property("refmap", refmap)
	filesMatching("${sc.properties["mod.id"]}.mixins.json") {
		filter { it.replace("\"minVersion\": \"0.8\",", refmapEntry) }
	}
	from(resources.text.fromString("""{"pack":{"description":"${sc.properties["mod.id"]}","pack_format":15}}""")) {
		rename { "pack.mcmeta" }
	}
}

tasks.withType<JavaExec>().matching { it.name == "runServer" || it.name == "runDatagen" }.configureEach {
	javaLauncher = javaToolchains.launcherFor { languageVersion = tasks.compileJava.flatMap { it.options.release }.map { JavaLanguageVersion.of(it) } }
}

tasks.named("createMinecraftArtifacts") {
	dependsOn("stonecutterGenerate")
	usesService(StonecutterTaskMutexService.create(gradle, name))
}
