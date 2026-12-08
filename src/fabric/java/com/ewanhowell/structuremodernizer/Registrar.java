package com.ewanhowell.structuremodernizer;

import java.util.function.Supplier;
import net.minecraft.core.Registry;

public final class Registrar {
  private Registrar() {}

  public static <T, V extends T> Supplier<V> register(Registry<T> registry, String name, Supplier<V> value) {
    V registered = Registry.register(registry, StructureModernizer.id(name), value.get());
    return () -> registered;
  }
}
