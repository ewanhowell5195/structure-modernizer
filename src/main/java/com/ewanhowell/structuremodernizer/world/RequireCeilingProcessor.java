package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class RequireCeilingProcessor extends ModProcessor {
  public static final MapCodec<RequireCeilingProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    BlockState.CODEC.optionalFieldOf("otherwise").forGetter(p -> p.otherwise),
    RegistryCodecs.holderSet(Registries.BLOCK).optionalFieldOf("links").forGetter(p -> p.links),
    Codec.INT.optionalFieldOf("min_span", 0).forGetter(p -> p.minSpan)
  ).apply(i, RequireCeilingProcessor::new));

  private final HolderSet<Block> blocks;
  private final Optional<BlockState> otherwise;
  private final Optional<HolderSet<Block>> links;
  private final int minSpan;

  public RequireCeilingProcessor(HolderSet<Block> blocks, Optional<BlockState> otherwise, Optional<HolderSet<Block>> links, int minSpan) {
    super(CODEC);
    this.blocks = blocks;
    this.otherwise = otherwise;
    this.links = links;
    this.minSpan = minSpan;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    BoundingBox chunkBB = settings.getBoundingBox();
    Map<BlockPos, Integer> index = new HashMap<>();
    for (int i = 0; i < processedBlockInfoList.size(); i++) index.put(processedBlockInfoList.get(i).pos(), i);
    boolean[] visited = new boolean[processedBlockInfoList.size()];
    boolean[] unsupported = new boolean[processedBlockInfoList.size()];
    for (int start = 0; start < processedBlockInfoList.size(); start++) {
      if (visited[start] || !member(processedBlockInfoList.get(start).state())) continue;
      List<Integer> group = new ArrayList<>();
      ArrayDeque<Integer> queue = new ArrayDeque<>();
      queue.add(start);
      visited[start] = true;
      boolean supported = true;
      BoundingBox extent = new BoundingBox(processedBlockInfoList.get(start).pos());
      while (!queue.isEmpty()) {
        int current = queue.poll();
        group.add(current);
        BlockPos pos = processedBlockInfoList.get(current).pos();
        extent.encapsulate(pos);
        for (Direction direction : Direction.values()) {
          BlockPos neighbor = pos.relative(direction);
          Integer other = index.get(neighbor);
          boolean member = other != null && member(processedBlockInfoList.get(other).state());
          if (member && !visited[other]) {
            visited[other] = true;
            queue.add(other);
          }
          if (direction == Direction.UP && !member && (chunkBB != null && !chunkBB.isInside(neighbor) || (other != null ? processedBlockInfoList.get(other).state() : level.getBlockState(neighbor)).isAir())) supported = false;
        }
      }
      if (supported && Math.max(extent.getXSpan(), extent.getZSpan()) >= minSpan) continue;
      for (int member : group) unsupported[member] = true;
    }
    List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(processedBlockInfoList.size());
    for (int i = 0; i < processedBlockInfoList.size(); i++) {
      StructureTemplate.StructureBlockInfo info = processedBlockInfoList.get(i);
      if (!unsupported[i] || !info.state().is(blocks)) out.add(info);
      else if (otherwise.isPresent()) out.add(new StructureTemplate.StructureBlockInfo(info.pos(), otherwise.get(), null));
    }
    return out;
  }

  private boolean member(BlockState state) {
    return state.is(blocks) || links.isPresent() && state.is(links.get());
  }
}
