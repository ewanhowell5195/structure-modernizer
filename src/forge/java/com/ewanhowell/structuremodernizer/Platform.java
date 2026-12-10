package com.ewanhowell.structuremodernizer;

import cpw.mods.modlauncher.Launcher;
import cpw.mods.modlauncher.TransformerHolder;
import cpw.mods.modlauncher.api.ITransformer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.server.packs.PackResources;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.resource.PathPackResources;

public final class Platform {
  private static List<ITransformer<?>> transformers;

  private Platform() {}

  public static String modId(PackResources pack) {
    if (!(pack instanceof PathPackResources path)) return null;
    for (IModFileInfo file : ModList.get().getModFiles()) if (file.getFile().getFilePath().equals(path.getSource())) return file.getMods().get(0).getModId();
    return null;
  }

  public static Set<String> transformerOwners(String className) {
    Set<String> owners = new TreeSet<>();
    for (ITransformer<?> transformer : transformers()) {
      if (transformer.targets().stream().noneMatch(target -> target.getClassName().equals(className))) continue;
      String type = transformer.getClass().getName();
      boolean coremod = type.startsWith("net.minecraftforge.coremod.");
      if (coremod ? transformer.labels()[0].equals("forge") : type.startsWith("net.minecraftforge.")) continue;
      Module module = transformer.getClass().getModule();
      owners.add("coremod " + (!Arrays.equals(transformer.labels(), ITransformer.DEFAULT_LABEL) ? transformer.labels()[0] : module.isNamed() ? module.getName() : type));
    }
    return owners;
  }

  private static List<ITransformer<?>> transformers() {
    if (transformers != null) return transformers;
    List<ITransformer<?>> all = new ArrayList<>();
    for (Object list : ((Map<?, ?>) Fallbacks.field(Fallbacks.field(Launcher.INSTANCE, "transformStore"), "transformers")).values()) for (Object targets : ((Map<?, ?>) Fallbacks.field(list, "transformers")).values()) for (Object transformer : (List<?>) targets) all.add((ITransformer<?>) (transformer instanceof TransformerHolder<?> holder ? Fallbacks.field(holder, "wrapped") : transformer));
    transformers = all;
    return all;
  }
}
