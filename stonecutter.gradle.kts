stonecutter active "26.4-fabric"

stonecutter parameters {
	val (version, loader) = current.project.split('-', limit = 2)

	properties {
		tags(version, loader)
	}

	constants {
		match(loader, "fabric", "neoforge")
	}

	files {
		disable(current.parsed >= "26.3", "**/StructureTemplateMixin.java")
	}

	replacements {
		string(current.parsed < "1.21.11") {
			replace("Identifier", "ResourceLocation")
			replace(".identifier()", ".location()")
		}
		string(current.parsed < "26.3") {
			replace("import net.minecraft.core.registries.codec.RegistryCodecs;", "import net.minecraft.core.RegistryCodecs;")
			replace("RegistryCodecs.holderSet(", "RegistryCodecs.homogeneousList(")
			replace("registryAccess().lookupOrThrow(", "registryAccess().registryOrThrow(")
			replace("getServer().getStructureTemplateManager()", "getServer().getStructureManager()")
			replace("markPosForPostProcessing(", "markPosForPostprocessing(")
			replace("import net.minecraft.util.Util;", "import net.minecraft.Util;")
			replace("EntitySpawnReason", "MobSpawnType")
			replace("StructureTemplate.JigsawBlockInfo", "net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo")
			replace("MetadataSectionType", "MetadataSectionSerializer")
			replace("import net.fabricmc.fabric.api.resource.v1.pack.ModPackResources;", "import net.fabricmc.fabric.api.resource.ModResourcePack;")
			replace("instanceof ModPackResources", "instanceof ModResourcePack")
			replace("\"worldgen/feature/\"", "\"worldgen/configured_feature/\"")
		}
		string(current.parsed < "26.4") {
			replace("import net.minecraft.world.level.levelgen.NoiseColumn;", "import net.minecraft.world.level.NoiseColumn;")
			replace(".noiseBiomeResolver()", ".biomeResolver()")
			replace("HolderGetter<StructureTemplatePool>", "Registry<StructureTemplatePool>")
		}
	}
}
