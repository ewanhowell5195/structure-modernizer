package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class AvoidLiquidProcessor extends ModProcessor {
  public static final MapCodec<AvoidLiquidProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Codec.INT.optionalFieldOf("depth", 1).forGetter(p -> p.depth),
    RegistryCodecs.holderSet(Registries.BIOME).optionalFieldOf("biomes").forGetter(p -> p.biomes)
  ).apply(i, AvoidLiquidProcessor::new));

  private final int depth;
  private final Optional<HolderSet<Biome>> biomes;

  public AvoidLiquidProcessor(int depth, Optional<HolderSet<Biome>> biomes) {
    super(CODEC);
    this.depth = depth;
    this.biomes = biomes;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    BoundingBox chunkBB = settings.getBoundingBox() != null ? settings.getBoundingBox() : BoundingBox.infinite();
    BoundingBox box = null;
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) {
      if (!chunkBB.isInside(info.pos())) continue;
      if (box == null) box = new BoundingBox(info.pos());
      else box.encapsulate(info.pos());
    }
    if (box == null) return processedBlockInfoList;
    int x0 = Math.max(box.minX() - 1, chunkBB.minX());
    int y0 = Math.max(box.minY() - depth, chunkBB.minY());
    int z0 = Math.max(box.minZ() - 1, chunkBB.minZ());
    int x1 = Math.min(box.maxX() + 1, chunkBB.maxX());
    int y1 = Math.min(box.maxY() + 1, chunkBB.maxY());
    int z1 = Math.min(box.maxZ() + 1, chunkBB.maxZ());
    if (biomes.isPresent() && biomes.get().contains(level.getBiome(new BlockPos((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)))) return new ArrayList<>();
    for (BlockPos at : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
      boolean shell = at.getX() == x0 || at.getX() == x1 || at.getY() == y0 || at.getY() == y1 || at.getZ() == z0 || at.getZ() == z1;
      if (shell && level.getBlockState(at).liquid()) return new ArrayList<>();
    }
    return processedBlockInfoList;
  }
}
