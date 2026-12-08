package com.ewanhowell.structuremodernizer.datagen;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class Processors {
  public static final String ALWAYS_TRUE = "{ \"predicate_type\": \"minecraft:always_true\" }";
  public static final String IGNORE_AIR = "{ \"processor_type\": \"minecraft:block_ignore\", \"blocks\": [" + Pieces.stateJson(Blocks.AIR.defaultBlockState()) + "] }";
  public static final String MARK_SHAPES = "{ \"processor_type\": \"structure_modernizer:post_process\", \"update_shapes\": \"#structure_modernizer:shape_check\" }";
  public static final String UPDATE_SHAPES = "{ \"processor_type\": \"structure_modernizer:update_shapes\" }";
  public static final String UPDATE_SHAPES_LIST = "structure_modernizer:update_shapes";

  private Processors() {}

  public static void generate(Gen gen) {
    gen.json("worldgen/processor_list", UPDATE_SHAPES_LIST, list(UPDATE_SHAPES));
  }

  public static String list(String... processors) {
    return list(List.of(processors));
  }

  public static String list(List<String> processors) {
    return "{ \"processors\": [" + String.join(", ", processors) + "] }";
  }

  public static String rules(String... rules) {
    return rules(List.of(rules));
  }

  public static String rules(List<String> rules) {
    return "{ \"processor_type\": \"minecraft:rule\", \"rules\": [" + String.join(", ", rules) + "] }";
  }

  public static String seededRules(List<String> rules) {
    return "{ \"processor_type\": \"structure_modernizer:seeded_rule\", \"rules\": [" + String.join(", ", rules) + "] }";
  }

  public static String capped(String limit, String delegate) {
    return "{ \"processor_type\": \"minecraft:capped\", \"limit\": " + limit + ", \"delegate\": " + delegate + " }";
  }

  public static String rule(String input, BlockState output) {
    return rule(input, ALWAYS_TRUE, output);
  }

  public static String rule(String input, String location, BlockState output) {
    return "{ \"input_predicate\": " + input + ", \"location_predicate\": " + location + ", \"output_state\": " + Pieces.stateJson(output) + " }";
  }

  public static String rule(String input, BlockState output, String blockEntityModifier) {
    return "{ \"input_predicate\": " + input + ", \"location_predicate\": " + ALWAYS_TRUE + ", \"output_state\": " + Pieces.stateJson(output) + ", \"block_entity_modifier\": " + blockEntityModifier + " }";
  }

  public static String blockMatch(Block block) {
    return "{ \"predicate_type\": \"minecraft:block_match\", \"block\": \"" + BuiltInRegistries.BLOCK.getKey(block) + "\" }";
  }

  public static String randomBlockMatch(Block block, Number probability) {
    return "{ \"predicate_type\": \"minecraft:random_block_match\", \"block\": \"" + BuiltInRegistries.BLOCK.getKey(block) + "\", \"probability\": " + probability + " }";
  }

  public static String appendLoot(String lootTable) {
    return "{ \"type\": \"minecraft:append_loot\", \"loot_table\": \"" + lootTable + "\" }";
  }
}
