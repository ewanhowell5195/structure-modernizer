package com.ewanhowell.structuremodernizer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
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
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
//? if <1.20.3 {
/*import com.ewanhowell.structuremodernizer.mixin.JigsawStructureAccessor;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
*///?}

public final class Compat {
  public static final Codec<IntProvider> INT_PROVIDER_CODEC = IntProvider.CODEC;
  //? if >=1.20.5 {
  public static final MapCodec<JigsawStructure> JIGSAW_CODEC = JigsawStructure.CODEC;
  //?} else if >=1.20.3 {
  /*public static final MapCodec<JigsawStructure> JIGSAW_CODEC = ((MapCodec.MapCodecCodec<JigsawStructure>) JigsawStructure.CODEC).codec();
  *///?} else {
  /*public static final MapCodec<JigsawStructure> JIGSAW_CODEC = validate(RecordCodecBuilder.<JigsawStructure>mapCodec(i -> i.group(
    Structure.settingsCodec(i),
    StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> ((JigsawStructureAccessor) (Object) s).getStartPool()),
    Identifier.CODEC.optionalFieldOf("start_jigsaw_name").forGetter(s -> ((JigsawStructureAccessor) (Object) s).getStartJigsawName()),
    Codec.intRange(0, 20).fieldOf("size").forGetter(s -> ((JigsawStructureAccessor) (Object) s).getMaxDepth()),
    HeightProvider.CODEC.fieldOf("start_height").forGetter(s -> ((JigsawStructureAccessor) (Object) s).getStartHeight()),
    Codec.BOOL.fieldOf("use_expansion_hack").forGetter(s -> ((JigsawStructureAccessor) (Object) s).getUseExpansionHack()),
    Heightmap.Types.CODEC.optionalFieldOf("project_start_to_heightmap").forGetter(s -> ((JigsawStructureAccessor) (Object) s).getProjectStartToHeightmap()),
    Codec.intRange(1, 128).fieldOf("max_distance_from_center").forGetter(s -> ((JigsawStructureAccessor) (Object) s).getMaxDistanceFromCenter())
  ).apply(i, JigsawStructure::new)), s -> ((JigsawStructureAccessor) (Object) s).getMaxDistanceFromCenter() + (s.terrainAdaptation() == TerrainAdjustment.NONE ? 0 : 12) > 128 ? DataResult.error(() -> "Structure size including terrain adaptation must not exceed 128") : DataResult.success(s));
  *///?}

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
    //? if >=1.19.3 {
    return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
    //?} else
    /*return NbtUtils.readBlockState(tag);*/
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
    //? if >=1.19.3 {
    return registry.getHolder(key);
    //?} else
    /*return registry.getHolder(key).map(holder -> (Holder.Reference<T>) holder);*/
  }

  public static <T> Holder<T> directHolder(T value) {
    return new Holder.Direct<>(value);
  }

  //? if >=1.20.5 {
  public static String lootTable(ResourceKey<LootTable> table) {
    return table.identifier().toString();
  }

  public static <A> Codec<A> validate(Codec<A> codec, Function<A, DataResult<A>> check) {
    return codec.validate(check);
  }

  public static <A> MapCodec<A> validate(MapCodec<A> codec, Function<A, DataResult<A>> check) {
    return codec.validate(check);
  }

  public static <A> Codec<List<A>> listOf(Codec<A> codec, int min, int max) {
    return codec.listOf(min, max);
  }

  public static <A> Codec<A> lazy(Supplier<Codec<A>> codec) {
    return Codec.lazyInitialized(codec);
  }

  public static <R, E extends Throwable> R orThrow(DataResult<R> result, Function<String, E> error) throws E {
    return result.getOrThrow(error);
  }
  //?} else {
  /*public static String lootTable(ResourceKey<LootTable> table) {
    return table.toString();
  }

  public static <A> Codec<A> validate(Codec<A> codec, Function<A, DataResult<A>> check) {
    return codec.flatXmap(check, check);
  }

  public static <A> MapCodec<A> validate(MapCodec<A> codec, Function<A, DataResult<A>> check) {
    return codec.flatXmap(check, check);
  }

  public static <A> Codec<List<A>> listOf(Codec<A> codec, int min, int max) {
    return validate(codec.listOf(), list -> list.size() < min ? DataResult.error(() -> "List is too short: " + list.size() + ", expected range [" + min + "-" + max + "]") : list.size() > max ? DataResult.error(() -> "List is too long: " + list.size() + ", expected range [" + min + "-" + max + "]") : DataResult.success(list));
  }

  public static <A> Codec<A> lazy(Supplier<Codec<A>> codec) {
    return net.minecraft.util.ExtraCodecs.lazyInitializedCodec(codec);
  }

  public static <R, E extends Throwable> R orThrow(DataResult<R> result, Function<String, E> error) throws E {
    Optional<DataResult.PartialResult<R>> failure = result.error();
    if (failure.isPresent()) throw error.apply(failure.get().message());
    return result.result().orElseThrow();
  }
  *///?}

  //? if <1.20.3 {
  /*public static <T> void shuffle(List<T> list, RandomSource random) {
    for (int i = list.size(); i > 1; i--) list.set(i - 1, list.set(random.nextInt(i), list.get(i - 1)));
  }
  *///?}
}
