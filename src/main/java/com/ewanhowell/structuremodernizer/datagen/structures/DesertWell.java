package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.DesertWellFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class DesertWell {
  private static final int CHOICES = 5;
  private static final int RADIUS = 2;
  private static final BlockPos ORIGIN = new BlockPos(RADIUS, RADIUS + 1, RADIUS);
  private static final BlockPos WELL = ORIGIN.below();
  private static final String WELL_TEMPLATE = "structure_modernizer:desert_well/well";
  private static final String SAND_TEMPLATE = "structure_modernizer:desert_well/suspicious_sand";

  private DesertWell() {}

  public static void generate(Gen gen) {
    List<Capture> captures = new ArrayList<>();
    for (int i = 0; i < CHOICES; i++) captures.add(run(i));

    Template well = Template.fromCapture(captures.get(0), gen.registries);
    well.blockNbt.clear();
    //? if >=1.20 {
    for (Map.Entry<BlockPos, BlockState> e : well.blocks.entrySet()) {
      if (!e.getValue().is(Blocks.SUSPICIOUS_SAND)) continue;
      BlockState under = captures.stream().map(c -> c.placed.get(e.getKey())).filter(s -> !s.is(Blocks.SUSPICIOUS_SAND)).findFirst().orElseThrow(() -> new IllegalStateException("no plain block under the suspicious sand at " + e.getKey()));
      e.setValue(under);
    }
    //?}
    if (well.blocks.values().stream().anyMatch(BlockState::isAir)) throw new IllegalStateException("air in the desert well capture");
    gen.template(WELL_TEMPLATE, well.inBox(new BoundingBox(WELL.getX() - RADIUS, WELL.getY() - 2, WELL.getZ() - RADIUS, WELL.getX() + RADIUS, WELL.getY() + 4, WELL.getZ() + RADIUS)));

    //? if >=1.20 {
    List<List<BlockPos>> offsets = List.of(new ArrayList<>(), new ArrayList<>());
    Template sand = null;
    for (Capture capture : captures) {
      List<BlockPos> found = capture.placed.entrySet().stream().filter(e -> e.getValue().is(Blocks.SUSPICIOUS_SAND)).map(Map.Entry::getKey).sorted((a, b) -> b.getY() - a.getY()).toList();
      if (found.size() != 2) throw new IllegalStateException("expected 2 suspicious sand in the desert well, found " + found.size());
      for (int depth = 0; depth < 2; depth++) {
        BlockPos offset = found.get(depth).subtract(WELL);
        if (offset.getY() != -1 - depth) throw new IllegalStateException("suspicious sand " + depth + " at the wrong depth: " + offset);
        offsets.get(depth).add(offset);
      }
      if (sand == null) {
        BlockPos pos = found.get(0);
        CompoundTag nbt = capture.blockEntityTag(pos, gen.registries);
        if (nbt == null || !Compat.string(nbt, "LootTable").equals("minecraft:archaeology/desert_well")) throw new IllegalStateException("suspicious sand without the desert well loot table: " + nbt);
        nbt.remove("LootTable");
        nbt.remove("LootTableSeed");
        sand = new Template();
        sand.blocks.put(BlockPos.ZERO, capture.placed.get(pos));
        sand.blockNbt.put(BlockPos.ZERO, nbt);
        sand.size = new BlockPos(1, 1, 1);
      }
    }
    gen.template(SAND_TEMPLATE, sand);
    String sandFeatures = ", " + sandFeature(offsets.get(0)) + ", " + sandFeature(offsets.get(1));
    //?} else
    /*String sandFeatures = "";*/

    gen.json("worldgen/configured_feature", "minecraft:desert_well", """
      {
        "type": "structure_modernizer:overlay",
        "config": {
          "features": [
            {
              "feature": {
                "type": "structure_modernizer:template",
                "config": {
                  "templates": [{ "data": { "id": "%s" }, "weight": 1 }],
                  "liquid_settings": "ignore_waterlogging",
                  "update_shapes": false
                }
              },
              "placement": [%s]
            }%s
          ]
        }
      }
      """.formatted(WELL_TEMPLATE, offset(new BlockPos(0, -2, 0)), sandFeatures));

    List<String> corners = new ArrayList<>();
    for (int x = -RADIUS; x <= RADIUS; x++) {
      for (int z = -RADIUS; z <= RADIUS; z++) {
        corners.add("""
          {
            "type": "minecraft:any_of",
            "predicates": [%s, %s]
          }
          """.formatted(notAir(x, -1, z), notAir(x, -2, z)));
      }
    }

    gen.json("worldgen/placed_feature", "minecraft:desert_well", """
      {
        "feature": "minecraft:desert_well",
        "placement": [
          { "type": "minecraft:rarity_filter", "chance": 1000 },
          { "type": "minecraft:in_square" },
          { "type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING" },
          { "type": "minecraft:biome" },
          %s,
          {
            "type": "minecraft:environment_scan",
            "direction_of_search": "down",
            "target_condition": %s,
            "max_steps": 32
          },
          {
            "type": "minecraft:block_predicate_filter",
            "predicate": {
              "type": "minecraft:all_of",
              "predicates": [
                { "type": "minecraft:matching_blocks", "blocks": "minecraft:sand" },
                %s
              ]
            }
          }
        ]
      }
      """.formatted(offset(new BlockPos(0, 1, 0)), notAir(0, 0, 0), String.join(",", corners)));
  }

  private static Capture run(int choice) {
    CannedRandom random = new CannedRandom(0.5f, false).script(choice, choice);
    Capture capture = new Capture(random);
    capture.ground = Blocks.SAND.defaultBlockState();
    capture.groundY = WELL.getY() + 1;
    if (!new DesertWellFeature(NoneFeatureConfiguration.CODEC).place(new FeaturePlaceContext<>(Optional.empty(), capture.level(), null, random, ORIGIN, NoneFeatureConfiguration.INSTANCE))) throw new IllegalStateException("desert well was not placed");
    return capture;
  }

  private static String offset(BlockPos offset) {
    return """
      { "type": "structure_modernizer:offset", "x": %d, "y": %d, "z": %d }
      """.formatted(offset.getX(), offset.getY(), offset.getZ());
  }

  private static String notAir(int x, int y, int z) {
    return """
      { "type": "minecraft:not", "predicate": { "type": "minecraft:matching_block_tag", "tag": "minecraft:air", "offset": [%d, %d, %d] } }
      """.formatted(x, y, z);
  }

  //? if >=1.20 {
  private static String sandFeature(List<BlockPos> offsets) {
    return """
      {
        "feature": {
          "type": "structure_modernizer:template",
          "config": {
            "templates": [{ "data": { "id": "%s" }, "weight": 1 }],
            "liquid_settings": "ignore_waterlogging",
            "update_shapes": false,
            "processors": %s
          }
        },
        "placement": [
          {
            "type": "structure_modernizer:randomly_selected",
            "placements": [%s]
          }
        ]
      }
      """.formatted(SAND_TEMPLATE, Processors.list(Processors.rules(Processors.rule(Processors.blockMatch(Blocks.SUSPICIOUS_SAND), Blocks.SUSPICIOUS_SAND.defaultBlockState(), Processors.appendLoot("minecraft:archaeology/desert_well")))), String.join(",", offsets.stream().map(DesertWell::offset).toList()));
  }
  //?}
}
