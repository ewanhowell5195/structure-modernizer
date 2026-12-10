package com.ewanhowell.structuremodernizer.harness;

import com.ewanhowell.structuremodernizer.StructureModernizer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.storage.LevelResource;
//? if >=1.21.10 {
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
//?}

public class WorldHarness implements ModInitializer {
  private static final int MAX_CANDIDATES = 20000;
  private static final int MAX_RING = 1500;
  private static final int MARGIN = 2;
  private static final Comparator<ChunkPos> ORDER = Comparator.comparingInt(WorldHarness::x).thenComparingInt(WorldHarness::z);

  private record Area(String structure, ServerLevel level, ChunkPos start, int x0, int z0, int x1, int z1) {}

  @Override
  public void onInitialize() {
    int starts = Integer.getInteger("structure_modernizer.harness.starts", 5);
    ServerLifecycleEvents.SERVER_STARTED.register(server -> {
      List<Area> areas = areas(server, starts);
      for (ServerLevel level : levels(server)) generate(level, areas.stream().filter(a -> a.level == level).toList());
      try {
        Files.write(server.getWorldPath(LevelResource.ROOT).resolve("harness-areas.txt"), areas.stream().map(a -> a.level.dimension().identifier() + " " + a.x0 + " " + a.z0 + " " + a.x1 + " " + a.z1 + " " + a.structure + "@" + x(a.start) + "," + z(a.start)).toList());
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
      server.saveEverything(false, true, true);
      server.halt(false);
    });
  }

  private static List<Area> areas(MinecraftServer server, int wanted) {
    //? if >=1.21.10 {
    List<Holder.Reference<Structure>> structures = server.registryAccess().lookupOrThrow(Registries.STRUCTURE).listElements().filter(WorldHarness::ours).sorted(Comparator.comparing(h -> h.key().identifier().toString())).toList();
    //?} else
    /*List<Holder.Reference<Structure>> structures = server.registryAccess().lookupOrThrow(Registries.STRUCTURE).holders().filter(WorldHarness::ours).sorted(Comparator.comparing(h -> h.key().identifier().toString())).toList();*/
    if (structures.isEmpty()) throw new IllegalStateException("no structures use this mod's types");
    List<Area> areas = new ArrayList<>();
    for (Holder.Reference<Structure> holder : structures) {
      for (ServerLevel level : levels(server)) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (StructurePlacement placement : state.getPlacementsForStructure(holder)) {
          int found = 0;
          int tried = 0;
          for (ChunkPos chunkPos : candidates(placement, state)) {
            if (found >= wanted || tried++ >= MAX_CANDIDATES) break;
            StructureStart start = start(server, level, holder, chunkPos);
            if (!start.isValid()) continue;
            BoundingBox box = start.getBoundingBox();
            Area area = new Area(holder.key().identifier().toString(), level, chunkPos, box.minX() >> 4, box.minZ() >> 4, box.maxX() >> 4, box.maxZ() >> 4);
            if (touchesGenerated(area)) continue;
            areas.add(area);
            found++;
          }
          if (found == 0) throw new IllegalStateException("found no start of " + holder.key().identifier() + " in " + level.dimension().identifier());
          System.out.println("[harness] " + holder.key().identifier() + " " + level.dimension().identifier() + " " + found + " starts");
        }
      }
    }
    return areas;
  }

  private static List<ServerLevel> levels(MinecraftServer server) {
    List<ServerLevel> levels = new ArrayList<>();
    server.getAllLevels().forEach(levels::add);
    levels.sort(Comparator.comparing(l -> l.dimension().identifier().toString()));
    return levels;
  }

  private static boolean ours(Holder.Reference<Structure> holder) {
    return BuiltInRegistries.STRUCTURE_TYPE.getKey(holder.value().type()).getNamespace().equals(StructureModernizer.MOD_ID);
  }

  private static StructureStart start(MinecraftServer server, ServerLevel level, Holder.Reference<Structure> holder, ChunkPos chunkPos) {
    Structure structure = holder.value();
    ChunkGenerator generator = level.getChunkSource().getGenerator();
    RandomState randomState = level.getChunkSource().randomState();
    //? if >=1.21.10 {
    Climate.Sampler sampler = randomState.createClimateSampler(SamplerContext.builder().enableCaches().build());
    return structure.generate(holder, level.dimension(), server.registryAccess(), generator, generator.getBiomeSource(), sampler, randomState, server.getStructureTemplateManager(), level.getSeed(), chunkPos, 0, level, structure.biomes()::contains);
    //?} else
    /*return structure.generate(server.registryAccess(), generator, generator.getBiomeSource(), randomState, server.getStructureManager(), level.getSeed(), chunkPos, 0, level, structure.biomes()::contains);*/
  }

  private static boolean touchesGenerated(Area area) {
    int reach = MARGIN + 2;
    for (int x = area.x0 - reach; x <= area.x1 + reach; x++) for (int z = area.z0 - reach; z <= area.z1 + reach; z++) if (area.level.getChunkSource().getChunk(x, z, ChunkStatus.FEATURES, false) != null) return true;
    return false;
  }

  private static void generate(ServerLevel level, List<Area> areas) {
    if (areas.isEmpty()) return;
    TreeSet<ChunkPos> full = new TreeSet<>(ORDER);
    TreeSet<ChunkPos> decorated = new TreeSet<>(ORDER);
    for (Area area : areas) {
      for (int x = area.x0; x <= area.x1; x++) for (int z = area.z0; z <= area.z1; z++) full.add(new ChunkPos(x, z));
      for (int x = area.x0 - MARGIN; x <= area.x1 + MARGIN; x++) for (int z = area.z0 - MARGIN; z <= area.z1 + MARGIN; z++) decorated.add(new ChunkPos(x, z));
    }
    long began = System.currentTimeMillis();
    for (ChunkPos chunkPos : decorated) level.getChunkSource().getChunk(x(chunkPos), z(chunkPos), ChunkStatus.FEATURES, true);
    for (ChunkPos chunkPos : full) level.getChunkSource().getChunk(x(chunkPos), z(chunkPos), ChunkStatus.FULL, true);
    System.out.println("[harness] " + level.dimension().identifier() + " generated " + full.size() + " chunks (" + decorated.size() + " decorated) in " + (System.currentTimeMillis() - began) + " ms");
  }

  private static Iterable<ChunkPos> candidates(StructurePlacement placement, ChunkGeneratorStructureState state) {
    if (placement instanceof ConcentricRingsStructurePlacement rings) return state.getRingPositionsFor(rings);
    if (!(placement instanceof RandomSpreadStructurePlacement spread)) throw new IllegalStateException("unsupported placement " + placement);
    return () -> new Iterator<>() {
      private int ring = 0;
      private int x = 0;
      private int z = 0;
      private ChunkPos next = advance();

      private ChunkPos advance() {
        while (ring <= MAX_RING) {
          ChunkPos chunkPos = spread.getPotentialStructureChunk(state.getLevelSeed(), x * spread.spacing(), z * spread.spacing());
          step();
          if (placement.isStructureChunk(state, WorldHarness.x(chunkPos), WorldHarness.z(chunkPos))) return chunkPos;
        }
        return null;
      }

      private void step() {
        do {
          z++;
          if (z > ring) {
            z = -ring;
            x++;
          }
          if (x > ring) {
            ring++;
            x = -ring;
            z = -ring;
          }
        } while (Math.max(Math.abs(x), Math.abs(z)) != ring);
      }

      @Override
      public boolean hasNext() {
        return next != null;
      }

      @Override
      public ChunkPos next() {
        ChunkPos current = next;
        next = advance();
        return current;
      }
    };
  }

  private static int x(ChunkPos chunkPos) {
    return chunkPos.getMinBlockX() >> 4;
  }

  private static int z(ChunkPos chunkPos) {
    return chunkPos.getMinBlockZ() >> 4;
  }
}
