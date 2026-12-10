package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Orientations;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

public final class Shipwreck {
  //? if >=26.2 {
  private static final String PER_CHUNK = "";
  //?} else
  /*private static final String PER_CHUNK = ", \"per_chunk\": true";*/
  private static final List<String> BEACHED = List.of("with_mast", "sideways_full", "sideways_fronthalf", "sideways_backhalf", "rightsideup_full", "rightsideup_fronthalf", "rightsideup_backhalf", "with_mast_degraded", "rightsideup_full_degraded", "rightsideup_fronthalf_degraded", "rightsideup_backhalf_degraded");
  private static final List<String> OCEAN = List.of("with_mast", "upsidedown_full", "upsidedown_fronthalf", "upsidedown_backhalf", "sideways_full", "sideways_fronthalf", "sideways_backhalf", "rightsideup_full", "rightsideup_fronthalf", "rightsideup_backhalf", "with_mast_degraded", "upsidedown_full_degraded", "upsidedown_fronthalf_degraded", "upsidedown_backhalf_degraded", "sideways_full_degraded", "sideways_fronthalf_degraded", "sideways_backhalf_degraded", "rightsideup_full_degraded", "rightsideup_fronthalf_degraded", "rightsideup_backhalf_degraded");
  private static final Map<String, ResourceKey<LootTable>> MARKERS_TO_LOOT = Map.of("map_chest", BuiltInLootTables.SHIPWRECK_MAP, "treasure_chest", BuiltInLootTables.SHIPWRECK_TREASURE, "supply_chest", BuiltInLootTables.SHIPWRECK_SUPPLY);

  private Shipwreck() {}

  public static void generate(Gen gen) {
    if (!OCEAN.containsAll(BEACHED)) throw new IllegalStateException("beached shipwrecks must also be ocean shipwrecks");
    for (String name : OCEAN) gen.template(id(name), withLoot(gen.vanillaNbt("minecraft:shipwreck/" + name)));

    gen.json("worldgen/template_pool", "structure_modernizer:shipwreck", pool(OCEAN));
    gen.json("worldgen/template_pool", "structure_modernizer:shipwreck_beached", pool(BEACHED));

    structure(gen, "shipwreck", "OCEAN_FLOOR_WG", "{ \"heightmap\": \"OCEAN_FLOOR_WG\", \"sampling\": \"mean\"" + PER_CHUNK + " }", "0");
    structure(gen, "shipwreck_beached", "WORLD_SURFACE_WG", "{ \"heightmap\": \"WORLD_SURFACE_WG\", \"sampling\": \"lowest\", \"sink\": 0.5" + PER_CHUNK + " }", "{ \"type\": \"minecraft:uniform\", \"min_inclusive\": 0, \"max_inclusive\": 2 }");
  }

  private static String id(String name) {
    return "structure_modernizer:shipwreck/" + name;
  }

  private static String pool(List<String> names) {
    return Pieces.pool(names.stream().map(name -> Pieces.single(id(name), Processors.UPDATE_SHAPES_LIST)).toArray(String[]::new));
  }

  private static void structure(Gen gen, String name, String heightmap, String height, String lowerBy) {
    gen.json("worldgen/structure", "minecraft:" + name, Pieces.legacyJigsaw(name, "surface_structures", "structure_modernizer:" + name, "apply_waterlogging", """
      {
        "orientations": %s,
        "pivot": { "x": 4, "z": 15 },
        "origin_y": 0,
        "biome_check_heightmap": "%s",
        "height": %s,
        "lower_by": %s
      }
      """.formatted(Orientations.ROTATIONS, heightmap, height, lowerBy)));
  }

  private static BlockPos pos(CompoundTag block) {
    return Compat.blockPos(block, "pos");
  }

  private static CompoundTag withLoot(CompoundTag template) {
    List<CompoundTag> blocks = Compat.compounds(template, "blocks");
    Map<BlockPos, CompoundTag> blockNbt = new HashMap<>();
    for (CompoundTag block : blocks) Compat.compound(block, "nbt").ifPresent(nbt -> blockNbt.put(pos(block), nbt));
    ListTag kept = new ListTag();
    int chests = 0;
    for (CompoundTag block : blocks) {
      CompoundTag nbt = blockNbt.get(pos(block));
      if (nbt == null || !Compat.string(nbt, "id").equals("minecraft:structure_block")) {
        kept.add(block);
        continue;
      }
      String marker = Compat.string(nbt, "metadata");
      ResourceKey<LootTable> loot = MARKERS_TO_LOOT.get(marker);
      CompoundTag chest = blockNbt.get(pos(block).below());
      if (loot == null || chest == null || !Compat.string(chest, "id").equals("minecraft:chest")) throw new IllegalStateException("unexpected shipwreck data marker " + marker + " at " + pos(block));
      chest.putString("LootTable", loot.identifier().toString());
      chests++;
    }
    if (chests == 0) throw new IllegalStateException("shipwreck template without loot chests");
    template.put("blocks", kept);
    return template;
  }
}
