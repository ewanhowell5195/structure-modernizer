package com.ewanhowell.structuremodernizer.datagen;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.21.9
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.ticks.TickContainerAccess;

public class Capture {
  public final Map<BlockPos, BlockState> placed = new LinkedHashMap<>();
  public final List<Map.Entry<BlockPos, BlockState>> setCalls = new ArrayList<>();
  public final Set<BlockPos> destroyed = new HashSet<>();
  private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
  public final Map<BlockPos, BlockState> world = new HashMap<>();
  public static final int NO_GROUND = Integer.MIN_VALUE;
  public int groundY = NO_GROUND;
  public BlockState ground = Blocks.STONE.defaultBlockState();
  public int heightmapY = 0;
  public int minY = -64;
  public boolean stopAtLevel;
  public RandomSource random;
  private final ChunkAccess chunk = new DummyChunk();

  public Capture(RandomSource random) {
    this.random = random;
  }

  public static Capture run(StructurePiece piece, RandomSource random, int groundY) {
    Capture capture = new Capture(random);
    capture.groundY = groundY;
    capture.postProcess(piece);
    return capture;
  }

  public void postProcess(StructurePiece piece) {
    postProcess(piece, Pieces.WORLD_BB);
  }

  public void postProcess(StructurePiece piece, BoundingBox box) {
    piece.postProcess(level(), null, null, random, box, new ChunkPos(0, 0), BlockPos.ZERO);
  }

  public void fillWorld(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
    for (int y = y0; y <= y1; y++) {
      for (int x = x0; x <= x1; x++) {
        for (int z = z0; z <= z1; z++) world.put(new BlockPos(x, y, z), state);
      }
    }
  }

  private BlockState get(BlockPos pos) {
    return placed.getOrDefault(pos, world.getOrDefault(pos, pos.getY() < groundY ? ground : Blocks.AIR.defaultBlockState()));
  }

  private void set(BlockPos pos, BlockState state) {
    BlockPos p = pos.immutable();
    placed.remove(p);
    placed.put(p, state);
    blockEntities.remove(p);
    if (state.hasBlockEntity() && state.getBlock() instanceof EntityBlock entityBlock) {
      BlockEntity be = entityBlock.newBlockEntity(p, state);
      if (be != null) blockEntities.put(p, be);
    }
  }

  public CompoundTag blockEntityTag(BlockPos pos, HolderLookup.Provider registries) {
    BlockEntity be = blockEntities.get(pos);
    if (be == null) return null;
    CompoundTag tag = be.saveWithoutMetadata(registries);
    tag.putString("id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString());
    return tag;
  }

  public WorldGenLevel level() {
    InvocationHandler handler = (proxy, method, args) -> {
      switch (method.getName()) {
        case "setBlock", "setBlockAndUpdate" -> {
          setCalls.add(Map.entry(((BlockPos) args[0]).immutable(), (BlockState) args[1]));
          set((BlockPos) args[0], (BlockState) args[1]);
          return true;
        }
        case "destroyBlock", "removeBlock" -> {
          destroyed.add(((BlockPos) args[0]).immutable());
          set((BlockPos) args[0], Blocks.AIR.defaultBlockState());
          return true;
        }
        case "getBlockState" -> { return get((BlockPos) args[0]); }
        case "getFluidState" -> { return get((BlockPos) args[0]).getFluidState(); }
        case "getBlockEntity" -> {
          BlockEntity be = blockEntities.get(((BlockPos) args[0]).immutable());
          if (args.length < 2) return be;
          return be != null && be.getType() == args[1] ? Optional.of(be) : Optional.empty();
        }
        case "isEmptyBlock" -> { return get((BlockPos) args[0]).isAir(); }
        //? if >=1.21.2 {
        case "getMinY" -> { return minY; }
        case "getMaxY" -> { return 319; }
        //?} else {
        /*case "getMinBuildHeight" -> { return minY; }
        case "getMaxBuildHeight" -> { return 320; }
        *///?}
        case "getSeaLevel" -> { return 63; }
        case "getChunk" -> { return chunk; }
        case "getHeight" -> { return args == null || args.length == 0 ? 384 : heightmapY; }
        case "getHeightmapPos" -> {
          BlockPos p = (BlockPos) args[1];
          return new BlockPos(p.getX(), heightmapY, p.getZ());
        }
        case "isInsideBuildHeight" -> { return true; }
        case "getRandom" -> { return random; }
        case "toString" -> { return "CaptureLevel"; }
        case "hashCode" -> { return System.identityHashCode(proxy); }
        case "equals" -> { return proxy == args[0]; }
        case "getLevel" -> {
          if (stopAtLevel) throw new LevelRequested();
          return null;
        }
        case "scheduleTick" -> { return null; }
        case "addFreshEntity" -> { return false; }
        case "getSeed" -> { return 0L; }
        //? if >=1.19.3 && <1.20
        /*case "enabledFeatures" -> { return net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS; }*/
        //? if >=26.3 {
        case "registryAccess" -> { return new RegistryAccess.ImmutableRegistryAccess(List.of(new MappedRegistry<>(Registries.FEATURE, Lifecycle.stable()))); }
        //?} else if >=1.19.3 {
        /*case "registryAccess" -> { return new RegistryAccess.ImmutableRegistryAccess(List.of(new MappedRegistry<>(Registries.CONFIGURED_FEATURE, Lifecycle.stable()))); }
        *///?} else
        /*case "registryAccess" -> { return new RegistryAccess.ImmutableRegistryAccess(java.util.Map.of(Registries.CONFIGURED_FEATURE, new MappedRegistry<>(Registries.CONFIGURED_FEATURE, Lifecycle.stable(), null))); }*/
        default -> throw new UnsupportedOperationException("capture level does not handle " + method);
      }
    };
    return (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[]{ WorldGenLevel.class }, handler);
  }

  public static class LevelRequested extends RuntimeException {
    LevelRequested() {
      super("the captured code asked for the server level");
    }
  }

  private static class DummyChunk extends ChunkAccess {
    DummyChunk() {
      //? if >=26.4 {
      super(new ChunkPos(0, 0), UpgradeData.EMPTY, LevelHeightAccessor.create(0, 0), new PalettedContainerFactory(null, null, null, null, null, null, null, null), 0L, null, null);
      //?} else if >=1.21.9 {
      /*super(new ChunkPos(0, 0), UpgradeData.EMPTY, LevelHeightAccessor.create(0, 0), new PalettedContainerFactory(null, null, null, null, null, null), 0L, null, null);
      *///?} else
      /*super(new ChunkPos(0, 0), UpgradeData.EMPTY, LevelHeightAccessor.create(0, 0), null, 0L, null, null);*/
    }

    @Override public void markPosForPostProcessing(BlockPos pos) {}
    //? if >=1.21.5 {
    @Override public BlockState setBlockState(BlockPos pos, BlockState state, int flags) { return null; }
    //?} else
    /*@Override public BlockState setBlockState(BlockPos pos, BlockState state, boolean isMoving) { return null; }*/
    @Override public void setBlockEntity(BlockEntity blockEntity) {}
    @Override public void addEntity(Entity entity) {}
    @Override public ChunkStatus getPersistedStatus() { return ChunkStatus.EMPTY; }
    @Override public void removeBlockEntity(BlockPos pos) {}
    @Override public CompoundTag getBlockEntityNbtForSaving(BlockPos pos, HolderLookup.Provider registries) { return null; }
    @Override public TickContainerAccess<Block> getBlockTicks() { return null; }
    @Override public TickContainerAccess<Fluid> getFluidTicks() { return null; }
    //? if >=1.21.2 {
    @Override public ChunkAccess.PackedTicks getTicksForSerialization(long tick) { return null; }
    //?} else
    /*@Override public ChunkAccess.TicksToSave getTicksForSerialization() { return null; }*/
    @Override public BlockState getBlockState(BlockPos pos) { return Blocks.AIR.defaultBlockState(); }
    @Override public FluidState getFluidState(BlockPos pos) { return Blocks.AIR.defaultBlockState().getFluidState(); }
    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    //? if <1.20
    /*@Override public java.util.stream.Stream<BlockPos> getLights() { return java.util.stream.Stream.empty(); }*/
  }
}
