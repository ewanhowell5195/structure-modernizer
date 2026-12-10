import com.ewanhowell.structuremodernizer.gradle.TestWorlds

plugins {
	id("dev.kikugie.loom-back-compat")
	id("structure-modernizer.mod")
}

mod {
	resourceProperties.put("loader", sc.properties["deps.fabric_loader"])
	resourceProperties.put("fabric_api", if (sc.current.parsed < "1.19.3") "fabric" else "fabric-api")
	resourceProperties.put("fabric_mixins", (if (sc.current.parsed < "26.3") "\"ChestBlockMixin\", \"StructureTemplateMixin\"" else "\"ChestBlockMixin\"") + (if (sc.current.parsed < "1.19.3") ", \"FabricModsPackMixin\", \"GroupResourcePackAccessor\"" else ""))
}

val harness = sourceSets.create("harness") {
	compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
	runtimeClasspath += sourceSets.main.get().runtimeClasspath + sourceSets.main.get().output
}

loom {
	mods {
		register(sc.properties["mod.id"]) {
			sourceSet(sourceSets.main.get())
		}
		register("${sc.properties["mod.id"]}_harness") {
			sourceSet(harness)
		}
	}
	runs {
		register("harness") {
			server()
			source(harness)
			runDir("run/harness")
			vmArg("-Xmx6G")
			ideConfigGenerated(false)
		}
	}
}

TestWorlds.register(project, tasks.named<JavaExec>("runHarness"))

fabricApi {
	configureDataGeneration {
		client = false
		outputDirectory.fileProvider(mod.datagenOutput.map { it.asFile })
		addToResources = false
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${sc.current.version}")
	loomx.applyMojangMappings()
	modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
	modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
}
