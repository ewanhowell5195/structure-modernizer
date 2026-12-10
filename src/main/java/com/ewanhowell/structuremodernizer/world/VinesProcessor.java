package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class VinesProcessor extends ModProcessor {
  public static final MapCodec<VinesProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Compat.validate(BuiltInRegistries.BLOCK.byNameCodec(), VinesProcessor::validateVine).fieldOf("vine").forGetter(p -> p.vine)
  ).apply(i, VinesProcessor::new));

  private final Block vine;

  public VinesProcessor(Block vine) {
    super(CODEC);
    this.vine = vine;
  }

  private static DataResult<Block> validateVine(Block vine) {
    for (Direction direction : Direction.Plane.HORIZONTAL) if (!vine.defaultBlockState().hasProperty(PipeBlock.PROPERTY_BY_DIRECTION.get(direction))) return DataResult.error(() -> "vine " + BuiltInRegistries.BLOCK.getKey(vine) + " has no " + direction.getSerializedName() + " property");
    return DataResult.success(vine);
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    if (originalBlockInfoList.isEmpty()) return processedBlockInfoList;
    PendingBlocks pending = new PendingBlocks(level, position, originalBlockInfoList, processedBlockInfoList, settings);
    RandomSource random = random(level, position);
    BoundingBox box = pending.templateBox;
    for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
      BlockState state = pending.get(pos);
      if (state.isAir() || state.is(vine)) continue;
      Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
      BlockPos neighbour = pos.relative(direction);
      if (pending.get(neighbour).isAir() && Block.isFaceFull(state.getCollisionShape(level, pos), direction)) pending.set(neighbour, vine.defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction.getOpposite()), true));
    }
    return pending.list();
  }
}
