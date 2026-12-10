package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class GroundSpreadProcessor extends ModProcessor {
  public static final MapCodec<GroundSpreadProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Heightmap.Types.CODEC.fieldOf("heightmap").forGetter(p -> p.heightmap),
    Codec.BOOL.fieldOf("follow_surface").forGetter(p -> p.followSurface),
    ExtraCodecs.nonEmptyList(Codec.floatRange(0, 1).listOf()).fieldOf("chance_by_distance").forGetter(p -> p.chanceByDistance),
    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("full_width").forGetter(p -> p.fullWidth),
    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_height_difference").forGetter(p -> p.maxHeightDifference),
    //? if >=26.3 {
    BlockStateProvider.DIRECT_CODEC.fieldOf("state").forGetter(p -> p.state),
    //?} else {
    /*BlockStateProvider.CODEC.fieldOf("state").forGetter(p -> p.state),
    *///?}
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("immune").forGetter(p -> p.immune),
    Roots.CODEC.fieldOf("roots").forGetter(p -> p.roots)
  ).apply(i, GroundSpreadProcessor::new));

  private final Heightmap.Types heightmap;
  private final boolean followSurface;
  private final List<Float> chanceByDistance;
  private final int fullWidth;
  private final int maxHeightDifference;
  private final BlockStateProvider state;
  private final HolderSet<Block> immune;
  private final Roots roots;

  public GroundSpreadProcessor(Heightmap.Types heightmap, boolean followSurface, List<Float> chanceByDistance, int fullWidth, int maxHeightDifference, BlockStateProvider state, HolderSet<Block> immune, Roots roots) {
    super(CODEC);
    this.heightmap = heightmap;
    this.followSurface = followSurface;
    this.chanceByDistance = chanceByDistance;
    this.fullWidth = fullWidth;
    this.maxHeightDifference = maxHeightDifference;
    this.state = state;
    this.immune = immune;
    this.roots = roots;
  }

  public record Roots(float chance, int maxDepth, HolderSet<Block> from, boolean replaceAll) {
    public static final Codec<Roots> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.floatRange(0, 1).fieldOf("chance").forGetter(Roots::chance),
      ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_depth").forGetter(Roots::maxDepth),
      RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("from").forGetter(Roots::from),
      Codec.BOOL.optionalFieldOf("replace_all", false).forGetter(Roots::replaceAll)
    ).apply(i, Roots::new));
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    if (originalBlockInfoList.isEmpty()) return processedBlockInfoList;
    PendingBlocks pending = new PendingBlocks(level, position, originalBlockInfoList, processedBlockInfoList, settings);
    RandomSource random = random(level, position);
    BoundingBox box = pending.templateBox;
    BlockPos center = box.getCenter();
    int reach = chanceByDistance.size();
    int shrink = random.nextInt(Math.max(1, fullWidth / 2 - (box.getXSpan() + box.getZSpan()) / 2 / 2));
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int x = center.getX() - reach; x <= center.getX() + reach; x++) {
      for (int z = center.getZ() - reach; z <= center.getZ() + reach; z++) {
        int distance = Math.abs(x - center.getX()) + Math.abs(z - center.getZ()) + shrink;
        if (distance >= reach || random.nextFloat() >= chanceByDistance.get(distance)) continue;
        int surface = level.getHeight(heightmap, x, z) - 1;
        int y = followSurface ? surface : Math.min(box.minY(), surface);
        pos.set(x, y, z);
        if (Math.abs(y - box.minY()) > maxHeightDifference || !canReplace(pending.get(pos))) continue;
        pending.set(pos, pick(level, random, pos));
        growRoots(level, pending, random, pos.move(0, -1, 0));
      }
    }
    for (int x = box.minX() + 1; x < box.maxX(); x++) {
      for (int z = box.minZ() + 1; z < box.maxZ(); z++) if (pending.get(pos.set(x, box.minY(), z)).is(roots.from())) growRoots(level, pending, random, pos.move(0, -1, 0));
    }
    return pending.list();
  }

  private void growRoots(ServerLevelAccessor level, PendingBlocks pending, RandomSource random, BlockPos.MutableBlockPos pos) {
    replace(level, pending, random, pos);
    for (int depth = 0; depth < roots.maxDepth() && random.nextFloat() < roots.chance(); depth++) replace(level, pending, random, pos.move(0, -1, 0));
  }

  private void replace(ServerLevelAccessor level, PendingBlocks pending, RandomSource random, BlockPos pos) {
    if (roots.replaceAll() || canReplace(pending.get(pos))) pending.set(pos, pick(level, random, pos));
  }

  private BlockState pick(ServerLevelAccessor level, RandomSource random, BlockPos pos) {
    //? if >=26.3 {
    return state.getState(level, random, pos);
    //?} else if >=26.1 {
    /*return state.getState((net.minecraft.world.level.WorldGenLevel) level, random, pos);
    *///?} else {
    /*return state.getState(random, pos);
    *///?}
  }

  private boolean canReplace(BlockState state) {
    return !state.isAir() && !state.is(immune);
  }
}
