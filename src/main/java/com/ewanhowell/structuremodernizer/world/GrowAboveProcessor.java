package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class GrowAboveProcessor extends ModProcessor {
  public static final MapCodec<GrowAboveProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    BlockState.CODEC.fieldOf("state").forGetter(p -> p.state),
    Codec.floatRange(0, 1).fieldOf("chance").forGetter(p -> p.chance)
  ).apply(i, GrowAboveProcessor::new));

  private final HolderSet<Block> blocks;
  private final BlockState state;
  private final float chance;

  public GrowAboveProcessor(HolderSet<Block> blocks, BlockState state, float chance) {
    super(CODEC);
    this.blocks = blocks;
    this.state = state;
    this.chance = chance;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    if (originalBlockInfoList.isEmpty()) return processedBlockInfoList;
    PendingBlocks pending = new PendingBlocks(level, position, originalBlockInfoList, processedBlockInfoList, settings);
    RandomSource random = random(level, position);
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) {
      BlockPos above = info.pos().above();
      if (random.nextFloat() < chance && info.state().is(blocks) && pending.get(above).isAir()) pending.set(above, state);
    }
    return pending.list();
  }
}
