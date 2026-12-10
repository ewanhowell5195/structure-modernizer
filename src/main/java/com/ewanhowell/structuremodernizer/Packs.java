package com.ewanhowell.structuremodernizer;

import java.io.IOException;
import java.io.InputStream;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;

public final class Packs {
  private Packs() {}

  public interface Opener {
    InputStream get() throws IOException;
  }

  public interface Output {
    void accept(Identifier id, Opener opener);
  }

  public static String id(PackResources pack) {
    //? if >=1.19.3 {
    return pack.packId();
    //?} else
    /*return pack.getName();*/
  }

  public static boolean has(PackResources pack, PackType type, Identifier file) {
    //? if >=1.19.3 {
    return pack.getResource(type, file) != null;
    //?} else
    /*return pack.hasResource(type, file);*/
  }

  public static InputStream open(PackResources pack, PackType type, Identifier file) throws IOException {
    //? if >=1.19.3 {
    return pack.getResource(type, file).get();
    //?} else
    /*return pack.getResource(type, file);*/
  }

  public static void list(PackResources pack, PackType type, String namespace, String directory, Output output) {
    //? if >=1.19.3 {
    pack.listResources(type, namespace, directory, (id, supplier) -> output.accept(id, supplier::get));
    //?} else
    /*for (Identifier id : pack.getResources(type, namespace, directory, file -> file.getPath().lastIndexOf('.') > file.getPath().lastIndexOf('/'))) output.accept(id, () -> pack.getResource(type, id));*/
  }
}
