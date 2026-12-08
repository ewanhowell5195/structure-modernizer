package com.ewanhowell.structuremodernizer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;

final class OtherMods {
  private static final Set<String> UNCHANGED_OUTPUT_MIXINS = Set.of("com.ishland.c2me.fixes.worldgen.threading_issues.mixin.");
  private static final String LITHOSTITCHED = "lithostitched";
  private static final String LITHOSTITCHED_MIXINS = "dev.worldgen.lithostitched.mixin.";
  private static final String ANY = "#";
  private static final Map<String, List<String>> LITHOSTITCHED_LISTS = Map.ofEntries(
    Map.entry("swamp_hut", List.of("swamp_hut")),
    Map.entry("desert_pyramid", List.of("desert_temple")),
    Map.entry("jungle_pyramid", List.of("jungle_temple")),
    Map.entry("buried_treasure", List.of("buried_treasure")),
    Map.entry("igloo", List.of("igloo")),
    Map.entry("shipwreck", List.of("shipwreck")),
    Map.entry("ocean_ruin_cold", List.of("ocean_ruin_cold", "ocean_ruin_warm")),
    Map.entry("ruined_portal", List.of("ruined_portal")),
    Map.entry("nether_fossil", List.of("nether_fossil")),
    Map.entry("end_city", List.of("end_city")),
    Map.entry("mineshaft", List.of("mineshaft")),
    Map.entry("fortress", List.of("nether_fortress")),
    Map.entry("stronghold", List.of("stronghold")),
    Map.entry("monument", List.of("ocean_monument")),
    Map.entry("mansion", List.of("woodland_mansion"))
  );
  private static final Map<String, String> LITHOSTITCHED_MODIFIERS = Map.of("add_processor_list_processors", "processor_lists", "add_structure_templates", "targets");

  private OtherMods() {}

  static boolean ignoresMixins(String mixinPackage) {
    return UNCHANGED_OUTPUT_MIXINS.contains(mixinPackage) || LITHOSTITCHED_MIXINS.equals(mixinPackage);
  }

  static boolean lithostitchedLoaded(List<String> mixinPackages) {
    return mixinPackages.contains(LITHOSTITCHED_MIXINS);
  }

  static Set<String> lithostitchedCauses(Identifier firstId, Map<String, Set<String>> touched) {
    Set<String> causes = new TreeSet<>();
    List<String> lists = LITHOSTITCHED_LISTS.getOrDefault(firstId.getPath(), List.of());
    if (lists.isEmpty()) return causes;
    touched.forEach((name, packs) -> {
      if (name.equals(ANY) || lists.stream().anyMatch(list -> name.equals(list) || name.startsWith(list + "/"))) causes.addAll(packs);
    });
    return causes;
  }

  static Map<String, Set<String>> lithostitchedLists(List<PackResources> packs) {
    Map<String, Set<String>> touched = new HashMap<>();
    for (PackResources pack : packs) {
      String cause = "pack " + pack.packId();
      if (!LITHOSTITCHED.equals(Platform.modId(pack))) {
        pack.listResources(PackType.SERVER_DATA, LITHOSTITCHED, "worldgen/processor_list", (file, supplier) -> add(touched, file, "worldgen/processor_list/", cause));
        pack.listResources(PackType.SERVER_DATA, LITHOSTITCHED, "lithostitched/template_list", (file, supplier) -> add(touched, file, "lithostitched/template_list/", cause));
      }
      for (String namespace : pack.getNamespaces(PackType.SERVER_DATA)) pack.listResources(PackType.SERVER_DATA, namespace, "lithostitched/worldgen_modifier", (file, supplier) -> {
        if (!file.getPath().endsWith(".json")) return;
        try (InputStream in = supplier.get(); Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
          for (String target : modifierTargets(JsonParser.parseReader(reader))) touched.computeIfAbsent(target, key -> new TreeSet<>()).add(cause);
        } catch (IOException e) {
          throw new UncheckedIOException("could not read " + file + " from " + pack.packId(), e);
        }
      });
    }
    return touched;
  }

  private static void add(Map<String, Set<String>> touched, Identifier file, String folder, String cause) {
    if (file.getPath().endsWith(".json")) touched.computeIfAbsent(file.getPath().substring(folder.length(), file.getPath().length() - 5), key -> new TreeSet<>()).add(cause);
  }

  private static List<String> modifierTargets(JsonElement json) {
    List<String> targets = new ArrayList<>();
    if (!json.isJsonObject() || !json.getAsJsonObject().has("type")) return targets;
    JsonObject modifier = json.getAsJsonObject();
    Identifier type = Identifier.tryParse(modifier.get("type").getAsString());
    if (type == null || !type.getNamespace().equals(LITHOSTITCHED) || !LITHOSTITCHED_MODIFIERS.containsKey(type.getPath())) return targets;
    JsonElement field = modifier.get(LITHOSTITCHED_MODIFIERS.get(type.getPath()));
    if (field == null) throw new IllegalStateException(type + " modifier has no " + LITHOSTITCHED_MODIFIERS.get(type.getPath()));
    List<JsonElement> values = new ArrayList<>();
    if (field.isJsonArray()) field.getAsJsonArray().forEach(values::add);
    else values.add(field);
    for (JsonElement value : values) {
      String target = value.getAsString();
      if (target.startsWith("#")) targets.add(ANY);
      else {
        Identifier id = Identifier.parse(target);
        if (id.getNamespace().equals(LITHOSTITCHED)) targets.add(id.getPath());
      }
    }
    return targets;
  }
}
