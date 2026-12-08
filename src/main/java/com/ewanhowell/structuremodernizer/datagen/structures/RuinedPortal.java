package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class RuinedPortal {
  //? if >=26.3 {
  private static final String WEIGHTED_PROVIDER = "minecraft:weighted";
  private static final String SIMPLE_PROVIDER = "minecraft:simple";
  private static final String ROOTS_REPLACE_ALL = "";
  //?} else {
  /*private static final String WEIGHTED_PROVIDER = "minecraft:weighted_state_provider";
  private static final String SIMPLE_PROVIDER = "minecraft:simple_state_provider";
  private static final String ROOTS_REPLACE_ALL = ", \"replace_all\": true";
  *///?}
  private static final int PORTALS = 10;
  private static final int GIANT_PORTALS = 3;
  private static final int PORTAL_WEIGHT = 57;
  private static final int GIANT_PORTAL_WEIGHT = 10;
  private static final BlockState MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState();
  private static final String ID = "structure_modernizer:ruined_portal/";
  private static final String SURFACE = "WORLD_SURFACE_WG";
  private static final String OCEAN_FLOOR = "OCEAN_FLOOR_WG";

  private record Look(String name, boolean airPocket, boolean canBeCold, float mossiness, boolean overgrown, boolean vines, boolean blackstone, String heightmap, boolean followSurface) {
    boolean underwater() {
      return heightmap.equals(OCEAN_FLOOR);
    }
  }

  private RuinedPortal() {}

  public static void generate(Gen gen) {
    gen.json("tags/block", ID + "spread_immune", """
      { "values": ["#minecraft:features_cannot_replace", "minecraft:obsidian", "minecraft:lava"] }
      """);
    gen.json("tags/block", ID + "spread_immune_nether", """
      { "values": ["#minecraft:features_cannot_replace", "minecraft:obsidian"] }
      """);

    look(gen, new Look("underground", true, true, 0.2F, false, false, false, SURFACE, false));
    look(gen, new Look("surface", false, true, 0.2F, false, false, false, SURFACE, true));
    look(gen, new Look("desert", false, false, 0, false, false, false, SURFACE, false));
    look(gen, new Look("jungle", false, false, 0.8F, true, true, false, SURFACE, true));
    look(gen, new Look("swamp", false, false, 0.5F, false, true, false, OCEAN_FLOOR, true));
    look(gen, new Look("ocean", false, true, 0.8F, false, false, false, OCEAN_FLOOR, true));
    look(gen, new Look("nether", false, false, 0, false, false, true, SURFACE, false));

    String onSurface = setup("surface", SURFACE, "");
    structure(gen, "ruined_portal", "standard", setup("underground", SURFACE, "\"buried_down_to\": { \"above_bottom\": 15 }, "), onSurface);
    structure(gen, "ruined_portal_mountain", "mountain", setup("underground", SURFACE, "\"buried_down_to\": { \"absolute\": 70 }, "), onSurface);
    structure(gen, "ruined_portal_desert", "desert", setup("desert", SURFACE, "\"exposed\": { \"type\": \"minecraft:uniform\", \"min_inclusive\": 2, \"max_inclusive\": 8 }, "));
    structure(gen, "ruined_portal_jungle", "jungle", setup("jungle", SURFACE, ""));
    structure(gen, "ruined_portal_swamp", "swamp", setup("swamp", OCEAN_FLOOR, ""));
    structure(gen, "ruined_portal_ocean", "ocean", setup("ocean", OCEAN_FLOOR, ""));
    structure(gen, "ruined_portal_nether", "nether", setup("nether", SURFACE, """
      "height": {
        "type": "minecraft:weighted_list",
        "distribution": [
          { "weight": 1, "data": { "type": "minecraft:uniform", "min_inclusive": { "absolute": 27 }, "max_inclusive": { "absolute": 29 } } },
          { "weight": 1, "data": { "type": "minecraft:uniform", "min_inclusive": { "absolute": 29 }, "max_inclusive": { "absolute": 100 } } }
        ]
      },
      """));
  }

  private static String setup(String pool, String heightmap, String placement) {
    return "{ \"weight\": 1, \"start_pool\": \"%s%s\", \"placement\": { \"heightmap\": \"%s\", %s\"floor\": { \"above_bottom\": 15 }, \"corners_on_ground\": 3 } }".formatted(ID, pool, heightmap, placement);
  }

  private static void structure(Gen gen, String id, String biomes, String... setups) {
    gen.json("worldgen/structure", "minecraft:" + id, """
      {
        "type": "structure_modernizer:settled_template",
        "biomes": "#minecraft:has_structure/ruined_portal_%s",
        "spawn_overrides": {},
        "step": "surface_structures",
        "mirror_chance": 0.5,
        "setups": [%s]
      }
      """.formatted(biomes, String.join(", ", setups)));
  }

  private static void look(Gen gen, Look look) {
    String id = ID + look.name();
    List<String> elements = new ArrayList<>();
    for (int i = 1; i <= PORTALS; i++) elements.add(Pieces.weighted(PORTAL_WEIGHT, Pieces.single("minecraft:ruined_portal/portal_" + i, id)));
    for (int i = 1; i <= GIANT_PORTALS; i++) elements.add(Pieces.weighted(GIANT_PORTAL_WEIGHT, Pieces.single("minecraft:ruined_portal/giant_portal_" + i, id)));
    gen.json("worldgen/template_pool", id, Pieces.pool("minecraft:empty", elements));
    gen.json("worldgen/processor_list", id, Processors.list(processors(look)));
  }

  private static List<String> processors(Look look) {
    String goldGone = Processors.rule(Processors.randomBlockMatch(Blocks.GOLD_BLOCK, 0.3F), Blocks.AIR.defaultBlockState());
    String lavaCooled = look.underwater() ? Processors.rule(Processors.blockMatch(Blocks.LAVA), MAGMA) : Processors.rule(Processors.randomBlockMatch(Blocks.LAVA, 0.2F), MAGMA);
    String netherrackHeated = Processors.rule(Processors.randomBlockMatch(Blocks.NETHERRACK, 0.07F), MAGMA);
    String heated = """
      {
        "type": "%s",
        "entries": [
          { "weight": 93, "data": %s },
          { "weight": 7, "data": %s }
        ]
      }
      """.formatted(WEIGHTED_PROVIDER, Pieces.state("minecraft:netherrack"), Pieces.state("minecraft:magma_block"));
    String cooled = "{ \"type\": \"" + SIMPLE_PROVIDER + "\", \"state\": " + Pieces.state("minecraft:netherrack") + " }";

    List<String> out = new ArrayList<>();
    if (!look.airPocket()) out.add(Processors.IGNORE_AIR);
    if (!look.canBeCold()) {
      out.add(Processors.rules(goldGone, lavaCooled, netherrackHeated));
    } else if (look.underwater()) {
      out.add(Processors.rules(goldGone, lavaCooled));
      out.add(temperature("", Processors.rules(netherrackHeated)));
    } else {
      out.add(Processors.rules(goldGone));
      out.add(temperature(Processors.rules(Processors.rule(Processors.blockMatch(Blocks.LAVA), Blocks.NETHERRACK.defaultBlockState())), Processors.rules(lavaCooled, netherrackHeated)));
    }
    out.add("{ \"processor_type\": \"minecraft:block_age\", \"mossiness\": %s }".formatted(look.mossiness()));
    out.add("{ \"processor_type\": \"minecraft:protected_blocks\", \"value\": \"#minecraft:features_cannot_replace\" }");
    out.add("{ \"processor_type\": \"minecraft:lava_submerged_block\" }");
    if (look.blackstone()) out.add("{ \"processor_type\": \"minecraft:blackstone_replace\" }");
    out.add(look.canBeCold() ? temperature(spread(look, cooled), spread(look, heated)) : spread(look, heated));
    if (look.overgrown()) {
      out.add("""
        {
          "processor_type": "structure_modernizer:grow_above",
          "blocks": "minecraft:netherrack",
          "state": %s,
          "chance": 0.5
        }
        """.formatted(Pieces.stateJson(Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true))));
    }
    if (look.vines()) out.add("{ \"processor_type\": \"structure_modernizer:vines\", \"vine\": \"minecraft:vine\" }");
    out.add(Processors.UPDATE_SHAPES);
    return out;
  }

  private static String temperature(String cold, String warm) {
    return "{ \"processor_type\": \"structure_modernizer:temperature\", \"cold\": [%s], \"warm\": [%s] }".formatted(cold, warm);
  }

  private static String spread(Look look, String state) {
    return """
      {
        "processor_type": "structure_modernizer:ground_spread",
        "heightmap": "%s",
        "follow_surface": %s,
        "chance_by_distance": [1, 1, 1, 1, 1, 1, 1, 0.9, 0.9, 0.8, 0.7, 0.6, 0.4, 0.2],
        "full_width": 16,
        "max_height_difference": 3,
        "state": %s,
        "immune": "#%sspread_immune%s",
        "roots": { "chance": 0.5, "max_depth": 8, "from": "minecraft:netherrack"%s }
      }
      """.formatted(look.heightmap(), look.followSurface(), state, ID, look.blackstone() ? "_nether" : "", ROOTS_REPLACE_ALL);
  }
}
