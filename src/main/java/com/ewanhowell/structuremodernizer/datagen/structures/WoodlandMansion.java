package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class WoodlandMansion {
  private static final String VANILLA = "minecraft:woodland_mansion/";
  private static final String MODERN = "structure_modernizer:woodland_mansion/";
  private static final String FOUNDATION = MODERN + "foundation";
  private static final String EMPTY = "minecraft:empty";
  private static final String LOOT_TABLE = "minecraft:chests/woodland_mansion";
  private static final BlockState FILL_MARKER = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
  private static final BlockState FILL = Blocks.COBBLESTONE.defaultBlockState();
  private static final Map<String, Direction> CHESTS = Map.of("ChestWest", Direction.WEST, "ChestEast", Direction.EAST, "ChestSouth", Direction.SOUTH, "ChestNorth", Direction.NORTH);
  private static final Map<String, String> MOBS = Map.of("Mage", "minecraft:evoker", "Warrior", "minecraft:vindicator");
  private static final String ALLAYS = "Group of Allays";
  private static final String ALLAY_CAGE = MODERN + "allay_cage";
  private static final String ALLAY_GROUP = MODERN + "allays";
  private static final int MAX_ALLAYS = 3;
  private static final String TURNS = """
    "turn_attempts": 8, "turn_one_in": { "east": 2 }""";
  private static final int CELL = 8;
  private static final int[] LAYER_Y = {-1, 8, 19};
  private static final int ENTRANCE_FLOORS = 2;
  private static final int ROOF_Y = 8;
  private static final int FLAT_OFFSET = 3;
  private static final String BUILDING = types("corridor", "room", "hall", "stairs", "landing");
  private static final String OUTSIDE = types("empty", "blocked");
  private static final String CARPETED = types("corridor", "hall", "landing");
  private static final String INNER = types("room", "stairs", "landing");
  private static final String CORRIDOR = types("corridor");
  private static final String LANDING = types("landing");

  private final Gen gen;
  private final Map<String, String> written = new HashMap<>();

  private WoodlandMansion(Gen gen) {
    this.gen = gen;
  }

  public static void generate(Gen gen) {
    new WoodlandMansion(gen).run();
  }

  private void run() {
    gen.json("worldgen/processor_list", FOUNDATION, Processors.list(Pieces.fillColumnProcessor(FILL_MARKER, FILL), Processors.UPDATE_SHAPES));

    List<String> allayGroups = new ArrayList<>();
    for (int count = 1; count <= MAX_ALLAYS; count++) {
      Template group = new Template();
      group.size = new BlockPos(1, 1, 1);
      group.blocks.put(BlockPos.ZERO, Blocks.STRUCTURE_VOID.defaultBlockState());
      group.jigsaw(BlockPos.ZERO, FrontAndTop.DOWN_SOUTH, ALLAY_GROUP, ALLAY_CAGE, EMPTY);
      for (int i = 0; i < count; i++) group.entities.add(Pieces.mob(BlockPos.ZERO.below(), "minecraft:allay", true));
      gen.template(ALLAY_GROUP + "_" + count, group);
      allayGroups.add(Pieces.single(ALLAY_GROUP + "_" + count, EMPTY));
    }
    gen.json("worldgen/template_pool", ALLAY_CAGE, Pieces.pool(allayGroups.toArray(String[]::new)));

    pool("entrance", true, "entrance");
    pool("carpet_north", false, "carpet_north");
    pool("carpet_east", false, "carpet_east");
    pool("roof/flat", false, "roof");
    pool("roof/front", false, "roof_front");
    pool("roof/corner", false, "roof_corner");
    pool("roof/inner_corner", false, "roof_inner_corner");
    pool("roof/small_wall", false, "small_wall");
    pool("roof/small_wall_corner", false, "small_wall_corner");

    pool("ground_floor/wall", true, "wall_flat");
    pool("ground_floor/wall_corner", true, "wall_corner");
    pool("ground_floor/corridor", true, "corridor_floor");
    pool("ground_floor/interior_wall", true, "indoors_wall_1");
    pool("ground_floor/interior_door", true, "indoors_door_1");
    pool("ground_floor/carpet_south", true, "carpet_south_1");
    pool("ground_floor/carpet_west", true, "carpet_west_1");
    pool("ground_floor/rooms/1x1", true, numbered("1x1_a", 5));
    pool("ground_floor/rooms/1x1_secret", true, numbered("1x1_as", 4));
    pool("ground_floor/rooms/1x2_side_entrance", true, numbered("1x2_a", 9));
    pool("ground_floor/rooms/1x2_front_entrance", true, numbered("1x2_b", 5));
    pool("ground_floor/rooms/1x2_secret", true, numbered("1x2_s", 2));
    pool("ground_floor/rooms/2x2", true, numbered("2x2_a", 4));
    pool("ground_floor/rooms/2x2_secret", true, "2x2_s1");

    pool("upper_floors/wall", false, "wall_window");
    pool("upper_floors/wall_corner", false, "wall_corner");
    pool("upper_floors/corridor", false, "corridor_floor");
    pool("upper_floors/interior_wall", false, "indoors_wall_2");
    pool("upper_floors/interior_door", false, "indoors_door_2");
    pool("upper_floors/carpet_south", false, "carpet_south_2");
    pool("upper_floors/carpet_west", false, "carpet_west_2");
    //? if >=1.21.10 {
    pool("upper_floors/rooms/1x1", false, numbered("1x1_b", 5));
    //?} else
    /*pool("upper_floors/rooms/1x1", false, numbered("1x1_b", 4));*/
    pool("upper_floors/rooms/1x1_secret", false, numbered("1x1_as", 4));
    pool("upper_floors/rooms/1x2_side_entrance", false, numbered("1x2_c", 4));
    pool("upper_floors/rooms/1x2_side_entrance_stairs", false, "1x2_c_stairs");
    pool("upper_floors/rooms/1x2_front_entrance", false, numbered("1x2_d", 5));
    pool("upper_floors/rooms/1x2_front_entrance_stairs", false, "1x2_d_stairs");
    pool("upper_floors/rooms/1x2_secret", false, "1x2_se1");
    pool("upper_floors/rooms/2x2", false, numbered("2x2_b", 5));
    pool("upper_floors/rooms/2x2_secret", false, "2x2_s1");

    gen.json("worldgen/structure", "minecraft:mansion", """
      {
        "type": "structure_modernizer:room_grid",
        "biomes": "#minecraft:has_structure/woodland_mansion",
        "spawn_overrides": {},
        "step": "surface_structures",
        "chunk_offset": { "x": 7, "z": 7 },
        "footprint": { "size_x": 5, "size_z": 5, "min_height": 60 },
        "jigsaws": { "size": 1, "max_distance": 16 },
        "grid": { "size": [11, %d, 11], "cell_size": [%d, %d, %d], "offset": [-64, 0, -32], "layer_y": %s },
        "layout": [%s],
        "pieces": [%s]
      }
      """.formatted(LAYER_Y.length, CELL, CELL, CELL, Arrays.toString(LAYER_Y), String.join(", ", layout()), String.join(", ", pieces())));
  }

  private static String types(String... types) {
    return "[" + Arrays.stream(types).map(type -> "\"" + type + "\"").collect(Collectors.joining(", ")) + "]";
  }

  private static String vec(int x, int y, int z) {
    return "[" + x + ", " + y + ", " + z + "]";
  }

  private static String folder(int layer) {
    return MODERN + (layer == 0 ? "ground_floor/" : "upper_floors/");
  }

  private static String fill(String cell, int x0, int z0, int x1, int z1) {
    return "{ \"type\": \"fill\", \"cell\": \"" + cell + "\", \"from\": " + vec(x0, 0, z0) + ", \"to\": " + vec(x1, 0, z1) + " }";
  }

  private static String walk(int x, int z, int depth) {
    return "{ \"type\": \"corridor_walk\", \"start\": " + vec(x, 0, z) + ", \"direction\": \"west\", \"depth\": " + depth + ", " + TURNS + " }";
  }

  private static String fillEnclosed(int layer) {
    return "{ \"type\": \"fill_enclosed\", \"layer\": " + layer + ", \"neighbors\": 3, \"corner_neighbors\": 2, \"corner_max_diagonals\": 1 }";
  }

  private static List<String> layout() {
    return List.of(
      fill("hall", 7, 4, 8, 5),
      fill("room", 6, 4, 6, 5),
      fill("blocked", 9, 2, 10, 7),
      fill("corridor", 8, 2, 8, 3),
      fill("corridor", 8, 6, 8, 7),
      fill("corridor", 6, 3, 6, 3),
      fill("corridor", 6, 6, 6, 6),
      fill("blocked", 0, 0, 10, 1),
      fill("blocked", 0, 9, 10, 10),
      walk(7, 2, 6),
      walk(7, 7, 6),
      walk(5, 3, 3),
      walk(5, 6, 3),
      fillEnclosed(0),
      rooms(0, false),
      "{ \"type\": \"copy_layer_below\", \"layer\": 1 }",
      rooms(1, true),
      "{ \"type\": \"clip_to_layer_below\", \"layer\": 2 }",
      "{ \"type\": \"stairwell\", \"layer\": 2, \"sizes\": [[2, 1, 1], [1, 1, 2]], \"depth\": 4, " + TURNS + " }",
      fillEnclosed(2),
      rooms(2, false)
    );
  }

  private static String rooms(int layer, boolean stairs) {
    String rooms = folder(layer) + "rooms/";
    List<String> long2 = new ArrayList<>(roomVariants(rooms, 2, 1, stairs, true));
    long2.addAll(roomVariants(rooms, 1, 2, stairs, true));
    return "{ \"type\": \"rooms\", \"layer\": " + layer + ", \"door\": { \"to\": [\"corridor\"] }, \"fitters\": ["
      + "{ \"size\": [2, 1, 2], \"extend\": [\"south_east\", \"south_west\", \"north_west\"], \"variants\": [" + String.join(", ", roomVariants(rooms, 2, 2, false, false)) + "] }, "
      + "{ \"size\": [2, 1, 1], \"extend\": [\"south_east\", \"south_west\", \"north_west\", \"north_east\"], \"turns\": true, \"variants\": [" + String.join(", ", long2) + "] }, "
      + "{ \"size\": [1, 1, 1], \"variants\": [" + String.join(", ", roomVariants(rooms, 1, 1, false, false)) + "] }"
      + "] }";
  }

  private static boolean inRoom(int x, int z, int sizeX, int sizeZ) {
    return x >= 0 && z >= 0 && x < sizeX && z < sizeZ;
  }

  private static List<String> roomVariants(String rooms, int sizeX, int sizeZ, boolean stairs, boolean withSize) {
    int width = Math.min(sizeX, sizeZ);
    int length = Math.max(sizeX, sizeZ);
    String size = withSize ? "\"size\": " + vec(sizeX, 1, sizeZ) + ", " : "";
    List<String> variants = new ArrayList<>();
    variants.add(roomVariant(size + "\"door\": \"none\"", rooms + roomPool(width, length, "none", false), width, length, sizeX > sizeZ ? Rotation.CLOCKWISE_90 : Rotation.NONE, Mirror.NONE));
    for (int z = 0; z < sizeZ; z++) {
      for (int x = 0; x < sizeX; x++) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
          if (inRoom(x + side.getStepX(), z + side.getStepZ(), sizeX, sizeZ)) continue;
          boolean alongX = side.getAxis() == Direction.Axis.X;
          String door = (alongX ? sizeZ : sizeX) >= (alongX ? sizeX : sizeZ) ? "side" : "front";
          Direction left = side.getCounterClockWise();
          boolean mirrored = inRoom(x + left.getStepX(), z + left.getStepZ(), sizeX, sizeZ);
          boolean square = width == length;
          Rotation turn;
          Mirror mirror = Mirror.NONE;
          if (door.equals("side")) {
            turn = switch (side) {
              case SOUTH -> Rotation.CLOCKWISE_90;
              case WEST -> mirrored ? Rotation.NONE : Rotation.CLOCKWISE_180;
              case NORTH -> mirrored && !square ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90;
              default -> Rotation.NONE;
            };
            if (mirrored) mirror = side == Direction.WEST || (side == Direction.NORTH && !square) ? Mirror.FRONT_BACK : Mirror.LEFT_RIGHT;
          } else {
            turn = switch (side) {
              case WEST -> Rotation.CLOCKWISE_90;
              case NORTH -> Rotation.CLOCKWISE_180;
              case EAST -> Rotation.COUNTERCLOCKWISE_90;
              default -> Rotation.NONE;
            };
            if (mirrored) mirror = Mirror.FRONT_BACK;
          }
          String when = size + "\"door\": { \"cell\": " + vec(x, 0, z) + ", \"side\": \"" + side.getSerializedName() + "\" }";
          if (stairs) {
            variants.add(roomVariant(when + ", \"stairs\": false", rooms + roomPool(width, length, door, false), width, length, turn, mirror));
            variants.add(roomVariant(when + ", \"stairs\": true", rooms + roomPool(width, length, door, true), width, length, turn, mirror));
          } else {
            variants.add(roomVariant(when, rooms + roomPool(width, length, door, false), width, length, turn, mirror));
          }
        }
      }
    }
    return variants;
  }

  private static String roomPool(int width, int length, String door, boolean stairs) {
    String name = width + "x" + length;
    if (door.equals("none")) return name + "_secret";
    if (width == length) return name;
    return name + "_" + door + "_entrance" + (stairs ? "_stairs" : "");
  }

  private static String roomVariant(String when, String pool, int width, int length, Rotation turn, Mirror mirror) {
    BlockPos offset = StructureTemplate.getZeroPositionWithTransform(BlockPos.ZERO, mirror, turn, width * CELL - 1, length * CELL - 1);
    return "{ \"when\": { " + when + " }, \"pool\": \"" + pool + "\"" + transform(offset.getX(), offset.getY(), offset.getZ(), turn, mirror) + " }";
  }

  private static String transform(int x, int y, int z, Rotation rotation, Mirror mirror) {
    String out = x == 0 && y == 0 && z == 0 ? "" : ", \"offset\": " + vec(x, y, z);
    if (rotation != Rotation.NONE) out += ", \"rotation\": \"" + rotation.getSerializedName() + "\"";
    if (mirror != Mirror.NONE) out += ", \"mirror\": \"" + mirror.getSerializedName() + "\"";
    return out;
  }

  private static String cell(int x, int y, int z) {
    return x == 0 && y == 0 && z == 0 ? "" : "\"cell\": " + vec(x, y, z) + ", ";
  }

  private static String is(int x, int y, int z, String types) {
    return "{ " + cell(x, y, z) + "\"is\": " + types + " }";
  }

  private static String isNot(int x, int y, int z, String types) {
    return "{ " + cell(x, y, z) + "\"is\": " + types + ", \"invert\": true }";
  }

  private static String otherRoom(int x, int y, int z) {
    return "{ " + cell(x, y, z) + "\"same_room\": false }";
  }

  private static String door(Direction side, boolean invert) {
    return "{ \"door\": \"" + side.getSerializedName() + "\"" + (invert ? ", \"invert\": true" : "") + " }";
  }

  private static String within(int x0, int y0, int z0, int x1, int y1, int z1, boolean invert) {
    return "{ \"within\": { \"from\": " + vec(x0, y0, z0) + ", \"to\": " + vec(x1, y1, z1) + " }" + (invert ? ", \"invert\": true" : "") + " }";
  }

  private static String rule(String pool, int x, int y, int z, Rotation rotation, String... when) {
    return "{ \"pool\": \"" + pool + "\"" + transform(x, y, z, rotation, Mirror.NONE) + ", \"when\": [" + String.join(", ", when) + "] }";
  }

  private static String pass(int layer, List<String> rules) {
    return "{ \"layer\": " + layer + ", \"rules\": [" + String.join(", ", rules) + "] }";
  }

  private static List<String> pieces() {
    List<String> passes = new ArrayList<>();
    passes.add(pass(0, List.of(rule(MODERN + "entrance", -9, 0, 0, Rotation.NONE, within(8, 0, 4, 8, 0, 4, false)))));
    for (int layer = 0; layer < LAYER_Y.length; layer++) passes.addAll(walls(layer));
    for (int layer = 1; layer < LAYER_Y.length; layer++) passes.addAll(roof(layer));
    for (int layer = 0; layer < LAYER_Y.length; layer++) {
      passes.add(pass(layer, corridors(layer)));
      passes.add(pass(layer, interior(layer)));
    }
    return passes;
  }

  private static List<String> walls(int layer) {
    String wall = folder(layer) + "wall";
    String corner = folder(layer) + "wall_corner";
    List<String> first = new ArrayList<>();
    List<String> second = new ArrayList<>();
    edge(first, second, layer, wall, Direction.EAST, false, 7, 0, Rotation.NONE);
    edge(first, second, layer, wall, Direction.SOUTH, false, 6, 7, Rotation.CLOCKWISE_90);
    edge(first, second, layer, wall, Direction.WEST, false, -1, 6, Rotation.CLOCKWISE_180);
    edge(first, second, layer, wall, Direction.NORTH, false, 0, -1, Rotation.COUNTERCLOCKWISE_90);
    edge(first, second, layer, corner, Direction.EAST, true, 0, 7, Rotation.NONE);
    edge(first, second, layer, corner, Direction.SOUTH, true, -1, 0, Rotation.CLOCKWISE_90);
    edge(first, second, layer, corner, Direction.WEST, true, 6, -1, Rotation.CLOCKWISE_180);
    edge(first, second, layer, corner, Direction.NORTH, true, 7, 6, Rotation.COUNTERCLOCKWISE_90);
    return List.of(pass(layer, first), pass(layer, second));
  }

  private static void edge(List<String> first, List<String> second, int layer, String pool, Direction face, boolean corner, int x, int z, Rotation rotation) {
    Direction side = face.getCounterClockWise();
    Direction next = face.getClockWise();
    List<String> when = new ArrayList<>(List.of(is(0, 0, 0, BUILDING), is(face.getStepX(), 0, face.getStepZ(), OUTSIDE)));
    if (corner) when.add(is(next.getStepX(), 0, next.getStepZ(), OUTSIDE));
    else if (face == Direction.EAST && layer < ENTRANCE_FLOORS) when.add(within(8, layer, 4, 8, layer, 5, true));
    String sideOutside = is(side.getStepX(), 0, side.getStepZ(), OUTSIDE);
    String sideBuilding = is(side.getStepX(), 0, side.getStepZ(), BUILDING);
    String diagonalOutside = is(face.getStepX() + side.getStepX(), 0, face.getStepZ() + side.getStepZ(), OUTSIDE);
    String diagonalBuilding = is(face.getStepX() + side.getStepX(), 0, face.getStepZ() + side.getStepZ(), BUILDING);
    first.add(rule(pool, x, 0, z, rotation, with(when, sideOutside)));
    first.add(rule(pool, x, 0, z, rotation, with(when, sideBuilding, diagonalOutside)));
    second.add(rule(pool, x, 0, z, rotation, with(when, sideBuilding, diagonalBuilding)));
  }

  private static String[] with(List<String> when, String... more) {
    List<String> out = new ArrayList<>(when);
    out.addAll(List.of(more));
    return out.toArray(String[]::new);
  }

  private static List<String> roof(int layer) {
    String flat = MODERN + "roof/flat";
    String front = MODERN + "roof/front";
    String corner = MODERN + "roof/corner";
    String innerCorner = MODERN + "roof/inner_corner";
    String smallWall = MODERN + "roof/small_wall";
    String smallWallCorner = MODERN + "roof/small_wall_corner";
    String self = is(0, 0, 0, BUILDING);
    String open = is(0, 1, 0, OUTSIDE);
    String covered = is(0, 1, 0, BUILDING);
    String east = is(1, 0, 0, OUTSIDE);
    String south = is(0, 0, 1, OUTSIDE);
    String west = is(-1, 0, 0, OUTSIDE);
    String north = is(0, 0, -1, OUTSIDE);
    int y = ROOF_Y;
    return List.of(
      pass(layer, List.of(
        rule(flat, 0, y + FLAT_OFFSET, 0, Rotation.NONE, self, open),
        rule(front, 6, y, 0, Rotation.NONE, self, open, east),
        rule(front, 0, y, 7, Rotation.CLOCKWISE_180, self, open, west),
        rule(front, -1, y, 0, Rotation.COUNTERCLOCKWISE_90, self, open, north),
        rule(front, 6, y, 6, Rotation.CLOCKWISE_90, self, open, south)
      )),
      pass(layer, List.of(
        rule(smallWall, 7, y, 0, Rotation.NONE, self, covered, east),
        rule(smallWall, -1, y, 6, Rotation.CLOCKWISE_180, self, covered, west),
        rule(smallWall, 0, y, -1, Rotation.COUNTERCLOCKWISE_90, self, covered, north),
        rule(smallWall, 6, y, 7, Rotation.CLOCKWISE_90, self, covered, south),
        rule(smallWallCorner, 7, y, -2, Rotation.NONE, self, covered, east, north),
        rule(smallWallCorner, 8, y, 7, Rotation.CLOCKWISE_90, self, covered, east, south),
        rule(smallWallCorner, -2, y, -1, Rotation.COUNTERCLOCKWISE_90, self, covered, west, north),
        rule(smallWallCorner, -1, y, 8, Rotation.CLOCKWISE_180, self, covered, west, south)
      )),
      pass(layer, List.of(
        rule(corner, 6, y, 6, Rotation.NONE, self, open, east, south),
        rule(innerCorner, 6, y, 5, Rotation.NONE, self, open, east, is(0, 0, 1, BUILDING), is(1, 0, 1, BUILDING)),
        rule(corner, 6, y, 0, Rotation.COUNTERCLOCKWISE_90, self, open, east, north),
        rule(innerCorner, 9, y, -2, Rotation.CLOCKWISE_90, self, open, east, is(0, 0, -1, BUILDING), is(1, 0, -1, BUILDING)),
        rule(corner, 0, y, 6, Rotation.CLOCKWISE_90, self, open, west, south),
        rule(innerCorner, -3, y, 8, Rotation.COUNTERCLOCKWISE_90, self, open, west, is(0, 0, 1, BUILDING), is(-1, 0, 1, BUILDING)),
        rule(corner, 0, y, 0, Rotation.CLOCKWISE_180, self, open, west, north),
        rule(innerCorner, 0, y, 1, Rotation.CLOCKWISE_180, self, open, west, is(0, 0, -1, BUILDING), is(-1, 0, -1, BUILDING))
      ))
    );
  }

  private static List<String> corridors(int layer) {
    String folder = folder(layer);
    int carpetY = layer == 0 ? 2 : 1;
    String corridor = is(0, 0, 0, CORRIDOR);
    return List.of(
      rule(folder + "corridor", 0, 0, 0, Rotation.NONE, corridor),
      rule(MODERN + "carpet_north", 1, carpetY, 0, Rotation.NONE, corridor, is(0, 0, -1, CARPETED)),
      rule(MODERN + "carpet_east", 5, carpetY, 1, Rotation.NONE, corridor, is(1, 0, 0, CARPETED)),
      rule(folder + "carpet_south", -1, 0, 5, Rotation.NONE, corridor, is(0, 0, 1, CARPETED)),
      rule(folder + "carpet_west", -1, 0, -1, Rotation.NONE, corridor, is(-1, 0, 0, CARPETED))
    );
  }

  private static List<String> interior(int layer) {
    String door = folder(layer) + "interior_door";
    String wall = folder(layer) + "interior_wall";
    String inner = is(0, 0, 0, INNER);
    String notLanding = isNot(0, 0, 0, LANDING);
    String west = is(-1, 0, 0, BUILDING);
    String westRoom = otherRoom(-1, 0, 0);
    String east = is(1, 0, 0, CORRIDOR);
    String south = is(0, 0, 1, BUILDING);
    String southRoom = otherRoom(0, 0, 1);
    String north = is(0, 0, -1, CORRIDOR);
    return List.of(
      rule(door, -1, 0, 0, Rotation.NONE, inner, west, westRoom, door(Direction.WEST, false)),
      rule(wall, -1, 0, 0, Rotation.NONE, inner, west, westRoom, door(Direction.WEST, true)),
      rule(door, 7, 0, 0, Rotation.NONE, inner, east, notLanding, door(Direction.EAST, false)),
      rule(wall, 7, 0, 0, Rotation.NONE, inner, east, notLanding, door(Direction.EAST, true)),
      rule(door, 6, 0, 7, Rotation.CLOCKWISE_90, inner, south, southRoom, door(Direction.SOUTH, false)),
      rule(wall, 6, 0, 7, Rotation.CLOCKWISE_90, inner, south, southRoom, door(Direction.SOUTH, true)),
      rule(door, 6, 0, -1, Rotation.CLOCKWISE_90, inner, north, notLanding, door(Direction.NORTH, false)),
      rule(wall, 6, 0, -1, Rotation.CLOCKWISE_90, inner, north, notLanding, door(Direction.NORTH, true)),
      "{ \"room\": true }"
    );
  }

  private static String[] numbered(String prefix, int count) {
    return IntStream.rangeClosed(1, count).mapToObj(i -> prefix + i).toArray(String[]::new);
  }

  private void pool(String name, boolean ground, String... templates) {
    gen.json("worldgen/template_pool", MODERN + name, Pieces.pool(Arrays.stream(templates).map(template -> Pieces.single(template(template, ground), ground ? FOUNDATION : Processors.UPDATE_SHAPES_LIST)).toArray(String[]::new)));
  }

  private String template(String name, boolean ground) {
    return written.computeIfAbsent((ground ? "ground_floor/" : "") + name, key -> {
      Template template = gen.vanillaTemplate(VANILLA + name);
      if (template.blocks.containsValue(FILL_MARKER)) throw new IllegalStateException("fill marker " + FILL_MARKER + " already used by " + name);
      if (!template.entities.isEmpty()) throw new IllegalStateException("unexpected entities in " + name);
      boolean changed = resolveMarkers(template, name);
      if (!changed && !ground) return VANILLA + name;
      gen.template(MODERN + key, ground ? withFoundation(template) : template);
      return MODERN + key;
    });
  }

  private static boolean resolveMarkers(Template template, String name) {
    Map<BlockPos, String> markers = template.dataMarkers();
    for (Map.Entry<BlockPos, String> entry : markers.entrySet()) {
      BlockPos pos = entry.getKey();
      String marker = entry.getValue();
      template.blockNbt.remove(pos);
      if (CHESTS.containsKey(marker)) {
        template.blocks.put(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, CHESTS.get(marker)));
        template.blockNbt.put(pos, Pieces.chest(LOOT_TABLE));
        continue;
      }
      template.blocks.put(pos, Blocks.AIR.defaultBlockState());
      if (MOBS.containsKey(marker)) template.entities.add(Pieces.mob(pos, MOBS.get(marker), true));
      else if (marker.equals(ALLAYS)) template.jigsaw(pos, FrontAndTop.UP_SOUTH, ALLAY_CAGE, ALLAY_GROUP, ALLAY_CAGE);
      else throw new IllegalStateException("unknown data marker " + marker + " in " + name);
    }
    return !markers.isEmpty();
  }

  private static Template withFoundation(Template template) {
    Template out = new Template();
    template.blocks.forEach((pos, state) -> {
      if (pos.getY() == 0 && !state.isAir()) out.blocks.put(pos, FILL_MARKER);
    });
    template.blocks.forEach((pos, state) -> out.blocks.put(pos.above(), state));
    template.blockNbt.forEach((pos, tag) -> out.blockNbt.put(pos.above(), tag));
    for (Template.EntityInfo entity : template.entities) out.entities.add(new Template.EntityInfo(entity.pos().add(0, 1, 0), entity.nbt()));
    out.size = template.size.above();
    return out;
  }
}
