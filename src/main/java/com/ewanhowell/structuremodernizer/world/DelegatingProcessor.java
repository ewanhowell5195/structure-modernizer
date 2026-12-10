package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import java.lang.ref.WeakReference;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public abstract class DelegatingProcessor extends ModProcessor {
  private final ThreadLocal<Selection> lastSelection = new ThreadLocal<>();

  private record Selection(WeakReference<LevelReader> level, BlockPos position, List<StructureProcessor> processors) {}

  protected DelegatingProcessor(MapCodec<? extends StructureProcessor> codec) {
    super(codec);
  }

  protected abstract List<StructureProcessor> select(LevelReader level, BlockPos position);

  protected abstract List<StructureProcessor> allProcessors();

  @Override
  protected StructureTemplate.StructureBlockInfo processBlock(Placement placement, StructureTemplate.StructureBlockInfo processedBlockInfo) {
    for (StructureProcessor processor : selected(placement.level(), placement.targetPosition())) {
      processedBlockInfo = placement.apply(processor, processedBlockInfo);
      if (processedBlockInfo == null) return null;
    }
    return processedBlockInfo;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    for (StructureProcessor processor : selected(level, position)) processedBlockInfoList = processor.finalizeProcessing(level, position, referencePos, originalBlockInfoList, processedBlockInfoList, settings);
    return processedBlockInfoList;
  }

  private List<StructureProcessor> selected(LevelReader level, BlockPos position) {
    Selection selection = lastSelection.get();
    if (selection == null || selection.level().get() != level || !selection.position().equals(position)) lastSelection.set(selection = new Selection(new WeakReference<>(level), position.immutable(), select(level, position)));
    return selection.processors();
  }

  @Override
  public boolean evaluatesEntirePieceState() {
    //? if >=26.2 {
    return allProcessors().stream().anyMatch(StructureProcessor::evaluatesEntirePieceState);
    //?} else
    /*return allProcessors().stream().anyMatch(processor -> processor instanceof ModProcessor mod && mod.evaluatesEntirePieceState());*/
  }
}
