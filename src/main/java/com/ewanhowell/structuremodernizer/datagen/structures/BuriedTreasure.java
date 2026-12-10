package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Template;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class BuriedTreasure {
  //? if >=26.2 {
  private static final String OPEN = "[\"minecraft:air\", \"minecraft:cave_air\", \"minecraft:void_air\", \"minecraft:water\", \"minecraft:lava\"]";
  //?} else
  /*private static final String OPEN = "[{ \"Name\": \"minecraft:air\" }, { \"Name\": \"minecraft:cave_air\" }, { \"Name\": \"minecraft:void_air\" }, { \"Name\": \"minecraft:water\", \"Properties\": { \"level\": \"0\" } }, { \"Name\": \"minecraft:lava\", \"Properties\": { \"level\": \"0\" } }]";*/
  private static final BlockState COVER_MARKER = Blocks.SAND.defaultBlockState();

  private BuriedTreasure() {}

  public static void generate(Gen gen) {
    BlockPos chest = new BlockPos(1, 1, 1);
    Template template = new Template();
    template.size = new BlockPos(3, 3, 3);
    template.originY = chest.getY();
    for (Direction direction : Direction.values()) template.blocks.put(chest.relative(direction), COVER_MARKER);
    template.blocks.put(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
    template.blockNbt.put(chest, Pieces.chest("minecraft:chests/buried_treasure"));

    gen.template("structure_modernizer:buried_treasure", template);

    gen.json("worldgen/template_pool", "structure_modernizer:buried_treasure", Pieces.pool(Pieces.single("structure_modernizer:buried_treasure", "structure_modernizer:buried_treasure")));

    gen.json("worldgen/processor_list", "structure_modernizer:buried_treasure", """
      {
        "processors": [
          {
            "processor_type": "structure_modernizer:bury",
            "open": %s,
            "blocks": %s,
            "otherwise": %s
          }
        ]
      }
      """.formatted(OPEN, Pieces.block(COVER_MARKER), Pieces.state("minecraft:sand")));

    gen.json("worldgen/structure", "minecraft:buried_treasure", Pieces.legacyJigsaw("buried_treasure", "underground_structures", "structure_modernizer:buried_treasure", "ignore_waterlogging", """
      {
        "post_process": "#structure_modernizer:shape_check",
        "chunk_offset": { "x": 8, "z": 8 },
        "origin_y": %d,
        "biome_check_heightmap": "OCEAN_FLOOR_WG",
        "height": {
          "heightmap": "OCEAN_FLOOR_WG",
          "sampling": "descend",
          "column": { "x": %d, "z": %d },
          "onto": ["minecraft:sandstone", "minecraft:stone", "minecraft:andesite", "minecraft:granite", "minecraft:diorite"]
        }
      }
      """.formatted(template.originY, chest.getX(), chest.getZ())));
  }
}
