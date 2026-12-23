stonecutter active "26.4.1-fabric"

stonecutter parameters {
	val (version, loader) = current.project.split('-', limit = 2)

	properties {
		tags(version, loader)
	}

	constants {
		match(loader, "fabric", "neoforge", "forge")
	}

	files {
		disable(current.parsed >= "26.3", "**/StructureTemplateMixin.java", "**/AttachEntitiesProcessor.java", "**/OffsetPlacement.java", "**/OverlayFeature.java", "**/RandomlySelectedPlacement.java", "**/world/TemplateFeature.java", "**/DesertWell.java")
		disable(current.parsed >= "1.21", "**/world/LiquidSettings.java")
		disable(current.parsed >= "1.20.3", "**/world/PoolAliasLookup.java")
		disable(current.parsed >= "1.20", "**/StructureTemplateFinalizeMixin.java", "**/RuleProcessorMixin.java")
		disable(current.parsed >= "1.19.3", "**/registries/Registries.java", "**/registries/BuiltInRegistries.java", "**/HidingModResourcePack.java", "**/FabricModsPackMixin.java", "**/GroupResourcePackAccessor.java")
	}

	replacements {
		string(current.parsed < "1.19.3") {
			replace("import net.minecraft.core.registries.", "import com.ewanhowell.structuremodernizer.registries.")
			replace("HolderLookup.Provider registries", "Object registries")
			replace("array.asList().stream()", "java.util.stream.StreamSupport.stream(array.spliterator(), false)")
		}
		string(current.parsed < "1.19.4") {
			replace("DataResult.error(() -> ", "DataResult.error(")
		}
		string(current.parsed < "1.20") {
			replace(".liquid()", ".getMaterial().isLiquid()")
			replace(".isSolid()", ".getMaterial().isSolid()")
			replace("processor.finalizeProcessing(", "ModProcessor.finalizeProcessing(processor, ")
			replace("StructureTemplate.StructureBlockInfo::pos, StructureTemplate.StructureBlockInfo::state", "block -> block.pos, block -> block.state")
		}
		regex(current.parsed < "1.20") {
			replace("(\\b(?:info|processedBlockInfo|originalBlockInfo|jigsaw)|processedBlockInfoList\\.get\\(\\w+\\))\\.(pos|state|nbt)\\(\\)", "\$1.\$2", "(\\b(?:info|processedBlockInfo|originalBlockInfo|jigsaw)|processedBlockInfoList\\.get\\(\\w+\\))\\.(pos|state|nbt)\\b(?![(\\w])", "\$1.\$2()")
		}
		string(current.parsed < "1.20.3") {
			replace("NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap())", "NbtIo.readCompressed(in)")
			replace("Util.shuffle(", "com.ewanhowell.structuremodernizer.Compat.shuffle(")
			replace("import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;", "import com.ewanhowell.structuremodernizer.world.PoolAliasLookup;")
		}
		string(current.parsed < "1.20.5") {
			replace("type -> type.codec);", "type -> type.codec.codec());")
			replace("StructureProcessorType<P>) () -> codec);", "StructureProcessorType<P>) () -> codec.codec());")
			replace("filter(type -> type.codec() == codec())", "filter(type -> type.codec() instanceof MapCodec.MapCodecCodec<?> wrapped && wrapped.codec() == codec())")
			replace("HolderSet.empty()", "HolderSet.direct()")
			replace("ResourceKey<LootTable>", "net.minecraft.resources.ResourceLocation")
			replace("block.getRegisteredName()", "block.unwrapKey().map(key -> key.location().toString()).orElse(\"[unregistered]\")")
			replace("context.registryAccess().createSerializationContext(NbtOps.INSTANCE)", "net.minecraft.resources.RegistryOps.create(NbtOps.INSTANCE, context.registryAccess())")
			replace(".STRUCTURE, null);", ".STRUCTURE, null, null);")
			replace("WeightedEntry.Wrapper::data", "WeightedEntry.Wrapper::getData")
			replace("WeightedEntry.Wrapper::weight", "WeightedEntry.Wrapper::getWeight")
			replace(".apply(i, WeightedEntry.Wrapper::new));", ".apply(i, (data, weight) -> WeightedEntry.wrap(data, weight.asInt())));")
			replace("entry.data().value().list()", "entry.getData().value().list()")
			replace("pick from\")).data()", "pick from\")).getData()")
			replace("import net.minecraft.world.level.chunk.status.ChunkStatus;", "import net.minecraft.world.level.chunk.ChunkStatus;")
			replace("be.saveWithoutMetadata(registries)", "be.saveWithoutMetadata()")
			replace("getBlockEntityNbtForSaving(BlockPos pos, HolderLookup.Provider registries)", "getBlockEntityNbtForSaving(BlockPos pos)")
			replace("import net.neoforged.neoforge.common.MonsterRoomHooks;", "import net.neoforged.neoforge.common.DungeonHooks;")
			replace("MonsterRoomHooks.class.getDeclaredField(\"monsterRoomMobs\")", "DungeonHooks.class.getDeclaredField(\"dungeonMobs\")")
			replace("target.className()", "target.getClassName()")
		}
		regex(current.parsed < "1.20.5") {
			replace("\\(\\) -> \\(\\) -> (\\w+)\\.CODEC\\)", "() -> () -> \$1.CODEC.codec())", "\\(\\) -> \\(\\) -> (\\w+)\\.CODEC\\.codec\\(\\)\\)", "() -> () -> \$1.CODEC)")
		}
		string(current.parsed < "1.21") {
			replace("import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;", "import com.ewanhowell.structuremodernizer.world.LiquidSettings;")
			replace("public ChunkStatus getPersistedStatus()", "public ChunkStatus getStatus()")
			replace(".setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)", ".setKeepLiquids(false)")
			replace(".setLiquidSettings(config.liquidSettings())", ".setKeepLiquids(config.liquidSettings() == LiquidSettings.APPLY_WATERLOGGING)")
			replace("overrideLiquidSettingsCodec(),", "LiquidSettings.CODEC.optionalFieldOf(\"override_liquid_settings\").forGetter(e -> Optional.empty()),")
			replace("super(template, processors, projection, overrideLiquidSettings);", "super(template, processors, projection);")
			replace("new FileToIdConverter(\"structure\", \".nbt\")", "new FileToIdConverter(\"structures\", \".nbt\")")
			replace("List.of(\"worldgen\", \"structure\")", "List.of(\"worldgen\", \"structures\")")
			replace("\"structure/\" + templates", "\"structures/\" + templates")
		}
		regex(current.parsed < "1.21") {
			replace("\\b(?:Identifier|ResourceLocation)\\.(?:withDefaultNamespace|fromNamespaceAndPath|parse)\\(", "new ResourceLocation(", "\\bnew ResourceLocation\\(", "Identifier.parse(")
			replace("\\b(?:Identifier|ResourceLocation)::(?:withDefaultNamespace|parse)\\b", "ResourceLocation::new", "\\bResourceLocation::new\\b", "Identifier::parse")
		}
		string(current.parsed < "1.21.2") {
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
