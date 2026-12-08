package com.ewanhowell.structuremodernizer;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;

public final class HidingPackResources implements PackResources {
  private static final Function<PackResources, PackLocationInfo> LOCATION = PackResources::location;

  private final PackResources pack;
  private final Set<Identifier> hidden;

  public HidingPackResources(PackResources pack, Set<Identifier> hidden) {
    this.pack = pack;
    this.hidden = hidden;
  }

  @Override
  public IoSupplier<InputStream> getRootResource(String... path) {
    return pack.getRootResource(path);
  }

  @Override
  public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
    return hidden.contains(location) ? null : pack.getResource(type, location);
  }

  @Override
  public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
    pack.listResources(type, namespace, directory, (id, supplier) -> {
      if (!hidden.contains(id)) output.accept(id, supplier);
    });
  }

  @Override
  public Set<String> getNamespaces(PackType type) {
    return pack.getNamespaces(type);
  }

  @Override
  public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException {
    return pack.getMetadataSection(type);
  }

  @Override
  public PackLocationInfo location() {
    return LOCATION.apply(pack);
  }

  @Override
  public void close() {
    pack.close();
  }
}
