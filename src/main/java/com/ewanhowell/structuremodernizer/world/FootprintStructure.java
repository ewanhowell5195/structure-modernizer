package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public abstract class FootprintStructure extends Structure {
  public record Placement(int sizeX, int sizeZ, VerticalAnchor minHeight, Optional<VerticalAnchor> maxHeight, Heightmap.Types heightmap, Sampling sampling) {
    public static final Codec<Placement> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.INT.fieldOf("size_x").forGetter(Placement::sizeX),
      Codec.INT.fieldOf("size_z").forGetter(Placement::sizeZ),
      VerticalPlacement.ANCHOR.fieldOf("min_height").forGetter(Placement::minHeight),
      VerticalPlacement.ANCHOR.optionalFieldOf("max_height").forGetter(Placement::maxHeight),
      Heightmap.Types.CODEC.optionalFieldOf("heightmap", Heightmap.Types.WORLD_SURFACE_WG).forGetter(Placement::heightmap),
      Sampling.CODEC.optionalFieldOf("sampling", Sampling.LOWEST).forGetter(Placement::sampling)
    ).apply(i, Placement::new));

    private int height(Structure.GenerationContext context, int x, int z, int reachX, int reachZ) {
      ChunkGenerator generator = context.chunkGenerator();
      int[] corners = IntStream.range(0, 4).map(corner -> generator.getFirstOccupiedHeight(x + (corner >> 1) * reachX, z + (corner & 1) * reachZ, heightmap, context.heightAccessor(), context.randomState())).toArray();
      return sampling == Sampling.MEAN ? IntStream.of(corners).sum() / 4 : IntStream.of(corners).min().getAsInt();
    }

    private boolean fits(Structure.GenerationContext context, int y) {
      WorldGenerationContext heights = new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor());
      return y >= minHeight.resolveY(heights) && maxHeight.map(max -> y <= max.resolveY(heights)).orElse(true);
    }
  }

  public enum Sampling implements StringRepresentable {
    LOWEST, MEAN;

    public static final Codec<Sampling> CODEC = StringRepresentable.fromEnum(Sampling::values);

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  protected final Column chunkOffset;
  protected final Placement footprint;
  protected final Optional<SurroundingBiomes> surroundingBiomes;
  protected final Optional<VerticalPlacement> verticalPlacement;

  protected FootprintStructure(Structure.StructureSettings settings, Column chunkOffset, Placement footprint, Optional<SurroundingBiomes> surroundingBiomes, Optional<VerticalPlacement> verticalPlacement) {
    super(settings);
    this.chunkOffset = chunkOffset;
    this.footprint = footprint;
    this.surroundingBiomes = surroundingBiomes;
    this.verticalPlacement = verticalPlacement;
  }

  public interface PieceAdder {
    void addPieces(StructurePiecesBuilder builder, BlockPos start, Rotation rotation);
  }

  public static Optional<Structure.GenerationStub> find(Structure.GenerationContext context, Column chunkOffset, Placement footprint, Optional<SurroundingBiomes> surroundingBiomes, Optional<VerticalPlacement> verticalPlacement, PieceAdder adder) {
    if (!SurroundingBiomes.allows(surroundingBiomes, context)) return Optional.empty();
    BlockPos corner = chunkOffset.at(context.chunkPos(), 0);
    if (!Compat.couldBiomeExist(context, corner.getX(), corner.getZ())) return Optional.empty();
    Rotation rotation = Rotation.getRandom(context.random());
    BlockPos reach = StructureTemplate.transform(new BlockPos(footprint.sizeX(), 0, footprint.sizeZ()), Mirror.NONE, rotation, BlockPos.ZERO);
    int y = footprint.height(context, corner.getX(), corner.getZ(), reach.getX(), reach.getZ());
    if (!footprint.fits(context, y)) return Optional.empty();
    BlockPos start = corner.atY(y);
    return Optional.of(VerticalPlacement.apply(verticalPlacement, context, new Structure.GenerationStub(start, builder -> adder.addPieces(builder, start, rotation))));
  }

  @Override
  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
    return find(context, chunkOffset, footprint, surroundingBiomes, verticalPlacement, (builder, start, rotation) -> addPieces(builder, context, start, rotation));
  }

  protected abstract void addPieces(StructurePiecesBuilder builder, Structure.GenerationContext context, BlockPos start, Rotation rotation);
}
