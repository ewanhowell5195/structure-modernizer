package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public record LegacyPlacement(Optional<List<Orientation>> orientations, Column chunkOffset, Optional<Column> pivot, int originY, Heightmap.Types biomeCheckHeightmap, Height height, IntProvider lowerBy, Optional<Footprint> aboveSeaLevel, Optional<HolderSet<Block>> postProcess) {
  public static final Codec<LegacyPlacement> CODEC = RecordCodecBuilder.create(i -> i.group(
    Compat.listOf(Orientation.CODEC, 1, Integer.MAX_VALUE).optionalFieldOf("orientations").forGetter(LegacyPlacement::orientations),
    Column.CODEC.optionalFieldOf("chunk_offset", Column.ZERO).forGetter(LegacyPlacement::chunkOffset),
    Column.CODEC.optionalFieldOf("pivot").forGetter(LegacyPlacement::pivot),
    Codec.INT.fieldOf("origin_y").forGetter(LegacyPlacement::originY),
    Heightmap.Types.CODEC.fieldOf("biome_check_heightmap").forGetter(LegacyPlacement::biomeCheckHeightmap),
    Height.CODEC.fieldOf("height").forGetter(LegacyPlacement::height),
    Compat.INT_PROVIDER_CODEC.optionalFieldOf("lower_by", ConstantInt.ZERO).forGetter(LegacyPlacement::lowerBy),
    Footprint.CODEC.optionalFieldOf("above_sea_level").forGetter(LegacyPlacement::aboveSeaLevel),
    RegistryCodecs.holderSet(Registries.BLOCK).optionalFieldOf("post_process").forGetter(LegacyPlacement::postProcess)
  ).apply(i, LegacyPlacement::new));

  public record Footprint(int sizeX, int sizeZ) {
    public static final Codec<Footprint> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.INT.fieldOf("size_x").forGetter(Footprint::sizeX),
      Codec.INT.fieldOf("size_z").forGetter(Footprint::sizeZ)
    ).apply(i, Footprint::new));
  }

  public boolean mirrored() {
    return orientations.isPresent() && orientations.get().stream().anyMatch(orientation -> orientation.mirror() != Mirror.NONE);
  }

  public record Orientation(Rotation rotation, Mirror mirror) {
    public static final Orientation NONE = new Orientation(Rotation.NONE, Mirror.NONE);
    public static final Codec<Orientation> CODEC = RecordCodecBuilder.create(i -> i.group(
      Rotation.CODEC.optionalFieldOf("rotation", Rotation.NONE).forGetter(Orientation::rotation),
      Mirror.CODEC.optionalFieldOf("mirror", Mirror.NONE).forGetter(Orientation::mirror)
    ).apply(i, Orientation::new));
  }

  public enum Sampling implements StringRepresentable {
    AVERAGE, LOWEST, DESCEND, COLUMN, MEAN, SETTLED;

    public static final Codec<Sampling> CODEC = StringRepresentable.fromEnum(Sampling::values);

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public record Height(Sampling sampling, Heightmap.Types heightmap, Column column, List<Block> onto, float sink, boolean perChunk) {
    public static final Codec<Height> CODEC = RecordCodecBuilder.create(i -> i.group(
      Sampling.CODEC.fieldOf("sampling").forGetter(Height::sampling),
      Heightmap.Types.CODEC.fieldOf("heightmap").forGetter(Height::heightmap),
      Column.CODEC.optionalFieldOf("column", Column.ZERO).forGetter(Height::column),
      BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("onto", List.of()).forGetter(Height::onto),
      Codec.floatRange(0, 1).optionalFieldOf("sink", 0f).forGetter(Height::sink),
      Codec.BOOL.optionalFieldOf("per_chunk", false).forGetter(Height::perChunk)
    ).apply(i, Height::new));

    public OptionalInt resolve(WorldGenLevel level, BoundingBox box, BoundingBox chunkBB, BlockPos columnPos) {
      OptionalInt ground = sample(level, reachable(box, chunkBB), chunkBB, columnPos);
      return ground.isPresent() ? OptionalInt.of(ground.getAsInt() - (int) (box.getYSpan() * sink)) : ground;
    }

    private OptionalInt sample(WorldGenLevel level, BoundingBox box, BoundingBox chunkBB, BlockPos columnPos) {
      BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
      switch (sampling) {
        case AVERAGE -> {
          int total = 0;
          int count = 0;
          for (int z = box.minZ(); z <= box.maxZ(); z++) {
            for (int x = box.minX(); x <= box.maxX(); x++) {
              pos.set(x, 64, z);
              if (!chunkBB.isInside(pos)) continue;
              total += level.getHeightmapPos(heightmap, pos).getY();
              count++;
            }
          }
          return count == 0 ? OptionalInt.empty() : OptionalInt.of(total / count);
        }
        case LOWEST -> {
          int lowest = Compat.maxY(level) + 1;
          for (int z = box.minZ(); z <= box.maxZ(); z++) for (int x = box.minX(); x <= box.maxX(); x++) lowest = Math.min(lowest, level.getHeightmapPos(heightmap, pos.set(x, 0, z)).getY());
          return OptionalInt.of(lowest);
        }
        case DESCEND -> {
          pos.set(columnPos.getX(), level.getHeight(heightmap, columnPos.getX(), columnPos.getZ()), columnPos.getZ());
          while (pos.getY() > Compat.minY(level)) {
            if (onto.contains(level.getBlockState(pos.below()).getBlock())) return OptionalInt.of(pos.getY());
            pos.move(0, -1, 0);
          }
          return OptionalInt.empty();
        }
        case MEAN -> {
          int total = 0;
          for (int z = box.minZ(); z <= box.maxZ(); z++) for (int x = box.minX(); x <= box.maxX(); x++) total += level.getHeight(heightmap, x, z);
          return OptionalInt.of(total / (box.getXSpan() * box.getZSpan()));
        }
        case SETTLED -> {
          int top = level.getHeight(heightmap, columnPos.getX(), columnPos.getZ());
          int lowest = top - 1;
          int dropped = 0;
          for (int z = box.minZ(); z <= box.maxZ(); z++) {
            for (int x = box.minX(); x <= box.maxX(); x++) {
              pos.set(x, top - 1, z);
              while (isOpen(level.getBlockState(pos)) && pos.getY() > Compat.minY(level) + 1) pos.move(0, -1, 0);
              lowest = Math.min(lowest, pos.getY());
              if (pos.getY() < top - 3) dropped++;
            }
          }
          return OptionalInt.of(top - 1 - lowest > 2 && dropped > box.getXSpan() - 3 ? lowest + 1 : top);
        }
        default -> throw new IllegalStateException("column height is sampled when the structure is laid out");
      }
    }

    private static BoundingBox reachable(BoundingBox box, BoundingBox chunkBB) {
      return new BoundingBox((int) Math.max(box.minX(), chunkBB.minX() - 16L), box.minY(), (int) Math.max(box.minZ(), chunkBB.minZ() - 16L), (int) Math.min(box.maxX(), chunkBB.maxX() + 16L), box.maxY(), (int) Math.min(box.maxZ(), chunkBB.maxZ() + 16L));
    }

    private static boolean isOpen(BlockState state) {
      return state.isAir() || state.getFluidState().is(FluidTags.WATER) || state.is(BlockTags.ICE);
    }
  }
}
