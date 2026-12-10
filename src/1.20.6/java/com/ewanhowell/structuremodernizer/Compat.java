package com.ewanhowell.structuremodernizer;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

public final class Compat {
  public static final Codec<IntProvider> INT_PROVIDER_CODEC = IntProvider.CODEC;

  private Compat() {}

  public static int minY(LevelHeightAccessor level) {
    return level.getMinBuildHeight();
  }

  public static int maxY(LevelHeightAccessor level) {
    return level.getMaxBuildHeight() - 1;
  }

  public static boolean couldBiomeExist(Structure.GenerationContext context, int x, int z) {
    return true;
  }

  public static boolean couldBiomeExistAtChunkCenter(Structure.GenerationContext context) {
    return true;
  }

  public static String string(CompoundTag tag, String key) {
    return tag.getString(key);
  }

  public static int integer(CompoundTag tag, String key) {
    return tag.getInt(key);
  }

  public static boolean bool(CompoundTag tag, String key) {
    return tag.getBoolean(key);
  }

  public static Optional<CompoundTag> compound(CompoundTag tag, String key) {
    return tag.contains(key, Tag.TAG_COMPOUND) ? Optional.of(tag.getCompound(key)) : Optional.empty();
  }

  public static List<CompoundTag> compounds(CompoundTag tag, String key) {
    return tag.getList(key, Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast).toList();
  }

  public static BlockPos blockPos(CompoundTag tag, String key) {
    ListTag list = tag.getList(key, Tag.TAG_INT);
    return new BlockPos(list.getInt(0), list.getInt(1), list.getInt(2));
  }

  public static Vec3 vec3(CompoundTag tag, String key) {
    ListTag list = tag.getList(key, Tag.TAG_DOUBLE);
    return new Vec3(list.getDouble(0), list.getDouble(1), list.getDouble(2));
  }

  public static BlockState blockState(CompoundTag tag) {
    return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
  }

  public static int dataVersion() {
    return SharedConstants.getCurrentVersion().getDataVersion().getVersion();
  }

  public static Block stainedGlass(DyeColor color) {
    Identifier id = Identifier.withDefaultNamespace(color.getName() + "_stained_glass");
    return BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(() -> new IllegalStateException("no block " + id));
  }

  public static int resolveY(VerticalAnchor anchor, ChunkGenerator generator, LevelHeightAccessor level) {
    return anchor.resolveY(new WorldGenerationContext(generator, level));
  }

  public static int sample(HeightProvider height, RandomSource random, ChunkGenerator generator, LevelHeightAccessor level) {
    return height.sample(random, new WorldGenerationContext(generator, level));
  }

  public static <T> Optional<Holder.Reference<T>> holder(Registry<T> registry, ResourceKey<T> key) {
    return registry.getHolder(key);
  }

  public static <T> Holder<T> directHolder(T value) {
    return new Holder.Direct<>(value);
  }
}
