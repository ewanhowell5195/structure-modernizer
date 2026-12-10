package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class BranchPoolElement extends SinglePoolElement {
  public static final MapCodec<BranchPoolElement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    templateCodec(),
    processorsCodec(),
    projectionCodec(),
    overrideLiquidSettingsCodec(),
    Codec.BOOL.optionalFieldOf("branch", false).forGetter(e -> e.branch),
    Codec.BOOL.optionalFieldOf("required", false).forGetter(e -> e.required),
    Codec.BOOL.optionalFieldOf("intangible", false).forGetter(e -> e.intangible),
    Codec.BOOL.optionalFieldOf("blocks_branch", false).forGetter(e -> e.blocksBranch),
    BoundingBox.CODEC.listOf().optionalFieldOf("collision_boxes").forGetter(e -> e.collisionBoxes),
    Codec.INT.optionalFieldOf("min_depth", 0).forGetter(e -> e.minDepth),
    Codec.INT.optionalFieldOf("max_depth", Integer.MAX_VALUE).forGetter(e -> e.maxDepth),
    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("max_per_structure").forGetter(e -> e.maxPerStructure),
    Compat.listOf(Codec.floatRange(0, 1), 1, Integer.MAX_VALUE).optionalFieldOf("first_pick_chance_by_depth").forGetter(e -> e.firstPickChanceByDepth)
  ).apply(i, BranchPoolElement::new));

  private final boolean branch;
  private final boolean required;
  private final boolean intangible;
  private final boolean blocksBranch;
  private final Optional<List<BoundingBox>> collisionBoxes;
  private final int minDepth;
  private final int maxDepth;
  private final Optional<Integer> maxPerStructure;
  private final Optional<List<Float>> firstPickChanceByDepth;

  protected BranchPoolElement(Either<Identifier, StructureTemplate> template, Holder<StructureProcessorList> processors, StructureTemplatePool.Projection projection, Optional<LiquidSettings> overrideLiquidSettings, boolean branch, boolean required, boolean intangible, boolean blocksBranch, Optional<List<BoundingBox>> collisionBoxes, int minDepth, int maxDepth, Optional<Integer> maxPerStructure, Optional<List<Float>> firstPickChanceByDepth) {
    //? if >=26.4 {
    super(template, processors, projection, overrideLiquidSettings, Optional.empty());
    //?} else
    /*super(template, processors, projection, overrideLiquidSettings);*/
    this.branch = branch;
    this.required = required;
    this.intangible = intangible;
    this.blocksBranch = blocksBranch;
    this.collisionBoxes = collisionBoxes;
    this.minDepth = minDepth;
    this.maxDepth = maxDepth;
    this.maxPerStructure = maxPerStructure;
    this.firstPickChanceByDepth = firstPickChanceByDepth;
  }

  public boolean branch() {
    return branch;
  }

  public boolean required() {
    return required;
  }

  public boolean blocksBranch() {
    return blocksBranch;
  }

  public List<BoundingBox> collisionBoxes(PoolElementStructurePiece piece) {
    if (intangible) return List.of();
    if (collisionBoxes.isEmpty()) return List.of(piece.getBoundingBox());
    List<BoundingBox> boxes = new ArrayList<>();
    for (BoundingBox box : collisionBoxes.get()) boxes.add(JigsawPieces.rotatedBox(box, piece.getPosition(), piece.getRotation()));
    return boxes;
  }

  private boolean available(Map<Object, Integer> picks, int parentDepth) {
    int depth = parentDepth + (branch ? 1 : 0);
    if (depth < minDepth || depth > maxDepth) return false;
    return maxPerStructure.isEmpty() || picks.getOrDefault(template, 0) < maxPerStructure.get();
  }

  public static StructurePoolElement pick(List<StructurePoolElement> shuffled, Map<Object, Integer> picks, int parentDepth, RandomSource random) {
    StructurePoolElement first = null;
    Set<BranchPoolElement> rolled = new HashSet<>();
    for (StructurePoolElement element : shuffled) {
      if (!(element instanceof BranchPoolElement rules)) {
        if (first == null) first = element;
      } else if (rules.available(picks, parentDepth)) {
        if (rules.firstPickChanceByDepth.isEmpty()) {
          if (first == null) first = element;
        } else if (rolled.add(rules)) {
          List<Float> chances = rules.firstPickChanceByDepth.get();
          if (random.nextFloat() < chances.get(Math.min(parentDepth, chances.size() - 1))) return rules.picked(picks);
        }
      }
    }
    return first instanceof BranchPoolElement rules ? rules.picked(picks) : first;
  }

  private BranchPoolElement picked(Map<Object, Integer> picks) {
    picks.merge(template, 1, Integer::sum);
    return this;
  }

  @Override
  public StructurePoolElementType<?> getType() {
    return StructureModernizer.BRANCH_POOL_ELEMENT.get();
  }

  @Override
  public String toString() {
    return "Branch[" + template + "]";
  }
}
