package com.ewanhowell.structuremodernizer.mixin;

import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SinglePoolElement.class)
public interface SinglePoolElementAccessor {
  @Invoker("getTemplate")
  StructureTemplate invokeGetTemplate(StructureTemplateManager templates);

  @Invoker("getSettings")
  //? if >=1.21 {
  StructurePlaceSettings invokeGetSettings(Rotation rotation, BoundingBox chunkBB, LiquidSettings liquidSettings, boolean keepJigsaws);
  //?} else
  /*StructurePlaceSettings invokeGetSettings(Rotation rotation, BoundingBox chunkBB, boolean keepJigsaws);*/
}
