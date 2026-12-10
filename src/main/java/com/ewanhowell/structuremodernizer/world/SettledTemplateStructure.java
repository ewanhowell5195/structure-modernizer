package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class SettledTemplateStructure extends Structure {
  public static final MapCodec<SettledTemplateStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    settingsCodec(i),
    ExtraCodecs.nonEmptyList(Setup.CODEC.listOf()).fieldOf("setups").forGetter(s -> s.setups),
    Codec.floatRange(0, 1).optionalFieldOf("mirror_chance", 0f).forGetter(s -> s.mirrorChance),
    SurroundingBiomes.FIELD.forGetter(s -> s.surroundingBiomes)
  ).apply(i, SettledTemplateStructure::new));

  private final List<Setup> setups;
  private final float mirrorChance;
  private final Optional<SurroundingBiomes> surroundingBiomes;

  private SettledTemplateStructure(Structure.StructureSettings settings, List<Setup> setups, float mirrorChance, Optional<SurroundingBiomes> surroundingBiomes) {
    super(settings);
    this.setups = setups;
    this.mirrorChance = mirrorChance;
    this.surroundingBiomes = surroundingBiomes;
  }

  @Override
  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
    if (!SurroundingBiomes.allows(surroundingBiomes, context)) return Optional.empty();
    WorldgenRandom random = context.random();
    Setup setup = Weighted.pick(setups, Setup::weight, random);
    StructureTemplateManager templates = context.structureTemplateManager();
    StructurePoolElement element = setup.startPool().value().getRandomTemplate(random);
    Rotation rotation = Rotation.getRandom(random);
    Mirror mirror = mirrorChance > 0 && random.nextFloat() >= 1 - mirrorChance ? Mirror.FRONT_BACK : Mirror.NONE;
    BlockPos base = context.chunkPos().getWorldPosition();
    int y = setup.placement().resolve(random, context, WholeTemplatePiece.pivotedBoundingBox(templates, element, base, rotation, mirror));
    BlockPos origin = new BlockPos(base.getX(), y, base.getZ());
    return Optional.of(new Structure.GenerationStub(origin, builder -> builder.addPiece(new WholeTemplatePiece(templates, element, origin, rotation, mirror, LiquidSettings.APPLY_WATERLOGGING))));
  }

  @Override
  public StructureType<?> type() {
    return StructureModernizer.SETTLED_TEMPLATE.get();
  }

  private record Setup(int weight, Holder<StructureTemplatePool> startPool, Placement placement) {
    public static final Codec<Setup> CODEC = RecordCodecBuilder.create(i -> i.group(
      ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Setup::weight),
      StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(Setup::startPool),
      Placement.CODEC.fieldOf("placement").forGetter(Setup::placement)
    ).apply(i, Setup::new));
  }

  private record Placement(Heightmap.Types heightmap, Optional<HeightProvider> height, Optional<IntProvider> exposed, Optional<VerticalAnchor> buriedDownTo, VerticalAnchor floor, int cornersOnGround) {
    public static final Codec<Placement> CODEC = Compat.validate(RecordCodecBuilder.<Placement>create(i -> i.group(
      Heightmap.Types.CODEC.fieldOf("heightmap").forGetter(Placement::heightmap),
      HeightProvider.CODEC.optionalFieldOf("height").forGetter(Placement::height),
      Compat.INT_PROVIDER_CODEC.optionalFieldOf("exposed").forGetter(Placement::exposed),
      VerticalAnchor.CODEC.optionalFieldOf("buried_down_to").forGetter(Placement::buriedDownTo),
      VerticalAnchor.CODEC.fieldOf("floor").forGetter(Placement::floor),
      Codec.intRange(1, 4).fieldOf("corners_on_ground").forGetter(Placement::cornersOnGround)
    ).apply(i, Placement::new)), Placement::validate);

    private DataResult<Placement> validate() {
      if ((height.isPresent() ? 1 : 0) + (buriedDownTo.isPresent() ? 1 : 0) + (exposed.isPresent() ? 1 : 0) > 1) return DataResult.error(() -> "only one of height, buried_down_to and exposed can be set");
      return DataResult.success(this);
    }

    public int resolve(RandomSource random, Structure.GenerationContext context, BoundingBox box) {
      ChunkGenerator generator = context.chunkGenerator();
      LevelHeightAccessor heightAccessor = context.heightAccessor();
      RandomState randomState = context.randomState();
      int y;
      if (height.isPresent()) {
        y = Compat.sample(height.get(), random, generator, heightAccessor);
      } else {
        BlockPos center = box.getCenter();
        int surface = generator.getFirstFreeHeight(center.getX(), center.getZ(), heightmap, heightAccessor, randomState) - 1;
        int buried = surface - box.getYSpan();
        if (buriedDownTo.isPresent()) {
          int lowest = Compat.resolveY(buriedDownTo.get(), generator, heightAccessor);
          y = lowest < buried ? Mth.randomBetweenInclusive(random, lowest, buried) : buried;
        } else if (exposed.isPresent()) {
          y = buried + exposed.get().sample(random);
        } else {
          y = surface;
        }
      }
      int floorY = Compat.resolveY(floor, generator, heightAccessor);
      List<NoiseColumn> corners = List.of(
        generator.getBaseColumn(box.minX(), box.minZ(), heightAccessor, randomState),
        generator.getBaseColumn(box.maxX(), box.minZ(), heightAccessor, randomState),
        generator.getBaseColumn(box.minX(), box.maxZ(), heightAccessor, randomState),
        generator.getBaseColumn(box.maxX(), box.maxZ(), heightAccessor, randomState)
      );
      for (; y > floorY; y--) {
        int onGround = 0;
        //? if >=26.4 {
        for (NoiseColumn corner : corners) if ((heightmap == Heightmap.Types.WORLD_SURFACE || heightmap == Heightmap.Types.WORLD_SURFACE_WG ? !corner.isEmpty(y) : corner.isSolid(y)) && ++onGround == cornersOnGround) return y;
        //?} else
        /*for (NoiseColumn corner : corners) if (heightmap.isOpaque().test(corner.getBlock(y)) && ++onGround == cornersOnGround) return y;*/
      }
      return y;
    }
  }
}
