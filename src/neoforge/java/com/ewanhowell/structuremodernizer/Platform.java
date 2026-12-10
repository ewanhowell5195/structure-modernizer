package com.ewanhowell.structuremodernizer;

import java.util.Set;
import java.util.TreeSet;
import net.minecraft.server.packs.PackResources;
//? if >=1.21.11 {
import net.neoforged.fml.classloading.transformation.ClassProcessorSet;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.transformation.ClassProcessor;
import org.objectweb.asm.Type;
//?} else {
/*import cpw.mods.modlauncher.Launcher;
import cpw.mods.modlauncher.TransformerHolder;
import cpw.mods.modlauncher.api.ITransformer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
*///?}

public final class Platform {
  //? if <1.21.11 {
  /*private static List<ITransformer<?>> transformers;
  *///?}

  private Platform() {}

  public static String modId(PackResources pack) {
    return pack.packId().startsWith("mod/") ? pack.packId().substring(4) : null;
  }

  public static Set<String> transformerOwners(String className) {
    Set<String> owners = new TreeSet<>();
    //? if >=1.21.11 {
    ClassProcessorSet processors = (ClassProcessorSet) Fallbacks.field(Fallbacks.field(FMLLoader.getCurrent().getCurrentClassLoader(), "classTransformer"), "processors");
    for (ClassProcessor processor : processors.transformersFor(Type.getObjectType(className.replace('.', '/')), false, null)) if (!processor.getClass().getName().startsWith("net.neoforged.")) owners.add("class processor " + processor.name());
    //?} else {
    /*for (ITransformer<?> transformer : transformers()) {
      if (transformer.getClass().getName().startsWith("net.neoforged.neoforge.") || transformer.targets().stream().noneMatch(target -> target.className().equals(className))) continue;
      Module module = transformer.getClass().getModule();
      owners.add("coremod " + (!Arrays.equals(transformer.labels(), ITransformer.DEFAULT_LABEL) ? transformer.labels()[0] : module.isNamed() ? module.getName() : transformer.getClass().getName()));
    }
    *///?}
    return owners;
  }
  //? if <1.21.11 {

  /*private static List<ITransformer<?>> transformers() {
    if (transformers != null) return transformers;
    List<ITransformer<?>> all = new ArrayList<>();
    for (Object list : ((Map<?, ?>) Fallbacks.field(Fallbacks.field(Launcher.INSTANCE, "transformStore"), "transformers")).values()) for (Object targets : ((Map<?, ?>) Fallbacks.field(list, "transformers")).values()) for (Object transformer : (List<?>) targets) all.add((ITransformer<?>) (transformer instanceof TransformerHolder<?> holder ? Fallbacks.field(holder, "wrapped") : transformer));
    transformers = all;
    return all;
  }
  *///?}
}
