package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.mixin.JigsawStructureAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

public record Floor(List<Block> onto, Direction direction, Optional<VerticalAnchor> stopAt) {
  private static final Codec<Direction> VERTICAL = Direction.CODEC.validate(direction -> direction.getAxis() == Direction.Axis.Y ? DataResult.success(direction) : DataResult.error(() -> "expected up or down, got " + direction));

  public static final Codec<Floor> CODEC = RecordCodecBuilder.create(i -> i.group(
    BuiltInRegistries.BLOCK.byNameCodec().listOf().optionalFieldOf("onto", List.of()).forGetter(Floor::onto),
    VERTICAL.optionalFieldOf("direction", Direction.DOWN).forGetter(Floor::direction),
    VerticalPlacement.ANCHOR.optionalFieldOf("stop_at").forGetter(Floor::stopAt)
  ).apply(i, Floor::new));

  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context, JigsawStructure jigsaw) {
    WorldgenRandom random = context.random();
    ChunkGenerator generator = context.chunkGenerator();
    JigsawStructureAccessor settings = (JigsawStructureAccessor) (Object) jigsaw;
    int x = context.chunkPos().getMinBlockX() + random.nextInt(16);
    int z = context.chunkPos().getMinBlockZ() + random.nextInt(16);
    WorldGenerationContext heights = new WorldGenerationContext(generator, context.heightAccessor());
    int stop = stopAt.map(anchor -> anchor.resolveY(heights)).orElse(direction == Direction.DOWN ? generator.getSeaLevel() : generator.getMinY() + generator.getGenDepth());
    int step = direction.getStepY();
    int y = settings.getStartHeight().sample(random, heights);
    NoiseColumn column = generator.getBaseColumn(x, z, context.heightAccessor(), context.randomState());
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
    while ((y - stop) * step < 0) {
      BlockState current = column.getBlock(y);
      BlockState next = column.getBlock(y += step);
      if (current.isAir() && (onto.contains(next.getBlock()) || next.isFaceSturdy(EmptyBlockGetter.INSTANCE, pos.setY(y), direction.getOpposite()))) break;
    }
    if ((y - stop) * step >= 0) return Optional.empty();
    BlockPos floor = new BlockPos(x, y, z);
    return JigsawPlacement.addPieces(context, settings.getStartPool(), settings.getStartJigsawName(), settings.getMaxDepth(), floor, settings.getUseExpansionHack(), Optional.empty(), settings.getMaxDistanceFromCenter(), PoolAliasLookup.create(settings.getPoolAliases(), floor, context.seed()), settings.getDimensionPadding(), settings.getLiquidSettings());
  }
}
