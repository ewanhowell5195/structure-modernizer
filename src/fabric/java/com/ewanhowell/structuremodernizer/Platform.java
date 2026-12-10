package com.ewanhowell.structuremodernizer;

import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.packs.PackResources;

public final class Platform {
  private Platform() {}

  public static String modId(PackResources pack) {
    //? if >=1.19.3 {
    return FabricLoader.getInstance().isModLoaded(Packs.id(pack)) ? Packs.id(pack) : null;
    //?} else
    /*return pack instanceof net.fabricmc.fabric.api.resource.ModResourcePack mod ? mod.getFabricModMetadata().getId() : null;*/
  }

  public static Set<String> transformerOwners(String className) {
    return Set.of();
  }
}
