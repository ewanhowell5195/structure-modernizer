package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;

public class UpdateShapesProcessor extends ModProcessor {
  public static final MapCodec<UpdateShapesProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).optionalFieldOf("skip", HolderSet.empty()).forGetter(p -> p.skip)
  ).apply(i, UpdateShapesProcessor::new));

  private final HolderSet<Block> skip;

  public UpdateShapesProcessor(HolderSet<Block> skip) {
    super(CODEC);
    this.skip = skip;
  }

  public boolean skips(BlockState state) {
    return state.is(skip);
  }

  public static UpdateShapesProcessor in(StructurePlaceSettings settings) {
    for (StructureProcessor processor : settings.getProcessors()) if (processor instanceof UpdateShapesProcessor updateShapes) return updateShapes;
    return null;
  }
}
