package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Orientations;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.FrontAndTop;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;

public final class Igloo {
  private static final BlockPos TRAPDOOR = new BlockPos(3, 0, 5);
  private static final BlockPos SHAFT_LADDER = new BlockPos(1, 0, 1);
  private static final BlockPos LABORATORY_LADDER = new BlockPos(3, 5, 7);
  private static final BlockPos CHEST_MARKER = new BlockPos(1, 2, 6);
  private static final int SEGMENT_HEIGHT = 3;
  private static final int MIN_SEGMENTS = 3;
  private static final int MAX_SEGMENTS = 10;

  private Igloo() {}

  public static void generate(Gen gen) {
    Template sealed = gen.vanillaTemplate("minecraft:igloo/top");
    sealed.blocks.put(TRAPDOOR, Blocks.SNOW_BLOCK.defaultBlockState());
    gen.template("structure_modernizer:igloo/top_sealed", sealed);

    Template top = gen.vanillaTemplate("minecraft:igloo/top");
    top.jigsaw(TRAPDOOR, FrontAndTop.DOWN_SOUTH, "structure_modernizer:igloo/trapdoor", "structure_modernizer:igloo/shaft_top", "structure_modernizer:igloo/shaft");
    gen.template("structure_modernizer:igloo/top", top);

    Template segment = gen.vanillaTemplate("minecraft:igloo/middle");
    List<String> shafts = new ArrayList<>();
    for (int segments = MIN_SEGMENTS; segments <= MAX_SEGMENTS; segments++) {
      Template shaft = new Template();
      shaft.size = new BlockPos(segment.size.getX(), segment.size.getY() * segments, segment.size.getZ());
      for (int i = 0; i < segments; i++) {
        int y = i * SEGMENT_HEIGHT;
        segment.blocks.forEach((pos, state) -> shaft.blocks.put(pos.above(y), state));
      }
      shaft.jigsaw(SHAFT_LADDER.above(segments * SEGMENT_HEIGHT - 1), FrontAndTop.UP_SOUTH, "structure_modernizer:igloo/shaft_top", "structure_modernizer:igloo/trapdoor", "minecraft:empty");
      shaft.jigsaw(SHAFT_LADDER, FrontAndTop.DOWN_SOUTH, "structure_modernizer:igloo/shaft_bottom", "structure_modernizer:igloo/laboratory_top", "structure_modernizer:igloo/laboratory");
      String id = "structure_modernizer:igloo/shaft_" + segments;
      gen.template(id, shaft);
      shafts.add(Pieces.single(id, Processors.UPDATE_SHAPES_LIST));
    }

    Template laboratory = gen.vanillaTemplate("minecraft:igloo/bottom");
    laboratory.jigsaw(LABORATORY_LADDER, FrontAndTop.UP_SOUTH, "structure_modernizer:igloo/laboratory_top", "structure_modernizer:igloo/shaft_bottom", "minecraft:empty");
    laboratory.blocks.put(CHEST_MARKER, Blocks.AIR.defaultBlockState());
    laboratory.blockNbt.remove(CHEST_MARKER);
    CompoundTag chest = laboratory.blockNbt.get(CHEST_MARKER.below());
    if (chest == null || !laboratory.blocks.get(CHEST_MARKER.below()).is(Blocks.CHEST)) throw new IllegalStateException("no chest below the laboratory chest marker");
    chest.putString("LootTable", "minecraft:chests/igloo_chest");
    gen.template("structure_modernizer:igloo/laboratory", laboratory);

    gen.json("worldgen/template_pool", "structure_modernizer:igloo/top", Pieces.pool(
      Pieces.single("structure_modernizer:igloo/top", Processors.UPDATE_SHAPES_LIST),
      Pieces.single("structure_modernizer:igloo/top_sealed", Processors.UPDATE_SHAPES_LIST)
    ));
    gen.json("worldgen/template_pool", "structure_modernizer:igloo/shaft", Pieces.pool(shafts.toArray(String[]::new)));
    gen.json("worldgen/template_pool", "structure_modernizer:igloo/laboratory", Pieces.pool(Pieces.single("structure_modernizer:igloo/laboratory", Processors.UPDATE_SHAPES_LIST)));

    JsonObject structure = Pieces.legacyJigsaw("igloo", "surface_structures", "structure_modernizer:igloo/top", "ignore_waterlogging", """
      {
        "orientations": %s,
        "pivot": { "x": 3, "z": 5 },
        "origin_y": 1,
        "biome_check_heightmap": "WORLD_SURFACE_WG",
        "height": { "heightmap": "WORLD_SURFACE_WG", "sampling": "column", "column": { "x": 3, "z": 0 } }
      }
      """.formatted(Orientations.ROTATIONS));
    structure.addProperty("size", 2);
    gen.json("worldgen/structure", "minecraft:igloo", structure);
  }
}
