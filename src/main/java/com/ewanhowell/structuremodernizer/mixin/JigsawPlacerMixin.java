package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.Jigsaws;
import com.ewanhowell.structuremodernizer.world.LimitedJigsawStructure;
import com.ewanhowell.structuremodernizer.world.LimitedPoolElement;
import com.ewanhowell.structuremodernizer.world.Weighted;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
//? if >=1.20.3 {
import net.minecraft.util.SequencedPriorityIterator;
//?} else {
/*import java.util.ArrayDeque;
import java.util.Deque;
*///?}
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class JigsawPlacerMixin {
  @Shadow @Final private List<? super PoolElementStructurePiece> pieces;
  @Shadow @Final private RandomSource random;
  @Shadow @Final private StructureTemplateManager structureTemplateManager;
  @Unique private boolean structureModernizer$misfit;
  @Unique private final Map<Object, Integer> structureModernizer$turns = new IdentityHashMap<>();
  @Unique private final Map<String, Integer> structureModernizer$groupCounts = new HashMap<>();
  @Unique private int structureModernizer$counted;

  private Map<String, Integer> structureModernizer$groupCounts() {
    if (pieces.size() < structureModernizer$counted) {
      structureModernizer$groupCounts.clear();
      structureModernizer$counted = 0;
    }
    for (; structureModernizer$counted < pieces.size(); structureModernizer$counted++) if (pieces.get(structureModernizer$counted) instanceof PoolElementStructurePiece piece && piece.getElement() instanceof LimitedPoolElement limited && limited.group().isPresent()) structureModernizer$groupCounts.merge(limited.group().get(), 1, Integer::sum);
    return structureModernizer$groupCounts;
  }

  @Redirect(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructurePoolElement;getShuffledJigsawBlocks(Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Rotation;Lnet/minecraft/util/RandomSource;)Ljava/util/List;", ordinal = 1))
  private List<StructureTemplate.JigsawBlockInfo> structureModernizer$skipUnavailableElements(StructurePoolElement element, StructureTemplateManager templates, BlockPos position, Rotation rotation, RandomSource random, @Local(argsOnly = true) int depth) {
    if (element instanceof LimitedPoolElement limited && (!limited.isAvailable(structureModernizer$groupCounts()) || limited.repeatsLast(pieces) || limited.isOutsideDepth(depth + 1) || !limited.allowsRotation(rotation))) return List.of();
    return element.getShuffledJigsawBlocks(templates, position, rotation, random);
  }

  //? if >=1.20.3 {
  @Redirect(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/SequencedPriorityIterator;add(Ljava/lang/Object;I)V"))
  private void structureModernizer$randomExpansionOrder(SequencedPriorityIterator<Object> placing, Object state, int priority, @Local(argsOnly = true) PoolElementStructurePiece source) {
    LimitedJigsawStructure.Expansion expansion = LimitedJigsawStructure.EXPANSION.get();
    if (expansion == null || !expansion.uniformRandomOrder()) {
      placing.add(state, priority);
      return;
    }
    placing.add(state, -structureModernizer$nextTurn(source));
  }
  //?} else {
  /*@Unique private final Map<Object, Integer> structureModernizer$queuedTurns = new IdentityHashMap<>();

  @Redirect(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Ljava/util/Deque;addLast(Ljava/lang/Object;)V"))
  private void structureModernizer$randomExpansionOrder(Deque<Object> placing, Object state, @Local(argsOnly = true) PoolElementStructurePiece source) {
    LimitedJigsawStructure.Expansion expansion = LimitedJigsawStructure.EXPANSION.get();
    if (expansion == null || !expansion.uniformRandomOrder()) {
      placing.addLast(state);
      return;
    }
    int turn = structureModernizer$nextTurn(source);
    structureModernizer$queuedTurns.put(state, turn);
    Deque<Object> later = new ArrayDeque<>();
    while (!placing.isEmpty() && structureModernizer$queuedTurns.getOrDefault(placing.peekLast(), 0) > turn) later.addFirst(placing.pollLast());
    placing.addLast(state);
    placing.addAll(later);
  }
  *///?}

  private int structureModernizer$nextTurn(PoolElementStructurePiece source) {
    int turn = structureModernizer$turns.getOrDefault(source, 0) + 1 + (int) (-Math.log(1 - random.nextDouble()) * 1000000);
    structureModernizer$turns.put(pieces.get(pieces.size() - 1), turn);
    return turn;
  }

  @WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getShuffledTemplates(Lnet/minecraft/util/RandomSource;)Ljava/util/List;", ordinal = 0))
  private List<StructurePoolElement> structureModernizer$limitAttemptsPerExit(StructureTemplatePool pool, RandomSource random, Operation<List<StructurePoolElement>> original, @Local(ordinal = 2) BlockPos exit, @Local(argsOnly = true) int depth) {
    LimitedJigsawStructure.Expansion expansion = LimitedJigsawStructure.EXPANSION.get();
    if (structureModernizer$isTooFar(expansion, exit)) return new ArrayList<>();
    if (expansion != null && expansion.attemptsPerExit() > 0 && expansion.misfitContinuesDownPool()) return structureModernizer$attempts(pool, random, expansion.attemptsPerExit(), depth + 1);
    List<StructurePoolElement> templates = original.call(pool, random);
    if (expansion == null || expansion.attemptsPerExit() == 0) return templates;
    templates.removeIf(element -> element instanceof LimitedPoolElement limited && !limited.isAvailable(structureModernizer$groupCounts()));
    return new ArrayList<>(templates.subList(0, Math.min(expansion.attemptsPerExit(), templates.size())));
  }

  @WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getShuffledTemplates(Lnet/minecraft/util/RandomSource;)Ljava/util/List;", ordinal = 1))
  private List<StructurePoolElement> structureModernizer$noFallbackWhenTooFar(StructureTemplatePool pool, RandomSource random, Operation<List<StructurePoolElement>> original, @Local(ordinal = 2) BlockPos exit, @Local(ordinal = 0) Direction direction, @Local(ordinal = 0) StructureTemplate.JigsawBlockInfo source) {
    LimitedJigsawStructure.Expansion expansion = LimitedJigsawStructure.EXPANSION.get();
    boolean misfit = structureModernizer$misfit;
    structureModernizer$misfit = false;
    if (structureModernizer$isTooFar(expansion, exit) && !expansion.fallbackBeyondExitDistance()) return new ArrayList<>();
    if (expansion == null || !expansion.misfitContinuesDownPool() || expansion.shuffledFallback()) return original.call(pool, random);
    List<StructurePoolElement> out = new ArrayList<>();
    for (Pair<StructurePoolElement, Integer> entry : ((StructureTemplatePoolAccessor) pool).getRawTemplates()) {
      if (entry.getFirst() instanceof LimitedPoolElement limited && limited.fillsGapWithin().isPresent() && !(misfit && structureModernizer$fillsGap(limited, exit, direction, source, limited.fillsGapWithin().get()))) continue;
      out.add(entry.getFirst());
    }
    return out;
  }

  private boolean structureModernizer$fillsGap(StructurePoolElement element, BlockPos exit, Direction direction, StructureTemplate.JigsawBlockInfo source, int reach) {
    for (Rotation rotation : Rotation.values()) for (StructureTemplate.JigsawBlockInfo target : element.getShuffledJigsawBlocks(structureTemplateManager, BlockPos.ZERO, rotation, random)) {
      if (!JigsawBlock.canAttach(source, target)) continue;
      BoundingBox box = element.getBoundingBox(structureTemplateManager, exit.subtract(Jigsaws.pos(target)), rotation);
      BoundingBox probe = BoundingBox.encapsulatingBoxes(List.of(box, box.moved(direction.getStepX() * reach, 0, direction.getStepZ() * reach))).orElseThrow();
      BoundingBox back = box.moved(-direction.getStepX(), 0, -direction.getStepZ());
      BoundingBox before = new BoundingBox(Math.max(box.minX(), back.minX()), box.minY(), Math.max(box.minZ(), back.minZ()), Math.min(box.maxX(), back.maxX()), box.maxY(), Math.min(box.maxZ(), back.maxZ()));
      for (Object piece : pieces) if (piece instanceof StructurePiece other && other.getBoundingBox().intersects(probe)) return other.getBoundingBox().minY() == box.minY() && !other.getBoundingBox().intersects(before);
      return false;
    }
    return false;
  }

  @WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;joinIsNotEmpty(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z"))
  private boolean structureModernizer$gapFillersOverlap(VoxelShape free, VoxelShape box, BooleanOp op, Operation<Boolean> original, @Local(ordinal = 1) StructurePoolElement candidate) {
    if (LimitedJigsawStructure.EXPANSION.get() != null && candidate instanceof LimitedPoolElement limited && limited.fillsGapWithin().isPresent()) return false;
    return original.call(free, box, op);
  }

  private boolean structureModernizer$isTooFar(LimitedJigsawStructure.Expansion expansion, BlockPos exit) {
    if (expansion == null || expansion.maxExitDistance() == 0) return false;
    BoundingBox start = ((PoolElementStructurePiece) pieces.get(0)).getBoundingBox();
    return Math.abs(exit.getX() - start.minX()) > expansion.maxExitDistance() || Math.abs(exit.getZ() - start.minZ()) > expansion.maxExitDistance();
  }

  private List<StructurePoolElement> structureModernizer$attempts(StructureTemplatePool pool, RandomSource random, int attempts, int childDepth) {
    List<StructurePoolElement> out = new ArrayList<>();
    int total = 0;
    int empty = 0;
    Map<Object, List<Pair<StructurePoolElement, Integer>>> groups = new LinkedHashMap<>();
    String list = structureModernizer$pickList(pool, random);
    for (Pair<StructurePoolElement, Integer> entry : ((StructureTemplatePoolAccessor) pool).getRawTemplates()) {
      StructurePoolElement element = entry.getFirst();
      if (list != null && !(element instanceof LimitedPoolElement listed && listed.list().isPresent() && listed.list().get().name().equals(list))) continue;
      total += entry.getSecond();
      if (element == EmptyPoolElement.INSTANCE) empty += entry.getSecond();
      else if (!(element instanceof LimitedPoolElement limited) || limited.isAvailable(structureModernizer$groupCounts())) groups.computeIfAbsent(element instanceof LimitedPoolElement limited && limited.group().isPresent() ? limited.group().get() : element, key -> new ArrayList<>()).add(entry);
    }
    if (empty > 0 && random.nextInt(total) < empty) {
      out.add(EmptyPoolElement.INSTANCE);
      return out;
    }
    List<List<Pair<StructurePoolElement, Integer>>> order = new ArrayList<>(groups.values());
    int[] weights = new int[order.size()];
    int weight = 0;
    for (int g = 0; g < weights.length; g++) {
      for (Pair<StructurePoolElement, Integer> entry : order.get(g)) if (!LimitedPoolElement.isSecondChoice(entry.getFirst())) weights[g] += entry.getSecond();
      weight += weights[g];
    }
    if (weight == 0) return out;
    structureModernizer$misfit = true;
    for (int attempt = 0; attempt < attempts; attempt++) {
      int selection = random.nextInt(weight);
      int g = 0;
      while (selection >= weights[g]) selection -= weights[g++];
      for (; g < weights.length; g++) {
        if (weights[g] == 0) continue;
        List<Pair<StructurePoolElement, Integer>> group = order.get(g);
        int variant = random.nextInt(weights[g]);
        StructurePoolElement first = null;
        for (Pair<StructurePoolElement, Integer> entry : group) {
          if (LimitedPoolElement.isSecondChoice(entry.getFirst())) continue;
          variant -= entry.getSecond();
          if (variant < 0 && first == null) first = entry.getFirst();
        }
        if (first instanceof LimitedPoolElement limited && (limited.repeatsLast(pieces) || limited.isOutsideDepth(childDepth))) break;
        out.add(first);
        for (Pair<StructurePoolElement, Integer> entry : group) if (entry.getFirst() != first && first instanceof LimitedPoolElement chosen && chosen.limitsRotations() && entry.getFirst() instanceof LimitedPoolElement other && other.limitsRotations() && !other.onlyAfterGroupMisfit()) out.add(other);
        out.addAll(LimitedPoolElement.misfitFollowers(group, first));
      }
    }
    return out;
  }

  private static String structureModernizer$pickList(StructureTemplatePool pool, RandomSource random) {
    Map<String, Integer> lists = new LinkedHashMap<>();
    for (Pair<StructurePoolElement, Integer> entry : ((StructureTemplatePoolAccessor) pool).getRawTemplates()) {
      if (!(entry.getFirst() instanceof LimitedPoolElement limited) || limited.list().isEmpty()) continue;
      LimitedPoolElement.PoolList list = limited.list().get();
      Integer weight = lists.putIfAbsent(list.name(), list.weight());
      if (weight != null && weight != list.weight()) throw new IllegalStateException("list " + list.name() + " has weights " + weight + " and " + list.weight());
    }
    Map.Entry<String, Integer> picked = Weighted.pick(new ArrayList<>(lists.entrySet()), Map.Entry::getValue, random);
    return picked == null ? null : picked.getKey();
  }
}
