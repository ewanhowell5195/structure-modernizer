package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.ewanhowell.structuremodernizer.mixin.JigsawStructureAccessor;
import com.ewanhowell.structuremodernizer.mixin.StructureTemplateAccessor;
import com.ewanhowell.structuremodernizer.mixin.StructureTemplatePoolAccessor;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class ModernJigsawStructure extends Structure {
  public static final MapCodec<ModernJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    Compat.JIGSAW_CODEC.forGetter(s -> s.jigsaw),
    LegacyPlacement.CODEC.optionalFieldOf("legacy_placement").forGetter(s -> s.legacyPlacement),
    Scatter.CODEC.optionalFieldOf("scatter").forGetter(s -> s.scatter),
    Floor.CODEC.optionalFieldOf("floor").forGetter(s -> s.floor),
    SurroundingBiomes.FIELD.forGetter(s -> s.surroundingBiomes)
  ).apply(i, ModernJigsawStructure::new));

  private final JigsawStructure jigsaw;
  private final JigsawStructureAccessor settings;
  private final Optional<LegacyPlacement> legacyPlacement;
  private final Optional<Scatter> scatter;
  private final Optional<Floor> floor;
  private final Optional<SurroundingBiomes> surroundingBiomes;
  private volatile boolean mirroredStartsChecked;

  private ModernJigsawStructure(JigsawStructure jigsaw, Optional<LegacyPlacement> legacyPlacement, Optional<Scatter> scatter, Optional<Floor> floor, Optional<SurroundingBiomes> surroundingBiomes) {
    super(JigsawPieces.settings(jigsaw));
    boolean column = legacyPlacement.isPresent() && legacyPlacement.get().height().sampling() == LegacyPlacement.Sampling.COLUMN;
    if (scatter.isPresent() && (legacyPlacement.isEmpty() || column)) throw new IllegalStateException("scatter needs a legacy_placement whose height sampling is not column");
    if (column && legacyPlacement.get().postProcess().isPresent()) throw new IllegalStateException("legacy_placement post_process needs a height sampling that is not column");
    if (column && legacyPlacement.get().mirrored()) throw new IllegalStateException("column height sampling does not support mirrored orientations");
    if (legacyPlacement.isPresent() && floor.isPresent()) throw new IllegalStateException("legacy_placement cannot be combined with floor");
    this.jigsaw = jigsaw;
    this.settings = (JigsawStructureAccessor) (Object) jigsaw;
    this.legacyPlacement = legacyPlacement;
    this.scatter = scatter;
    this.floor = floor;
    this.surroundingBiomes = surroundingBiomes;
  }

  @Override
  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
    if (!SurroundingBiomes.allows(surroundingBiomes, context)) return Optional.empty();
    if (legacyPlacement.isEmpty()) return floor.isPresent() ? floor.get().findGenerationPoint(context, jigsaw) : jigsaw.findGenerationPoint(context);
    LegacyPlacement legacy = legacyPlacement.get();
    if (legacy.aboveSeaLevel().isPresent()) {
      if (!Compat.couldBiomeExistAtChunkCenter(context)) return Optional.empty();
      LegacyPlacement.Footprint footprint = legacy.aboveSeaLevel().get();
      if (getLowestY(context, footprint.sizeX(), footprint.sizeZ()) < context.chunkGenerator().getSeaLevel()) return Optional.empty();
    }
    ChunkPos chunkPos = context.chunkPos();
    int x = chunkPos.getMiddleBlockX();
    int z = chunkPos.getMiddleBlockZ();
    int y = context.chunkGenerator().getFirstOccupiedHeight(x, z, legacy.biomeCheckHeightmap(), context.heightAccessor(), context.randomState());
    return Optional.of(new Structure.GenerationStub(new BlockPos(x, y, z), builder -> addLegacyPieces(builder, context, legacy)));
  }

  private void addLegacyPieces(StructurePiecesBuilder builder, Structure.GenerationContext context, LegacyPlacement legacy) {
    if (legacy.mirrored()) checkMirroredStarts(context.structureTemplateManager());
    WorldgenRandom random = context.random();
    LegacyPlacement.Orientation orientation = legacy.orientations().map(o -> o.get(random.nextInt(o.size()))).orElse(LegacyPlacement.Orientation.NONE);
    Rotation rotation = orientation.rotation();
    Mirror mirror = orientation.mirror();
    StructurePoolElement element = settings.getStartPool().value().getRandomTemplate(random);
    StructureTemplateManager templates = context.structureTemplateManager();
    BlockPos corner = legacy.chunkOffset().at(context.chunkPos(), 0);
    BlockPos position;
    if (legacy.pivot().isPresent()) {
      position = corner.offset(StructureTemplate.transform(BlockPos.ZERO, Mirror.NONE, rotation, legacy.pivot().get().pos()));
    } else {
      BoundingBox local = TemplatePiece.boundingBox(templates, element, BlockPos.ZERO, rotation, mirror);
      position = corner.offset(-local.minX(), 0, -local.minZ());
    }
    LegacyPlacement.Height height = legacy.height();
    if (height.sampling() != LegacyPlacement.Sampling.COLUMN) {
      BlockPos start = position.above(64 - legacy.originY());
      LegacyTemplatePiece startPiece = new LegacyTemplatePiece(templates, element, start, rotation, mirror, JigsawPieces.liquidSettings(settings), legacy);
      builder.addPiece(startPiece);
      if (scatter.isPresent()) for (Scatter.Placement placement : scatter.get().place(templates, random, element, startPiece.getBoundingBox())) builder.addPiece(new LegacyTemplatePiece(templates, placement.element(), placement.position(), placement.rotation(), placement.mirror(), JigsawPieces.liquidSettings(settings), legacy));
      if (mirror != Mirror.NONE) return;
      List<PoolElementStructurePiece> pieces = expand(context, element, start, rotation);
      for (PoolElementStructurePiece piece : pieces.subList(1, pieces.size())) if (!isConnector(templates, piece.getElement())) builder.addPiece(new LegacyTemplatePiece(templates, piece.getElement(), piece.getPosition(), piece.getRotation(), Mirror.NONE, JigsawPieces.liquidSettings(settings), legacy));
      return;
    }
    BlockPos column = position.offset(StructureTemplate.transform(height.column().pos(), Mirror.NONE, rotation, BlockPos.ZERO));
    int ground = context.chunkGenerator().getFirstFreeHeight(column.getX(), column.getZ(), height.heightmap(), context.heightAccessor(), context.randomState());
    BlockPos start = position.above(ground - legacy.lowerBy().sample(random) - legacy.originY());
    expand(context, element, start, rotation).forEach(builder::addPiece);
  }

  private void checkMirroredStarts(StructureTemplateManager templates) {
    if (mirroredStartsChecked) return;
    for (Pair<StructurePoolElement, Integer> entry : ((StructureTemplatePoolAccessor) settings.getStartPool().value()).getRawTemplates()) {
      if (entry.getFirst() == EmptyPoolElement.INSTANCE) continue;
      for (SinglePoolElement single : TemplatePiece.singles(entry.getFirst())) if (!Jigsaws.of(TemplatePiece.accessor(single).invokeGetTemplate(templates), BlockPos.ZERO, Rotation.NONE).isEmpty()) throw new IllegalStateException("mirrored legacy_placement start template has jigsaw blocks: " + single);
    }
    mirroredStartsChecked = true;
  }

  private List<PoolElementStructurePiece> expand(Structure.GenerationContext context, StructurePoolElement element, BlockPos start, Rotation rotation) {
    StructureTemplateManager templates = context.structureTemplateManager();
    LevelHeightAccessor heightAccessor = context.heightAccessor();
    PoolElementStructurePiece centerPiece = JigsawPieces.piece(templates, element, start, rotation, JigsawPieces.liquidSettings(settings));
    List<PoolElementStructurePiece> pieces = new ArrayList<>();
    pieces.add(centerPiece);
    if (settings.getMaxDepth() <= 0) return pieces;
    BoundingBox box = centerPiece.getBoundingBox();
    int centerX = (box.maxX() + box.minX()) / 2;
    int centerY = box.minY() + centerPiece.getGroundLevelDelta();
    int centerZ = (box.maxZ() + box.minZ()) / 2;
    //? if >=1.21.9 {
    int horizontal = settings.getMaxDistanceFromCenter().horizontal();
    int vertical = settings.getMaxDistanceFromCenter().vertical();
    //?} else {
    /*int horizontal = settings.getMaxDistanceFromCenter();
    int vertical = horizontal;
    *///?}
    //? if >=1.20.3 {
    PoolAliasLookup aliases = PoolAliasLookup.create(settings.getPoolAliases(), start, context.seed());
    //?} else
    /*PoolAliasLookup aliases = PoolAliasLookup.EMPTY;*/
    JigsawPieces.addPieces(context, settings.getMaxDepth(), settings.getUseExpansionHack(), centerPiece, pieces, JigsawPieces.reach(heightAccessor, centerX, centerY, centerZ, horizontal, vertical), aliases, JigsawPieces.liquidSettings(settings));
    return pieces;
  }

  private static boolean isConnector(StructureTemplateManager templates, StructurePoolElement element) {
    for (SinglePoolElement single : TemplatePiece.singles(element)) {
      StructureTemplate template = TemplatePiece.accessor(single).invokeGetTemplate(templates);
      for (StructureTemplate.Palette palette : ((StructureTemplateAccessor) (Object) template).getPalettes()) if (palette.blocks().size() != Jigsaws.count(palette)) return false;
    }
    return true;
  }

  @Override
  public StructureType<?> type() {
    return StructureModernizer.JIGSAW.get();
  }
}
