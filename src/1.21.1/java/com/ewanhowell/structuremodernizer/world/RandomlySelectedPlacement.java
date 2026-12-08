package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

public class RandomlySelectedPlacement extends PlacementModifier {
  public static final MapCodec<RandomlySelectedPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    ExtraCodecs.nonEmptyList(PlacementModifier.CODEC.listOf()).fieldOf("placements").forGetter(p -> p.placements)
  ).apply(i, RandomlySelectedPlacement::new));

  private final List<PlacementModifier> placements;

  public RandomlySelectedPlacement(List<PlacementModifier> placements) {
    this.placements = placements;
  }

  @Override
  public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
    return Util.getRandom(placements, random).getPositions(context, random, pos);
  }

  @Override
  public PlacementModifierType<?> type() {
    return ModFeatures.RANDOMLY_SELECTED.get();
  }
}
