package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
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

public class FillColumnProcessor extends ModProcessor {
  public static final MapCodec<FillColumnProcessor> CODEC = Compat.validate(RecordCodecBuilder.<FillColumnProcessor>mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    BlockState.CODEC.fieldOf("pillar").forGetter(p -> p.pillar),
    BlockState.CODEC.optionalFieldOf("cap").forGetter(p -> p.cap),
    Codec.BOOL.optionalFieldOf("start_below", false).forGetter(p -> p.startBelow),
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("replaceable").forGetter(p -> p.replaceable)
  ).apply(i, FillColumnProcessor::new)), p -> p.cap.isPresent() && !p.startBelow ? DataResult.error(() -> "cap needs start_below") : DataResult.success(p));

  private final HolderSet<Block> blocks;
  private final BlockState pillar;
  private final Optional<BlockState> cap;
  private final boolean startBelow;
  private final HolderSet<Block> replaceable;

  public FillColumnProcessor(HolderSet<Block> blocks, BlockState pillar, Optional<BlockState> cap, boolean startBelow, HolderSet<Block> replaceable) {
    super(CODEC);
    this.blocks = blocks;
    this.pillar = pillar;
    this.cap = cap;
    this.startBelow = startBelow;
    this.replaceable = replaceable;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    return replaceMatching(processedBlockInfoList, blocks, (info, out) -> {
      BlockPos.MutableBlockPos pos = info.pos().mutable();
      if (cap.isPresent()) out.add(new StructureTemplate.StructureBlockInfo(pos.immutable(), cap.get(), null));
      if (startBelow) pos.move(Direction.DOWN);
      while (level.getBlockState(pos).is(replaceable) && pos.getY() > Compat.minY(level) + 1) {
        out.add(new StructureTemplate.StructureBlockInfo(pos.immutable(), pillar, null));
        pos.move(Direction.DOWN);
      }
    });
  }
}
