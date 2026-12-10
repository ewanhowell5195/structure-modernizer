package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Orientations;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

public final class OceanRuin {
  private static final int[] SMALL = {1, 2, 3, 4, 5, 6, 7, 8};
  private static final int[] BIG_COLD = {1, 2, 3, 8};
  private static final int[] BIG_WARM = {4, 5, 6, 7};
  private static final int SMALL_WEIGHT = 7;
  private static final int BIG_WEIGHT = 6;
  private static final String LARGE_GROUP = "large";
  private static final BlockState DROWNED_MARKER = Blocks.STRUCTURE_VOID.defaultBlockState();

  private OceanRuin() {}

  public static void generate(Gen gen) {
    Set<String> rottable = new TreeSet<>();
    List<String> warmSmall = new ArrayList<>();
    List<String> coldSmall = new ArrayList<>();
    for (int i : SMALL) {
      warmSmall.add(Pieces.single(ruin(gen, "warm_" + i, false, rottable), "structure_modernizer:ocean_ruin/warm_small"));
      coldSmall.add(Pieces.list(
        Pieces.single(ruin(gen, "brick_" + i, false, rottable), "structure_modernizer:ocean_ruin/cold_small"),
        Pieces.single(ruin(gen, "cracked_" + i, false, rottable), "structure_modernizer:ocean_ruin/cold_cracked"),
        Pieces.single(ruin(gen, "mossy_" + i, false, rottable), "structure_modernizer:ocean_ruin/cold_mossy")
      ));
    }
    List<String> warmBig = new ArrayList<>();
    for (int i : BIG_WARM) warmBig.add(large(ruin(gen, "big_warm_" + i, true, rottable), "structure_modernizer:ocean_ruin/warm_big"));
    List<String> coldBig = new ArrayList<>();
    for (int i : BIG_COLD) {
      coldBig.add(Pieces.list(
        large(ruin(gen, "big_brick_" + i, true, rottable), "structure_modernizer:ocean_ruin/cold_big"),
        Pieces.single(ruin(gen, "big_cracked_" + i, true, rottable), "structure_modernizer:ocean_ruin/cold_cracked"),
        Pieces.single(ruin(gen, "big_mossy_" + i, true, rottable), "structure_modernizer:ocean_ruin/cold_mossy")
      ));
    }

    //? if >=1.20 {
    processors(gen, "warm_small", 0.8f, Blocks.SAND, Blocks.SUSPICIOUS_SAND, BuiltInLootTables.OCEAN_RUIN_WARM_ARCHAEOLOGY, rottable);
    processors(gen, "warm_big", 0.9f, Blocks.SAND, Blocks.SUSPICIOUS_SAND, BuiltInLootTables.OCEAN_RUIN_WARM_ARCHAEOLOGY, rottable);
    processors(gen, "cold_small", 0.8f, Blocks.GRAVEL, Blocks.SUSPICIOUS_GRAVEL, BuiltInLootTables.OCEAN_RUIN_COLD_ARCHAEOLOGY, rottable);
    processors(gen, "cold_big", 0.9f, Blocks.GRAVEL, Blocks.SUSPICIOUS_GRAVEL, BuiltInLootTables.OCEAN_RUIN_COLD_ARCHAEOLOGY, rottable);
    processors(gen, "cold_cracked", 0.7f, Blocks.GRAVEL, Blocks.SUSPICIOUS_GRAVEL, BuiltInLootTables.OCEAN_RUIN_COLD_ARCHAEOLOGY, rottable);
    processors(gen, "cold_mossy", 0.5f, Blocks.GRAVEL, Blocks.SUSPICIOUS_GRAVEL, BuiltInLootTables.OCEAN_RUIN_COLD_ARCHAEOLOGY, rottable);
    //?} else {
    /*processors(gen, "warm_small", 0.8f, null, null, null, rottable);
    processors(gen, "warm_big", 0.9f, null, null, null, rottable);
    processors(gen, "cold_small", 0.8f, null, null, null, rottable);
    processors(gen, "cold_big", 0.9f, null, null, null, rottable);
    processors(gen, "cold_cracked", 0.7f, null, null, null, rottable);
    processors(gen, "cold_mossy", 0.5f, null, null, null, rottable);
    *///?}

    structure(gen, "warm", warmSmall, warmBig);
    structure(gen, "cold", coldSmall, coldBig);
  }

  private static String large(String location, String processors) {
    return Pieces.element("structure_modernizer:limited_pool_element", location, processors, Map.of("group", LARGE_GROUP));
  }

  private static String ruin(Gen gen, String name, boolean big, Set<String> rottable) {
    Template template = gen.vanillaTemplate("minecraft:underwater_ruin/" + name);
    for (BlockState state : template.blocks.values()) {
      if (state.is(DROWNED_MARKER.getBlock()) || state.is(Blocks.CHEST)) throw new IllegalStateException("ocean ruin " + name + " already holds " + state);
      if (!state.isAir() && !state.is(Blocks.STRUCTURE_BLOCK)) rottable.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    }
    ResourceKey<LootTable> loot = big ? BuiltInLootTables.UNDERWATER_RUIN_BIG : BuiltInLootTables.UNDERWATER_RUIN_SMALL;
    template.dataMarkers().forEach((pos, marker) -> {
      template.blockNbt.remove(pos);
      if (marker.equals("chest")) {
        template.blocks.put(pos, Blocks.CHEST.defaultBlockState());
        template.blockNbt.put(pos, Pieces.chest(Compat.lootTable(loot)));
      } else if (marker.equals("drowned")) {
        template.blocks.put(pos, DROWNED_MARKER);
      } else {
        throw new IllegalStateException("unexpected ocean ruin data marker " + marker + " in " + name);
      }
    });
    String id = "structure_modernizer:ocean_ruin/" + name;
    gen.template(id, template);
    return id;
  }

  private static void processors(Gen gen, String name, float integrity, Block candidate, Block suspicious, ResourceKey<LootTable> loot, Set<String> rottable) {
    List<String> processors = new ArrayList<>();
    processors.add("{ \"processor_type\": \"minecraft:block_rot\", \"integrity\": " + integrity + ", \"rottable_blocks\": [" + rottable.stream().map(block -> "\"" + block + "\"").collect(Collectors.joining(", ")) + "] }");
    processors.add(Processors.IGNORE_AIR);
    if (suspicious != null) processors.add(Processors.capped("5", Processors.rules(Processors.rule(Processors.blockMatch(candidate), suspicious.defaultBlockState(), Processors.appendLoot(Compat.lootTable(loot))))));
    processors.add("{ \"processor_type\": \"structure_modernizer:spawn_entity\", \"blocks\": " + Pieces.block(DROWNED_MARKER) + ", \"entity\": { \"id\": \"minecraft:drowned\", \"PersistenceRequired\": true } }");
    processors.add("{ \"processor_type\": \"structure_modernizer:post_process\", \"block_ticks\": { \"blocks\": [\"minecraft:sand\", \"minecraft:gravel\"" + (suspicious == null ? "" : ", \"" + BuiltInRegistries.BLOCK.getKey(suspicious) + "\"") + "], \"delay\": 2 } }");
    processors.add("{ \"processor_type\": \"structure_modernizer:update_shapes\", \"skip\": [\"minecraft:chest\", \"minecraft:water\", \"minecraft:air\"] }");
    gen.json("worldgen/processor_list", "structure_modernizer:ocean_ruin/" + name, Processors.list(processors));
  }

  private static void structure(Gen gen, String temperature, List<String> small, List<String> big) {
    String smallPool = "structure_modernizer:ocean_ruin/" + temperature + "_small";
    List<String> start = new ArrayList<>();
    for (String element : small) start.add(Pieces.weighted(SMALL_WEIGHT, element));
    for (String element : big) start.add(Pieces.weighted(BIG_WEIGHT, element));
    gen.json("worldgen/template_pool", "structure_modernizer:ocean_ruin/" + temperature, Pieces.pool("minecraft:empty", start));
    gen.json("worldgen/template_pool", smallPool, Pieces.pool(small.toArray(String[]::new)));

    JsonObject structure = Pieces.legacyJigsaw("ocean_ruin_" + temperature, "surface_structures", "structure_modernizer:ocean_ruin/" + temperature, "apply_waterlogging", """
      {
        "orientations": %s,
        "pivot": { "x": 0, "z": 0 },
        "origin_y": 0,
        "biome_check_heightmap": "OCEAN_FLOOR_WG",
        "height": { "heightmap": "OCEAN_FLOOR_WG", "sampling": "settled", "per_chunk": true }
      }
      """.formatted(Orientations.ROTATIONS));
    structure.add("scatter", JsonParser.parseString("""
      {
        "pool": "%s",
        "around_group": "%s",
        "chance": 0.9,
        "count": { "type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 8 },
        "cell_size": 16,
        "jitter": { "type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 8 }
      }
      """.formatted(smallPool, LARGE_GROUP)));
    gen.json("worldgen/structure", "minecraft:ocean_ruin_" + temperature, structure);
  }
}
