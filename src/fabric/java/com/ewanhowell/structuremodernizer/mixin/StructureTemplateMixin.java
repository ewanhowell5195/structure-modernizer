package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.AttachEntitiesProcessor;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21.6
import net.minecraft.util.ProblemReporter;

@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin {
  @Unique private static final ThreadLocal<StructurePlaceSettings> structureModernizer$settings = new ThreadLocal<>();

  //? if >=1.21.6 {
  @WrapOperation(method = "placeInWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;placeEntities(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Mirror;Lnet/minecraft/world/level/block/Rotation;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;ZLnet/minecraft/util/ProblemReporter;)V"))
  private void structureModernizer$rememberSettings(StructureTemplate template, ServerLevelAccessor level, BlockPos offset, Mirror mirror, Rotation rotation, BlockPos pivot, BoundingBox box, boolean finalizeMobs, ProblemReporter reporter, Operation<Void> original, @Local(argsOnly = true) StructurePlaceSettings settings) {
    StructurePlaceSettings previous = structureModernizer$settings.get();
    structureModernizer$settings.set(settings);
    try {
      original.call(template, level, offset, mirror, rotation, pivot, box, finalizeMobs, reporter);
    } finally {
      structureModernizer$settings.set(previous);
    }
  }

  @WrapOperation(method = "placeEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;createEntityIgnoreException(Lnet/minecraft/util/ProblemReporter;Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Optional;"))
  private Optional<Entity> structureModernizer$processEntity(ProblemReporter reporter, ServerLevelAccessor level, CompoundTag nbt, Operation<Optional<Entity>> original, @Local StructureTemplate.StructureEntityInfo raw, @Local(argsOnly = true, ordinal = 0) BlockPos offset, @Local(argsOnly = true) Mirror mirror, @Local(argsOnly = true) Rotation rotation, @Local(argsOnly = true, ordinal = 1) BlockPos pivot) {
    StructurePlaceSettings settings = structureModernizer$settings.get();
    if (settings == null) return original.call(reporter, level, nbt);
    return original.call(reporter, level, process(level, nbt, raw, offset, mirror, rotation, pivot, settings));
  }
  //?} else {
  /*@WrapOperation(method = "placeInWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;placeEntities(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Mirror;Lnet/minecraft/world/level/block/Rotation;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Z)V"))
  private void structureModernizer$rememberSettings(StructureTemplate template, ServerLevelAccessor level, BlockPos offset, Mirror mirror, Rotation rotation, BlockPos pivot, BoundingBox box, boolean finalizeMobs, Operation<Void> original, @Local(argsOnly = true) StructurePlaceSettings settings) {
    StructurePlaceSettings previous = structureModernizer$settings.get();
    structureModernizer$settings.set(settings);
    try {
      original.call(template, level, offset, mirror, rotation, pivot, box, finalizeMobs);
    } finally {
      structureModernizer$settings.set(previous);
    }
  }

  @WrapOperation(method = "placeEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;createEntityIgnoreException(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Optional;"))
  private Optional<Entity> structureModernizer$processEntity(ServerLevelAccessor level, CompoundTag nbt, Operation<Optional<Entity>> original, @Local StructureTemplate.StructureEntityInfo raw, @Local(argsOnly = true, ordinal = 0) BlockPos offset, @Local(argsOnly = true) Mirror mirror, @Local(argsOnly = true) Rotation rotation, @Local(argsOnly = true, ordinal = 1) BlockPos pivot) {
    StructurePlaceSettings settings = structureModernizer$settings.get();
    if (settings == null) return original.call(level, nbt);
    return original.call(level, process(level, nbt, raw, offset, mirror, rotation, pivot, settings));
  }
  *///?}

  @Unique
  private CompoundTag process(ServerLevelAccessor level, CompoundTag nbt, StructureTemplate.StructureEntityInfo raw, BlockPos offset, Mirror mirror, Rotation rotation, BlockPos pivot, StructurePlaceSettings settings) {
    StructureTemplate.StructureEntityInfo entityInfo = new StructureTemplate.StructureEntityInfo(StructureTemplate.transform(raw.pos, mirror, rotation, pivot).add(offset.getX(), offset.getY(), offset.getZ()), StructureTemplate.transform(raw.blockPos, mirror, rotation, pivot).offset(offset), nbt);
    for (StructureProcessor processor : settings.getProcessors()) if (processor instanceof AttachEntitiesProcessor attach) entityInfo = attach.processEntity(level, offset, raw, entityInfo, settings, (StructureTemplate) (Object) this);
    return entityInfo.nbt;
  }
}
