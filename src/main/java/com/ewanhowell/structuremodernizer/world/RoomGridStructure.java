package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.ewanhowell.structuremodernizer.mixin.JigsawStructureAccessor;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

public class RoomGridStructure extends Structure {
  public record FootprintStart(Structure.StructureSettings settings, Column chunkOffset, FootprintStructure.Placement footprint) {
    public static final MapCodec<FootprintStart> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Structure.StructureSettings.CODEC.forGetter(FootprintStart::settings),
      Column.CODEC.optionalFieldOf("chunk_offset", Column.ZERO).forGetter(FootprintStart::chunkOffset),
      FootprintStructure.Placement.CODEC.fieldOf("footprint").forGetter(FootprintStart::footprint)
    ).apply(i, FootprintStart::new));
  }

  public record JigsawStart(JigsawStructure jigsaw, SealedPieces sealed) {
    public static final MapCodec<JigsawStart> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Compat.JIGSAW_CODEC.forGetter(JigsawStart::jigsaw),
      SealedPieces.CODEC.forGetter(JigsawStart::sealed)
    ).apply(i, JigsawStart::new));
  }

  public static final MapCodec<RoomGridStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Codec.mapEither(FootprintStart.CODEC, JigsawStart.CODEC).forGetter(s -> s.start),
    RoomGridSettings.CODEC.forGetter(s -> s.settings),
    SurroundingBiomes.FIELD.forGetter(s -> s.surroundingBiomes),
    VerticalPlacement.CODEC.optionalFieldOf("vertical_placement").forGetter(s -> s.verticalPlacement)
  ).apply(i, RoomGridStructure::new));

  private final Either<FootprintStart, JigsawStart> start;
  private final RoomGridSettings settings;
  private final Optional<SurroundingBiomes> surroundingBiomes;
  private final Optional<VerticalPlacement> verticalPlacement;

  private RoomGridStructure(Either<FootprintStart, JigsawStart> start, RoomGridSettings settings, Optional<SurroundingBiomes> surroundingBiomes, Optional<VerticalPlacement> verticalPlacement) {
    super(start.map(FootprintStart::settings, jigsaw -> JigsawPieces.settings(jigsaw.jigsaw())));
    this.start = start;
    this.settings = settings;
    this.surroundingBiomes = surroundingBiomes;
    this.verticalPlacement = verticalPlacement;
  }

  @Override
  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
    return start.map(footprint -> FootprintStructure.find(context, footprint.chunkOffset(), footprint.footprint(), surroundingBiomes, verticalPlacement, (builder, position, rotation) -> place(builder, context, position, rotation, LiquidSettings.APPLY_WATERLOGGING)), jigsaw -> findJigsaw(context, jigsaw));
  }

  private Optional<Structure.GenerationStub> findJigsaw(Structure.GenerationContext context, JigsawStart start) {
    if (!SurroundingBiomes.allows(surroundingBiomes, context)) return Optional.empty();
    return start.jigsaw().findGenerationPoint(context).map(shell -> VerticalPlacement.apply(verticalPlacement, context, start.sealed().apply(context, start.jigsaw(), new Structure.GenerationStub(shell.position(), builder -> addShell(builder, context, start.jigsaw(), shell)))));
  }

  private void addShell(StructurePiecesBuilder builder, Structure.GenerationContext context, JigsawStructure jigsaw, Structure.GenerationStub shell) {
    List<StructurePiece> pieces = shell.getPiecesBuilder().build().pieces();
    pieces.forEach(builder::addPiece);
    if (!(pieces.get(0) instanceof PoolElementStructurePiece start)) throw new IllegalStateException("the room grid needs a start piece from a template pool, got " + pieces.get(0));
    place(builder, context, start.getPosition(), start.getRotation(), JigsawPieces.liquidSettings((JigsawStructureAccessor) (Object) jigsaw));
  }

  private void place(StructurePiecesBuilder builder, Structure.GenerationContext context, BlockPos origin, Rotation rotation, LiquidSettings liquidSettings) {
    RoomGridJigsaws jigsaws = settings.jigsaws().map(jigsawSettings -> new RoomGridJigsaws(context, jigsawSettings, liquidSettings)).orElse(null);
    RoomGrid grid = new RoomGrid(settings, context.random());
    new RoomGridPlacer(context.structureTemplateManager(), context.random(), settings, jigsaws, liquidSettings).place(grid, origin, rotation).forEach(builder::addPiece);
  }

  @Override
  public StructureType<?> type() {
    return StructureModernizer.ROOM_GRID.get();
  }
}
