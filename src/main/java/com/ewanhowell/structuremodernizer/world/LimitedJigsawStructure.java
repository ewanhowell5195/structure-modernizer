package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.slf4j.Logger;

public class LimitedJigsawStructure extends Structure {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final int MAX_LAYOUTS = 1000;

  public static final MapCodec<LimitedJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    settingsCodec(i),
    StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
    Identifier.CODEC.optionalFieldOf("start_jigsaw_name").forGetter(s -> s.startJigsawName),
    Column.CODEC.optionalFieldOf("chunk_offset", Column.ZERO).forGetter(s -> s.chunkOffset),
    Codec.intRange(0, 64).fieldOf("size").forGetter(s -> s.maxDepth),
    HeightProvider.CODEC.fieldOf("start_height").forGetter(s -> s.startHeight),
    Codec.intRange(1, 256).fieldOf("max_distance_from_center").forGetter(s -> s.maxDistanceFromCenter),
    Codec.intRange(1, 256).optionalFieldOf("max_vertical_distance_from_center").forGetter(s -> s.maxVerticalDistanceFromCenter),
    VerticalPlacement.CODEC.optionalFieldOf("vertical_placement").forGetter(s -> s.verticalPlacement),
    Expansion.CODEC.forGetter(s -> s.expansion),
    Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT).optionalFieldOf("required_pieces", Map.of()).forGetter(s -> s.requiredPieces),
    Codec.BOOL.optionalFieldOf("skip_if_missing", false).forGetter(s -> s.skipIfMissing),
    Codec.intRange(0, 16).optionalFieldOf("piece_margin", 0).forGetter(s -> s.pieceMargin),
    LiquidSettings.CODEC.optionalFieldOf("liquid_settings", JigsawStructure.DEFAULT_LIQUID_SETTINGS).forGetter(s -> s.liquidSettings),
    SurroundingBiomes.FIELD.forGetter(s -> s.surroundingBiomes)
  ).apply(i, LimitedJigsawStructure::new));

  public static final ThreadLocal<Expansion> EXPANSION = new ThreadLocal<>();

  public record Expansion(boolean uniformRandomOrder, int attemptsPerExit, boolean misfitContinuesDownPool, int maxExitDistance, boolean fallbackBeyondExitDistance, boolean shuffledFallback) {
    public static final MapCodec<Expansion> CODEC = RecordCodecBuilder.<Expansion>mapCodec(i -> i.group(
      Codec.BOOL.optionalFieldOf("uniform_random_expansion_order", false).forGetter(Expansion::uniformRandomOrder),
      Codec.intRange(0, 150).optionalFieldOf("attempts_per_exit", 0).forGetter(Expansion::attemptsPerExit),
      Codec.BOOL.optionalFieldOf("misfit_continues_down_pool", false).forGetter(Expansion::misfitContinuesDownPool),
      Codec.intRange(0, 256).optionalFieldOf("max_exit_distance", 0).forGetter(Expansion::maxExitDistance),
      Codec.BOOL.optionalFieldOf("fallback_beyond_exit_distance", false).forGetter(Expansion::fallbackBeyondExitDistance),
      Codec.BOOL.optionalFieldOf("shuffled_fallback", false).forGetter(Expansion::shuffledFallback)
    ).apply(i, Expansion::new)).validate(Expansion::validate);

    private DataResult<Expansion> validate() {
      if (shuffledFallback && !misfitContinuesDownPool) return DataResult.error(() -> "shuffled_fallback needs misfit_continues_down_pool");
      if (fallbackBeyondExitDistance && maxExitDistance == 0) return DataResult.error(() -> "fallback_beyond_exit_distance needs max_exit_distance");
      return DataResult.success(this);
    }
  }

  private final Holder<StructureTemplatePool> startPool;
  private final Optional<Identifier> startJigsawName;
  private final Column chunkOffset;
  private final int maxDepth;
  private final HeightProvider startHeight;
  private final int maxDistanceFromCenter;
  private final Optional<Integer> maxVerticalDistanceFromCenter;
  private final Optional<VerticalPlacement> verticalPlacement;
  private final Expansion expansion;
  private final Map<String, Integer> requiredPieces;
  private final boolean skipIfMissing;
  private final int pieceMargin;
  private final LiquidSettings liquidSettings;
  private final Optional<SurroundingBiomes> surroundingBiomes;

  private LimitedJigsawStructure(Structure.StructureSettings settings, Holder<StructureTemplatePool> startPool, Optional<Identifier> startJigsawName, Column chunkOffset, int maxDepth, HeightProvider startHeight, int maxDistanceFromCenter, Optional<Integer> maxVerticalDistanceFromCenter, Optional<VerticalPlacement> verticalPlacement, Expansion expansion, Map<String, Integer> requiredPieces, boolean skipIfMissing, int pieceMargin, LiquidSettings liquidSettings, Optional<SurroundingBiomes> surroundingBiomes) {
    super(settings);
    if (skipIfMissing && requiredPieces.isEmpty()) throw new IllegalStateException("skip_if_missing needs required_pieces");
    this.startPool = startPool;
    this.startJigsawName = startJigsawName;
    this.chunkOffset = chunkOffset;
    this.maxDepth = maxDepth;
    this.startHeight = startHeight;
    this.maxDistanceFromCenter = maxDistanceFromCenter;
    this.maxVerticalDistanceFromCenter = maxVerticalDistanceFromCenter;
    this.verticalPlacement = verticalPlacement;
    this.expansion = expansion;
    this.requiredPieces = requiredPieces;
    this.skipIfMissing = skipIfMissing;
    this.pieceMargin = pieceMargin;
    this.liquidSettings = liquidSettings;
    this.surroundingBiomes = surroundingBiomes;
  }

  @Override
  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
    if (!SurroundingBiomes.allows(surroundingBiomes, context)) return Optional.empty();
    if (!requiredPieces.isEmpty()) return Optional.of(new Structure.GenerationStub(context.chunkPos().getWorldPosition(), builder -> generateRequired(builder, context)));
    return layOut(context).map(jigsaw -> new Structure.GenerationStub(jigsaw.position(), builder -> addPieces(builder, context, expand(jigsaw))));
  }

  private void generateRequired(StructurePiecesBuilder builder, Structure.GenerationContext context) {
    ChunkPos chunkPos = context.chunkPos();
    List<StructurePiece> pieces = List.of();
    boolean complete = false;
    for (int layout = 0; layout < MAX_LAYOUTS && !complete; layout++) {
      //? if >=26.3 {
      context.random().setLargeFeatureSeed(context.seed() + layout, chunkPos.x(), chunkPos.z());
      //?} else
      /*context.random().setLargeFeatureSeed(context.seed() + layout, chunkPos.x, chunkPos.z);*/
      pieces = layOut(context).map(this::expand).orElse(List.of());
      complete = !pieces.isEmpty();
      for (Map.Entry<String, Integer> required : requiredPieces.entrySet()) if (LimitedPoolElement.count(pieces, required.getKey()) < required.getValue()) complete = false;
    }
    if (!complete && skipIfMissing) return;
    if (!complete) LOGGER.error("No layout of the structure at chunk {} had its required pieces in {} layouts", chunkPos, MAX_LAYOUTS);
    addPieces(builder, context, pieces);
  }

  private Optional<Structure.GenerationStub> layOut(Structure.GenerationContext context) {
    BlockPos position = chunkOffset.at(context.chunkPos(), startHeight.sample(context.random(), new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor())));
    //? if >=26.3 {
    return JigsawPlacement.addPieces(context, startPool, startJigsawName, maxDepth, position, false, Optional.empty(), new JigsawStructure.MaxDistance(maxDistanceFromCenter, maxVerticalDistanceFromCenter.orElse(maxDistanceFromCenter)), PoolAliasLookup.EMPTY, DimensionPadding.ZERO, liquidSettings);
    //?} else {
    /*WorldgenRandom random = context.random();
    StructureTemplateManager templates = context.structureTemplateManager();
    LevelHeightAccessor heightAccessor = context.heightAccessor();
    Rotation rotation = Rotation.getRandom(random);
    StructurePoolElement element = startPool.value().getRandomTemplate(random);
    if (element == EmptyPoolElement.INSTANCE) return Optional.empty();
    BlockPos anchor = position;
    if (startJigsawName.isPresent()) anchor = JigsawPieces.anchor(templates, element, position, rotation, random, startJigsawName.get());
    Vec3i offset = anchor.subtract(position);
    BlockPos start = position.subtract(offset);
    PoolElementStructurePiece startPiece = new PoolElementStructurePiece(templates, element, start, element.getGroundLevelDelta(), rotation, element.getBoundingBox(templates, start, rotation), liquidSettings);
    BoundingBox box = startPiece.getBoundingBox();
    int centerX = (box.maxX() + box.minX()) / 2;
    int centerZ = (box.maxZ() + box.minZ()) / 2;
    startPiece.move(0, start.getY() - box.minY() - startPiece.getGroundLevelDelta(), 0);
    int centerY = start.getY() + offset.getY();
    int vertical = maxVerticalDistanceFromCenter.orElse(maxDistanceFromCenter);
    return Optional.of(new Structure.GenerationStub(new BlockPos(centerX, centerY, centerZ), builder -> {
      if (maxDepth <= 0) return;
      List<PoolElementStructurePiece> pieces = new ArrayList<>();
      pieces.add(startPiece);
      JigsawPieces.addPieces(context, maxDepth, false, startPiece, pieces, JigsawPieces.reach(heightAccessor, centerX, centerY, centerZ, maxDistanceFromCenter, vertical), PoolAliasLookup.EMPTY, liquidSettings);
      pieces.forEach(builder::addPiece);
    }));
    *///?}
  }

  private List<StructurePiece> expand(Structure.GenerationStub jigsaw) {
    EXPANSION.set(expansion);
    try {
      return jigsaw.getPiecesBuilder().build().pieces();
    } finally {
      EXPANSION.remove();
    }
  }

  private void addPieces(StructurePiecesBuilder builder, Structure.GenerationContext context, List<StructurePiece> pieces) {
    StructurePiecesBuilder settled = pieceMargin > 0 ? new StructurePiecesBuilder() : builder;
    pieces.forEach(settled::addPiece);
    verticalPlacement.ifPresent(placement -> settled.offsetPiecesVertically(placement.shift(context, settled.getBoundingBox())));
    if (settled == builder) return;
    for (StructurePiece piece : settled.build().pieces()) builder.addPiece(piece instanceof PoolElementStructurePiece poolPiece ? new BoundedPoolElementPiece(context.structureTemplateManager(), poolPiece, poolPiece.getBoundingBox().inflatedBy(pieceMargin), liquidSettings) : piece);
  }

  @Override
  public StructureType<?> type() {
    return StructureModernizer.LIMITED_JIGSAW.get();
  }
}
