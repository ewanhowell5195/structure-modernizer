package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.ModProcessor;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureTemplate.class)
public abstract class StructureTemplateFinalizeMixin {
  //? if forge {
  /*private static final String PROCESS = "processBlockInfos(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Ljava/util/List;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)Ljava/util/List;";

  @WrapMethod(method = PROCESS, remap = false)
  private static List<StructureTemplate.StructureBlockInfo> structureModernizer$trackOriginals(LevelAccessor level, BlockPos offset, BlockPos pivot, StructurePlaceSettings settings, List<StructureTemplate.StructureBlockInfo> blockInfos, StructureTemplate template, Operation<List<StructureTemplate.StructureBlockInfo>> original) {
    List<StructureTemplate.StructureBlockInfo> originals = new ArrayList<>();
    ModProcessor.ORIGINALS.get().push(originals);
    try {
      return ModProcessor.finishProcessing(level, offset, pivot, settings, originals, original.call(level, offset, pivot, settings, blockInfos, template));
    } finally {
      ModProcessor.ORIGINALS.get().pop();
    }
  }

  @WrapOperation(method = PROCESS, at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"), remap = false)
  *///?} else {
  private static final String PROCESS = "processBlockInfos(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Ljava/util/List;)Ljava/util/List;";

  @WrapMethod(method = PROCESS)
  private static List<StructureTemplate.StructureBlockInfo> structureModernizer$trackOriginals(LevelAccessor level, BlockPos offset, BlockPos pivot, StructurePlaceSettings settings, List<StructureTemplate.StructureBlockInfo> blockInfos, Operation<List<StructureTemplate.StructureBlockInfo>> original) {
    List<StructureTemplate.StructureBlockInfo> originals = new ArrayList<>();
    ModProcessor.ORIGINALS.get().push(originals);
    try {
      return ModProcessor.finishProcessing(level, offset, pivot, settings, originals, original.call(level, offset, pivot, settings, blockInfos));
    } finally {
      ModProcessor.ORIGINALS.get().pop();
    }
  }

  @WrapOperation(method = PROCESS, at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
  //?}
  private static boolean structureModernizer$recordOriginal(List<StructureTemplate.StructureBlockInfo> list, Object processed, Operation<Boolean> original, @Local(ordinal = 0) StructureTemplate.StructureBlockInfo info) {
    ModProcessor.ORIGINALS.get().peek().add(info);
    return original.call(list, processed);
  }
}
