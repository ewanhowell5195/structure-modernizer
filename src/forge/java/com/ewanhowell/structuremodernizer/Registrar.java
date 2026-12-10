package com.ewanhowell.structuremodernizer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public final class Registrar {
  private static final Map<ResourceKey<?>, DeferredRegister<?>> REGISTERS = new LinkedHashMap<>();

  private Registrar() {}

  @SuppressWarnings("unchecked")
  public static <T, V extends T> Supplier<V> register(Registry<T> registry, String name, Supplier<V> value) {
    DeferredRegister<T> register = (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry.key(), key -> DeferredRegister.create(registry.key(), StructureModernizer.MOD_ID));
    return register.register(name, value);
  }

  public static void register(IEventBus bus) {
    for (DeferredRegister<?> register : REGISTERS.values()) register.register(bus);
  }
}
