package com.ewanhowell.structuremodernizer.datagen;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

public final class Tags {
  private Tags() {}

  @SuppressWarnings("unchecked")
  public static void generate(Gen gen) {
    Stream<Block> open = BuiltInRegistries.BLOCK.stream().filter(block -> block.defaultBlockState().isAir() || block.defaultBlockState().liquid());
    gen.json("tags/block", "structure_modernizer:shape_check", blocks(((Set<Block>) Pieces.getField(null, StructurePiece.class, "SHAPE_CHECK_BLOCKS")).stream()));
    gen.json("tags/block", "structure_modernizer:column_replaceable", blocks(Stream.concat(open, Stream.of(Blocks.GLOW_LICHEN, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS))));
    gen.json("tags/fluid", "structure_modernizer:flow_check", """
      { "values": ["#minecraft:water", "#minecraft:lava"] }
      """);
  }

  private static String blocks(Stream<Block> blocks) {
    return "{ \"values\": [" + blocks.map(block -> "\"" + BuiltInRegistries.BLOCK.getKey(block) + "\"").collect(Collectors.joining(", ")) + "] }";
  }
}
