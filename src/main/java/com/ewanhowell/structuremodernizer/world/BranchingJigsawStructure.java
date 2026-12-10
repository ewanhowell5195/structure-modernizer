package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class BranchingJigsawStructure extends FootprintStructure {
  public static final MapCodec<BranchingJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    settingsCodec(i),
    StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
    Identifier.CODEC.optionalFieldOf("start_jigsaw_name").forGetter(s -> s.startJigsawName),
    Column.CODEC.optionalFieldOf("chunk_offset", Column.ZERO).forGetter(s -> s.chunkOffset),
    Codec.intRange(0, 64).fieldOf("size").forGetter(s -> s.maxDepth),
    FootprintStructure.Placement.CODEC.fieldOf("footprint").forGetter(s -> s.footprint),
    SurroundingBiomes.FIELD.forGetter(s -> s.surroundingBiomes),
    VerticalPlacement.CODEC.optionalFieldOf("vertical_placement").forGetter(s -> s.verticalPlacement)
  ).apply(i, BranchingJigsawStructure::new));

  private final Holder<StructureTemplatePool> startPool;
  private final Optional<Identifier> startJigsawName;
  private final int maxDepth;

  private BranchingJigsawStructure(Structure.StructureSettings settings, Holder<StructureTemplatePool> startPool, Optional<Identifier> startJigsawName, Column chunkOffset, int maxDepth, FootprintStructure.Placement footprint, Optional<SurroundingBiomes> surroundingBiomes, Optional<VerticalPlacement> verticalPlacement) {
    super(settings, chunkOffset, footprint, surroundingBiomes, verticalPlacement);
    this.startPool = startPool;
    this.startJigsawName = startJigsawName;
    this.maxDepth = maxDepth;
  }

  @Override
  protected void addPieces(StructurePiecesBuilder builder, Structure.GenerationContext context, BlockPos start, Rotation rotation) {
    StructureTemplateManager templates = context.structureTemplateManager();
    RandomSource random = context.random();
    StructurePoolElement element = startPool.value().getRandomTemplate(random);
    if (element == EmptyPoolElement.INSTANCE) return;
    BlockPos position = start;
    if (startJigsawName.isPresent()) {
      BlockPos anchor = JigsawPieces.anchor(templates, element, start, rotation, random, startJigsawName.get());
      position = start.subtract(anchor.subtract(start));
    }
    Assembly assembly = new Assembly(templates, context.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL), random, maxDepth, new HashMap<>());
    Branch root = new Branch();
    PoolElementStructurePiece centerPiece = assembly.piece(element, position, rotation);
    root.add(centerPiece);
    assembly.grow(centerPiece, root, 0);
    for (Placed placed : root.placed) builder.addPiece(placed.piece());
  }

  private record Placed(PoolElementStructurePiece piece, boolean exempt, List<BoundingBox> boxes) {
    private Placed(PoolElementStructurePiece piece, boolean exempt) {
      this(piece, exempt, piece.getElement() instanceof BranchPoolElement rules ? rules.collisionBoxes(piece) : List.of(piece.getBoundingBox()));
    }
  }

  private static class Branch {
    private final List<Placed> placed = new ArrayList<>();

    private void add(PoolElementStructurePiece piece) {
      placed.add(new Placed(piece, !(piece.getElement() instanceof BranchPoolElement rules && rules.blocksBranch())));
    }

    private boolean collides(Branch other) {
      for (Placed entry : other.placed) {
        for (BoundingBox box : entry.boxes()) {
          Placed hit = firstHit(box);
          if (hit != null && !hit.exempt()) return true;
        }
      }
      return false;
    }

    private Placed firstHit(BoundingBox box) {
      for (Placed entry : placed) for (BoundingBox placedBox : entry.boxes()) if (placedBox.intersects(box)) return entry;
      return null;
    }
  }

  private record Assembly(StructureTemplateManager templates, HolderGetter<StructureTemplatePool> pools, RandomSource random, int maxDepth, Map<Object, Integer> picks) {
    private PoolElementStructurePiece piece(StructurePoolElement element, BlockPos position, Rotation rotation) {
      return new PoolElementStructurePiece(templates, element, position, element.getGroundLevelDelta(), rotation, element.getBoundingBox(templates, position, rotation), JigsawStructure.DEFAULT_LIQUID_SETTINGS);
    }

    private boolean grow(PoolElementStructurePiece source, Branch branch, int depth) {
      for (StructureTemplate.JigsawBlockInfo jigsaw : source.getElement().getShuffledJigsawBlocks(templates, source.getPosition(), source.getRotation(), random)) {
        Optional<Holder.Reference<StructureTemplatePool>> pool = Compat.holder(pools, Jigsaws.pool(jigsaw));
        if (pool.isEmpty()) continue;
        StructurePoolElement element = BranchPoolElement.pick(pool.get().value().getShuffledTemplates(random), picks, depth, random);
        if (element == null || element == EmptyPoolElement.INSTANCE) continue;
        BranchPoolElement rules = element instanceof BranchPoolElement branchElement ? branchElement : null;
        if (!attach(jigsaw, element, rules != null && rules.branch(), rules != null && rules.required(), branch, depth)) return false;
      }
      return true;
    }

    private boolean attach(StructureTemplate.JigsawBlockInfo jigsaw, StructurePoolElement element, boolean newBranch, boolean required, Branch branch, int depth) {
      if (newBranch && depth + 1 > maxDepth) return !required;
      BlockPos target = Jigsaws.pos(jigsaw).relative(JigsawBlock.getFrontFacing(Jigsaws.state(jigsaw)));
      for (Rotation rotation : Rotation.getShuffled(random)) {
        for (StructureTemplate.JigsawBlockInfo candidate : element.getShuffledJigsawBlocks(templates, BlockPos.ZERO, rotation, random)) {
          if (!JigsawBlock.canAttach(jigsaw, candidate)) continue;
          PoolElementStructurePiece piece = piece(element, target.subtract(Jigsaws.pos(candidate)), rotation);
          if (!newBranch) {
            branch.add(piece);
            return grow(piece, branch, depth);
          }
          Branch child = new Branch();
          child.add(piece);
          if (!grow(piece, child, depth + 1) || branch.collides(child)) return !required;
          for (Placed nested : child.placed) branch.placed.add(new Placed(nested.piece(), false, nested.boxes()));
          return true;
        }
      }
      return !required;
    }
  }

  @Override
  public StructureType<?> type() {
    return StructureModernizer.BRANCHING_JIGSAW.get();
  }
}
