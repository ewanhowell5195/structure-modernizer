package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;

public record SurroundingBiomes(HolderSet<Biome> biomes, int radius, Column chunkOffset) {
  public static final Codec<SurroundingBiomes> CODEC = RecordCodecBuilder.create(i -> i.group(
    Biome.LIST_CODEC.fieldOf("biomes").forGetter(SurroundingBiomes::biomes),
    Codec.intRange(0, 256).fieldOf("radius").forGetter(SurroundingBiomes::radius),
    Column.CODEC.optionalFieldOf("chunk_offset", Column.ZERO).forGetter(SurroundingBiomes::chunkOffset)
  ).apply(i, SurroundingBiomes::new));

  public static final MapCodec<Optional<SurroundingBiomes>> FIELD = CODEC.optionalFieldOf("surrounding_biomes");

  public static boolean allows(Optional<SurroundingBiomes> surrounding, Structure.GenerationContext context) {
    return surrounding.isEmpty() || surrounding.get().allows(context);
  }

  private boolean allows(Structure.GenerationContext context) {
    int x = context.chunkPos().getBlockX(chunkOffset.x());
    int z = context.chunkPos().getBlockZ(chunkOffset.z());
    //? if >=26.3 {
    for (Holder<Biome> biome : context.noiseBiomeResolver().getBiomesWithin(x, context.chunkGenerator().getSeaLevel(), z, radius)) {
    //?} else
    /*for (Holder<Biome> biome : context.biomeSource().getBiomesWithin(x, context.chunkGenerator().getSeaLevel(), z, radius, context.randomState().sampler())) {*/
      if (!biomes.contains(biome)) return false;
    }
    return true;
  }
}
