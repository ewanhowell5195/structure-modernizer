package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.SeededRuleProcessor;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RuleProcessor.class)
public abstract class RuleProcessorMixin {
  @WrapOperation(method = "processBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/ProcessorRule;getOutputTag()Lnet/minecraft/nbt/CompoundTag;"))
  private CompoundTag structureModernizer$outputTag(ProcessorRule rule, Operation<CompoundTag> original, @Local(argsOnly = true, ordinal = 1) StructureTemplate.StructureBlockInfo processed) {
    return SeededRuleProcessor.outputTag(original.call(rule), processed.nbt);
  }
}
