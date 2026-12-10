package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.StructureModernizer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class BoundedPoolElementPiece extends PoolElementStructurePiece {
  public BoundedPoolElementPiece(StructureTemplateManager templates, PoolElementStructurePiece piece, BoundingBox bounds, LiquidSettings liquidSettings) {
    //? if >=1.21 {
    super(templates, piece.getElement(), piece.getPosition(), piece.getGroundLevelDelta(), piece.getRotation(), bounds, liquidSettings);
    //?} else
    /*super(templates, piece.getElement(), piece.getPosition(), piece.getGroundLevelDelta(), piece.getRotation(), bounds);*/
    piece.getJunctions().forEach(this::addJunction);
  }

  public BoundedPoolElementPiece(StructurePieceSerializationContext context, CompoundTag tag) {
    super(context, tag);
    boundingBox = NbtCodecs.read(tag, "BB", BoundingBox.CODEC);
  }

  @Override
  public StructurePieceType getType() {
    return StructureModernizer.BOUNDED_POOL_ELEMENT_PIECE.get();
  }
}
