package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class FloorMatchingProcessor extends ModProcessor {
  public static final MapCodec<FloorMatchingProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Codec.intRange(1, 64).fieldOf("max_distance").forGetter(p -> p.maxDistance),
    Codec.INT.optionalFieldOf("offset", 0).forGetter(p -> p.offset),
    BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("onto", List.of()).forGetter(p -> p.onto),
    Identifier.CODEC.optionalFieldOf("jigsaw").forGetter(p -> p.jigsaw)
  ).apply(i, FloorMatchingProcessor::new));

  private static final int NO_FLOOR = Integer.MIN_VALUE;

  private final int maxDistance;
  private final int offset;
  private final List<Block> onto;
  private final Optional<Identifier> jigsaw;

  public FloorMatchingProcessor(int maxDistance, int offset, List<Block> onto, Optional<Identifier> jigsaw) {
    super(CODEC);
    this.maxDistance = maxDistance;
    this.offset = offset;
    this.onto = onto;
    this.jigsaw = jigsaw;
  }

  @Override
  public boolean evaluatesEntirePieceState() {
    return jigsaw.isPresent();
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    BoundingBox chunkBB = settings.getBoundingBox();
    if (jigsaw.isPresent()) {
      if (originalBlockInfoList.stream().noneMatch(info -> info.state().is(Blocks.JIGSAW))) return processedBlockInfoList;
      BlockPos column = jigsawColumn(originalBlockInfoList, position, settings);
      if (level instanceof WorldGenRegion region && !region.hasChunk(SectionPos.blockToSectionCoord(column.getX()), SectionPos.blockToSectionCoord(column.getZ()))) throw new IllegalStateException("jigsaw " + jigsaw.get() + " at " + column + " is outside the chunks loaded for generation");
      int shift = outside(chunkBB, column.getX(), column.getZ()) ? placedShift(level, column, position.getY(), processedBlockInfoList) : shift(level, column.getX(), position.getY(), column.getZ());
      if (shift == NO_FLOOR) return new ArrayList<>();
      List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(processedBlockInfoList.size());
      for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) out.add(new StructureTemplate.StructureBlockInfo(info.pos().above(shift), info.state(), info.nbt()));
      return out;
    }
    Map<Long, Integer> shifts = new HashMap<>();
    List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(processedBlockInfoList.size());
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) {
      int x = info.pos().getX();
      int z = info.pos().getZ();
      int shift = shifts.computeIfAbsent(BlockPos.asLong(x, 0, z), key -> outside(chunkBB, x, z) ? 0 : shift(level, x, position.getY(), z));
      if (shift == NO_FLOOR) continue;
      out.add(new StructureTemplate.StructureBlockInfo(info.pos().above(shift), info.state(), info.nbt()));
    }
    return out;
  }

  private BlockPos jigsawColumn(List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, BlockPos position, StructurePlaceSettings settings) {
    BlockPos found = null;
    for (StructureTemplate.StructureBlockInfo info : originalBlockInfoList) {
      if (!info.state().is(Blocks.JIGSAW)) continue;
      if (info.nbt() == null) throw new IllegalStateException("jigsaw at " + info.pos() + " in piece at " + position + " has no nbt");
      if (!Compat.string(info.nbt(), "name").equals(jigsaw.get().toString())) continue;
      if (found != null) throw new IllegalStateException("piece at " + position + " has more than one jigsaw named " + jigsaw.get());
      found = StructureTemplate.calculateRelativePosition(settings, info.pos()).offset(position);
    }
    if (found == null) throw new IllegalStateException("piece at " + position + " has no jigsaw named " + jigsaw.get());
    return found;
  }

  private static boolean outside(BoundingBox chunkBB, int x, int z) {
    return chunkBB != null && (x < chunkBB.minX() || x > chunkBB.maxX() || z < chunkBB.minZ() || z > chunkBB.maxZ());
  }

  private int placedShift(ServerLevelAccessor level, BlockPos column, int base, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList) {
    List<StructureTemplate.StructureBlockInfo> own = processedBlockInfoList.stream().filter(info -> info.pos().getX() == column.getX() && info.pos().getZ() == column.getZ() && !info.pos().equals(column) && !info.state().isAir()).toList();
    if (!own.isEmpty()) {
      candidates:
      for (int shift = offset - maxDistance; shift < offset + maxDistance; shift++) {
        for (StructureTemplate.StructureBlockInfo info : own) {
          if (!level.getBlockState(info.pos().above(shift)).is(info.state().getBlock())) continue candidates;
        }
        return shift;
      }
    }
    return shift(level, column.getX(), base, column.getZ());
  }

  private int shift(ServerLevelAccessor level, int x, int base, int z) {
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, base, z);
    if (passable(level.getBlockState(pos))) {
      for (int distance = 1; distance <= maxDistance; distance++) {
        pos.setY(base - distance);
        if (!passable(level.getBlockState(pos))) return isFloor(level, pos) ? offset - distance : NO_FLOOR;
      }
      return NO_FLOOR;
    }
    for (int distance = 1; distance <= maxDistance; distance++) {
      pos.setY(base + distance);
      if (passable(level.getBlockState(pos))) {
        pos.setY(base + distance - 1);
        return isFloor(level, pos) ? offset + distance - 1 : NO_FLOOR;
      }
    }
    return NO_FLOOR;
  }

  private static boolean passable(BlockState state) {
    //? if >=1.19.3 {
    return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
    //?} else
    /*return state.isAir() || state.getMaterial().isReplaceable() && state.getFluidState().isEmpty();*/
  }

  private boolean isFloor(ServerLevelAccessor level, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    return onto.contains(state.getBlock()) || state.isFaceSturdy(level, pos, Direction.UP);
  }
}
