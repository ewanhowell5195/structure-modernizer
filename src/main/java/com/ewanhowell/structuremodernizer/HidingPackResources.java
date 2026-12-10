package com.ewanhowell.structuremodernizer;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
//? if >=1.20.5
import java.util.function.Function;
import net.minecraft.resources.Identifier;
//? if >=1.20.5
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;

public final class HidingPackResources implements PackResources {
  //? if >=1.20.5 {
  private static final Function<PackResources, PackLocationInfo> LOCATION = PackResources::location;

  //?}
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

  //? if >=1.20.5 {
  @Override
  public PackLocationInfo location() {
    return LOCATION.apply(pack);
  }
  //?} else {
  /*@Override
  public String packId() {
    return pack.packId();
  }

  @Override
  public boolean isBuiltin() {
    return pack.isBuiltin();
  }
  *///?}

  @Override
  public void close() {
    pack.close();
  }
}
