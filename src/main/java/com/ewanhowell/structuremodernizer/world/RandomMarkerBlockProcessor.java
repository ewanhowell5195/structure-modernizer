package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class RandomMarkerBlockProcessor extends ModProcessor {
  public static final MapCodec<RandomMarkerBlockProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    BlockState.CODEC.fieldOf("state").forGetter(p -> p.state),
    Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(p -> p.chance),
    Vec3i.CODEC.optionalFieldOf("offset", Vec3i.ZERO).forGetter(p -> p.offset),
    Codec.BOOL.optionalFieldOf("random_rotation", false).forGetter(p -> p.randomRotation)
  ).apply(i, RandomMarkerBlockProcessor::new));

  private final HolderSet<Block> blocks;
  private final BlockState state;
  private final float chance;
  private final Vec3i offset;
  private final boolean randomRotation;

  public RandomMarkerBlockProcessor(HolderSet<Block> blocks, BlockState state, float chance, Vec3i offset, boolean randomRotation) {
    super(CODEC);
    this.blocks = blocks;
    this.state = state;
    this.chance = chance;
    this.offset = offset;
    this.randomRotation = randomRotation;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(processedBlockInfoList.size());
    List<BlockPos> markers = new ArrayList<>();
    Set<BlockPos> occupied = new HashSet<>();
    for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) {
      if (info.state().is(blocks)) {
        markers.add(info.pos());
        continue;
      }
      out.add(info);
      occupied.add(info.pos());
    }
    if (markers.isEmpty()) return out;
    RandomSource random = random(level, position);
    if (random.nextFloat() >= chance) return out;
    BlockPos target = markers.get(random.nextInt(markers.size())).offset(offset);
    BlockState placed = randomRotation ? state.rotate(Rotation.getRandom(random)) : state;
    BoundingBox box = settings.getBoundingBox();
    if (box != null && !box.isInside(target)) return out;
    if (!occupied.contains(target) && level.getBlockState(target).isAir()) out.add(new StructureTemplate.StructureBlockInfo(target, placed, null));
    return out;
  }

  @Override
  public boolean evaluatesEntirePieceState() {
    return true;
  }
}
