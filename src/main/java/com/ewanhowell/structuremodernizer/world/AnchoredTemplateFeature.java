package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.mixin.StructureTemplateAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
//? if >=26.3 {
import net.minecraft.world.level.chunk.ChunkGenerator;
//?} else {
/*import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
*///?}

//? if >=26.3 {
public record AnchoredTemplateFeature(Config config) implements Feature {
  public static final MapCodec<AnchoredTemplateFeature> CODEC = Config.CODEC.xmap(AnchoredTemplateFeature::new, AnchoredTemplateFeature::config);

  @Override
  public MapCodec<AnchoredTemplateFeature> codec() {
    return CODEC;
  }

  @Override
  public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
    return place(level, random, origin, config, config.exit(), config.exact());
  }

  public record Config(BlockPos anchor, List<Layer> layers, Optional<BlockPos> exit, boolean exact) {
//?} else {
/*public class AnchoredTemplateFeature extends Feature<AnchoredTemplateFeature.Config> {
  public AnchoredTemplateFeature(Codec<Config> codec) {
    super(codec);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    Config config = context.config();
    return place(context.level(), context.random(), context.origin(), config, config.exit(), config.exact());
  }

  public record Config(BlockPos anchor, List<Layer> layers, Optional<BlockPos> exit, boolean exact) implements FeatureConfiguration {
*///?}
    public static final MapCodec<Config> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      BlockPos.CODEC.fieldOf("anchor").forGetter(Config::anchor),
      Compat.listOf(Layer.CODEC, 1, Integer.MAX_VALUE).fieldOf("layers").forGetter(Config::layers),
      BlockPos.CODEC.optionalFieldOf("exit").forGetter(Config::exit),
      Codec.BOOL.optionalFieldOf("exact", false).forGetter(Config::exact)
    ).apply(i, Config::new));
  }

  public record Layer(Identifier template, HolderSet<Block> dropReplaced) {
    public static final Codec<Layer> CODEC = RecordCodecBuilder.create(i -> i.group(
      Identifier.CODEC.fieldOf("template").forGetter(Layer::template),
      RegistryCodecs.holderSet(Registries.BLOCK).optionalFieldOf("drop_replaced", HolderSet.empty()).forGetter(Layer::dropReplaced)
    ).apply(i, Layer::new));
  }

  public static boolean placeConfigured(WorldGenLevel level, Identifier id, RandomSource random, BlockPos origin) {
    return configured(level, id).map(config -> place(level, random, origin, config, config.exit(), config.exact())).orElse(false);
  }

  public static boolean placeConfigured(WorldGenLevel level, Identifier id, RandomSource random, BlockPos origin, Optional<BlockPos> exit, boolean exact) {
    return configured(level, id).map(config -> place(level, random, origin, config, exit, exact)).orElse(false);
  }

  private static Optional<Config> configured(WorldGenLevel level, Identifier id) {
    //? if >=26.3 {
    return level.registryAccess().lookupOrThrow(Registries.FEATURE).getOptional(id).filter(AnchoredTemplateFeature.class::isInstance).map(feature -> ((AnchoredTemplateFeature) feature).config());
    //?} else
    /*return level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOptional(id).map(feature -> feature.config()).filter(Config.class::isInstance).map(Config.class::cast);*/
  }

  private static boolean place(WorldGenLevel level, RandomSource random, BlockPos origin, Config config, Optional<BlockPos> exit, boolean exact) {
    BlockPos corner = origin.subtract(config.anchor());
    StructurePlaceSettings settings = new StructurePlaceSettings().setKnownShape(true).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
    for (Layer layer : config.layers()) {
      StructureTemplate template = level.getLevel().getServer().getStructureTemplateManager().get(layer.template()).orElseThrow(() -> new IllegalStateException("missing template " + layer.template()));
      List<StructureTemplate.StructureBlockInfo> blocks = ((StructureTemplateAccessor) template).getPalettes().get(0).blocks();
      for (StructureTemplate.StructureBlockInfo info : blocks) {
        BlockPos pos = corner.offset(info.pos());
        if (info.state().is(layer.dropReplaced()) && !level.getBlockState(pos).is(info.state().getBlock())) level.destroyBlock(pos, true);
      }
      template.placeInWorld(level, corner, corner, settings, random, Block.UPDATE_ALL);
      if (exit.isEmpty()) continue;
      for (StructureTemplate.StructureBlockInfo info : blocks) if (info.state().is(Blocks.END_GATEWAY) && level.getBlockEntity(corner.offset(info.pos())) instanceof TheEndGatewayBlockEntity gateway) gateway.setExitPosition(exit.get(), exact);
    }
    return true;
  }
}
