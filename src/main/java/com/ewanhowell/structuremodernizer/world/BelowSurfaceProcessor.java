package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class BelowSurfaceProcessor extends ModProcessor {
  public static final MapCodec<BelowSurfaceProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Heightmap.Types.CODEC.fieldOf("heightmap").forGetter(p -> p.heightmap),
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    BlockState.CODEC.optionalFieldOf("otherwise").forGetter(p -> p.otherwise)
  ).apply(i, BelowSurfaceProcessor::new));

  private final Heightmap.Types heightmap;
  private final HolderSet<Block> blocks;
  private final Optional<BlockState> otherwise;

  public BelowSurfaceProcessor(Heightmap.Types heightmap, HolderSet<Block> blocks, Optional<BlockState> otherwise) {
    super(CODEC);
    this.heightmap = heightmap;
    this.blocks = blocks;
    this.otherwise = otherwise;
  }

  @Override
  protected StructureTemplate.StructureBlockInfo processBlock(Placement placement, StructureTemplate.StructureBlockInfo processedBlockInfo) {
    if (!processedBlockInfo.state().is(blocks)) return processedBlockInfo;
    BlockPos pos = processedBlockInfo.pos();
    if (pos.getY() + 1 < placement.level().getHeight(heightmap, pos.getX(), pos.getZ())) return processedBlockInfo;
    return otherwise.map(state -> new StructureTemplate.StructureBlockInfo(pos, state, null)).orElse(null);
  }
}
