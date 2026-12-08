package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

public class PostProcessProcessor extends ModProcessor {
  public static final MapCodec<PostProcessProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).optionalFieldOf("update_shapes").forGetter(p -> p.updateShapes),
    BlockTicks.CODEC.optionalFieldOf("block_ticks").forGetter(p -> p.blockTicks),
    FluidTicks.CODEC.optionalFieldOf("fluid_ticks").forGetter(p -> p.fluidTicks)
  ).apply(i, PostProcessProcessor::new));

  private final Optional<HolderSet<Block>> updateShapes;
  private final Optional<BlockTicks> blockTicks;
  private final Optional<FluidTicks> fluidTicks;

  public PostProcessProcessor(Optional<HolderSet<Block>> updateShapes, Optional<BlockTicks> blockTicks, Optional<FluidTicks> fluidTicks) {
    super(CODEC);
    this.updateShapes = updateShapes;
    this.blockTicks = blockTicks;
    this.fluidTicks = fluidTicks;
  }

  public record BlockTicks(HolderSet<Block> blocks, int delay) {
    public static final Codec<BlockTicks> CODEC = RecordCodecBuilder.create(i -> i.group(
      RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(BlockTicks::blocks),
      Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("delay", 0).forGetter(BlockTicks::delay)
    ).apply(i, BlockTicks::new));
  }

  public record FluidTicks(HolderSet<Fluid> fluids) {
    public static final Codec<FluidTicks> CODEC = RegistryCodecs.holderSet(Registries.FLUID).fieldOf("fluids").xmap(FluidTicks::new, FluidTicks::fluids).codec();
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    BoundingBox box = settings.getBoundingBox();
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) {
      if (box != null && !box.isInside(info.pos())) continue;
      FluidState fluid = info.state().getFluidState();
      if (fluidTicks.isPresent() && fluidTicks.get().fluids().contains(fluid.getType().builtInRegistryHolder())) level.scheduleTick(info.pos(), fluid.getType(), 0);
      if (updateShapes.isPresent() && info.state().is(updateShapes.get())) level.getChunk(info.pos()).markPosForPostProcessing(info.pos());
      if (blockTicks.isPresent() && info.state().is(blockTicks.get().blocks())) level.scheduleTick(info.pos(), info.state().getBlock(), blockTicks.get().delay());
    }
    return processedBlockInfoList;
  }
}
