package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class FirstBelowTerrainProcessor extends ModProcessor {
  public static final MapCodec<FirstBelowTerrainProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    Compat.validate(BlockPos.CODEC, FirstBelowTerrainProcessor::validateStep).fieldOf("step").forGetter(p -> p.step),
    Heightmap.Types.CODEC.fieldOf("heightmap").forGetter(p -> p.heightmap),
    BlockState.CODEC.optionalFieldOf("otherwise").forGetter(p -> p.otherwise)
  ).apply(i, FirstBelowTerrainProcessor::new));

  private final HolderSet<Block> blocks;
  private final BlockPos step;
  private final Heightmap.Types heightmap;
  private final Optional<BlockState> otherwise;

  public FirstBelowTerrainProcessor(HolderSet<Block> blocks, BlockPos step, Heightmap.Types heightmap, Optional<BlockState> otherwise) {
    super(CODEC);
    this.blocks = blocks;
    this.step = step;
    this.heightmap = heightmap;
    this.otherwise = otherwise;
  }

  private static DataResult<BlockPos> validateStep(BlockPos step) {
    if (step.getX() < 0 || step.getY() < 0 || step.getZ() < 0) return DataResult.error(() -> "step must not be negative: " + step);
    if (step.equals(BlockPos.ZERO)) return DataResult.error(() -> "step must not be [0, 0, 0]");
    return DataResult.success(step);
  }

  @Override
  protected StructureTemplate.StructureBlockInfo processBlock(Placement placement, StructureTemplate.StructureBlockInfo processedBlockInfo) {
    if (!processedBlockInfo.state().is(blocks)) return processedBlockInfo;
    ServerLevel serverLevel = ((ServerLevelAccessor) placement.level()).getLevel();
    for (BlockPos earlier = placement.templateRelativePos().subtract(step); earlier.getX() >= 0 && earlier.getY() >= 0 && earlier.getZ() >= 0; earlier = earlier.subtract(step)) {
      BlockPos pos = StructureTemplate.calculateRelativePosition(placement.settings(), earlier).offset(placement.targetPosition());
      int terrain = serverLevel.getChunkSource().getGenerator().getFirstFreeHeight(pos.getX(), pos.getZ(), heightmap, serverLevel, serverLevel.getChunkSource().randomState());
      if (pos.getY() + 1 < terrain) return otherwise.map(state -> new StructureTemplate.StructureBlockInfo(processedBlockInfo.pos(), state, null)).orElse(null);
    }
    return processedBlockInfo;
  }
}
