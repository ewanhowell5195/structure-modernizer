package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class RandomAttemptsProcessor extends ModProcessor {
  public static final MapCodec<RandomAttemptsProcessor> CODEC = Compat.validate(RecordCodecBuilder.<RandomAttemptsProcessor>mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("count").forGetter(p -> p.count),
    ExtraCodecs.POSITIVE_INT.fieldOf("tries").forGetter(p -> p.tries),
    Codec.intRange(0, 4).fieldOf("solid_neighbors").forGetter(p -> p.solidNeighbors),
    Codec.BOOL.optionalFieldOf("face_away", false).forGetter(p -> p.faceAway),
    BlockState.CODEC.fieldOf("otherwise").forGetter(p -> p.otherwise)
  ).apply(i, RandomAttemptsProcessor::new)), RandomAttemptsProcessor::validate);

  private final HolderSet<Block> blocks;
  private final int count;
  private final int tries;
  private final int solidNeighbors;
  private final boolean faceAway;
  private final BlockState otherwise;

  public RandomAttemptsProcessor(HolderSet<Block> blocks, int count, int tries, int solidNeighbors, boolean faceAway, BlockState otherwise) {
    super(CODEC);
    this.blocks = blocks;
    this.count = count;
    this.tries = tries;
    this.solidNeighbors = solidNeighbors;
    this.faceAway = faceAway;
    this.otherwise = otherwise;
  }

  private DataResult<RandomAttemptsProcessor> validate() {
    if (!faceAway || blocks.unwrap().right().isEmpty()) return DataResult.success(this);
    for (Holder<Block> block : blocks.unwrap().right().get()) if (!block.value().defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return DataResult.error(() -> "face_away block " + block.getRegisteredName() + " has no horizontal facing");
    return DataResult.success(this);
  }

  @Override
  public boolean evaluatesEntirePieceState() {
    return true;
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    Map<BlockPos, BlockState> result = new HashMap<>();
    List<Integer> candidates = new ArrayList<>();
    for (int index = 0; index < processedBlockInfoList.size(); index++) {
      StructureTemplate.StructureBlockInfo info = processedBlockInfoList.get(index);
      boolean candidate = info.state().is(blocks);
      if (candidate) candidates.add(index);
      result.put(info.pos(), candidate ? otherwise : info.state());
    }
    if (candidates.isEmpty()) return processedBlockInfoList;

    RandomSource random = random(level, position);
    Set<Integer> kept = new HashSet<>();
    for (int attempt = 0; attempt < count; attempt++) {
      for (int attemptTry = 0; attemptTry < tries; attemptTry++) {
        int index = candidates.get(random.nextInt(candidates.size()));
        if (kept.contains(index)) continue;
        StructureTemplate.StructureBlockInfo info = processedBlockInfoList.get(index);
        List<Direction> solid = Direction.Plane.HORIZONTAL.stream().filter(direction -> stateAt(level, result, info.pos().relative(direction)).isSolid()).toList();
        if (solid.size() != solidNeighbors) continue;
        BlockState state = info.state();
        if (faceAway && solid.size() == 1 && !stateAt(level, result, info.pos().relative(solid.get(0))).is(blocks)) state = facing(state, solid.get(0).getOpposite(), settings);
        kept.add(index);
        result.put(info.pos(), state);
        processedBlockInfoList.set(index, new StructureTemplate.StructureBlockInfo(info.pos(), state, info.nbt()));
        break;
      }
    }
    for (int index : candidates) if (!kept.contains(index)) processedBlockInfoList.set(index, new StructureTemplate.StructureBlockInfo(processedBlockInfoList.get(index).pos(), otherwise, null));
    return processedBlockInfoList;
  }

  private static BlockState stateAt(ServerLevelAccessor level, Map<BlockPos, BlockState> result, BlockPos pos) {
    BlockState state = result.get(pos);
    return state != null ? state : level.getBlockState(pos);
  }

  private static BlockState facing(BlockState state, Direction direction, StructurePlaceSettings settings) {
    for (Direction candidate : Direction.Plane.HORIZONTAL) {
      BlockState turned = state.setValue(BlockStateProperties.HORIZONTAL_FACING, candidate);
      if (turned.mirror(settings.getMirror()).rotate(settings.getRotation()).getValue(BlockStateProperties.HORIZONTAL_FACING) == direction) return turned;
    }
    throw new IllegalStateException("no facing of " + state + " points " + direction);
  }
}
