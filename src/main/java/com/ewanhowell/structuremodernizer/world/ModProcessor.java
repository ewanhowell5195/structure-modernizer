package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
//? if <26.2 {
/*import net.minecraft.core.registries.BuiltInRegistries;
*///?}
//? if <1.20 {
/*import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.level.LevelAccessor;
*///?}

//? if >=26.2 {
public abstract class ModProcessor implements StructureProcessor {
//?} else {
/*public abstract class ModProcessor extends StructureProcessor {
  public boolean evaluatesEntirePieceState() {
    return false;
  }

  @Override
  protected StructureProcessorType<?> getType() {
    return BuiltInRegistries.STRUCTURE_PROCESSOR.stream().filter(type -> type.codec() == codec()).findFirst().orElseThrow(() -> new IllegalStateException(getClass().getName() + " has no registered processor type"));
  }
*///?}

  private final MapCodec<? extends StructureProcessor> codec;
  private volatile Seeded seeded;

  protected ModProcessor(MapCodec<? extends StructureProcessor> codec) {
    this.codec = codec;
  }

  public MapCodec<? extends StructureProcessor> codec() {
    return codec;
  }

  private record Seeded(long seed, PositionalRandomFactory factory) {}

  protected RandomSource random(LevelReader level, BlockPos position) {
    if (!(level instanceof ServerLevelAccessor server)) throw new IllegalStateException(this + " needs a server level, got " + level);
    long seed = server.getLevel().getSeed();
    Seeded current = seeded;
    if (current == null || current.seed() != seed) seeded = current = new Seeded(seed, new XoroshiroRandomSource(seed).forkPositional().fromHashOf(identity(server)).forkPositional());
    return new XoroshiroRandomSource(current.factory().at(position).nextLong());
  }

  private String identity(ServerLevelAccessor level) {
    Set<Map.Entry<ResourceKey<StructureProcessorList>, StructureProcessorList>> lists = level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST).entrySet();
    for (Map.Entry<ResourceKey<StructureProcessorList>, StructureProcessorList> entry : lists) {
      String path = pathIn(entry.getValue().list(), entry.getKey().identifier() + "#", false);
      if (path != null) return path;
    }
    for (Map.Entry<ResourceKey<StructureProcessorList>, StructureProcessorList> entry : lists) {
      String path = pathIn(entry.getValue().list(), entry.getKey().identifier() + "#", true);
      if (path != null) return path;
    }
    return Compat.orThrow(StructureProcessorType.SINGLE_CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, level.registryAccess()), this), error -> new IllegalStateException("cannot encode " + this + ": " + error)).toString();
  }

  private String pathIn(List<StructureProcessor> processors, String prefix, boolean nested) {
    for (int i = 0; i < processors.size(); i++) {
      if (processors.get(i) == this) return prefix + i;
      if (nested && processors.get(i) instanceof DelegatingProcessor delegating) {
        String path = pathIn(delegating.allProcessors(), prefix + i + "/", true);
        if (path != null) return path;
      }
    }
    return null;
  }

  protected static List<StructureTemplate.StructureBlockInfo> replaceMatching(List<StructureTemplate.StructureBlockInfo> blockInfoList, HolderSet<Block> blocks, BiConsumer<StructureTemplate.StructureBlockInfo, List<StructureTemplate.StructureBlockInfo>> replace) {
    List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(blockInfoList.size());
    for (StructureTemplate.StructureBlockInfo info : blockInfoList) {
      if (info.state().is(blocks)) replace.accept(info, out);
      else out.add(info);
    }
    return out;
  }

  protected StructureTemplate.StructureBlockInfo processBlock(Placement placement, StructureTemplate.StructureBlockInfo processedBlockInfo) {
    return processedBlockInfo;
  }

  //? if <1.20 {
  /*public static final ThreadLocal<Deque<List<StructureTemplate.StructureBlockInfo>>> ORIGINALS = ThreadLocal.withInitial(ArrayDeque::new);

  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    return processedBlockInfoList;
  }
  *///?}

  //? if >=1.19.4 && <1.20 {
  /*@Override
  public void finalizeStructure(LevelAccessor level, BlockPos position, BlockPos referencePos, StructurePlaceSettings settings, List<StructureTemplate.StructureBlockInfo> blockInfoList) {
    if (!(level instanceof ServerLevelAccessor server)) throw new IllegalStateException(this + " needs a server level, got " + level);
    List<StructureTemplate.StructureBlockInfo> originals = ORIGINALS.get().peek();
    if (originals == null) throw new IllegalStateException(this + " was finalized outside StructureTemplate.processBlockInfos");
    List<StructureTemplate.StructureBlockInfo> processed = finalizeProcessing(server, position, referencePos, originals, new ArrayList<>(blockInfoList), settings);
    blockInfoList.clear();
    blockInfoList.addAll(processed);
  }

  public static List<StructureTemplate.StructureBlockInfo> finalizeProcessing(StructureProcessor processor, ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    if (processor instanceof ModProcessor mod) return mod.finalizeProcessing(level, position, referencePos, originalBlockInfoList, processedBlockInfoList, settings);
    List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(processedBlockInfoList);
    processor.finalizeStructure(level, position, referencePos, settings, out);
    return out;
  }

  public static List<StructureTemplate.StructureBlockInfo> finishProcessing(LevelAccessor level, BlockPos position, BlockPos referencePos, StructurePlaceSettings settings, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList) {
    return processedBlockInfoList;
  }
  *///?} else if <1.19.4 {
  /*public static List<StructureTemplate.StructureBlockInfo> finalizeProcessing(StructureProcessor processor, ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    return processor instanceof ModProcessor mod ? mod.finalizeProcessing(level, position, referencePos, originalBlockInfoList, processedBlockInfoList, settings) : processedBlockInfoList;
  }

  public static List<StructureTemplate.StructureBlockInfo> finishProcessing(LevelAccessor level, BlockPos position, BlockPos referencePos, StructurePlaceSettings settings, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList) {
    for (StructureProcessor processor : settings.getProcessors()) {
      if (!(processor instanceof ModProcessor mod)) continue;
      if (!(level instanceof ServerLevelAccessor server)) throw new IllegalStateException(mod + " needs a server level, got " + level);
      processedBlockInfoList = mod.finalizeProcessing(server, position, referencePos, originalBlockInfoList, processedBlockInfoList, settings);
    }
    return processedBlockInfoList;
  }
  *///?}

  //? if neoforge && >=26.4.1 {
  /*@Override
  public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos targetPosition, BlockPos referencePos, StructureTemplate.StructureBlockInfo originalBlockInfo, StructureTemplate.StructureBlockInfo processedBlockInfo, StructurePlaceSettings settings, StructureTemplate template) {
    return processBlock(new Placement(level, targetPosition, referencePos, originalBlockInfo.pos(), originalBlockInfo, settings, template), processedBlockInfo);
  }
  *///?} else if neoforge || forge {
  /*@Override
  public StructureTemplate.StructureBlockInfo process(LevelReader level, BlockPos targetPosition, BlockPos referencePos, StructureTemplate.StructureBlockInfo originalBlockInfo, StructureTemplate.StructureBlockInfo processedBlockInfo, StructurePlaceSettings settings, StructureTemplate template) {
    return processBlock(new Placement(level, targetPosition, referencePos, originalBlockInfo.pos(), originalBlockInfo, settings, template), processedBlockInfo);
  }
  *///?} else if >=26.2 {
  @Override
  public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos targetPosition, BlockPos referencePos, BlockPos templateRelativePos, StructureTemplate.StructureBlockInfo processedBlockInfo, StructurePlaceSettings settings) {
    return processBlock(new Placement(level, targetPosition, referencePos, templateRelativePos, null, settings, null), processedBlockInfo);
  }
  //?} else {
  /*@Override
  public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos targetPosition, BlockPos referencePos, StructureTemplate.StructureBlockInfo originalBlockInfo, StructureTemplate.StructureBlockInfo processedBlockInfo, StructurePlaceSettings settings) {
    return processBlock(new Placement(level, targetPosition, referencePos, originalBlockInfo.pos(), originalBlockInfo, settings, null), processedBlockInfo);
  }
  *///?}

  public record Placement(LevelReader level, BlockPos targetPosition, BlockPos referencePos, BlockPos templateRelativePos, StructureTemplate.StructureBlockInfo originalBlockInfo, StructurePlaceSettings settings, StructureTemplate template) {
    public StructureTemplate.StructureBlockInfo apply(StructureProcessor processor, StructureTemplate.StructureBlockInfo processedBlockInfo) {
      //? if neoforge && >=26.4.1 {
      /*return processor.processBlock(level, targetPosition, referencePos, originalBlockInfo, processedBlockInfo, settings, template);
      *///?} else if neoforge || forge {
      /*return processor.process(level, targetPosition, referencePos, originalBlockInfo, processedBlockInfo, settings, template);
      *///?} else if >=26.2 {
      return processor.processBlock(level, targetPosition, referencePos, templateRelativePos, processedBlockInfo, settings);
      //?} else {
      /*return processor.processBlock(level, targetPosition, referencePos, originalBlockInfo, processedBlockInfo, settings);
      *///?}
    }
  }
}
