package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.ewanhowell.structuremodernizer.mixin.StructureTemplatePoolAccessor;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class DepthFirstJigsawStructure extends Structure {
  private static final Identifier EMPTY = Identifier.withDefaultNamespace("empty");

  public static final MapCodec<DepthFirstJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    settingsCodec(i),
    StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
    Column.CODEC.optionalFieldOf("chunk_offset", Column.ZERO).forGetter(s -> s.chunkOffset),
    HeightProvider.CODEC.fieldOf("start_height").forGetter(s -> s.startHeight),
    Column.CODEC.fieldOf("biome_check_offset").forGetter(s -> s.biomeCheckOffset),
    Codec.intRange(0, 64).fieldOf("size").forGetter(s -> s.maxDepth),
    Codec.unboundedMap(Identifier.CODEC, Codec.intRange(1, 64)).optionalFieldOf("pool_depth", Map.of()).forGetter(s -> s.poolDepth),
    Codec.intRange(1, 256).fieldOf("max_distance_from_center").forGetter(s -> s.maxDistanceFromCenter),
    Codec.intRange(0, 16).optionalFieldOf("floor_depth", 0).forGetter(s -> s.floorDepth),
    VerticalPlacement.CODEC.fieldOf("vertical_placement").forGetter(s -> s.verticalPlacement),
    Codec.BOOL.optionalFieldOf("alternative_exits", false).forGetter(s -> s.alternativeExits),
    Codec.BOOL.optionalFieldOf("rotate_start", false).forGetter(s -> s.rotateStart),
    LiquidSettings.CODEC.optionalFieldOf("liquid_settings", LiquidSettings.APPLY_WATERLOGGING).forGetter(s -> s.liquidSettings),
    SurroundingBiomes.FIELD.forGetter(s -> s.surroundingBiomes)
  ).apply(i, DepthFirstJigsawStructure::new));

  private final Holder<StructureTemplatePool> startPool;
  private final Column chunkOffset;
  private final HeightProvider startHeight;
  private final Column biomeCheckOffset;
  private final int maxDepth;
  private final Map<Identifier, Integer> poolDepth;
  private final int maxDistanceFromCenter;
  private final int floorDepth;
  private final VerticalPlacement verticalPlacement;
  private final boolean alternativeExits;
  private final boolean rotateStart;
  private final LiquidSettings liquidSettings;
  private final Optional<SurroundingBiomes> surroundingBiomes;

  private DepthFirstJigsawStructure(Structure.StructureSettings settings, Holder<StructureTemplatePool> startPool, Column chunkOffset, HeightProvider startHeight, Column biomeCheckOffset, int maxDepth, Map<Identifier, Integer> poolDepth, int maxDistanceFromCenter, int floorDepth, VerticalPlacement verticalPlacement, boolean alternativeExits, boolean rotateStart, LiquidSettings liquidSettings, Optional<SurroundingBiomes> surroundingBiomes) {
    super(settings);
    this.startPool = startPool;
    this.chunkOffset = chunkOffset;
    this.startHeight = startHeight;
    this.biomeCheckOffset = biomeCheckOffset;
    this.maxDepth = maxDepth;
    this.poolDepth = poolDepth;
    this.maxDistanceFromCenter = maxDistanceFromCenter;
    this.floorDepth = floorDepth;
    this.verticalPlacement = verticalPlacement;
    this.alternativeExits = alternativeExits;
    this.rotateStart = rotateStart;
    this.liquidSettings = liquidSettings;
    this.surroundingBiomes = surroundingBiomes;
  }

  private record Entry(Rotation rotation, BlockPos pos) {}

  private record Layout(StructureTemplateManager templates, Registry<StructureTemplatePool> pools, RandomSource random, List<PoolElementStructurePiece> pieces, List<BoundingBox> boxes) {}

  @Override
  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
    if (!SurroundingBiomes.allows(surroundingBiomes, context)) return Optional.empty();
    RandomSource random = context.random();
    random.nextDouble();
    ChunkPos chunkPos = context.chunkPos();
    Layout layout = new Layout(context.structureTemplateManager(), context.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL), random, new ArrayList<>(), new ArrayList<>());
    StructurePoolElement startElement = startPool.value().getRandomTemplate(random);
    if (startElement == EmptyPoolElement.INSTANCE) return Optional.empty();
    int startY = startHeight.sample(random, new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));
    BlockPos startPos = chunkOffset.at(chunkPos, startY - floorDepth);
    PoolElementStructurePiece start = add(layout, startElement, startPos, rotateStart ? Rotation.getRandom(random) : Rotation.NONE);
    BoundingBox startBox = layout.boxes.getFirst();
    expand(layout, start, 0, startBox.minX(), startBox.minZ());

    BoundingBox bounds = BoundingBox.encapsulatingBoxes(layout.boxes).orElseThrow();
    int dy = verticalPlacement.shift(context, bounds);
    StructurePiecesBuilder builder = new StructurePiecesBuilder();
    for (PoolElementStructurePiece piece : layout.pieces) {
      piece.move(0, dy, 0);
      builder.addPiece(piece);
    }
    BlockPos position = biomeCheckOffset.at(chunkPos, startY + dy);
    return Optional.of(new Structure.GenerationStub(position, Either.right(builder)));
  }

  private BoundingBox collisionBox(BoundingBox box) {
    return new BoundingBox(box.minX(), Math.min(box.minY() + floorDepth, box.maxY()), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
  }

  private PoolElementStructurePiece add(Layout layout, StructurePoolElement element, BlockPos position, Rotation rotation) {
    BoundingBox box = element.getBoundingBox(layout.templates, position, rotation);
    PoolElementStructurePiece piece = new PoolElementStructurePiece(layout.templates, element, position, element.getGroundLevelDelta(), rotation, box, liquidSettings);
    layout.pieces.add(piece);
    layout.boxes.add(collisionBox(box));
    return piece;
  }

  private void expand(Layout layout, PoolElementStructurePiece piece, int depth, int originX, int originZ) {
    for (StructureTemplate.JigsawBlockInfo jigsaw : exits(layout, piece)) {
      int childDepth = depth + poolDepth.getOrDefault(Jigsaws.pool(jigsaw).identifier(), 1);
      if (childDepth > maxDepth) continue;
      BlockPos target = jigsaw.pos().relative(JigsawBlock.getFrontFacing(jigsaw.state()));
      if (Math.abs(target.getX() - originX) > maxDistanceFromCenter || Math.abs(target.getZ() - originZ) > maxDistanceFromCenter) continue;
      Optional<Holder.Reference<StructureTemplatePool>> pool = Compat.holder(layout.pools, Jigsaws.pool(jigsaw));
      if (pool.isEmpty()) continue;
      Entry entry = null;
      for (StructurePoolElement candidate : candidates(pool.get().value(), layout.random)) {
        Entry attachable = entry(layout, jigsaw, candidate, entry);
        if (attachable == null) continue;
        entry = attachable;
        PoolElementStructurePiece child = attach(layout, target, candidate, entry);
        if (child == null) continue;
        expand(layout, child, childDepth, originX, originZ);
        break;
      }
    }
  }

  private List<StructureTemplate.JigsawBlockInfo> exits(Layout layout, PoolElementStructurePiece piece) {
    List<StructureTemplate.JigsawBlockInfo> jigsaws = piece.getElement().getShuffledJigsawBlocks(layout.templates, piece.getPosition(), piece.getRotation(), layout.random);
    if (!alternativeExits) return jigsaws;
    Map<Identifier, List<StructureTemplate.JigsawBlockInfo>> named = new LinkedHashMap<>();
    for (StructureTemplate.JigsawBlockInfo jigsaw : jigsaws) {
      Identifier name = Jigsaws.name(jigsaw);
      if (name != null && !name.equals(EMPTY) && !Jigsaws.pool(jigsaw).identifier().equals(EMPTY)) named.computeIfAbsent(name, key -> new ArrayList<>()).add(jigsaw);
    }
    List<StructureTemplate.JigsawBlockInfo> exits = new ArrayList<>(jigsaws);
    for (List<StructureTemplate.JigsawBlockInfo> alternatives : named.values()) {
      StructureTemplate.JigsawBlockInfo chosen = alternatives.get(layout.random.nextInt(alternatives.size()));
      exits.removeIf(jigsaw -> jigsaw != chosen && alternatives.contains(jigsaw));
    }
    return exits;
  }

  private static List<StructurePoolElement> candidates(StructureTemplatePool pool, RandomSource random) {
    List<StructurePoolElement> out = new ArrayList<>();
    Pair<StructurePoolElement, Integer> picked = Weighted.pick(((StructureTemplatePoolAccessor) pool).getRawTemplates(), entry -> LimitedPoolElement.isSecondChoice(entry.getFirst()) ? 0 : entry.getSecond(), random);
    if (picked == null || picked.getFirst() == EmptyPoolElement.INSTANCE) return out;
    StructurePoolElement first = picked.getFirst();
    out.add(first);
    out.addAll(LimitedPoolElement.misfitFollowers(((StructureTemplatePoolAccessor) pool).getRawTemplates(), first));
    return out;
  }

  private Entry entry(Layout layout, StructureTemplate.JigsawBlockInfo jigsaw, StructurePoolElement element, Entry previous) {
    if (previous != null && !(element instanceof LimitedPoolElement limited && !limited.allowsRotation(previous.rotation))) for (StructureTemplate.JigsawBlockInfo entry : element.getShuffledJigsawBlocks(layout.templates, BlockPos.ZERO, previous.rotation, layout.random)) if (entry.pos().equals(previous.pos) && JigsawBlock.canAttach(jigsaw, entry)) return previous;
    for (Rotation rotation : Rotation.getShuffled(layout.random)) {
      if (element instanceof LimitedPoolElement limited && !limited.allowsRotation(rotation)) continue;
      for (StructureTemplate.JigsawBlockInfo entry : element.getShuffledJigsawBlocks(layout.templates, BlockPos.ZERO, rotation, layout.random)) if (JigsawBlock.canAttach(jigsaw, entry)) return new Entry(rotation, entry.pos());
    }
    return null;
  }

  private PoolElementStructurePiece attach(Layout layout, BlockPos target, StructurePoolElement element, Entry entry) {
    BlockPos position = target.subtract(entry.pos);
    BoundingBox box = collisionBox(element.getBoundingBox(layout.templates, position, entry.rotation));
    for (BoundingBox other : layout.boxes) if (other.intersects(box)) return null;
    return add(layout, element, position, entry.rotation);
  }

  @Override
  public StructureType<?> type() {
    return StructureModernizer.DEPTH_FIRST_JIGSAW.get();
  }
}
