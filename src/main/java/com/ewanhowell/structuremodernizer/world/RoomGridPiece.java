package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.ewanhowell.structuremodernizer.mixin.SinglePoolElementAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class RoomGridPiece extends TemplatePiece {
  private final LiquidSettings liquidSettings;

  public RoomGridPiece(StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror, LiquidSettings liquidSettings) {
    super(StructureModernizer.ROOM_GRID_PIECE.get(), templates, element, position, rotation, mirror, boundingBox(templates, element, position, rotation, mirror));
    this.liquidSettings = liquidSettings;
  }

  public RoomGridPiece(StructurePieceSerializationContext context, CompoundTag tag) {
    super(StructureModernizer.ROOM_GRID_PIECE.get(), context, tag);
    this.liquidSettings = NbtCodecs.read(tag, "liquid_settings", LiquidSettings.CODEC);
  }

  public void clip(BoundingBox bounds) {
    boundingBox = bounds;
  }

  @Override
  protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
    super.addAdditionalSaveData(context, tag);
    NbtCodecs.store(tag, "liquid_settings", LiquidSettings.CODEC, liquidSettings);
  }

  @Override
  public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
    for (SinglePoolElement single : singles(element)) {
      SinglePoolElementAccessor accessor = accessor(single);
      //? if >=1.21 {
      StructurePlaceSettings settings = accessor.invokeGetSettings(rotation, chunkBB, liquidSettings, false).setMirror(mirror);
      //?} else
      /*StructurePlaceSettings settings = accessor.invokeGetSettings(rotation, chunkBB, false).setKeepLiquids(liquidSettings == LiquidSettings.APPLY_WATERLOGGING).setMirror(mirror);*/
      accessor.invokeGetTemplate(templates).placeInWorld(level, position, referencePos, settings, random, 18);
    }
  }
}
