package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;

public final class Stronghold {
  private static final String PATH = "structure_modernizer:stronghold/";
  private static final String EMPTY = "minecraft:empty";
  private static final String PIECES = PATH + "pieces";
  private static final String PIECES_HALF = PATH + "pieces_half";
  private static final String PIECES_TWO_THIRDS = PATH + "pieces_two_thirds";
  private static final BlockState SHELL_MARKER = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
  private static final BlockState RANDOM_MARKER = Blocks.POLISHED_ANDESITE.defaultBlockState();
  private static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
  private static final BlockState CRACKED = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
  private static final BlockState CAVE_AIR = Blocks.CAVE_AIR.defaultBlockState();
  private static final float PLAIN_ROLL = 0.6f;
  private static final float EVERYTHING_ROLL = 0f;
  private static final int FOOT_Y = 64;
  private static final int PIECE_WEIGHT_TOTAL = 145;
  private static final int MAX_DEPTH = 50;
  private static final int LOWEST_Y = 10;
  private static final String DEAD_END = PATH + "dead_end";
  private static final String START_ANCHOR = PATH + "start_anchor";
  private static final int START_CHUNK_OFFSET = 2;

  private enum Entry { DOOR, FIXED, SEALED, FILLER }

  private interface Placer {
    StructurePiece createPiece(StructurePiecesBuilder pieces, RandomSource random, int x, int y, int z, Direction direction, int depth);
  }

  private record Kind(String group, int weight, int max, int minDepth, boolean onlyAfterGroupMisfit) {}

  private record Spec(String name, String processors, Entry entry, Function<CannedRandom, StructurePiece> factory, int[] open, int[] closed, Function<StructurePiece, BlockPos> likelyExit, Kind kind) {}

  private record Run(StructurePiece piece, Capture capture) {}

  private Stronghold() {}

  public static void generate(Gen gen) {
    List<Spec> specs = List.of(
      new Spec("start", "piece", Entry.SEALED, placed(StrongholdPieces.StairsDown::createPiece), new int[]{0}, null, null, null),
      new Spec("straight", "straight", Entry.DOOR, placed(StrongholdPieces.Straight::createPiece), new int[]{0, 0, 0}, new int[]{0, 1, 1}, null, new Kind("straight", 40, 0, 0, false)),
      new Spec("prison_hall", "piece", Entry.DOOR, placed(StrongholdPieces.PrisonHall::createPiece), new int[]{0}, null, null, new Kind("prison_hall", 5, 5, 0, false)),
      new Spec("left_turn", "piece", Entry.DOOR, placed(StrongholdPieces.LeftTurn::createPiece), new int[]{0}, null, null, new Kind("left_turn", 20, 0, 0, false)),
      new Spec("right_turn", "piece", Entry.DOOR, placed(StrongholdPieces.RightTurn::createPiece), new int[]{0}, null, null, new Kind("right_turn", 20, 0, 0, false)),
      new Spec("room_crossing_empty", "piece", Entry.DOOR, placed(StrongholdPieces.RoomCrossing::createPiece), new int[]{0, 3}, null, null, new Kind("room_crossing", 4, 6, 0, false)),
      new Spec("room_crossing_pillar", "piece", Entry.DOOR, placed(StrongholdPieces.RoomCrossing::createPiece), new int[]{0, 0}, null, null, new Kind("room_crossing", 2, 6, 0, false)),
      new Spec("room_crossing_fountain", "piece", Entry.DOOR, placed(StrongholdPieces.RoomCrossing::createPiece), new int[]{0, 1}, null, null, new Kind("room_crossing", 2, 6, 0, false)),
      new Spec("room_crossing_storeroom", "piece", Entry.DOOR, placed(StrongholdPieces.RoomCrossing::createPiece), new int[]{0, 2}, null, null, new Kind("room_crossing", 2, 6, 0, false)),
      new Spec("straight_stairs_down", "piece", Entry.DOOR, placed(StrongholdPieces.StraightStairsDown::createPiece), new int[]{0}, null, null, new Kind("straight_stairs_down", 5, 5, 0, false)),
      new Spec("stairs_down", "piece", Entry.DOOR, placed(StrongholdPieces.StairsDown::createPiece), new int[]{0}, null, null, new Kind("stairs_down", 5, 5, 0, false)),
      new Spec("five_crossing", "piece", Entry.DOOR, placed(StrongholdPieces.FiveCrossing::createPiece), new int[]{0, 1}, new int[]{0, 0}, p -> Pieces.worldPos(p, 9, 7, 8), new Kind("five_crossing", 5, 4, 0, false)),
      new Spec("chest_corridor", "piece", Entry.DOOR, placed(StrongholdPieces.ChestCorridor::createPiece), new int[]{0}, null, null, new Kind("chest_corridor", 5, 4, 0, false)),
      new Spec("library_tall", "library", Entry.DOOR, placed(StrongholdPieces.Library::createPiece), new int[]{0}, null, null, new Kind("library", 10, 2, 5, false)),
      new Spec("library_short", "library", Entry.DOOR, r -> new StrongholdPieces.Library(1, r, BoundingBox.orientBox(0, FOOT_Y, 0, -4, -1, 0, 14, 6, 15, Direction.NORTH), Direction.NORTH), new int[]{0}, null, null, new Kind("library", 1, 2, 5, true)),
      new Spec("portal_room", "portal_room", Entry.FIXED, r -> StrongholdPieces.PortalRoom.createPiece(new StructurePiecesBuilder(), 0, FOOT_Y, 0, Direction.NORTH, 1), new int[]{}, null, null, new Kind("portal_room", 20, 1, 6, false)),
      new Spec("filler_3", "minecraft:empty", Entry.FILLER, r -> filler(3), new int[]{}, null, null, null),
      new Spec("filler_2", "minecraft:empty", Entry.FILLER, r -> filler(2), new int[]{}, null, null, null)
    );
    Map<String, Template> templates = new LinkedHashMap<>();
    for (Spec spec : specs) templates.put(spec.name(), piece(gen, spec));
    Template start = templates.get("start");
    BlockPos anchor = new BlockPos(start.size.getX() / 2, 0, start.size.getZ() / 2);
    if (start.blocks.get(anchor) != SHELL_MARKER) throw new IllegalStateException("start anchor would replace " + start.blocks.get(anchor));
    start.jigsaw(anchor, FrontAndTop.DOWN_SOUTH, START_ANCHOR, EMPTY, EMPTY);
    Map<String, Boolean> mirrored = new LinkedHashMap<>();
    for (Spec spec : specs) mirrored.put(spec.name(), write(gen, PATH + spec.name(), templates.get(spec.name()), templates.values()));

    List<String> doorPool = new ArrayList<>();
    doorPool.add(Pieces.weighted(4, Pieces.EMPTY_ELEMENT));
    String[] doorNames = {"wood_door", "grates", "iron_door"};
    for (int i = 0; i < doorNames.length; i++) {
      String id = PATH + "door/" + doorNames[i];
      doorPool.addAll(entries(2, id, PATH + "door", write(gen, id, door(2 + i), List.of()), Map.of()));
    }
    gen.json("worldgen/template_pool", PATH + "door", Pieces.pool(EMPTY, doorPool));
    gen.json("worldgen/processor_list", PATH + "door", Processors.list(Processors.MARK_SHAPES));

    List<Spec> kinds = specs.stream().filter(spec -> spec.kind() != null).toList();
    if (kinds.stream().filter(spec -> !spec.kind().onlyAfterGroupMisfit()).mapToInt(spec -> spec.kind().weight()).sum() != PIECE_WEIGHT_TOTAL) throw new IllegalStateException("piece weights do not add up to " + PIECE_WEIGHT_TOTAL);
    Map<String, Integer> caps = new LinkedHashMap<>();
    for (Spec spec : kinds) if (spec.kind().max() > 0) caps.put(spec.kind().group(), spec.kind().max());

    List<String> pieces = new ArrayList<>();
    for (Spec spec : kinds) {
      Kind kind = spec.kind();
      Map<String, Integer> limits = kind.max() > 0 ? Map.of(kind.group(), kind.max()) : caps;
      Map<String, Object> options = Pieces.options("group", kind.group(), "allow_in_row", false, "available_while_below", limits);
      if (kind.minDepth() > 0) options.put("min_depth", kind.minDepth());
      if (kind.onlyAfterGroupMisfit()) options.put("only_after_group_misfit", true);
      pieces.addAll(entries(kind.weight() * 2, PATH + spec.name(), PATH + spec.processors(), mirrored.get(spec.name()), options));
    }
    List<String> half = new ArrayList<>(pieces);
    List<String> twoThirds = new ArrayList<>(pieces);
    String skip = Pieces.weighted(PIECE_WEIGHT_TOTAL + 1, Pieces.EMPTY_ELEMENT);
    half.add(skip);
    half.add(skip);
    twoThirds.add(skip);

    Template opening = new Template();
    opening.size = new BlockPos(1, 1, 1);
    opening.blocks.put(BlockPos.ZERO, Blocks.STRUCTURE_VOID.defaultBlockState());
    for (int x = -1; x <= 1; x++) for (int y = -2; y <= 0; y++) opening.blocks.put(new BlockPos(x, y, 1), CAVE_AIR);
    opening.jigsaw(BlockPos.ZERO, FrontAndTop.SOUTH_UP, PATH + "entry", EMPTY, EMPTY);
    gen.template(PATH + "opening", opening);
    List<String> deadEnd = new ArrayList<>();
    deadEnd.addAll(entries(1, PATH + "filler_3", EMPTY, false, Map.of("fills_gap_within", 1)));
    deadEnd.addAll(entries(1, PATH + "filler_2", EMPTY, false, Map.of("fills_gap_within", 2)));
    deadEnd.add(Pieces.weighted(1, Pieces.single(PATH + "opening", EMPTY)));
    gen.json("worldgen/template_pool", DEAD_END, Pieces.pool(EMPTY, deadEnd));

    gen.json("worldgen/template_pool", PATH + "start", Pieces.pool(EMPTY, entries(2, PATH + "start", PATH + "piece", mirrored.get("start"), Map.of())));
    gen.json("worldgen/template_pool", PATH + "start_crossing", Pieces.pool(EMPTY, entries(2, PATH + "five_crossing", PATH + "piece", mirrored.get("five_crossing"), Map.of())));
    gen.json("worldgen/template_pool", PIECES, Pieces.pool(DEAD_END, pieces));
    gen.json("worldgen/template_pool", PIECES_HALF, Pieces.pool(DEAD_END, half));
    gen.json("worldgen/template_pool", PIECES_TWO_THIRDS, Pieces.pool(DEAD_END, twoThirds));

    String shellInAir = Processors.rule(Processors.blockMatch(SHELL_MARKER.getBlock()), "{ \"predicate_type\": \"minecraft:tag_match\", \"tag\": \"minecraft:air\" }", CAVE_AIR);
    List<String> stones = new ArrayList<>();
    stones.add(shellInAir);
    for (Block marker : List.of(SHELL_MARKER.getBlock(), RANDOM_MARKER.getBlock())) {
      stones.add(Processors.rule(Processors.randomBlockMatch(marker, 0.2f), Blocks.CRACKED_STONE_BRICKS.defaultBlockState()));
      stones.add(Processors.rule(Processors.randomBlockMatch(marker, 0.375f), Blocks.MOSSY_STONE_BRICKS.defaultBlockState()));
      stones.add(Processors.rule(Processors.randomBlockMatch(marker, 0.1f), Blocks.INFESTED_STONE_BRICKS.defaultBlockState()));
      stones.add(Processors.rule(Processors.blockMatch(marker), STONE_BRICKS));
    }
    List<String> eyes = new ArrayList<>();
    for (Direction facing : Direction.Plane.HORIZONTAL) {
      BlockState frame = Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, facing);
      eyes.add(Processors.rule("{ \"predicate_type\": \"minecraft:random_blockstate_match\", \"block_state\": " + Pieces.stateJson(frame) + ", \"probability\": 0.1 }", frame.setValue(EndPortalFrameBlock.HAS_EYE, true)));
    }
    gen.json("worldgen/processor_list", PATH + "piece", processors(List.of(), stones));
    gen.json("worldgen/processor_list", PATH + "straight", processors(List.of(Processors.rule(Processors.randomBlockMatch(Blocks.WALL_TORCH, 0.9f), CAVE_AIR)), stones));
    gen.json("worldgen/processor_list", PATH + "library", processors(List.of(Processors.rule(Processors.randomBlockMatch(Blocks.COBWEB, 0.93f), CAVE_AIR)), stones));
    gen.json("worldgen/processor_list", PATH + "portal_room", processors(eyes, stones));

    gen.json("worldgen/structure", "minecraft:stronghold", """
      {
        "type": "structure_modernizer:limited_jigsaw",
        "biomes": "#minecraft:has_structure/stronghold",
        "spawn_overrides": {},
        "step": "surface_structures",
        "terrain_adaptation": "bury",
        "start_pool": "structure_modernizer:stronghold/start",
        "start_jigsaw_name": "%s",
        "chunk_offset": { "x": %d, "z": %d },
        "size": %d,
        "start_height": { "absolute": %d },
        "max_distance_from_center": 144,
        "max_vertical_distance_from_center": %d,
        "vertical_placement": { "type": "below_sea_level", "offset": 10 },
        "uniform_random_expansion_order": true,
        "attempts_per_exit": 5,
        "misfit_continues_down_pool": true,
        "max_exit_distance": 112,
        "fallback_beyond_exit_distance": true,
        "required_pieces": { "portal_room": 1 },
        "piece_margin": 1,
        "liquid_settings": "ignore_waterlogging"
      }
      """.formatted(START_ANCHOR, START_CHUNK_OFFSET + anchor.getX(), START_CHUNK_OFFSET + anchor.getZ(), MAX_DEPTH + 1, StrongholdPieces.MAGIC_START_Y + 1, StrongholdPieces.MAGIC_START_Y - LOWEST_Y));
  }

  private static Function<CannedRandom, StructurePiece> placed(Placer placer) {
    return random -> placer.createPiece(new StructurePiecesBuilder(), random, 0, FOOT_Y, 0, Direction.NORTH, 1);
  }

  private static StructurePiece filler(int steps) {
    return new StrongholdPieces.FillerCorridor(1, BoundingBox.orientBox(0, FOOT_Y, 0, -1, -1, 0, 5, 5, steps, Direction.NORTH), Direction.NORTH);
  }

  private static Run run(Spec spec, float roll, boolean open, boolean solid) {
    CannedRandom random = new CannedRandom(roll, open).script(open || spec.closed() == null ? spec.open() : spec.closed());
    StructurePiece piece = spec.factory().apply(random);
    return new Run(piece, Capture.run(piece, random, solid ? Integer.MAX_VALUE : Capture.NO_GROUND));
  }

  private static Template piece(Gen gen, Spec spec) {
    Run base = run(spec, PLAIN_ROLL, true, true);
    Run everything = run(spec, EVERYTHING_ROLL, true, true);
    Run hollow = run(spec, PLAIN_ROLL, true, false);
    Run closed = spec.closed() == null ? null : run(spec, PLAIN_ROLL, false, true);
    BoundingBox box = base.piece().getBoundingBox();
    BlockPos origin = new BlockPos(box.minX(), box.minY(), box.minZ());
    if (box.maxZ() != 0 || box.minY() > FOOT_Y - 1) throw new IllegalStateException(spec.name() + " is not entered at the origin, box " + box);

    Template template = new Template();
    template.size = new BlockPos(box.getXSpan(), box.getYSpan(), box.getZSpan());
    Set<BlockPos> openings = new HashSet<>();
    for (Map.Entry<BlockPos, BlockState> e : base.capture().placed.entrySet()) {
      BlockPos pos = e.getKey();
      BlockState state = e.getValue();
      BlockState other = everything.capture().placed.get(pos);
      boolean shell = !hollow.capture().placed.containsKey(pos);
      if (!box.isInside(pos)) throw new IllegalStateException(spec.name() + " places " + state + " outside its box at " + pos);
      if (state == SHELL_MARKER || state == RANDOM_MARKER) throw new IllegalStateException("marker " + state + " already used by " + spec.name());
      BlockState out = state;
      if (state == STONE_BRICKS && other == CRACKED) out = shell ? SHELL_MARKER : RANDOM_MARKER;
      else if (state != other) {
        if (state != CAVE_AIR || !(other.is(Blocks.COBWEB) || other.is(Blocks.WALL_TORCH))) throw new IllegalStateException("unexpected random block " + state + " / " + other + " in " + spec.name() + " at " + pos);
        out = other;
      } else if (shell && state != CAVE_AIR) throw new IllegalStateException("unexpected block " + state + " skipped in air in " + spec.name() + " at " + pos);
      template.blocks.put(pos.subtract(origin), out);
      CompoundTag tag = base.capture().blockEntityTag(pos, gen.registries);
      if (tag != null) template.blockNbt.put(pos.subtract(origin), tag);
      boolean wall = pos.getX() == box.minX() || pos.getX() == box.maxX() || pos.getZ() == box.minZ();
      if (wall && state == CAVE_AIR && pos.getZ() != box.maxZ() && spec.entry() != Entry.FILLER) openings.add(pos);
    }
    for (BlockPos pos : everything.capture().placed.keySet()) if (!base.capture().placed.containsKey(pos)) throw new IllegalStateException("random block outside the plain capture of " + spec.name() + " at " + pos);

    BlockPos likely = spec.likelyExit() == null ? null : spec.likelyExit().apply(base.piece());
    boolean likelyFound = likely == null;
    while (!openings.isEmpty()) {
      List<BlockPos> cells = component(openings);
      BoundingBox exit = BoundingBox.encapsulatingPositions(cells).orElseThrow();
      if (cells.size() != 9 || exit.getYSpan() != 3 || exit.getXSpan() * exit.getZSpan() != 3) throw new IllegalStateException("unexpected opening " + exit + " in " + spec.name());
      BlockPos top = new BlockPos((exit.minX() + exit.maxX()) / 2, exit.maxY(), (exit.minZ() + exit.maxZ()) / 2);
      FrontAndTop orientation = top.getZ() == box.minZ() && exit.getXSpan() == 3 ? FrontAndTop.NORTH_UP : top.getX() == box.minX() ? FrontAndTop.WEST_UP : FrontAndTop.EAST_UP;
      boolean optional = closed != null && closed.capture().placed.get(top) != CAVE_AIR;
      String pool = spec.entry() == Entry.SEALED ? PATH + "start_crossing" : !optional ? PIECES : top.equals(likely) ? PIECES_TWO_THIRDS : PIECES_HALF;
      if (top.equals(likely)) likelyFound = true;
      for (BlockPos cell : cells) template.blocks.put(cell.subtract(origin), SHELL_MARKER);
      template.jigsaw(top.subtract(origin), orientation, EMPTY, PATH + "entry", pool);
    }
    if (!likelyFound) throw new IllegalStateException("no exit at " + likely + " in " + spec.name());

    BlockPos entry = new BlockPos(1, FOOT_Y + 2, 0);
    for (int x = 0; x <= 2; x++) {
      for (int y = FOOT_Y; y <= FOOT_Y + 2; y++) {
        BlockPos cell = new BlockPos(x, y, 0).subtract(origin);
        if (spec.entry() == Entry.SEALED) template.blocks.put(cell, SHELL_MARKER);
        else template.blocks.put(cell.south(), CAVE_AIR);
        if (spec.entry() == Entry.DOOR && template.blocks.get(cell) != CAVE_AIR) throw new IllegalStateException("entry of " + spec.name() + " is not open at " + cell);
      }
    }
    if (spec.entry() != Entry.SEALED) template.jigsaw(entry.subtract(origin), FrontAndTop.SOUTH_UP, PATH + "entry", EMPTY, EMPTY);
    if (spec.entry() == Entry.DOOR) template.jigsaw(entry.north().subtract(origin), FrontAndTop.SOUTH_UP, EMPTY, PATH + "door", PATH + "door");
    return template;
  }

  private static List<BlockPos> component(Set<BlockPos> cells) {
    List<BlockPos> out = new ArrayList<>();
    ArrayDeque<BlockPos> queue = new ArrayDeque<>();
    BlockPos first = cells.iterator().next();
    cells.remove(first);
    queue.add(first);
    while (!queue.isEmpty()) {
      BlockPos pos = queue.poll();
      out.add(pos);
      for (Direction direction : Direction.values()) {
        BlockPos next = pos.relative(direction);
        if (cells.remove(next)) queue.add(next);
      }
    }
    return out;
  }

  private static Template door(int type) {
    Spec opening = new Spec("door", EMPTY, Entry.DOOR, placed(StrongholdPieces.LeftTurn::createPiece), new int[]{0}, null, null, null);
    Spec door = new Spec("door", EMPTY, Entry.DOOR, opening.factory(), new int[]{type}, null, null, null);
    Capture plain = run(opening, PLAIN_ROLL, true, true).capture();
    Capture capture = run(door, PLAIN_ROLL, true, true).capture();
    int minZ = 0;
    for (Map.Entry<BlockPos, BlockState> e : capture.placed.entrySet()) {
      BlockPos pos = e.getKey();
      if (e.getValue() == plain.placed.get(pos)) continue;
      if (pos.getX() < 0 || pos.getX() > 2 || pos.getY() < FOOT_Y || pos.getY() > FOOT_Y + 2 || pos.getZ() < -1 || pos.getZ() > 1) throw new IllegalStateException("door block " + e.getValue() + " outside the doorway at " + pos);
      minZ = Math.min(minZ, pos.getZ());
    }
    BlockPos origin = new BlockPos(0, FOOT_Y, minZ);
    Template template = new Template();
    template.size = new BlockPos(3, 3, 1 - minZ);
    for (Map.Entry<BlockPos, BlockState> e : capture.placed.entrySet()) {
      BlockPos pos = e.getKey();
      boolean doorway = pos.getX() >= 0 && pos.getX() <= 2 && pos.getY() >= FOOT_Y && pos.getY() <= FOOT_Y + 2 && pos.getZ() == 0;
      if (doorway || e.getValue() != plain.placed.get(pos)) template.blocks.put(pos.subtract(origin), e.getValue());
    }
    template.jigsaw(new BlockPos(1, FOOT_Y + 2, 0).subtract(origin), FrontAndTop.NORTH_UP, PATH + "door", EMPTY, EMPTY);
    return template;
  }

  private static boolean write(Gen gen, String id, Template template, Collection<Template> others) {
    gen.template(id, template);
    Template mirrored = template.transformed(Mirror.FRONT_BACK, Rotation.NONE);
    return !mirrored.sameAs(template) && others.stream().noneMatch(mirrored::sameAs);
  }

  private static List<String> entries(int weight, String id, String processors, boolean mirrored, Map<String, ?> options) {
    String element = Pieces.element("structure_modernizer:limited_pool_element", id, processors, options);
    if (!mirrored) return List.of(Pieces.weighted(weight, element));
    if (weight % 2 != 0) throw new IllegalStateException("weight " + weight + " of " + id + " does not split over its mirror");
    Map<String, Object> mirror = new HashMap<>(options);
    mirror.put("mirror", "front_back");
    return List.of(Pieces.weighted(weight / 2, element), Pieces.weighted(weight / 2, Pieces.element("structure_modernizer:limited_pool_element", id, processors, mirror)));
  }

  private static String processors(List<String> first, List<String> stones) {
    return Processors.list(Processors.seededRules(Stream.concat(first.stream(), stones.stream()).toList()), "{ \"processor_type\": \"structure_modernizer:post_process\", \"update_shapes\": \"#structure_modernizer:shape_check\", \"fluid_ticks\": { \"fluids\": \"#structure_modernizer:flow_check\" } }");
  }
}
