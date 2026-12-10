package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class NetherFossil {
  private static final int FOSSILS = 14;
  private static final BlockState GHAST_MARKER = Blocks.STRUCTURE_VOID.defaultBlockState();

  private NetherFossil() {}

  public static void generate(Gen gen) {
    List<String> elements = new ArrayList<>();
    for (int i = 1; i <= FOSSILS; i++) {
      Template vanilla = gen.vanillaTemplate("minecraft:nether_fossils/fossil_" + i);
      Template fossil = new Template();
      fossil.size = vanilla.size.above();
      vanilla.blocks.forEach((pos, state) -> fossil.blocks.put(pos.above(), state));
      //? if >=1.21.11 {
      for (int x = 0; x < vanilla.size.getX(); x++) {
        for (int z = 0; z < vanilla.size.getZ(); z++) fossil.blocks.put(new BlockPos(x, 0, z), GHAST_MARKER);
      }
      //?}
      String id = "structure_modernizer:nether_fossil/fossil_" + i;
      gen.template(id, fossil);
      elements.add(Pieces.single(id, "structure_modernizer:nether_fossil"));
    }

    gen.json("worldgen/template_pool", "structure_modernizer:nether_fossil", Pieces.pool(elements.toArray(String[]::new)));

    List<String> processors = new ArrayList<>();
    processors.add(Processors.IGNORE_AIR);
    //? if >=1.21.11 {
    processors.add("""
      {
        "processor_type": "structure_modernizer:random_marker_block",
        "blocks": %s,
        "state": %s,
        "chance": 0.5,
        "offset": [0, 1, 0],
        "random_rotation": true
      }
      """.formatted(Pieces.block(GHAST_MARKER), Pieces.stateJson(Blocks.DRIED_GHAST.defaultBlockState())));
    //?}
    processors.add(Processors.UPDATE_SHAPES);
    gen.json("worldgen/processor_list", "structure_modernizer:nether_fossil", Processors.list(processors));

    gen.json("worldgen/structure", "minecraft:nether_fossil", """
      {
        "type": "structure_modernizer:jigsaw",
        "biomes": "#minecraft:has_structure/nether_fossil",
        "spawn_overrides": {},
        "step": "underground_decoration",
        "terrain_adaptation": "beard_thin",
        "start_pool": "structure_modernizer:nether_fossil",
        "size": 1,
        "start_height": {
          "type": "minecraft:uniform",
          "min_inclusive": { "absolute": 32 },
          "max_inclusive": { "below_top": 2 }
        },
        "max_distance_from_center": 80,
        "use_expansion_hack": false,
        "floor": { "onto": ["minecraft:soul_sand"] }
      }
      """);
  }
}
