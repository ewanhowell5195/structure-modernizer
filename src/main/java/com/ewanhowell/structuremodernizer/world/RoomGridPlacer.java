package com.ewanhowell.structuremodernizer.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.ListPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class RoomGridPlacer {
  private final StructureTemplateManager templates;
  private final RandomSource random;
  private final RoomGridSettings settings;
  private final RoomGridJigsaws jigsaws;
  private final LiquidSettings liquidSettings;
  private final List<StructurePiece> pieces = new ArrayList<>();
  private RoomGrid grid;
  private BlockPos origin;
  private Rotation rotation;

  public RoomGridPlacer(StructureTemplateManager templates, RandomSource random, RoomGridSettings settings, RoomGridJigsaws jigsaws, LiquidSettings liquidSettings) {
    this.templates = templates;
    this.random = random;
    this.settings = settings;
    this.jigsaws = jigsaws;
    this.liquidSettings = liquidSettings;
  }

  public List<StructurePiece> place(RoomGrid grid, BlockPos origin, Rotation rotation) {
    this.grid = grid;
    this.origin = origin;
    this.rotation = rotation;
    Vec3i size = settings.grid().size();
    for (RoomGridSettings.Pass pass : settings.pieces()) {
      int fromY = pass.layer().orElse(0);
      int toY = pass.layer().orElse(size.getY() - 1);
      for (int y = fromY; y <= toY; y++) {
        for (int z = 0; z < size.getZ(); z++) {
          for (int x = 0; x < size.getX(); x++) {
            BlockPos cell = new BlockPos(x, y, z);
            for (RoomGridSettings.Rule rule : pass.rules()) {
              if (rule.when().stream().allMatch(condition -> test(condition, cell))) apply(rule, cell);
            }
          }
        }
      }
    }
    return pieces;
  }

  private boolean test(RoomGridSettings.Condition condition, BlockPos cell) {
    BlockPos target = cell.offset(condition.cell());
    boolean result = condition.is().map(types -> types.contains(grid.type(target))).orElse(true)
      && condition.sameRoom().map(same -> (grid.owner(target) == grid.owner(cell)) == same).orElse(true)
      && condition.door().map(side -> {
        RoomGrid.Room room = grid.room(target);
        return room != null && room.origin.equals(target) && room.door == side;
      }).orElse(true)
      && condition.within().map(box -> box.contains(target)).orElse(true);
    return result != condition.invert();
  }

  private void apply(RoomGridSettings.Rule rule, BlockPos cell) {
    if (rule.room()) {
      RoomGrid.Room room = grid.room(cell);
      if (room != null && room.origin.equals(cell)) placeRoom(room);
      return;
    }
    StructurePoolElement element = rule.pool().get().value().getRandomTemplate(random);
    if (element instanceof EmptyPoolElement) return;
    add(element, List.of(element), settings.grid().position(cell).offset(rule.offset()), rule.rotation(), rule.mirror());
  }

  private void placeRoom(RoomGrid.Room room) {
    List<RoomGridSettings.Variant> variants = room.variants.stream().filter(variant -> matches(variant.when(), room)).toList();
    if (variants.isEmpty()) throw new IllegalStateException("no variant matches room " + room.min.toShortString() + " size " + room.size().toShortString() + " door " + (room.door == null ? "none" : room.origin.subtract(room.min).toShortString() + " " + room.door.getSerializedName()) + " stairs " + room.stairs());
    RoomGridSettings.Variant variant = variants.size() == 1 ? variants.get(0) : variants.get(random.nextInt(variants.size()));
    List<StructurePoolElement> elements = new ArrayList<>();
    pick(elements, variant.pool());
    for (RoomGridSettings.Side side : variant.sides()) {
      if (!grid.isOpen(room.min.offset(side.cell()), side.side())) pick(elements, side.closed());
    }
    for (RoomGridSettings.Extra extra : variant.extras()) {
      if (grid.matches(room, extra) && (extra.chance() >= 1 || random.nextFloat() < extra.chance())) pick(elements, extra.pool());
    }
    if (elements.isEmpty()) return;
    //? if >=26.4 {
    StructurePoolElement element = elements.size() == 1 ? elements.get(0) : new ListPoolElement(elements, StructureTemplatePool.Projection.RIGID, Optional.empty());
    //?} else
    /*StructurePoolElement element = elements.size() == 1 ? elements.get(0) : new ListPoolElement(elements, StructureTemplatePool.Projection.RIGID);*/
    add(element, elements, settings.grid().position(room.min).offset(variant.offset()), variant.rotation(), variant.mirror());
  }

  private static boolean matches(RoomGridSettings.When when, RoomGrid.Room room) {
    if (when.size().isPresent() && !when.size().get().equals(room.size())) return false;
    if (when.stairs().isPresent() && when.stairs().get() != room.stairs()) return false;
    if (when.door().isEmpty()) return true;
    return when.door().get().link().map(link -> room.door == link.side() && room.origin.equals(room.min.offset(link.cell()))).orElse(room.door == null);
  }

  private void pick(List<StructurePoolElement> elements, Holder<StructureTemplatePool> pool) {
    StructurePoolElement element = pool.value().getRandomTemplate(random);
    if (!(element instanceof EmptyPoolElement)) elements.add(element);
  }

  private void add(StructurePoolElement element, List<StructurePoolElement> parts, BlockPos local, Rotation turn, Mirror mirror) {
    BlockPos position = origin.offset(StructureTemplate.transform(local, Mirror.NONE, rotation, BlockPos.ZERO));
    Rotation pieceRotation = turn.getRotated(rotation);
    pieces.add(new RoomGridPiece(templates, element, position, pieceRotation, mirror, liquidSettings));
    if (jigsaws == null) return;
    for (StructurePoolElement part : parts) pieces.addAll(jigsaws.expand(part, position, pieceRotation, mirror));
  }
}
