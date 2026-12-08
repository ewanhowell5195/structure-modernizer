package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

public record Column(int x, int z) {
  public static final Column ZERO = new Column(0, 0);
  public static final Codec<Column> CODEC = RecordCodecBuilder.create(i -> i.group(
    Codec.INT.fieldOf("x").forGetter(Column::x),
    Codec.INT.fieldOf("z").forGetter(Column::z)
  ).apply(i, Column::new));

  public BlockPos pos() {
    return new BlockPos(x, 0, z);
  }

  public BlockPos at(ChunkPos chunkPos, int y) {
    return new BlockPos(chunkPos.getMinBlockX() + x, y, chunkPos.getMinBlockZ() + z);
  }
}
