package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

public record VerticalPlacement(Type type, int offset, Optional<VerticalAnchor> min, Optional<VerticalAnchor> max) {
  //? if >=26.4 {
  public static final Codec<VerticalAnchor> ANCHOR = Codec.either(Codec.INT, VerticalAnchor.CODEC).xmap(either -> either.map(VerticalAnchor::absolute, anchor -> anchor), anchor -> anchor.type() == VerticalAnchor.Type.ABSOLUTE ? Either.left(anchor.offset()) : Either.right(anchor));
  //?} else
  /*public static final Codec<VerticalAnchor> ANCHOR = Codec.either(Codec.INT, VerticalAnchor.CODEC).xmap(either -> either.map(VerticalAnchor::absolute, anchor -> anchor), anchor -> anchor instanceof VerticalAnchor.Absolute absolute ? Either.left(absolute.y()) : Either.right(anchor));*/

  public static final Codec<VerticalPlacement> CODEC = Compat.validate(RecordCodecBuilder.<VerticalPlacement>create(i -> i.group(
    Type.CODEC.fieldOf("type").forGetter(VerticalPlacement::type),
    Codec.INT.optionalFieldOf("offset", 0).forGetter(VerticalPlacement::offset),
    ANCHOR.optionalFieldOf("min").forGetter(VerticalPlacement::min),
    ANCHOR.optionalFieldOf("max").forGetter(VerticalPlacement::max)
  ).apply(i, VerticalPlacement::new)), VerticalPlacement::validate);

  private DataResult<VerticalPlacement> validate() {
    if (type == Type.INSIDE_HEIGHTS && (min.isEmpty() || max.isEmpty())) return DataResult.error(() -> "inside_heights needs min and max");
    if (type != Type.INSIDE_HEIGHTS && (min.isPresent() || max.isPresent())) return DataResult.error(() -> "min and max are only read by inside_heights");
    return DataResult.success(this);
  }

  public enum Type implements StringRepresentable {
    BELOW_SEA_LEVEL, SEA_LEVEL_TO_SURFACE, INSIDE_HEIGHTS;

    public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public static Structure.GenerationStub apply(Optional<VerticalPlacement> placement, Structure.GenerationContext context, Structure.GenerationStub stub) {
    if (placement.isEmpty()) return stub;
    return new Structure.GenerationStub(stub.position(), builder -> {
      StructurePiecesBuilder pieces = stub.getPiecesBuilder();
      if (pieces.isEmpty()) return;
      pieces.offsetPiecesVertically(placement.get().shift(context, pieces.getBoundingBox()));
      pieces.build().pieces().forEach(builder::addPiece);
    });
  }

  public int shift(Structure.GenerationContext context, BoundingBox bounds) {
    RandomSource random = context.random();
    ChunkGenerator generator = context.chunkGenerator();
    switch (type) {
      case BELOW_SEA_LEVEL -> {
        int maxY = generator.getSeaLevel() - offset;
        int top = bounds.getYSpan() + generator.getMinY() + 1;
        if (top < maxY) top += random.nextInt(maxY - top);
        return top - bounds.maxY();
      }
      case SEA_LEVEL_TO_SURFACE -> {
        BlockPos center = bounds.getCenter();
        int surface = generator.getFirstFreeHeight(center.getX(), center.getZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        int low = generator.getSeaLevel() - offset;
        return (surface <= low ? low : Mth.randomBetweenInclusive(random, low, surface)) - center.getY();
      }
      default -> {
        int minY = Compat.resolveY(min.get(), generator, context.heightAccessor());
        int span = Compat.resolveY(max.get(), generator, context.heightAccessor()) - minY + 1 - bounds.getYSpan();
        return (span > 1 ? minY + random.nextInt(span) : minY) - bounds.minY();
      }
    }
  }
}
