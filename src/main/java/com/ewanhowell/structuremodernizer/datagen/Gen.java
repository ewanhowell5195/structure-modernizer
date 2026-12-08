package com.ewanhowell.structuremodernizer.datagen;

import com.google.common.hash.Hashing;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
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
  final List<CompletableFuture<?>> writes = new ArrayList<>();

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
    String resource = "/data/" + identifier.getNamespace() + "/structure/" + identifier.getPath() + ".nbt";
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
    writes.add(DataProvider.saveStable(cache, json, path(folder, id, ".json")));
  }
}
