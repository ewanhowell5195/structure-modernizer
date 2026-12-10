package com.ewanhowell.structuremodernizer.mixin;

import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.20.3 {
/*import com.ewanhowell.structuremodernizer.world.Jigsaws;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

@Mixin(SinglePoolElement.class)
public abstract class SinglePoolElementMixin {
  //? if <1.20.3 {
  /*@Inject(method = "getShuffledJigsawBlocks", at = @At("RETURN"))
  private void structureModernizer$sortBySelectionPriority(StructureTemplateManager templates, BlockPos position, Rotation rotation, RandomSource random, CallbackInfoReturnable<List<StructureTemplate.JigsawBlockInfo>> cir) {
    cir.getReturnValue().sort(Comparator.comparingInt(Jigsaws::selectionPriority).reversed());
  }
  *///?}
}
