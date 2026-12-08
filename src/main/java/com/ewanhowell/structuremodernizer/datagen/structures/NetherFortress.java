package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces;

public final class NetherFortress {
  private static final String PREFIX = "structure_modernizer:fortress/";
  private static final String ENTRY = PREFIX + "entry";
  private static final String EMPTY = "minecraft:empty";
  private static final String START_ANCHOR = PREFIX + "start";
  private static final BlockState FILL = Blocks.NETHER_BRICKS.defaultBlockState();
  private static final BlockState MARKER = Blocks.RED_NETHER_BRICKS.defaultBlockState();
  private static final BlockState OPEN_MARKER = Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
  private static final int FOOT_Y = 64;
  private static final int COLUMN_DEPTH = 3;
  private static final int END_VARIANTS = 16;
  private static final int CASTLE_EIGHTHS_OF_BALCONY_EXITS = 7;
  private static final double CHEST_CHANCE = 1.0 / 3.0;
  private static final StructurePiecesBuilder NO_PIECES = new StructurePiecesBuilder();

  private enum Side { FORWARD, LEFT, RIGHT }

  private enum Table { BRIDGE, CASTLE, BALCONY_EXIT }

  private record Exit(Side side, int a, int b, Table table) {}

  private record Kind(String name, Table table, int weight, int max, boolean allowInRow, String processors, boolean bothChiralities, Function<Direction, StructurePiece> factory, Function<Direction, List<Exit>> exits) {}

  private record Run(Template template, BoundingBox box) {}

  private static final CannedRandom RANDOM = new CannedRandom(0.5f, false);

  private static final List<Kind> KINDS = List.of(
    new Kind("bridge_straight", Table.BRIDGE, 30, 0, true, "pillars", true, d -> NetherFortressPieces.BridgeStraight.createPiece(NO_PIECES, RANDOM, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 1, 3, Table.BRIDGE))),
    new Kind("bridge_crossing", Table.BRIDGE, 10, 4, false, "pillars", true, d -> NetherFortressPieces.BridgeCrossing.createPiece(NO_PIECES, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 8, 3, Table.BRIDGE), new Exit(Side.LEFT, 3, 8, Table.BRIDGE), new Exit(Side.RIGHT, 3, 8, Table.BRIDGE))),
    new Kind("room_crossing", Table.BRIDGE, 10, 4, false, "pillars", true, d -> NetherFortressPieces.RoomCrossing.createPiece(NO_PIECES, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 2, 0, Table.BRIDGE), new Exit(Side.LEFT, 0, 2, Table.BRIDGE), new Exit(Side.RIGHT, 0, 2, Table.BRIDGE))),
    new Kind("stairs_room", Table.BRIDGE, 10, 3, false, "pillars", true, d -> NetherFortressPieces.StairsRoom.createPiece(NO_PIECES, 0, FOOT_Y, 0, 1, d), d -> List.of(new Exit(Side.RIGHT, 6, 2, Table.BRIDGE))),
    new Kind("monster_throne", Table.BRIDGE, 5, 2, false, "pillars", true, d -> NetherFortressPieces.MonsterThrone.createPiece(NO_PIECES, 0, FOOT_Y, 0, 1, d), d -> List.of()),
    new Kind("castle_entrance", Table.BRIDGE, 5, 1, false, "pillars_and_lava", true, d -> NetherFortressPieces.CastleEntrance.createPiece(NO_PIECES, RANDOM, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 5, 3, Table.CASTLE))),
    new Kind("castle_corridor", Table.CASTLE, 25, 0, true, "pillars", true, d -> NetherFortressPieces.CastleSmallCorridorPiece.createPiece(NO_PIECES, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 1, 0, Table.CASTLE))),
    new Kind("castle_crossing", Table.CASTLE, 15, 5, false, "pillars", true, d -> NetherFortressPieces.CastleSmallCorridorCrossingPiece.createPiece(NO_PIECES, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 1, 0, Table.CASTLE), new Exit(Side.LEFT, 0, 1, Table.CASTLE), new Exit(Side.RIGHT, 0, 1, Table.CASTLE))),
    new Kind("castle_right_turn", Table.CASTLE, 5, 10, false, "pillars_and_chest", false, d -> NetherFortressPieces.CastleSmallCorridorRightTurnPiece.createPiece(NO_PIECES, RANDOM, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.RIGHT, 0, 1, Table.CASTLE))),
    new Kind("castle_left_turn", Table.CASTLE, 5, 10, false, "pillars_and_chest", false, d -> NetherFortressPieces.CastleSmallCorridorLeftTurnPiece.createPiece(NO_PIECES, RANDOM, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.LEFT, 0, 1, Table.CASTLE))),
    new Kind("castle_stairs", Table.CASTLE, 10, 3, true, "pillars", true, d -> NetherFortressPieces.CastleCorridorStairsPiece.createPiece(NO_PIECES, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 1, 0, Table.CASTLE))),
    new Kind("castle_balcony", Table.CASTLE, 7, 2, false, "pillars", true, d -> NetherFortressPieces.CastleCorridorTBalconyPiece.createPiece(NO_PIECES, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.LEFT, 0, d == Direction.NORTH ? 5 : 1, Table.BALCONY_EXIT), new Exit(Side.RIGHT, 0, d == Direction.NORTH ? 5 : 1, Table.BALCONY_EXIT))),
    new Kind("castle_stalk_room", Table.CASTLE, 5, 2, false, "pillars", true, d -> NetherFortressPieces.CastleStalkRoom.createPiece(NO_PIECES, 0, FOOT_Y, 0, d, 1), d -> List.of(new Exit(Side.FORWARD, 5, 3, Table.CASTLE), new Exit(Side.FORWARD, 5, 11, Table.CASTLE)))
  );

  private NetherFortress() {}

  public static void generate(Gen gen) {
    Set<Kind> mirrored = new HashSet<>();
    for (Kind kind : KINDS) {
      Template normal = capture(gen, kind, Direction.NORTH, true);
      gen.template(PREFIX + kind.name(), normal);
      if (!kind.bothChiralities()) continue;
      Template mirror = capture(gen, kind, Direction.SOUTH, true);
      if (mirror.sameAs(normal)) continue;
      if (!normal.transformed(Mirror.FRONT_BACK, Rotation.NONE).sameAs(mirror)) throw new IllegalStateException(kind.name() + " south capture is not a front_back mirror of north");
      mirrored.add(kind);
    }

    Template start = capture(gen, KINDS.stream().filter(k -> k.name().equals("bridge_crossing")).findFirst().orElseThrow(), Direction.NORTH, false);
    BlockPos centre = new BlockPos(start.size.getX() / 2, start.originY + 3, start.size.getZ() / 2);
    if (start.blocks.get(centre) != FILL) throw new IllegalStateException("start anchor would replace " + start.blocks.get(centre));
    start.jigsaw(centre, FrontAndTop.DOWN_SOUTH, START_ANCHOR, EMPTY, EMPTY);
    gen.template(PREFIX + "start", start);

    List<String> ends = new ArrayList<>();
    for (int i = 0; i < END_VARIANTS; i++) {
      String id = PREFIX + "end_" + i;
      gen.template(id, captureEnd(gen, i));
      ends.add(Pieces.single(id, EMPTY));
    }
    gen.json("worldgen/template_pool", PREFIX + "end", Pieces.pool(ends.toArray(String[]::new)));
    gen.json("worldgen/template_pool", PREFIX + "start", Pieces.pool(Pieces.single(PREFIX + "start", PREFIX + "pillars")));

    for (Table table : Table.values()) gen.json("worldgen/template_pool", poolId(table), pool(table, mirrored));

    String fillColumn = fillColumn(MARKER, "\"cap\": " + Pieces.stateJson(FILL) + ", ") + ", " + fillColumn(OPEN_MARKER, "") + ", " + Processors.MARK_SHAPES;
    gen.json("worldgen/processor_list", PREFIX + "pillars", Processors.list(fillColumn));
    gen.json("worldgen/processor_list", PREFIX + "pillars_and_chest", Processors.list(Processors.rules(Processors.rule(Processors.randomBlockMatch(Blocks.CHEST, 1 - CHEST_CHANCE), Blocks.AIR.defaultBlockState(), "{ \"type\": \"minecraft:clear\" }")), fillColumn));
    gen.json("worldgen/processor_list", PREFIX + "pillars_and_lava", Processors.list("{ \"processor_type\": \"structure_modernizer:post_process\", \"fluid_ticks\": { \"fluids\": \"#structure_modernizer:flow_check\" } }", fillColumn));

    gen.json("worldgen/structure", "minecraft:fortress", """
      {
        "type": "structure_modernizer:limited_jigsaw",
        "biomes": "#minecraft:has_structure/nether_fortress",
        "spawn_overrides": {
          "monster": {
            "bounding_box": "piece",
            "spawns": [%s]
          }
        },
        "step": "underground_decoration",
        "start_pool": "%sstart",
        "start_jigsaw_name": "%s",
        "chunk_offset": { "x": 11, "z": 11 },
        "size": 30,
        "start_height": { "absolute": %d },
        "max_distance_from_center": 144,
        "vertical_placement": { "type": "inside_heights", "min": 48, "max": 70 },
        "uniform_random_expansion_order": true,
        "attempts_per_exit": 5,
        "misfit_continues_down_pool": true,
        "shuffled_fallback": true,
        "max_exit_distance": 112,
        "liquid_settings": "ignore_waterlogging"
      }
      """.formatted(String.join(", ", Pieces.spawn("minecraft:blaze", 2, 3, 10), Pieces.spawn("minecraft:zombified_piglin", 4, 4, 5), Pieces.spawn("minecraft:wither_skeleton", 5, 5, 8), Pieces.spawn("minecraft:skeleton", 5, 5, 2), Pieces.spawn("minecraft:magma_cube", 4, 4, 3)), PREFIX, START_ANCHOR, FOOT_Y));
  }

  private static String fillColumn(BlockState marker, String cap) {
    return """
      {
        "processor_type": "structure_modernizer:fill_column",
        "replaceable": "#structure_modernizer:column_replaceable",
        "blocks": %s,
        "pillar": %s,
        %s"start_below": true
      }
      """.formatted(Pieces.block(marker), Pieces.stateJson(FILL), cap);
  }

  private static String poolId(Table table) {
    return PREFIX + table.name().toLowerCase();
  }

  private static String pool(Table table, Set<Kind> mirrored) {
    List<String> entries = new ArrayList<>();
    for (Kind kind : KINDS) {
      if (table != Table.BALCONY_EXIT && kind.table() != table) continue;
      int weight = kind.weight() * 2;
      Map<String, Object> options = new HashMap<>();
      if (table == Table.BALCONY_EXIT) options.put("list", Map.of("name", kind.table().name().toLowerCase(), "weight", kind.table() == Table.CASTLE ? CASTLE_EIGHTHS_OF_BALCONY_EXITS : 8 - CASTLE_EIGHTHS_OF_BALCONY_EXITS));
      if (!mirrored.contains(kind)) entries.add(entry(kind, weight, options));
      else {
        options.put("rotations", List.of("none", "clockwise_90"));
        entries.add(entry(kind, weight / 2, options));
        options.put("mirror", "front_back");
        options.put("rotations", List.of("180", "counterclockwise_90"));
        entries.add(entry(kind, weight / 2, options));
      }
    }
    return Pieces.pool(PREFIX + "end", entries);
  }

  private static String entry(Kind kind, int weight, Map<String, Object> options) {
    Map<String, Integer> limits = new HashMap<>();
    for (Kind other : KINDS) if (other.max() > 0 && (other == kind || kind.max() == 0 && other.table() == kind.table())) limits.put(other.name(), other.max());
    if (kind.max() > 0) options.put("group", kind.name());
    options.put("allow_in_row", kind.allowInRow());
    options.put("available_while_below", limits);
    return Pieces.weighted(weight, Pieces.element("structure_modernizer:limited_pool_element", PREFIX + kind.name(), PREFIX + kind.processors(), options));
  }

  private static Template capture(Gen gen, Kind kind, Direction direction, boolean withEntry) {
    Run shallow = run(gen, kind, direction, 0);
    Run deep = run(gen, kind, direction, COLUMN_DEPTH);
    Template template = shallow.template();
    BoundingBox box = shallow.box();
    if (template.blocks.containsValue(MARKER) || template.blocks.containsValue(OPEN_MARKER)) throw new IllegalStateException("fill marker already used by " + kind.name());
    for (Map.Entry<BlockPos, BlockState> e : deep.template().blocks.entrySet()) {
      BlockPos pos = e.getKey();
      if (template.blocks.containsKey(pos)) continue;
      if (e.getValue() != FILL || pos.getY() >= box.minY()) throw new IllegalStateException("unexpected block " + e.getValue() + " at " + pos + " in " + kind.name());
      if (pos.getY() != box.minY() - 1) continue;
      BlockState above = template.blocks.get(pos.above());
      if (above != null && above != FILL) throw new IllegalStateException("fill column in " + kind.name() + " at " + pos + " hangs from " + above);
      template.blocks.put(pos.above(), above == null ? OPEN_MARKER : MARKER);
    }

    if (withEntry) jigsaw(template, new BlockPos(1, FOOT_Y, 0), direction.getOpposite(), ENTRY, EMPTY, EMPTY);
    for (Exit exit : kind.exits().apply(direction)) {
      String pool = poolId(exit.table());
      switch (exit.side()) {
        case FORWARD -> jigsaw(template, new BlockPos(box.minX() + exit.a() + 1, box.minY() + exit.b(), direction == Direction.NORTH ? box.minZ() : box.maxZ()), direction, EMPTY, ENTRY, pool);
        case LEFT -> jigsaw(template, new BlockPos(box.minX(), box.minY() + exit.a(), box.minZ() + exit.b() + 1), Direction.WEST, EMPTY, ENTRY, pool);
        case RIGHT -> jigsaw(template, new BlockPos(box.maxX(), box.minY() + exit.a(), box.minZ() + exit.b() + 1), Direction.EAST, EMPTY, ENTRY, pool);
      }
    }
    Template out = template.inBox(box);
    return direction == Direction.NORTH ? out : out.transformed(Mirror.NONE, Rotation.CLOCKWISE_180);
  }

  private static Run run(Gen gen, Kind kind, Direction direction, int columnDepth) {
    StructurePiece piece = kind.factory().apply(direction);
    return new Run(Template.fromCapture(Capture.run(piece, RANDOM, piece.getBoundingBox().minY() - columnDepth), gen.registries), piece.getBoundingBox());
  }

  private static Template captureEnd(Gen gen, int seed) {
    StructurePiece piece = NetherFortressPieces.BridgeEndFiller.createPiece(NO_PIECES, RandomSource.create(seed), 0, FOOT_Y, 0, Direction.NORTH, 1);
    Template template = Template.fromCapture(Capture.run(piece, RANDOM, Capture.NO_GROUND), gen.registries);
    jigsaw(template, new BlockPos(1, FOOT_Y, 0), Direction.SOUTH, ENTRY, EMPTY, EMPTY);
    return template.inBox(piece.getBoundingBox());
  }

  private static void jigsaw(Template template, BlockPos pos, Direction facing, String name, String target, String pool) {
    template.blocks.putIfAbsent(pos, Blocks.STRUCTURE_VOID.defaultBlockState());
    if (!template.blocks.get(pos).getProperties().isEmpty()) throw new IllegalStateException("jigsaw at " + pos + " would replace " + template.blocks.get(pos));
    template.jigsaw(pos, FrontAndTop.fromFrontAndTop(facing, Direction.UP), name, target, pool);
  }
}
