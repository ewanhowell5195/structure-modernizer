package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class SupportColumnProcessor extends ModProcessor {
  public static final MapCodec<SupportColumnProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    BlockState.CODEC.fieldOf("cap").forGetter(p -> p.cap),
    BlockState.CODEC.fieldOf("pillar").forGetter(p -> p.pillar),
    Codec.INT.fieldOf("max_pillar_height").forGetter(p -> p.maxPillarHeight),
    BlockState.CODEC.fieldOf("post").forGetter(p -> p.post),
    BlockState.CODEC.fieldOf("chain").forGetter(p -> p.chain),
    Codec.INT.fieldOf("max_chain_height").forGetter(p -> p.maxChainHeight),
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("replaceable").forGetter(p -> p.replaceable),
    RegistryCodecs.holderSet(Registries.BLOCK).optionalFieldOf("pillar_avoids", HolderSet.empty()).forGetter(p -> p.pillarAvoids)
  ).apply(i, SupportColumnProcessor::new));

  private final HolderSet<Block> blocks;
  private final BlockState cap;
  private final BlockState pillar;
  private final int maxPillarHeight;
  private final BlockState post;
  private final BlockState chain;
  private final int maxChainHeight;
  private final HolderSet<Block> replaceable;
  private final HolderSet<Block> pillarAvoids;

  public SupportColumnProcessor(HolderSet<Block> blocks, BlockState cap, BlockState pillar, int maxPillarHeight, BlockState post, BlockState chain, int maxChainHeight, HolderSet<Block> replaceable, HolderSet<Block> pillarAvoids) {
    super(CODEC);
    this.blocks = blocks;
    this.cap = cap;
    this.pillar = pillar;
    this.maxPillarHeight = maxPillarHeight;
    this.post = post;
    this.chain = chain;
    this.maxChainHeight = maxChainHeight;
    this.replaceable = replaceable;
    this.pillarAvoids = pillarAvoids;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    Map<BlockPos, BlockState> piece = new HashMap<>();
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) piece.put(info.pos(), info.state());
    List<StructureTemplate.StructureBlockInfo> columns = new ArrayList<>();
    List<StructureTemplate.StructureBlockInfo> placed = replaceMatching(processedBlockInfoList, blocks, (info, out) -> {
      BlockPos top = info.pos();
      if (level.getBlockState(top).isFaceSturdy(level, top, Direction.UP)) return;
      out.add(new StructureTemplate.StructureBlockInfo(top, cap, null));
      boolean checkBelow = true;
      boolean checkAbove = true;
      for (int distance = 1; checkBelow || checkAbove; distance++) {
        if (checkBelow) {
          BlockPos pos = top.below(distance);
          BlockState state = level.getBlockState(pos);
          boolean empty = state.is(replaceable) && !state.is(pillarAvoids);
          if (!empty && state.isFaceSturdy(level, pos, Direction.UP)) {
            for (int i = 1; i < distance; i++) columns.add(new StructureTemplate.StructureBlockInfo(top.below(i), pillar, null));
            break;
          }
          checkBelow = distance <= maxPillarHeight && empty && pos.getY() > Compat.minY(level) + 1;
        }
        if (checkAbove) {
          BlockPos pos = top.above(distance);
          BlockState state = piece.containsKey(pos) ? piece.get(pos) : level.getBlockState(pos);
          boolean empty = state.is(replaceable);
          if (!empty && !state.is(BlockTags.UNSTABLE_BOTTOM_CENTER) && state.isFaceSturdy(level, pos, Direction.DOWN, SupportType.CENTER) && !(state.getBlock() instanceof FallingBlock)) {
            columns.add(new StructureTemplate.StructureBlockInfo(top.above(), post, null));
            for (int i = 2; i < distance; i++) columns.add(new StructureTemplate.StructureBlockInfo(top.above(i), chain, null));
            break;
          }
          checkAbove = distance <= maxChainHeight && empty && pos.getY() < Compat.maxY(level);
        }
      }
    });
    placed.addAll(columns);
    return placed;
  }
}
