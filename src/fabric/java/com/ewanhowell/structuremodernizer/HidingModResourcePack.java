package com.ewanhowell.structuremodernizer;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.resource.ModResourcePack;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;

public final class HidingModResourcePack implements ModResourcePack {
  private final ModResourcePack pack;
  private final HidingPackResources hiding;

  public HidingModResourcePack(ModResourcePack pack, Set<Identifier> hidden) {
    this.pack = pack;
    this.hiding = new HidingPackResources(pack, hidden);
  }

  @Override
  public ModMetadata getFabricModMetadata() {
    return pack.getFabricModMetadata();
  }

  @Override
  public InputStream getRootResource(String file) throws IOException {
    return hiding.getRootResource(file);
  }

  @Override
  public InputStream getResource(PackType type, Identifier location) throws IOException {
    return hiding.getResource(type, location);
  }

  @Override
  public Collection<Identifier> getResources(PackType type, String namespace, String path, Predicate<Identifier> filter) {
    return hiding.getResources(type, namespace, path, filter);
  }

  @Override
  public boolean hasResource(PackType type, Identifier location) {
    return hiding.hasResource(type, location);
  }

  @Override
  public Set<String> getNamespaces(PackType type) {
    return hiding.getNamespaces(type);
  }

  @Override
  public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException {
    return hiding.getMetadataSection(type);
  }

  @Override
  public String getName() {
    return hiding.getName();
  }

  @Override
  public void close() {
    hiding.close();
  }
}
