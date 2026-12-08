package com.ewanhowell.structuremodernizer.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

final class PendingBlocks {
  private final ServerLevelAccessor level;
  private final StructurePlaceSettings settings;
  private final Rotation unrotate;
  private final Map<BlockPos, StructureTemplate.StructureBlockInfo> blocks = new LinkedHashMap<>();
  final BoundingBox templateBox;

  PendingBlocks(ServerLevelAccessor level, BlockPos position, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    this.level = level;
    this.settings = settings;
    this.unrotate = switch (settings.getRotation()) {
      case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
      case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
      default -> settings.getRotation();
    };
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) blocks.put(info.pos(), info);
    this.templateBox = BoundingBox.encapsulatingPositions(originalBlockInfoList.stream().map(info -> StructureTemplate.calculateRelativePosition(settings, info.pos()).offset(position)).toList()).orElseThrow();
  }

  BlockState get(BlockPos pos) {
    StructureTemplate.StructureBlockInfo info = blocks.get(pos);
    return info == null ? level.getBlockState(pos) : info.state().mirror(settings.getMirror()).rotate(settings.getRotation());
  }

  void set(BlockPos pos, BlockState state) {
    BlockPos at = pos.immutable();
    blocks.put(at, new StructureTemplate.StructureBlockInfo(at, state.rotate(unrotate).mirror(settings.getMirror()), null));
  }

  List<StructureTemplate.StructureBlockInfo> list() {
    return new ArrayList<>(blocks.values());
  }
}
