package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.UpdateShapesProcessor;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(StructureTemplate.class)
public abstract class StructureTemplatePlaceMixin {
  @ModifyVariable(method = "placeInWorld", at = @At("HEAD"), argsOnly = true)
  private int structureModernizer$updateShapes(int updateMode, @Local(argsOnly = true) StructurePlaceSettings settings) {
    if (UpdateShapesProcessor.in(settings) == null) return updateMode;
    settings.setKnownShape(false);
    return updateMode & ~Block.UPDATE_KNOWN_SHAPE;
  }

  @WrapOperation(method = "placeInWorld", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
  private boolean structureModernizer$skipShapes(List<Object> list, Object element, Operation<Boolean> original, @Local(argsOnly = true) ServerLevelAccessor level, @Local(argsOnly = true) StructurePlaceSettings settings) {
    if (element instanceof Pair<?, ?> pair && pair.getFirst() instanceof BlockPos pos) {
      UpdateShapesProcessor updateShapes = UpdateShapesProcessor.in(settings);
      if (updateShapes != null && updateShapes.skips(level.getBlockState(pos))) return false;
    }
    return original.call(list, element);
  }
}
