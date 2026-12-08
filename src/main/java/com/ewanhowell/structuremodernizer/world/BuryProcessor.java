package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class BuryProcessor extends ModProcessor {
  public static final MapCodec<BuryProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    BlockState.CODEC.fieldOf("otherwise").forGetter(p -> p.otherwise),
    //? if >=26.3 {
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("open").forGetter(p -> p.open)
    //?} else {
    /*BlockState.CODEC.listOf().fieldOf("open").forGetter(p -> p.open)
    *///?}
  ).apply(i, BuryProcessor::new));

  private final HolderSet<Block> blocks;
  private final BlockState otherwise;
  //? if >=26.3 {
  private final HolderSet<Block> open;

  public BuryProcessor(HolderSet<Block> blocks, BlockState otherwise, HolderSet<Block> open) {
  //?} else {
  /*private final List<BlockState> open;

  public BuryProcessor(HolderSet<Block> blocks, BlockState otherwise, List<BlockState> open) {
  *///?}
    super(CODEC);
    this.blocks = blocks;
    this.otherwise = otherwise;
    this.open = open;
  }

  private boolean isOpen(BlockState state) {
    //? if >=26.3 {
    return state.is(open);
    //?} else
    /*return open.contains(state);*/
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    Set<BlockPos> buried = new HashSet<>();
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) if (!info.state().is(blocks)) buried.add(info.pos());
    return replaceMatching(processedBlockInfoList, blocks, (info, out) -> {
      BlockPos pos = info.pos();
      if (!isOpen(level.getBlockState(pos))) return;
      for (Direction direction : Direction.values()) {
        BlockPos core = pos.relative(direction.getOpposite());
        if (!buried.contains(core)) continue;
        BlockState current = level.getBlockState(core);
        BlockState cover = isOpen(level.getBlockState(pos.below())) && direction != Direction.UP ? level.getBlockState(core.below()) : isOpen(current) ? otherwise : current;
        out.add(new StructureTemplate.StructureBlockInfo(pos, cover, null));
        break;
      }
    });
  }

  @Override
  public boolean evaluatesEntirePieceState() {
    return true;
  }
}
