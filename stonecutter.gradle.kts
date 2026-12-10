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
		disable(current.parsed >= "26.3", "**/StructureTemplateMixin.java", "**/AttachEntitiesProcessor.java", "**/OffsetPlacement.java", "**/OverlayFeature.java", "**/RandomlySelectedPlacement.java", "**/world/TemplateFeature.java", "**/DesertWell.java")
	}

	replacements {
		string(current.parsed < "1.21.3") {
			replace("registryAccess().lookupOrThrow(", "registryAccess().registryOrThrow(")
			replace("EntitySpawnReason", "MobSpawnType")
			replace("StructureTemplate.JigsawBlockInfo", "net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo")
			replace(".getUnitVec3i()", ".getNormal()")
		}
		string(current.parsed < "1.21.4") {
			replace("MetadataSectionType", "MetadataSectionSerializer")
		}
		string(current.parsed < "1.21.11") {
			replace("Identifier", "ResourceLocation")
			replace(".identifier()", ".location()")
			replace("import net.minecraft.util.Util;", "import net.minecraft.Util;")
		}
		string(current.parsed < "26.1") {
			replace("IntProviders.codec(", "IntProvider.codec(")
		}
		regex(current.parsed < "26.1") {
			replace("\\bEndSpikeFeature\\b", "SpikeFeature", "\\bSpikeFeature\\b", "EndSpikeFeature")
			replace("\\bEndSpikeConfiguration\\b", "SpikeConfiguration", "\\bSpikeConfiguration\\b", "EndSpikeConfiguration")
		}
		string(current.parsed < "26.2") {
			replace("markPosForPostProcessing(", "markPosForPostprocessing(")
			replace("EntityTypes.END_CRYSTAL", "EntityType.END_CRYSTAL")
			replace("EntityTypes.ZOMBIE", "EntityType.ZOMBIE")
			replace("import net.fabricmc.fabric.api.resource.v1.pack.ModPackResources;", "import net.fabricmc.fabric.api.resource.ModResourcePack;")
			replace("instanceof ModPackResources", "instanceof ModResourcePack")
		}
		string(current.parsed < "26.3") {
			replace("import net.minecraft.core.registries.codec.RegistryCodecs;", "import net.minecraft.core.RegistryCodecs;")
			replace("RegistryCodecs.holderSet(", "RegistryCodecs.homogeneousList(")
			replace("\"worldgen/feature/\"", "\"worldgen/configured_feature/\"")
			replace("getServer().getStructureTemplateManager()", "getServer().getStructureManager()")
		}
		string(current.parsed < "26.4") {
			replace("import net.minecraft.world.level.levelgen.NoiseColumn;", "import net.minecraft.world.level.NoiseColumn;")
			replace(".noiseBiomeResolver()", ".biomeResolver()")
			replace("HolderGetter<StructureTemplatePool>", "Registry<StructureTemplatePool>")
		}
	}
}
