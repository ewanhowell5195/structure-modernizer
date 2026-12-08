package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Orientations;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece;

public final class SwampHut {
  private static final int FILL_DEPTH = 16;
  private static final BlockState FILL = Blocks.OAK_LOG.defaultBlockState();
  private static final BlockState MARKER = Blocks.STRIPPED_OAK_LOG.defaultBlockState();

  private record Run(Template template, BoundingBox box) {}

  private SwampHut() {}

  public static void generate(Gen gen) {
    List<Template> byDirection = new ArrayList<>();
    for (int direction = 0; direction < 4; direction++) byDirection.add(capture(gen, direction));
    Orientations orientations = Orientations.of(byDirection);

    gen.template("structure_modernizer:swamp_hut", orientations.template());

    gen.json("worldgen/template_pool", "structure_modernizer:swamp_hut", Pieces.pool(Pieces.single("structure_modernizer:swamp_hut", "structure_modernizer:swamp_hut")));

    gen.json("worldgen/processor_list", "structure_modernizer:swamp_hut", Processors.list(Pieces.fillColumnProcessor(MARKER, FILL)));

    JsonObject structure = Pieces.legacyJigsaw("swamp_hut", "surface_structures", "structure_modernizer:swamp_hut", "ignore_waterlogging", """
      {
        "post_process": "#structure_modernizer:shape_check",
        "orientations": %s,
        "origin_y": %d,
        "biome_check_heightmap": "WORLD_SURFACE_WG",
        "height": { "heightmap": "MOTION_BLOCKING_NO_LEAVES", "sampling": "average" }
      }
      """.formatted(orientations.json(), orientations.template().originY));
    structure.add("spawn_overrides", JsonParser.parseString("""
      {
        "creature": { "bounding_box": "piece", "spawns": [%s] },
        "monster": { "bounding_box": "piece", "spawns": [%s] }
      }
      """.formatted(Pieces.spawn("minecraft:cat", 1, 1, 1), Pieces.spawn("minecraft:witch", 1, 1, 1))));
    gen.json("worldgen/structure", "minecraft:swamp_hut", structure);
  }

  private static Template capture(Gen gen, int direction) {
    Run shallow = run(gen, direction, 0, true);
    Run deep = run(gen, direction, -FILL_DEPTH, false);
    return Pieces.markFillColumns(shallow.template(), deep.template(), FILL, MARKER).inBox(shallow.box());
  }

  private static Run run(Gen gen, int direction, int groundY, boolean withMobs) {
    CannedRandom random = new CannedRandom(0.5f, false).script(direction);
    SwampHutPiece piece = new SwampHutPiece(random, 0, 0);
    Pieces.setField(piece, SwampHutPiece.class, "spawnedWitch", true);
    Pieces.setField(piece, SwampHutPiece.class, "spawnedCat", true);
    Template template = Template.fromCapture(Capture.run(piece, random, groundY), gen.registries);
    if (withMobs) {
      BlockPos spawn = Pieces.worldPos(piece, 2, 2, 5);
      template.entities.add(Pieces.mob(spawn, "minecraft:witch", true));
      template.entities.add(Pieces.mob(spawn, "minecraft:cat", true));
    }
    return new Run(template, piece.getBoundingBox());
  }
}
