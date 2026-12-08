package com.ewanhowell.structuremodernizer;

import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.packs.PackResources;

public final class Platform {
  private Platform() {}

  public static String modId(PackResources pack) {
    return FabricLoader.getInstance().isModLoaded(pack.packId()) ? pack.packId() : null;
  }

  public static Set<String> transformerOwners(String className) {
    return Set.of();
  }
}
