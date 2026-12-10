package com.ewanhowell.structuremodernizer.datagen;

import com.google.common.hash.Hashing;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

public class Gen {
  public final HolderLookup.Provider registries;
  private final CachedOutput cache;
  private final Path dataRoot;

  Gen(HolderLookup.Provider registries, CachedOutput cache, Path dataRoot) {
    this.registries = registries;
    this.cache = cache;
    this.dataRoot = dataRoot;
  }

  private Path path(String folder, String id, String extension) {
    Identifier identifier = Identifier.parse(id);
    return dataRoot.resolve(identifier.getNamespace()).resolve(folder).resolve(identifier.getPath() + extension);
  }

  public Template vanillaTemplate(String id) {
    return Template.load(vanillaNbt(id));
  }

  public CompoundTag vanillaNbt(String id) {
    Identifier identifier = Identifier.parse(id);
    //? if >=1.21 {
    String resource = "/data/" + identifier.getNamespace() + "/structure/" + identifier.getPath() + ".nbt";
    //?} else
    /*String resource = "/data/" + identifier.getNamespace() + "/structures/" + identifier.getPath() + ".nbt";*/
    try (InputStream in = MinecraftServer.class.getResourceAsStream(resource)) {
      if (in == null) throw new IllegalStateException("missing vanilla template " + resource);
      return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public void template(String id, CompoundTag nbt) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try {
      NbtIo.writeCompressed(nbt, bytes);
      byte[] data = bytes.toByteArray();
      cache.writeIfNeeded(path("structure", id, ".nbt"), data, Hashing.sha1().hashBytes(data));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public void template(String id, Template template) {
    template(id, template.toNbt());
  }

  public void json(String folder, String id, String json) {
    json(folder, id, JsonParser.parseString(json));
  }

  public void json(String folder, String id, JsonElement json) {
    //? if <1.20.5
    /*wrapProviders(json);*/
    //? if <1.19.3
    /*if (folder.equals("worldgen/template_pool")) json = named(json, id);*/
    byte[] data = format(json, "").getBytes(StandardCharsets.UTF_8);
    try {
      cache.writeIfNeeded(path(folder, id, ".json"), data, Hashing.sha1().hashBytes(data));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  //? if <1.19.3 {
  /*private static JsonElement named(JsonElement json, String id) {
    com.google.gson.JsonObject named = new com.google.gson.JsonObject();
    named.addProperty("name", id);
    json.getAsJsonObject().entrySet().forEach(entry -> named.add(entry.getKey(), entry.getValue()));
    return named;
  }
  *///?}

  //? if <1.20.5 {
  /*private static final Map<String, String> WRAPPED_PROVIDERS = Map.of("minecraft:uniform", "min_inclusive", "minecraft:biased_to_bottom", "min_inclusive", "minecraft:clamped", "min_inclusive", "minecraft:clamped_normal", "mean", "minecraft:trapezoid", "min");

  private static void wrapProviders(JsonElement json) {
    if (json.isJsonArray()) for (JsonElement element : json.getAsJsonArray()) wrapProviders(element);
    if (!json.isJsonObject()) return;
    com.google.gson.JsonObject object = json.getAsJsonObject();
    for (Map.Entry<String, JsonElement> entry : object.entrySet()) wrapProviders(entry.getValue());
    JsonElement type = object.get("type");
    if (type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString()) return;
    String key = WRAPPED_PROVIDERS.get(type.getAsString());
    if (key == null || !object.has(key) || !object.get(key).isJsonPrimitive()) return;
    com.google.gson.JsonObject value = new com.google.gson.JsonObject();
    for (String field : List.copyOf(object.keySet())) if (!field.equals("type")) value.add(field, object.remove(field));
    object.add("value", value);
  }

  *///?}
  private static String format(JsonElement json, String indent) {
    if (json.isJsonObject()) {
      List<Map.Entry<String, JsonElement>> entries = json.getAsJsonObject().entrySet().stream().filter(entry -> !entry.getValue().isJsonNull()).sorted(Map.Entry.comparingByKey(DataProvider.KEY_COMPARATOR)).toList();
      if (entries.isEmpty()) return "{}";
      String inner = indent + "  ";
      return entries.stream().map(entry -> inner + primitive(new JsonPrimitive(entry.getKey())) + ": " + format(entry.getValue(), inner)).collect(Collectors.joining(",\n", "{\n", "\n" + indent + "}"));
    }
    if (json.isJsonArray()) {
      JsonArray array = json.getAsJsonArray();
      if (array.isEmpty()) return "[]";
      if (array.asList().stream().allMatch(element -> element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber())) return array.asList().stream().map(Gen::primitive).collect(Collectors.joining(", ", "[", "]"));
      if (array.size() == 1 && array.get(0).isJsonObject()) return "[" + format(array.get(0), indent) + "]";
      String inner = indent + "  ";
      return array.asList().stream().map(element -> inner + format(element, inner)).collect(Collectors.joining(",\n", "[\n", "\n" + indent + "]"));
    }
    return primitive(json);
  }

  private static String primitive(JsonElement json) {
    StringWriter out = new StringWriter();
    try (JsonWriter writer = new JsonWriter(out)) {
      JsonPrimitive value = json.getAsJsonPrimitive();
      if (value.isString()) writer.value(value.getAsString());
      else if (value.isBoolean()) writer.value(value.getAsBoolean());
      else writer.value(value.getAsNumber());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return out.toString();
  }
}
