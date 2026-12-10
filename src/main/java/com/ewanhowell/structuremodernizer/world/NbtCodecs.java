package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

public final class NbtCodecs {
  private NbtCodecs() {}

  public static <T> T read(CompoundTag tag, String key, Codec<T> codec) {
    return read(tag, key, codec, NbtOps.INSTANCE);
  }

  public static <T> T read(CompoundTag tag, String key, Codec<T> codec, DynamicOps<Tag> ops) {
    if (!tag.contains(key)) throw new IllegalStateException("missing " + key + " in " + tag);
    return Compat.orThrow(codec.parse(ops, tag.get(key)), error -> new IllegalStateException("invalid " + key + ": " + error));
  }

  public static <T> Optional<T> readOptional(CompoundTag tag, String key, Codec<T> codec, DynamicOps<Tag> ops) {
    return tag.contains(key) ? Optional.of(read(tag, key, codec, ops)) : Optional.empty();
  }

  public static <T> void store(CompoundTag tag, String key, Codec<T> codec, T value) {
    store(tag, key, codec, NbtOps.INSTANCE, value);
  }

  public static <T> void store(CompoundTag tag, String key, Codec<T> codec, DynamicOps<Tag> ops, T value) {
    tag.put(key, Compat.orThrow(codec.encodeStart(ops, value), error -> new IllegalStateException("cannot write " + key + ": " + error)));
  }
}
