package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

public class TemperatureProcessor extends DelegatingProcessor {
  public static final MapCodec<TemperatureProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    StructureProcessorType.SINGLE_CODEC.listOf().optionalFieldOf("cold", List.of()).forGetter(p -> p.cold),
    StructureProcessorType.SINGLE_CODEC.listOf().optionalFieldOf("warm", List.of()).forGetter(p -> p.warm)
  ).apply(i, TemperatureProcessor::new));

  private final List<StructureProcessor> cold;
  private final List<StructureProcessor> warm;

  public TemperatureProcessor(List<StructureProcessor> cold, List<StructureProcessor> warm) {
    super(CODEC);
    this.cold = cold;
    this.warm = warm;
  }

  @Override
  protected List<StructureProcessor> select(LevelReader level, BlockPos position) {
    //? if >=26.4 {
    Biome biome = level.getBiome(position).value();
    //?} else
    /*Biome biome = level.getNoiseBiome(QuartPos.fromBlock(position.getX()), QuartPos.fromBlock(position.getY()), QuartPos.fromBlock(position.getZ())).value();*/
    //? if >=1.21.10 {
    return biome.coldEnoughToSnow(position, level.getSeaLevel()) ? cold : warm;
    //?} else {
    /*return biome.coldEnoughToSnow(position) ? cold : warm;
    *///?}
  }

  @Override
  protected List<StructureProcessor> allProcessors() {
    return Stream.concat(cold.stream(), warm.stream()).toList();
  }
}
