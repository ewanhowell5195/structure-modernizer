package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.mixin.JigsawStructureAccessor;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public record SealedPieces(Optional<Heightmap.Types> biomeCheckHeightmap, Optional<BoundingBox> pieceBounds, Optional<Column> pieceBoundsChunkOffset) {
  public SealedPieces {
    if (pieceBoundsChunkOffset.isPresent() && pieceBounds.isEmpty()) throw new IllegalStateException("piece_bounds_chunk_offset needs piece_bounds");
  }

  public static final MapCodec<SealedPieces> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Heightmap.Types.CODEC.optionalFieldOf("biome_check_heightmap").forGetter(SealedPieces::biomeCheckHeightmap),
    BoundingBox.CODEC.optionalFieldOf("piece_bounds").forGetter(SealedPieces::pieceBounds),
    Column.CODEC.optionalFieldOf("piece_bounds_chunk_offset").forGetter(SealedPieces::pieceBoundsChunkOffset)
  ).apply(i, SealedPieces::new));

  public Structure.GenerationStub apply(Structure.GenerationContext context, JigsawStructure jigsaw, Structure.GenerationStub stub) {
    ChunkPos chunkPos = context.chunkPos();
    BlockPos position = stub.position();
    if (biomeCheckHeightmap.isPresent()) {
      int x = chunkPos.getMiddleBlockX();
      int z = chunkPos.getMiddleBlockZ();
      position = new BlockPos(x, context.chunkGenerator().getFirstOccupiedHeight(x, z, biomeCheckHeightmap.get(), context.heightAccessor(), context.randomState()), z);
    }
    return new Structure.GenerationStub(position, builder -> {
      LiquidSettings liquidSettings = JigsawPieces.liquidSettings((JigsawStructureAccessor) (Object) jigsaw);
      List<StructurePiece> pieces = new ArrayList<>(stub.getPiecesBuilder().build().pieces());
      if (pieceBounds.isPresent()) {
        if (!(pieces.get(0) instanceof PoolElementStructurePiece start)) throw new IllegalStateException("piece_bounds needs a start piece from a template pool, got " + pieces.get(0));
        BoundingBox rotated = JigsawPieces.rotatedBox(pieceBounds.get(), start.getPosition(), start.getRotation());
        BlockPos target = pieceBoundsChunkOffset.map(offset -> offset.at(chunkPos, 0)).orElse(new BlockPos(rotated.minX(), 0, rotated.minZ()));
        int moveX = target.getX() - rotated.minX();
        int moveZ = target.getZ() - rotated.minZ();
        pieces.forEach(piece -> piece.move(moveX, 0, moveZ));
        BoundingBox bounds = rotated.moved(moveX, 0, moveZ);
        pieces.replaceAll(piece -> bound(piece, bounds, context.structureTemplateManager(), liquidSettings));
      }
      pieces.forEach(builder::addPiece);
    });
  }

  private static StructurePiece bound(StructurePiece piece, BoundingBox bounds, StructureTemplateManager templates, LiquidSettings liquidSettings) {
    BoundingBox box = piece.getBoundingBox();
    if (!box.intersects(bounds)) return piece;
    BoundingBox clipped = new BoundingBox(Math.max(box.minX(), bounds.minX()), Math.max(box.minY(), bounds.minY()), Math.max(box.minZ(), bounds.minZ()), Math.min(box.maxX(), bounds.maxX()), Math.min(box.maxY(), bounds.maxY()), Math.min(box.maxZ(), bounds.maxZ()));
    if (piece instanceof RoomGridPiece gridPiece) {
      gridPiece.clip(clipped);
      return piece;
    }
    if (!(piece instanceof PoolElementStructurePiece poolPiece)) return piece;
    return new BoundedPoolElementPiece(templates, poolPiece, clipped, liquidSettings);
  }
}
