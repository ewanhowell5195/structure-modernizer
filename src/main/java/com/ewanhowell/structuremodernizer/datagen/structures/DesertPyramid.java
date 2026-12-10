package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Orientations;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;

public final class DesertPyramid {
  private static final BlockState SAND_MARKER = Blocks.RED_SAND.defaultBlockState();
  private static final BlockState ROOF_MARKER = Blocks.RED_SANDSTONE.defaultBlockState();
  private static final BlockState FILL_MARKER = Blocks.CHISELED_RED_SANDSTONE.defaultBlockState();
  private static final BlockState SAND = Blocks.SAND.defaultBlockState();
  private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
  private static final int FILL_Y = -5;
  private static final int ROOF_Y = 0;

  private DesertPyramid() {}

  public static void generate(Gen gen) {
    List<Template> byDirection = new ArrayList<>();
    for (int direction = 0; direction < 4; direction++) byDirection.add(capture(gen, direction, false));
    Orientations orientations = Orientations.of(byDirection);
    Template main = orientations.template();
    Template foundation = layer(main);
    for (int x = 0; x < main.size.getX(); x++) {
      for (int z = 0; z < main.size.getZ(); z++) foundation.blocks.put(new BlockPos(x, main.originY + FILL_Y, z), FILL_MARKER);
    }
    gen.template("structure_modernizer:desert_pyramid/foundation", foundation);
    String foundationElement = Pieces.single("structure_modernizer:desert_pyramid/foundation", "structure_modernizer:desert_pyramid/foundation");

    //? if >=1.20 {
    Template variant = capture(gen, 0, true);
    if (main.sameAs(variant)) throw new IllegalStateException("cellar stair variants are identical");
    Template sandRoom = split(main, SAND_MARKER, SANDSTONE);
    Template roof = split(main, ROOF_MARKER, SAND);
    if (!split(variant, SAND_MARKER, SANDSTONE).sameAs(sandRoom) || !split(variant, ROOF_MARKER, SAND).sameAs(roof)) throw new IllegalStateException("cellar stair variants have different sand rooms or collapsed roofs");

    gen.template("structure_modernizer:desert_pyramid/pyramid_1", main);
    gen.template("structure_modernizer:desert_pyramid/pyramid_2", variant);
    gen.template("structure_modernizer:desert_pyramid/sand_room", sandRoom);
    gen.template("structure_modernizer:desert_pyramid/collapsed_roof", roof);

    String sandRoomElement = Pieces.single("structure_modernizer:desert_pyramid/sand_room", "structure_modernizer:desert_pyramid/sand_room");
    String roofElement = Pieces.single("structure_modernizer:desert_pyramid/collapsed_roof", "structure_modernizer:desert_pyramid/collapsed_roof");
    gen.json("worldgen/template_pool", "structure_modernizer:desert_pyramid", Pieces.pool(
      Pieces.list(foundationElement, Pieces.single("structure_modernizer:desert_pyramid/pyramid_1", "minecraft:empty"), sandRoomElement, roofElement),
      Pieces.list(foundationElement, Pieces.single("structure_modernizer:desert_pyramid/pyramid_2", "minecraft:empty"), sandRoomElement, roofElement)
    ));

    gen.json("worldgen/processor_list", "structure_modernizer:desert_pyramid/sand_room", Processors.list(suspiciousSand("{ \"type\": \"minecraft:uniform\", \"min_inclusive\": 5, \"max_inclusive\": 7 }")));
    gen.json("worldgen/processor_list", "structure_modernizer:desert_pyramid/collapsed_roof", Processors.list(Processors.rules(Processors.rule(Processors.randomBlockMatch(Blocks.SAND, 0.33), SANDSTONE)), suspiciousSand("1")));
    //?} else {
    /*gen.template("structure_modernizer:desert_pyramid/pyramid_1", main);
    gen.json("worldgen/template_pool", "structure_modernizer:desert_pyramid", Pieces.pool(Pieces.list(foundationElement, Pieces.single("structure_modernizer:desert_pyramid/pyramid_1", "minecraft:empty"))));
    *///?}
    gen.json("worldgen/processor_list", "structure_modernizer:desert_pyramid/foundation", Processors.list(Pieces.fillColumnProcessor(FILL_MARKER, SANDSTONE)));

    gen.json("worldgen/structure", "minecraft:desert_pyramid", Pieces.legacyJigsaw("desert_pyramid", "surface_structures", "structure_modernizer:desert_pyramid", "ignore_waterlogging", """
      {
        "post_process": "#structure_modernizer:shape_check",
        "orientations": %s,
        "origin_y": %d,
        "biome_check_heightmap": "WORLD_SURFACE_WG",
        "height": { "heightmap": "MOTION_BLOCKING_NO_LEAVES", "sampling": "lowest" },
        "lower_by": { "type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 2 },
        "above_sea_level": { "size_x": 21, "size_z": 21 }
      }
      """.formatted(orientations.json(), main.originY)));
  }

  //? if >=1.20 {
  private static String suspiciousSand(String limit) {
    return Processors.capped(limit, Processors.rules(Processors.rule(Processors.blockMatch(Blocks.SAND), Blocks.SUSPICIOUS_SAND.defaultBlockState(), Processors.appendLoot("minecraft:archaeology/desert_pyramid"))));
  }
  //?}

  private static Template layer(Template main) {
    Template template = new Template();
    template.size = main.size;
    template.originY = main.originY;
    return template;
  }

  private static Template split(Template main, BlockState marker, BlockState replacement) {
    Template out = layer(main);
    for (Map.Entry<BlockPos, BlockState> e : main.blocks.entrySet()) {
      if (e.getValue() != marker) continue;
      out.blocks.put(e.getKey(), SAND);
      e.setValue(replacement);
    }
    return out;
  }

  private static Template capture(Gen gen, int direction, boolean stairVariant) {
    CannedRandom random = new CannedRandom(0.5f, stairVariant).script(direction);
    DesertPyramidPiece piece = new DesertPyramidPiece(random, 0, 0);
    Template template = Template.fromCapture(Capture.run(piece, random, FILL_Y + 1), gen.registries);
    for (BlockState marker : List.of(SAND_MARKER, ROOF_MARKER, FILL_MARKER)) if (template.blocks.containsValue(marker)) throw new IllegalStateException("marker " + marker + " already used by the piece");
    //? if >=1.20 {
    for (BlockPos pos : piece.getPotentialSuspiciousSandWorldPositions()) template.blocks.put(pos, SAND_MARKER);
    for (int x = 14; x <= 18; x++) {
      for (int z = 11; z <= 15; z++) template.blocks.put(Pieces.worldPos(piece, x, ROOF_Y, z), ROOF_MARKER);
    }
    //?}
    return template.inBox(piece.getBoundingBox());
  }
}
