package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class LimitedPoolElement extends SinglePoolElement {
  public static final MapCodec<LimitedPoolElement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    templateCodec(),
    processorsCodec(),
    projectionCodec(),
    overrideLiquidSettingsCodec(),
    Codec.STRING.optionalFieldOf("group").forGetter(e -> e.group),
    Codec.BOOL.optionalFieldOf("allow_in_row", true).forGetter(e -> e.allowInRow),
    Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT).optionalFieldOf("available_while_below", Map.of()).forGetter(e -> e.availableWhileBelow),
    ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_depth", 0).forGetter(e -> e.minDepth),
    ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("max_depth").forGetter(e -> e.maxDepth),
    Codec.BOOL.optionalFieldOf("only_after_group_misfit", false).forGetter(e -> e.onlyAfterGroupMisfit),
    ExtraCodecs.POSITIVE_INT.optionalFieldOf("fills_gap_within").forGetter(e -> e.fillsGapWithin),
    Mirror.CODEC.optionalFieldOf("mirror", Mirror.NONE).forGetter(e -> e.mirror),
    PoolList.CODEC.optionalFieldOf("list").forGetter(e -> e.list),
    Rotation.CODEC.listOf().optionalFieldOf("rotations").forGetter(e -> e.rotations)
  ).apply(i, LimitedPoolElement::new));

  public record PoolList(String name, int weight) {
    public static final Codec<PoolList> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.STRING.fieldOf("name").forGetter(PoolList::name),
      ExtraCodecs.POSITIVE_INT.fieldOf("weight").forGetter(PoolList::weight)
    ).apply(i, PoolList::new));
  }

  private final Optional<String> group;
  private final boolean allowInRow;
  private final Map<String, Integer> availableWhileBelow;
  private final int minDepth;
  private final Optional<Integer> maxDepth;
  private final boolean onlyAfterGroupMisfit;
  private final Optional<Integer> fillsGapWithin;
  private final Mirror mirror;
  private final Optional<PoolList> list;
  private final Optional<List<Rotation>> rotations;

  protected LimitedPoolElement(Either<Identifier, StructureTemplate> template, Holder<StructureProcessorList> processors, StructureTemplatePool.Projection projection, Optional<LiquidSettings> overrideLiquidSettings, Optional<String> group, boolean allowInRow, Map<String, Integer> availableWhileBelow, int minDepth, Optional<Integer> maxDepth, boolean onlyAfterGroupMisfit, Optional<Integer> fillsGapWithin, Mirror mirror, Optional<PoolList> list, Optional<List<Rotation>> rotations) {
    //? if >=26.4 {
    super(template, processors, projection, overrideLiquidSettings, Optional.empty());
    //?} else
    /*super(template, processors, projection, overrideLiquidSettings);*/
    if (maxDepth.isPresent() && maxDepth.get() < minDepth) throw new IllegalStateException("max_depth is below min_depth");
    this.group = group;
    this.allowInRow = allowInRow;
    this.availableWhileBelow = availableWhileBelow;
    this.minDepth = minDepth;
    this.maxDepth = maxDepth;
    this.onlyAfterGroupMisfit = onlyAfterGroupMisfit;
    this.fillsGapWithin = fillsGapWithin;
    this.mirror = mirror;
    this.list = list;
    this.rotations = rotations;
  }

  public Optional<PoolList> list() {
    return list;
  }

  public boolean limitsRotations() {
    return rotations.isPresent();
  }

  public boolean allowsRotation(Rotation rotation) {
    return rotations.isEmpty() || rotations.get().contains(rotation);
  }

  public Optional<String> group() {
    return group;
  }

  public boolean onlyAfterGroupMisfit() {
    return onlyAfterGroupMisfit;
  }

  private boolean followsMisfitOf(StructurePoolElement element) {
    return onlyAfterGroupMisfit && mirror == (element instanceof LimitedPoolElement limited ? limited.mirror : Mirror.NONE);
  }

  public static boolean isSecondChoice(StructurePoolElement element) {
    return element instanceof LimitedPoolElement limited && limited.onlyAfterGroupMisfit;
  }

  public static List<StructurePoolElement> misfitFollowers(List<Pair<StructurePoolElement, Integer>> entries, StructurePoolElement first) {
    List<StructurePoolElement> out = new ArrayList<>();
    if (!(first instanceof LimitedPoolElement limited) || limited.group.isEmpty()) return out;
    for (Pair<StructurePoolElement, Integer> entry : entries) if (entry.getFirst() instanceof LimitedPoolElement other && other.group.equals(limited.group) && other.followsMisfitOf(first)) out.add(other);
    return out;
  }

  public Optional<Integer> fillsGapWithin() {
    return fillsGapWithin;
  }

  public boolean isOutsideDepth(int depth) {
    return depth < minDepth || maxDepth.isPresent() && depth > maxDepth.get();
  }

  public boolean isAvailable(Map<String, Integer> groupCounts) {
    if (availableWhileBelow.isEmpty()) return true;
    for (Map.Entry<String, Integer> limit : availableWhileBelow.entrySet()) if (groupCounts.getOrDefault(limit.getKey(), 0) < limit.getValue()) return true;
    return false;
  }

  public boolean repeatsLast(List<?> pieces) {
    if (allowInRow || group.isEmpty()) return false;
    for (int i = pieces.size() - 1; i >= 0; i--) if (pieces.get(i) instanceof PoolElementStructurePiece piece && piece.getElement() instanceof LimitedPoolElement last && (last.group.isPresent() || !last.availableWhileBelow.isEmpty())) return last.group.equals(group);
    return false;
  }

  public static int count(List<?> pieces, String group) {
    int count = 0;
    for (Object piece : pieces) if (piece instanceof PoolElementStructurePiece poolPiece && poolPiece.getElement() instanceof LimitedPoolElement limited && limited.group.isPresent() && limited.group.get().equals(group)) count++;
    return count;
  }

  @Override
  public List<StructureTemplate.JigsawBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager templates, BlockPos position, Rotation rotation, RandomSource random) {
    if (mirror == Mirror.NONE) return super.getShuffledJigsawBlocks(templates, position, rotation, random);
    return JigsawPieces.mirrored(template(templates), position, rotation, mirror, random);
  }

  @Override
  public BoundingBox getBoundingBox(StructureTemplateManager templates, BlockPos position, Rotation rotation) {
    return mirror == Mirror.NONE ? super.getBoundingBox(templates, position, rotation) : template(templates).getBoundingBox(position, rotation, BlockPos.ZERO, mirror);
  }

  @Override
  //? if >=1.21 {
  protected StructurePlaceSettings getSettings(Rotation rotation, BoundingBox chunkBB, LiquidSettings liquidSettings, boolean keepJigsaws) {
    return super.getSettings(rotation, chunkBB, liquidSettings, keepJigsaws).setMirror(mirror);
  }
  //?} else {
  /*protected StructurePlaceSettings getSettings(Rotation rotation, BoundingBox chunkBB, boolean keepJigsaws) {
    return super.getSettings(rotation, chunkBB, keepJigsaws).setMirror(mirror);
  }
  *///?}

  private StructureTemplate template(StructureTemplateManager templates) {
    return TemplatePiece.accessor(this).invokeGetTemplate(templates);
  }

  @Override
  public StructurePoolElementType<?> getType() {
    return StructureModernizer.LIMITED_POOL_ELEMENT.get();
  }

  @Override
  public String toString() {
    return "Limited[" + template + "]";
  }
}
