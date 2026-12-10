package com.ewanhowell.structuremodernizer;

//? if <1.19.3
/*import java.io.FileNotFoundException;*/
import java.io.IOException;
import java.io.InputStream;
//? if <1.19.3
/*import java.util.Collection;*/
import java.util.Set;
//? if >=1.20.5
import java.util.function.Function;
//? if <1.19.3
/*import java.util.function.Predicate;*/
import net.minecraft.resources.Identifier;
//? if >=1.20.5
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
//? if >=1.19.3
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

  //? if >=1.19.3 {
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
  //?} else {
  /*@Override
  public InputStream getRootResource(String file) throws IOException {
    return pack.getRootResource(file);
  }

  @Override
  public InputStream getResource(PackType type, Identifier location) throws IOException {
    if (hidden.contains(location)) throw new FileNotFoundException(location.toString());
    return pack.getResource(type, location);
  }

  @Override
  public Collection<Identifier> getResources(PackType type, String namespace, String path, Predicate<Identifier> filter) {
    return pack.getResources(type, namespace, path, id -> !hidden.contains(id) && filter.test(id));
  }

  @Override
  public boolean hasResource(PackType type, Identifier location) {
    return !hidden.contains(location) && pack.hasResource(type, location);
  }
  *///?}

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
  //?} else if >=1.19.3 {
  /*@Override
  public String packId() {
    return pack.packId();
  }

  @Override
  public boolean isBuiltin() {
    return pack.isBuiltin();
  }
  *///?} else {
  /*@Override
  public String getName() {
    return pack.getName();
  }
  *///?}

  @Override
  public void close() {
    pack.close();
  }
}
