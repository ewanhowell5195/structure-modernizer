package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.EndFeatures;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
//? if >=26.3 {
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;
//?} else {
/*import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
*///?}

//? if >=26.3 {
public record EndSpikesFeature(Config config) implements Feature {
  public static final MapCodec<EndSpikesFeature> CODEC = Config.CODEC.xmap(EndSpikesFeature::new, EndSpikesFeature::config);

  @Override
  public MapCodec<EndSpikesFeature> codec() {
    return CODEC;
  }

  @Override
  public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
    return placeAll(level, random, origin, EndSpikeFeature.getSpikesForLevel(level), config);
  }

  public record Config(List<Identifier> pillars, boolean crystalInvulnerable, Optional<BlockPos> crystalBeamTarget) {
//?} else {
/*public class EndSpikesFeature extends Feature<EndSpikesFeature.Config> {
  public EndSpikesFeature(Codec<Config> codec) {
    super(codec);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    return placeAll(context.level(), context.random(), context.origin(), SpikeFeature.getSpikesForLevel(context.level()), context.config());
  }

  public record Config(List<Identifier> pillars, boolean crystalInvulnerable, Optional<BlockPos> crystalBeamTarget) implements FeatureConfiguration {
*///?}
    public static final MapCodec<Config> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Identifier.CODEC.listOf(SIZES, SIZES).fieldOf("pillars").forGetter(Config::pillars),
      Codec.BOOL.optionalFieldOf("crystal_invulnerable", false).forGetter(Config::crystalInvulnerable),
      BlockPos.CODEC.optionalFieldOf("crystal_beam_target").forGetter(Config::crystalBeamTarget)
    ).apply(i, Config::new));
  }

  private static final int SIZES = 10;

  public static Optional<Config> configured(WorldGenLevel level) {
    //? if >=26.3 {
    return level.registryAccess().lookupOrThrow(Registries.FEATURE).getOptional(EndFeatures.END_SPIKE).filter(EndSpikesFeature.class::isInstance).map(feature -> ((EndSpikesFeature) feature).config());
    //?} else
    /*return level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOptional(EndFeatures.END_SPIKE).map(feature -> feature.config()).filter(Config.class::isInstance).map(Config.class::cast);*/
  }

  //? if >=26.3 {
  public static boolean fits(List<EndSpikeFeature.EndSpike> spikes) {
  //?} else
  /*public static boolean fits(List<SpikeFeature.EndSpike> spikes) {*/
    return spikes.stream().allMatch(spike -> {
      int size = (spike.getHeight() - 76) / 3;
      return spike.getHeight() >= 76 && size < SIZES && size * 3 + 76 == spike.getHeight() && spike.getRadius() == 2 + size / 3 && spike.isGuarded() == (size == 1 || size == 2);
    });
  }

  //? if >=26.3 {
  public static boolean placeAll(WorldGenLevel level, RandomSource random, BlockPos origin, List<EndSpikeFeature.EndSpike> spikes, Config config) {
  //?} else
  /*public static boolean placeAll(WorldGenLevel level, RandomSource random, BlockPos origin, List<SpikeFeature.EndSpike> spikes, Config config) {*/
    if (!fits(spikes)) throw new IllegalStateException("end spikes outside vanilla's ten sizes: " + spikes.stream().map(spike -> spike.getRadius() + "/" + spike.getHeight() + "/" + spike.isGuarded()).toList());
    //? if >=26.3 {
    for (EndSpikeFeature.EndSpike spike : spikes) {
    //?} else
    /*for (SpikeFeature.EndSpike spike : spikes) {*/
      if (!spike.isCenterWithinChunk(origin)) continue;
      Identifier id = config.pillars().get((spike.getHeight() - 76) / 3);
      StructureTemplate template = level.getLevel().getServer().getStructureTemplateManager().get(id).orElseThrow(() -> new IllegalStateException("missing end spike template " + id));
      BlockPos corner = new BlockPos(spike.getCenterX() - spike.getRadius(), spike.getHeight() + 11 - template.getSize().getY(), spike.getCenterZ() - spike.getRadius());
      template.placeInWorld(level, corner, corner, new StructurePlaceSettings().setKnownShape(true).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING), random, Block.UPDATE_ALL);
      //? if >=26.3 {
      EndCrystal crystal = EntityTypes.END_CRYSTAL.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
      //?} else
      /*EndCrystal crystal = EntityType.END_CRYSTAL.create(level.getLevel());*/
      if (crystal == null) continue;
      crystal.setBeamTarget(config.crystalBeamTarget().orElse(null));
      //? if >=26.3 {
      crystal.setPermanentlyInvulnerable(config.crystalInvulnerable());
      crystal.snapTo(spike.getCenterX() + 0.5, spike.getHeight() + 1, spike.getCenterZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
      //?} else {
      /*crystal.setInvulnerable(config.crystalInvulnerable());
      crystal.moveTo(spike.getCenterX() + 0.5, spike.getHeight() + 1, spike.getCenterZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
      *///?}
      level.addFreshEntity(crystal);
      BlockPos pos = crystal.blockPosition();
      level.setBlock(pos.below(), Blocks.BEDROCK.defaultBlockState(), Block.UPDATE_ALL);
      level.setBlock(pos, FireBlock.getState(level, pos), Block.UPDATE_ALL);
    }
    return true;
  }
}
