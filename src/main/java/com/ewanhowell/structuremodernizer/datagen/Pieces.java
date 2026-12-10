package com.ewanhowell.structuremodernizer.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.phys.Vec3;

public final class Pieces {
  public static final BoundingBox WORLD_BB = new BoundingBox(-100000, -1000, -100000, 100000, 1000, 100000);
  public static final String EMPTY_ELEMENT = "{ \"element_type\": \"minecraft:empty_pool_element\" }";

  private Pieces() {}

  public static BlockPos worldPos(StructurePiece piece, int x, int y, int z) {
    try {
      Method m = StructurePiece.class.getDeclaredMethod("getWorldPos", int.class, int.class, int.class);
      m.setAccessible(true);
      return ((BlockPos) m.invoke(piece, x, y, z)).immutable();
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
  }

  public static void setField(Object target, Class<?> owner, String name, Object value) {
    try {
      Field f = owner.getDeclaredField(name);
      f.setAccessible(true);
      f.set(target, value);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
  }

  public static CompoundTag chest(String lootTable) {
    CompoundTag tag = new CompoundTag();
    tag.putString("id", "minecraft:chest");
    tag.putString("LootTable", lootTable);
    return tag;
  }

  public static Template.EntityInfo mob(BlockPos pos, String id, boolean persistent) {
    CompoundTag tag = new CompoundTag();
    tag.putString("id", id);
    if (persistent) tag.putBoolean("PersistenceRequired", true);
    return new Template.EntityInfo(Vec3.atBottomCenterOf(pos), tag);
  }

  public static Object getField(Object target, Class<?> owner, String name) {
    try {
      Field f = owner.getDeclaredField(name);
      f.setAccessible(true);
      return f.get(target);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
  }

  public static Template markFillColumns(Template shallow, Template deep, BlockState fill, BlockState marker) {
    if (shallow.blocks.containsValue(marker)) throw new IllegalStateException("fill marker " + marker + " already used by the piece");
    Map<Long, BlockPos> tops = new HashMap<>();
    for (Map.Entry<BlockPos, BlockState> e : deep.blocks.entrySet()) {
      if (shallow.blocks.containsKey(e.getKey())) continue;
      if (e.getValue() != fill) throw new IllegalStateException("unexpected fill column block " + e.getValue() + " at " + e.getKey());
      tops.merge((long) e.getKey().getZ() << 32 | e.getKey().getX() & 0xFFFFFFFFL, e.getKey(), (a, b) -> a.getY() >= b.getY() ? a : b);
    }
    Template out = shallow.copy();
    for (BlockPos top : tops.values()) out.blocks.put(top, marker);
    return out;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public static String stateJson(BlockState state) {
    String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    if (state == state.getBlock().defaultBlockState()) return state(name);
    String props = state.getProperties().stream().map(p -> "\"" + p.getName() + "\": \"" + ((Property) p).getName(state.getValue(p)) + "\"").collect(Collectors.joining(", "));
    //? if >=26.3 {
    return "{ \"id\": \"" + name + "\", \"properties\": { " + props + " } }";
    //?} else
    /*return "{ \"Name\": \"" + name + "\", \"Properties\": { " + props + " } }";*/
  }

  public static String block(BlockState state) {
    return "\"" + BuiltInRegistries.BLOCK.getKey(state.getBlock()) + "\"";
  }

  public static String state(String name) {
    //? if >=26.3 {
    return "\"" + name + "\"";
    //?} else
    /*return "{ \"Name\": \"" + name + "\" }";*/
  }

  public static String spawn(String type, int min, int max, int weight) {
    //? if >=26.3 {
    String count = min == max ? String.valueOf(min) : "{ \"type\": \"minecraft:uniform\", \"min_inclusive\": " + min + ", \"max_inclusive\": " + max + " }";
    return "{ \"type\": \"" + type + "\", \"count\": " + count + ", \"weight\": " + weight + " }";
    //?} else
    /*return "{ \"type\": \"" + type + "\", \"minCount\": " + min + ", \"maxCount\": " + max + ", \"weight\": " + weight + " }";*/
  }

  public static String single(String location, String processors) {
    return element("minecraft:single_pool_element", location, processors, Map.of());
  }

  public static String element(String type, String location, String processors, Map<String, ?> options) {
    JsonObject element = new JsonObject();
    element.addProperty("element_type", type);
    element.addProperty("location", location);
    element.addProperty("processors", processors);
    element.addProperty("projection", "rigid");
    options.forEach((key, value) -> element.add(key, json(value)));
    return element.toString();
  }

  public static Map<String, Object> options(Object... pairs) {
    if (pairs.length % 2 != 0) throw new IllegalArgumentException("options need key and value pairs, got " + Arrays.toString(pairs));
    Map<String, Object> options = new LinkedHashMap<>();
    for (int i = 0; i < pairs.length; i += 2) options.put((String) pairs[i], pairs[i + 1]);
    return options;
  }

  private static JsonElement json(Object value) {
    if (value instanceof String string) return new JsonPrimitive(string);
    if (value instanceof Number number) return new JsonPrimitive(number);
    if (value instanceof Boolean bool) return new JsonPrimitive(bool);
    if (value instanceof List<?> list) {
      JsonArray array = new JsonArray();
      for (Object item : list) array.add(json(item));
      return array;
    }
    if (value instanceof Map<?, ?> map) {
      JsonObject object = new JsonObject();
      map.forEach((key, item) -> object.add((String) key, json(item)));
      return object;
    }
    throw new IllegalArgumentException("no json form for " + value);
  }

  public static String list(String... elements) {
    return """
      {
        "element_type": "minecraft:list_pool_element",
        "elements": [%s],
        "projection": "rigid"
      }
      """.formatted(String.join(", ", elements));
  }

  public static String weighted(int weight, String element) {
    return "{ \"weight\": " + weight + ", \"element\": " + element + " }";
  }

  public static String pool(String fallback, List<String> entries) {
    return "{ \"fallback\": \"" + fallback + "\", \"elements\": [" + String.join(", ", entries) + "] }";
  }

  public static String pool(String... elements) {
    return pool("minecraft:empty", Arrays.stream(elements).map(e -> weighted(1, e)).toList());
  }

  public static JsonObject legacyJigsaw(String biomes, String step, String pool, String liquid, String placement) {
    return JsonParser.parseString("""
      {
        "type": "structure_modernizer:jigsaw",
        "biomes": "#minecraft:has_structure/%s",
        "spawn_overrides": {},
        "step": "%s",
        "start_pool": "%s",
        "size": 1,
        "start_height": { "absolute": 0 },
        "max_distance_from_center": 80,
        "use_expansion_hack": false,
        "liquid_settings": "%s",
        "legacy_placement": %s
      }
      """.formatted(biomes, step, pool, liquid, placement)).getAsJsonObject();
  }

  public static String fillColumnProcessor(BlockState marker, BlockState fill) {
    return """
      {
        "processor_type": "structure_modernizer:fill_column",
        "replaceable": "#structure_modernizer:column_replaceable",
        "blocks": %s,
        "pillar": %s
      }
      """.formatted(block(marker), stateJson(fill));
  }
}
