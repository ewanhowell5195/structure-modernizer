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
import net.minecraft.world.level.levelgen.structure.structures.JungleTemplePiece;

public final class JungleTemple {
  private static final float PLAIN_CHANCE = 0.4f;
  private static final BlockState PLAIN = Blocks.COBBLESTONE.defaultBlockState();
  private static final BlockState RANDOM_MARKER = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
  private static final BlockState MOSSY = Blocks.MOSSY_COBBLESTONE.defaultBlockState();

  private JungleTemple() {}

  public static void generate(Gen gen) {
    List<Template> byDirection = new ArrayList<>();
    for (int direction = 0; direction < 4; direction++) byDirection.add(capture(gen, direction, 0.5f));
    Orientations orientations = Orientations.of(byDirection, JungleTemple::withDefaultChests);
    Template template = orientations.template();
    Template plain = capture(gen, 0, 0f);
    if (template.blocks.containsValue(RANDOM_MARKER)) throw new IllegalStateException("marker " + RANDOM_MARKER + " already used by the piece");
    for (Map.Entry<BlockPos, BlockState> e : template.blocks.entrySet()) {
      BlockState other = plain.blocks.get(e.getKey());
      if (e.getValue() == MOSSY && other == PLAIN) e.setValue(RANDOM_MARKER);
      else if (e.getValue() != other) throw new IllegalStateException("unexpected random block " + e.getValue() + " / " + other + " at " + e.getKey());
    }

    gen.template("structure_modernizer:jungle_temple", template);

    gen.json("worldgen/template_pool", "structure_modernizer:jungle_temple", Pieces.pool(Pieces.single("structure_modernizer:jungle_temple", "structure_modernizer:jungle_temple")));

    gen.json("worldgen/processor_list", "structure_modernizer:jungle_temple", Processors.list(Processors.rules(
      Processors.rule(Processors.randomBlockMatch(RANDOM_MARKER.getBlock(), PLAIN_CHANCE), PLAIN),
      Processors.rule(Processors.blockMatch(RANDOM_MARKER.getBlock()), MOSSY)
    )));

    gen.json("worldgen/structure", "minecraft:jungle_pyramid", Pieces.legacyJigsaw("jungle_temple", "surface_structures", "structure_modernizer:jungle_temple", "ignore_waterlogging", """
      {
        "post_process": "#structure_modernizer:shape_check",
        "orientations": %s,
        "origin_y": %d,
        "biome_check_heightmap": "WORLD_SURFACE_WG",
        "height": { "heightmap": "MOTION_BLOCKING_NO_LEAVES", "sampling": "average" },
        "above_sea_level": { "size_x": 12, "size_z": 15 }
      }
      """.formatted(orientations.json(), template.originY)));
  }

  private static Template withDefaultChests(Template template) {
    Template out = template.copy();
    out.blocks.replaceAll((pos, state) -> state.is(Blocks.CHEST) ? Blocks.CHEST.defaultBlockState() : state);
    return out;
  }

  private static Template capture(Gen gen, int direction, float roll) {
    CannedRandom random = new CannedRandom(roll, false).script(direction);
    JungleTemplePiece piece = new JungleTemplePiece(random, 0, 0);
    return Template.fromCapture(Capture.run(piece, random, Capture.NO_GROUND), gen.registries).inBox(piece.getBoundingBox());
  }
}
