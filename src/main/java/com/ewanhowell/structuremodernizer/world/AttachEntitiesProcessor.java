package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class AttachEntitiesProcessor extends ModProcessor {
  public static final MapCodec<AttachEntitiesProcessor> CODEC = MapCodec.unit(() -> AttachEntitiesProcessor.INSTANCE);
  private static final AttachEntitiesProcessor INSTANCE = new AttachEntitiesProcessor();

  private AttachEntitiesProcessor() {
    super(CODEC);
  }

  public StructureTemplate.StructureEntityInfo processEntity(LevelReader world, BlockPos seedPos, StructureTemplate.StructureEntityInfo rawEntityInfo, StructureTemplate.StructureEntityInfo entityInfo, StructurePlaceSettings placementSettings, StructureTemplate template) {
    if (!entityInfo.nbt.contains("TileX")) return entityInfo;
    CompoundTag nbt = entityInfo.nbt.copy();
    nbt.putInt("TileX", entityInfo.blockPos.getX());
    nbt.putInt("TileY", entityInfo.blockPos.getY());
    nbt.putInt("TileZ", entityInfo.blockPos.getZ());
    return new StructureTemplate.StructureEntityInfo(entityInfo.pos, entityInfo.blockPos, nbt);
  }
}
