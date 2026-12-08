package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;

public final class OceanMonument {
  private static final String NS = "structure_modernizer:monument/";
  private static final String ROOM = NS + "room/";
  private static final String EMPTY = "minecraft:empty";
  private static final String SHELL_PROCESSORS = NS + "shell";
  private static final String CEILING_PROCESSORS = NS + "ceiling";
  private static final int Y = 39;
  private static final int COLUMN_DEPTH = 8;
  private static final BlockState SPONGE_BLOCK = Blocks.WET_SPONGE.defaultBlockState();
  private static final BlockPos GRID = new BlockPos(9, 0, 22);
  private static final BlockState WATER = Blocks.WATER.defaultBlockState();
  private static final BlockState GRAY = Blocks.PRISMARINE.defaultBlockState();
  private static final BlockState LIGHT = Blocks.PRISMARINE_BRICKS.defaultBlockState();
  private static final BlockState FILL_MARKER = Blocks.STRUCTURE_VOID.defaultBlockState();
  private static final Class<?> DEFINITION = monumentClass("RoomDefinition");
  private static final BlockPos ENTRY_CELL = new BlockPos(2, 0, 0);
  private static final int SEAL_CHECKS = 512;

  private static final Part BODY = new Part("body", 9, 0, 22, 48, 12, 53);
  private static final Part ROOF = new Part("roof", 9, 13, 22, 48, 23, 53);
  private static final Part FRONT_LEFT = new Part("front_left", -5, -1, -5, 28, 23, 21);
  private static final Part FRONT_RIGHT = new Part("front_right", 29, -1, -5, 62, 23, 21);
  private static final Part LEFT = new Part("left", -5, -1, 22, 8, 23, 62);
  private static final Part RIGHT = new Part("right", 49, -1, 22, 62, 23, 62);
  private static final Part BACK = new Part("back", 9, -1, 54, 48, 23, 62);
  private static final List<Part> PARTS = List.of(BODY, ROOF, FRONT_LEFT, FRONT_RIGHT, LEFT, RIGHT, BACK);

  private static final RoomType SIMPLE = new RoomType("simple", "OceanMonumentSimpleRoom", 1, 1, 1);
  private static final RoomType SPONGE = new RoomType("sponge", "OceanMonumentSimpleTopRoom", 1, 1, 1);
  private static final RoomType ENTRY = new RoomType("entry", "OceanMonumentEntryRoom", 1, 1, 1);
  private static final RoomType CORE = new RoomType("core", "OceanMonumentCoreRoom", 2, 2, 2);
  private static final RoomType DOUBLE_X = new RoomType("double_x", "OceanMonumentDoubleXRoom", 2, 1, 1);
  private static final RoomType DOUBLE_Z = new RoomType("double_z", "OceanMonumentDoubleZRoom", 1, 1, 2);
  private static final RoomType DOUBLE_Y = new RoomType("double_y", "OceanMonumentDoubleYRoom", 1, 2, 1);
  private static final RoomType DOUBLE_XY = new RoomType("double_xy", "OceanMonumentDoubleXYRoom", 2, 2, 1);
  private static final RoomType DOUBLE_YZ = new RoomType("double_yz", "OceanMonumentDoubleYZRoom", 1, 2, 2);

  private record Part(String name, int x0, int y0, int z0, int x1, int y1, int z1) {
    boolean contains(BlockPos p) {
      return p.getX() >= x0 && p.getX() <= x1 && p.getY() >= y0 && p.getY() <= y1 && p.getZ() >= z0 && p.getZ() <= z1;
    }

    BlockPos local(BlockPos p) {
      return p.offset(-x0, -y0, -z0);
    }

    BlockPos size() {
      return new BlockPos(x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1);
    }
  }

  private enum Side {
    ZN(Direction.SOUTH, Direction.NORTH),
    ZP(Direction.NORTH, Direction.SOUTH),
    XN(Direction.WEST, Direction.WEST),
    XP(Direction.EAST, Direction.EAST),
    DOWN(Direction.DOWN, Direction.DOWN),
    UP(Direction.UP, Direction.UP);

    final Direction vanilla;
    final Direction front;

    Side(Direction vanilla, Direction front) {
      this.vanilla = vanilla;
      this.front = front;
    }
  }

  private record Door(BlockPos cell, Side side) {
    String label(RoomType type) {
      String name = side.front.getSerializedName();
      return type.cells().size() == 1 ? name : "" + cell.getX() + cell.getY() + cell.getZ() + "_" + name;
    }
  }

  private record RoomType(String name, String pieceClass, int sx, int sy, int sz) {
    List<BlockPos> cells() {
      List<BlockPos> cells = new ArrayList<>();
      for (int y = 0; y < sy; y++) for (int z = 0; z < sz; z++) for (int x = 0; x < sx; x++) cells.add(new BlockPos(x, y, z));
      return cells;
    }

    List<Door> doors(Side... sides) {
      List<Door> doors = new ArrayList<>();
      for (BlockPos cell : cells()) {
        for (Side side : sides) {
          BlockPos outside = cell.relative(side.front);
          if (outside.getX() < 0 || outside.getX() >= sx || outside.getY() < 0 || outside.getY() >= sy || outside.getZ() < 0 || outside.getZ() >= sz) doors.add(new Door(cell, side));
        }
      }
      return doors;
    }

    BlockPos size() {
      return new BlockPos(sx * 8, sy * 4, sz * 8);
    }
  }

  private OceanMonument() {}

  private static Class<?> monumentClass(String name) {
    try {
      return Class.forName(OceanMonumentPieces.class.getName() + "$" + name);
    } catch (ClassNotFoundException e) {
      throw new RuntimeException(e);
    }
  }

  private static Object definition(int index) {
    try {
      Constructor<?> constructor = DEFINITION.getDeclaredConstructor(int.class);
      constructor.setAccessible(true);
      return constructor.newInstance(index);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
  }

  private static void connect(Object from, Direction direction, Object to) {
    ((Object[]) Pieces.getField(from, DEFINITION, "connections"))[direction.get3DDataValue()] = to;
    ((Object[]) Pieces.getField(to, DEFINITION, "connections"))[direction.getOpposite().get3DDataValue()] = from;
  }

  private static Template captureRoom(Gen gen, RoomType type, int design, boolean pillar, Set<Door> open) {
    Map<BlockPos, Object> definitions = new HashMap<>();
    for (BlockPos cell : type.cells()) definitions.put(cell, definition((cell.getY() + 1) * 25 + (cell.getZ() + 1) * 5 + cell.getX() + 1));
    for (BlockPos cell : type.cells()) {
      Object definition = definitions.get(cell);
      if (definitions.containsKey(cell.east())) connect(definition, Direction.EAST, definitions.get(cell.east()));
      if (definitions.containsKey(cell.south())) connect(definition, Direction.NORTH, definitions.get(cell.south()));
      if (definitions.containsKey(cell.above())) connect(definition, Direction.UP, definitions.get(cell.above()));
      else if (open.contains(new Door(cell, Side.UP))) connect(definition, Direction.UP, definition(0));
    }
    for (Door door : open) ((boolean[]) Pieces.getField(definitions.get(door.cell()), DEFINITION, "hasOpening"))[door.side().vanilla.get3DDataValue()] = true;
    CannedRandom random = new CannedRandom(0f, pillar).script(design);
    StructurePiece piece;
    try {
      Class<?> pieceClass = monumentClass(type.pieceClass());
      Object main = definitions.get(BlockPos.ZERO);
      if (type == SIMPLE) piece = (StructurePiece) pieceClass.getConstructor(Direction.class, DEFINITION, RandomSource.class).newInstance(Direction.SOUTH, main, random);
      else piece = (StructurePiece) pieceClass.getConstructor(Direction.class, DEFINITION).newInstance(Direction.SOUTH, main);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
    BoundingBox box = piece.getBoundingBox();
    Capture capture = new Capture(random);
    capture.fillWorld(box.minX() - 1, box.minY() - 1, box.minZ() - 1, box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1, WATER);
    capture.postProcess(piece);
    Template captured = Template.fromCapture(capture, gen.registries);
    Template template = new Template();
    template.size = type.size();
    captured.blocks.forEach((pos, state) -> {
      BlockPos local = pos.offset(-box.minX(), -box.minY(), -box.minZ());
      if (local.getY() < template.size.getY()) template.blocks.put(local, state);
      else if (local.getY() == template.size.getY() && state != WATER) {
        if (state != GRAY) throw new IllegalStateException(type.name() + " placed " + state + " in the ceiling at " + local);
        template.blocks.put(local, state);
      }
    });
    for (BlockPos pos : template.blocks.keySet()) if (pos.getX() < 0 || pos.getY() < 0 || pos.getZ() < 0 || pos.getX() >= template.size.getX() || pos.getZ() >= template.size.getZ()) throw new IllegalStateException(type.name() + " placed a block outside its cells at " + pos);
    return template;
  }

  private static Template diff(Template from, Template to) {
    Template out = new Template();
    out.size = from.size;
    Set<BlockPos> positions = new HashSet<>(from.blocks.keySet());
    positions.addAll(to.blocks.keySet());
    for (BlockPos pos : positions) {
      BlockState state = to.blocks.getOrDefault(pos, WATER);
      if (state != from.blocks.getOrDefault(pos, WATER)) out.blocks.put(pos, state);
    }
    return out;
  }

  private static void checkSeals(Gen gen, String room, RoomType type, int design, List<Door> doors, Template open, Map<Door, Template> seals) {
    int count = doors.size();
    List<Integer> masks = new ArrayList<>();
    if (1 << count <= SEAL_CHECKS) {
      for (int mask = 0; mask < 1 << count; mask++) masks.add(mask);
    } else {
      Random random = new Random(count);
      for (int n = 0; n < SEAL_CHECKS; n++) masks.add(random.nextInt(1 << count));
    }
    for (int mask : masks) {
      Set<Door> opened = new HashSet<>();
      Map<BlockPos, BlockState> composed = new HashMap<>(open.blocks);
      for (int n = 0; n < count; n++) {
        if ((mask & 1 << n) != 0) opened.add(doors.get(n));
        else composed.putAll(seals.get(doors.get(n)).blocks);
      }
      Template expected = captureRoom(gen, type, design, false, opened);
      Set<BlockPos> positions = new HashSet<>(composed.keySet());
      positions.addAll(expected.blocks.keySet());
      for (BlockPos pos : positions) if (composed.getOrDefault(pos, WATER) != expected.blocks.getOrDefault(pos, WATER)) throw new IllegalStateException("closed door templates of " + room + " do not match the room with " + opened + " open at " + pos);
    }
  }

  private static void template(Gen gen, String id, String processors, Template template) {
    gen.template(id, template);
    pool(gen, id, processors, id);
  }

  private static void ceiling(Gen gen, String id, Template template) {
    for (Map.Entry<BlockPos, BlockState> block : template.blocks.entrySet()) if (block.getKey().getY() != template.size.getY() || block.getValue() != GRAY) throw new IllegalStateException(id + " has " + block.getValue() + " outside the ceiling at " + block.getKey());
    template.size = template.size.above();
    template(gen, id, CEILING_PROCESSORS, template);
  }

  private static String cellJson(BlockPos cell) {
    return "[" + cell.getX() + ", " + cell.getY() + ", " + cell.getZ() + "]";
  }

  private static String linkJson(int x, int y, int z, Direction side) {
    return "{ \"cell\": [" + x + ", " + y + ", " + z + "], \"side\": \"" + side.getSerializedName() + "\" }";
  }

  private static String variant(Gen gen, String room, RoomType type, int design, List<Door> doors, Consumer<Template> decorate, String extras) {
    Template open = captureRoom(gen, type, design, false, new HashSet<>(doors));
    Map<Door, Template> seals = new LinkedHashMap<>();
    for (Door door : doors) {
      Set<Door> others = new HashSet<>(doors);
      others.remove(door);
      Template seal = diff(open, captureRoom(gen, type, design, false, others));
      if (seal.blocks.isEmpty()) throw new IllegalStateException("closing " + door + " of " + room + " changes nothing");
      seals.put(door, seal);
    }
    checkSeals(gen, room, type, design, doors, open, seals);
    if (decorate != null) decorate.accept(open);
    String base = ROOM + room + (doors.isEmpty() ? "" : "/open");
    List<String> extraJson = new ArrayList<>();
    Template roof = new Template();
    roof.size = open.size;
    open.blocks.entrySet().removeIf(block -> {
      if (block.getKey().getY() < open.size.getY()) return false;
      roof.blocks.put(block.getKey(), block.getValue());
      return true;
    });
    if (!roof.blocks.isEmpty()) {
      String id = ROOM + room + "/ceiling";
      ceiling(gen, id, roof);
      extraJson.add("{ \"pool\": \"" + id + "\" }");
    }
    if (extras != null) extraJson.add(extras);
    template(gen, base, EMPTY, open);
    List<String> doorJson = new ArrayList<>();
    seals.forEach((door, seal) -> {
      String id = ROOM + room + "/closed_" + door.label(type);
      if (door.side() == Side.UP) ceiling(gen, id, seal);
      else template(gen, id, EMPTY, seal);
      doorJson.add("{ \"cell\": " + cellJson(door.cell()) + ", \"side\": \"" + door.side().front.getSerializedName() + "\", \"closed\": \"" + id + "\" }");
    });
    return "{ \"pool\": \"" + base + "\", \"sides\": [" + String.join(", ", doorJson) + "]" + (extraJson.isEmpty() ? "" : ", \"extras\": [" + String.join(", ", extraJson) + "]") + " }";
  }

  private static String fitter(RoomType type, String conditions, String variants) {
    return "{ \"size\": [" + type.sx() + ", " + type.sy() + ", " + type.sz() + "], " + conditions + "\"variants\": [" + variants + "] }";
  }

  private static String doubleRoom(Gen gen, RoomType type, String open) {
    return fitter(type, "\"open\": [" + open + "], ", variant(gen, type.name(), type, 0, type.doors(Side.ZN, Side.ZP, Side.XN, Side.XP, Side.DOWN, Side.UP), null, null));
  }

  private static Template pillar(Gen gen, int design) {
    Set<Door> open = Set.of(new Door(BlockPos.ZERO, Side.ZN), new Door(BlockPos.ZERO, Side.ZP));
    Template pillar = diff(captureRoom(gen, SIMPLE, design, false, open), captureRoom(gen, SIMPLE, design, true, open));
    if (pillar.blocks.isEmpty() || pillar.blocks.containsValue(WATER)) throw new IllegalStateException("simple room design " + design + " has no clean centre pillar");
    return pillar;
  }

  private static Map<BlockPos, BlockState> local(Template world) {
    Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    world.blocks.forEach((pos, state) -> {
      if (!state.isAir()) blocks.put(pos.below(Y), state);
    });
    return blocks;
  }

  private static Template shell(Gen gen, int groundY) {
    CannedRandom random = new CannedRandom(0f, false);
    OceanMonumentPieces.MonumentBuilding building = new OceanMonumentPieces.MonumentBuilding(random, 0, 0, Direction.SOUTH);
    ((List<?>) Pieces.getField(building, OceanMonumentPieces.MonumentBuilding.class, "childPieces")).clear();
    return Template.fromCapture(Capture.run(building, random, groundY), gen.registries);
  }

  private static Map<BlockPos, BlockState> fixedPiece(Gen gen, StructurePiece piece, BlockPos elder) {
    CannedRandom random = new CannedRandom(0f, false);
    Capture capture = new Capture(random);
    BoundingBox all = Pieces.WORLD_BB;
    List<BoundingBox> around = List.of(
      new BoundingBox(all.minX(), all.minY(), all.minZ(), elder.getX() - 1, all.maxY(), all.maxZ()),
      new BoundingBox(elder.getX() + 1, all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ()),
      new BoundingBox(elder.getX(), all.minY(), all.minZ(), elder.getX(), all.maxY(), elder.getZ() - 1),
      new BoundingBox(elder.getX(), all.minY(), elder.getZ() + 1, elder.getX(), all.maxY(), all.maxZ()),
      new BoundingBox(elder.getX(), all.minY(), elder.getZ(), elder.getX(), elder.getY() - 1, elder.getZ()),
      new BoundingBox(elder.getX(), elder.getY() + 1, elder.getZ(), elder.getX(), all.maxY(), elder.getZ())
    );
    for (BoundingBox box : around) capture.postProcess(piece, box);
    return local(Template.fromCapture(capture, gen.registries));
  }

  private static Template cut(Map<BlockPos, BlockState> blocks, Part part, List<BlockPos> elders) {
    Template template = new Template();
    template.size = part.size();
    blocks.forEach((pos, state) -> {
      if (part.contains(pos)) template.blocks.put(part.local(pos), state);
    });
    for (BlockPos elder : elders) if (part.contains(elder)) template.entities.add(Pieces.mob(part.local(elder), "minecraft:elder_guardian", false));
    return template;
  }

  private static void join(Template from, Part fromPart, Template to, Part toPart, BlockPos pos, Direction direction, String name, String pool) {
    from.jigsaw(fromPart.local(pos), FrontAndTop.fromFrontAndTop(direction, direction.getAxis().isVertical() ? Direction.SOUTH : Direction.UP), EMPTY, NS + name, pool);
    enter(to, toPart, pos, direction, name);
  }

  private static void enter(Template to, Part toPart, BlockPos pos, Direction direction, String name) {
    to.jigsaw(toPart.local(pos.relative(direction)), FrontAndTop.fromFrontAndTop(direction.getOpposite(), direction.getAxis().isVertical() ? Direction.SOUTH : Direction.UP), NS + name, EMPTY, EMPTY);
  }

  private static void pool(Gen gen, String id, String processors, String... templates) {
    gen.json("worldgen/template_pool", id, Pieces.pool(Arrays.stream(templates).map(template -> Pieces.single(template, processors)).toArray(String[]::new)));
  }

  public static void generate(Gen gen) {
    Map<BlockPos, BlockState> building = local(Pieces.markFillColumns(shell(gen, Y), shell(gen, Y - COLUMN_DEPTH), LIGHT, FILL_MARKER));

    Set<BlockState> ceilingKeeps = new LinkedHashSet<>();
    for (int y = 4; y <= 12; y += 4) {
      for (int x = 0; x < 40; x++) {
        for (int z = 0; z < 32; z++) {
          BlockState state = building.get(GRID.offset(x, y, z));
          if (state == null || state == WATER || state == GRAY) continue;
          if (state != state.getBlock().defaultBlockState()) throw new IllegalStateException("non-default ceiling state " + state + " at " + GRID.offset(x, y, z));
          ceilingKeeps.add(state);
        }
      }
    }
    List<String> ceilingRules = new ArrayList<>();
    for (BlockState state : ceilingKeeps) ceilingRules.add(Processors.rule(Processors.ALWAYS_TRUE, Processors.blockMatch(state.getBlock()), state));
    gen.json("worldgen/processor_list", CEILING_PROCESSORS, Processors.list(Processors.rules(ceilingRules)));

    OceanMonumentPieces.OceanMonumentPenthouse penthouse = new OceanMonumentPieces.OceanMonumentPenthouse(Direction.SOUTH, new BoundingBox(22, Y + 13, 22, 35, Y + 17, 35));
    BlockPos penthouseElder = Pieces.worldPos(penthouse, 6, 1, 6);
    building.putAll(fixedPiece(gen, penthouse, penthouseElder));
    List<BlockPos> elders = new ArrayList<>(List.of(penthouseElder.below(Y)));

    for (BlockPos pos : building.keySet()) if (PARTS.stream().filter(part -> part.contains(pos)).count() != 1) throw new IllegalStateException("monument block outside its parts at " + pos);
    for (int cx = 0; cx < 5; cx++) {
      for (int cz = 0; cz < 4; cz++) {
        if (cx == ENTRY_CELL.getX() && cz == ENTRY_CELL.getZ()) continue;
        for (int x = 0; x < 8; x++) {
          for (int z = 0; z < 8; z++) {
            BlockPos pos = GRID.offset(cx * 8 + x, 0, cz * 8 + z);
            if (building.get(pos) != GRAY) throw new IllegalStateException("ground floor under room cell " + cx + ", " + cz + " is " + building.get(pos) + " at " + pos);
          }
        }
      }
    }

    Template body = cut(building, BODY, elders);
    Template roof = cut(building, ROOF, elders);
    Template back = cut(building, BACK, elders);

    List<Template> frontLeft = new ArrayList<>();
    List<Template> frontRight = new ArrayList<>();
    List<Template> lefts = new ArrayList<>();
    List<Template> rights = new ArrayList<>();
    for (int design = 0; design < 2; design++) {
      BlockPos elder = design == 0 ? new BlockPos(11, 2, 16) : new BlockPos(11, 5, 13);
      for (int wing = 0; wing < 2; wing++) {
        int x = wing == 0 ? 1 : 34;
        OceanMonumentPieces.OceanMonumentWingRoom room = new OceanMonumentPieces.OceanMonumentWingRoom(Direction.SOUTH, new BoundingBox(x, Y + 1, 1, x + 22, Y + 8, 21), design);
        BlockPos worldElder = Pieces.worldPos(room, elder.getX(), elder.getY(), elder.getZ());
        Part part = wing == 0 ? FRONT_LEFT : FRONT_RIGHT;
        Map<BlockPos, BlockState> wingBlocks = fixedPiece(gen, room, worldElder);
        Part side = wing == 0 ? LEFT : RIGHT;
        Map<BlockPos, BlockState> withBehind = new LinkedHashMap<>(building);
        wingBlocks.forEach((pos, state) -> {
          if (side.contains(pos)) withBehind.put(pos, state);
        });
        (wing == 0 ? lefts : rights).add(cut(withBehind, side, elders));
        wingBlocks.keySet().removeIf(pos -> pos.getZ() > part.z1());
        Map<BlockPos, BlockState> withWing = new LinkedHashMap<>(building);
        withWing.putAll(wingBlocks);
        for (BlockPos pos : withWing.keySet()) {
          if (!building.containsKey(pos)) throw new IllegalStateException("wing block outside the monument at " + pos);
          if (withWing.get(pos) != building.get(pos) && !part.contains(pos)) throw new IllegalStateException("wing block outside its part at " + pos);
        }
        Template front = cut(withWing, part, List.of(worldElder.below(Y)));
        BlockPos wingDoor = part.local(new BlockPos(wing == 0 ? 12 : 44, 5, 21));
        if (front.blocks.get(wingDoor) != WATER) throw new IllegalStateException("wing blocks the door at " + wingDoor);
        (wing == 0 ? frontLeft : frontRight).add(front);
      }
    }

    body.jigsaw(BODY.local(new BlockPos(29, 0, 29)), FrontAndTop.UP_SOUTH, NS + "center", EMPTY, EMPTY);
    join(body, BODY, roof, ROOF, new BlockPos(22, 12, 22), Direction.UP, "roof", NS + "roof");
    join(body, BODY, back, BACK, new BlockPos(30, 0, 53), Direction.SOUTH, "back", NS + "back");
    join(body, BODY, frontLeft.get(0), FRONT_LEFT, new BlockPos(20, 0, 22), Direction.NORTH, "front_left", NS + "front_left");
    enter(frontLeft.get(1), FRONT_LEFT, new BlockPos(20, 0, 22), Direction.NORTH, "front_left");
    for (int design = 0; design < 2; design++) {
      join(frontLeft.get(design), FRONT_LEFT, frontRight.get(1 - design), FRONT_RIGHT, new BlockPos(28, 0, 10), Direction.EAST, "front_right", NS + "front_right_" + (1 - design));
      join(frontLeft.get(design), FRONT_LEFT, lefts.get(design), LEFT, new BlockPos(0, 0, 21), Direction.SOUTH, "left", NS + "left_" + design);
      join(frontRight.get(design), FRONT_RIGHT, rights.get(design), RIGHT, new BlockPos(57, 0, 21), Direction.SOUTH, "right", NS + "right_" + design);
    }

    template(gen, NS + "body", SHELL_PROCESSORS, body);
    template(gen, NS + "roof", SHELL_PROCESSORS, roof);
    template(gen, NS + "back", SHELL_PROCESSORS, back);
    for (int design = 0; design < 2; design++) {
      gen.template(NS + "front_left_" + design, frontLeft.get(design));
      template(gen, NS + "front_right_" + design, SHELL_PROCESSORS, frontRight.get(design));
      template(gen, NS + "left_" + design, SHELL_PROCESSORS, lefts.get(design));
      template(gen, NS + "right_" + design, SHELL_PROCESSORS, rights.get(design));
    }
    pool(gen, NS + "front_left", SHELL_PROCESSORS, NS + "front_left_0", NS + "front_left_1");

    String entry = variant(gen, "entry", ENTRY, 0, ENTRY.doors(Side.ZP, Side.XN, Side.XP), null, null);
    String core = variant(gen, "core", CORE, 0, List.of(), null, null);

    Template pillar = pillar(gen, 1);
    if (!pillar.sameAs(pillar(gen, 2))) throw new IllegalStateException("simple room designs 2 and 3 have different centre pillars");
    template(gen, ROOM + "simple_pillar", EMPTY, pillar);
    String pillarExtra = "{ \"pool\": \"" + ROOM + "simple_pillar\", \"chance\": 0.5, \"closed\": [" + linkJson(0, 0, 0, Direction.UP) + ", " + linkJson(0, 0, 0, Direction.DOWN) + "], \"min_openings\": 2 }";
    List<String> simples = new ArrayList<>();
    for (int design = 0; design < 3; design++) simples.add(variant(gen, "simple_" + (design + 1), SIMPLE, design, SIMPLE.doors(Side.ZN, Side.ZP, Side.XN, Side.XP, Side.DOWN, Side.UP), null, design == 0 ? null : pillarExtra));

    String sponge = variant(gen, "sponge", SPONGE, 0, SPONGE.doors(Side.ZN, Side.DOWN, Side.UP), template -> {
      if (template.blocks.containsValue(SPONGE_BLOCK)) throw new IllegalStateException("sponge room already has sponges");
      for (int x = 1; x <= 6; x++) {
        for (int z = 1; z <= 6; z++) {
          BlockPos top = new BlockPos(x, 3, z);
          for (BlockPos pos : List.of(top, top.below())) if (template.blocks.containsKey(pos) && template.blocks.get(pos) != WATER) throw new IllegalStateException("sponge column blocked at " + pos);
          template.blocks.put(top.below(), WATER);
          template.blocks.put(top, SPONGE_BLOCK);
          template.jigsaw(top, FrontAndTop.DOWN_SOUTH, EMPTY, NS + "sponge_column", NS + "sponge_column");
        }
      }
    }, null);
    List<String> spongeColumns = new ArrayList<>();
    for (int sponges = 0; sponges <= 2; sponges++) {
      Template column = new Template();
      column.size = new BlockPos(1, 2, 1);
      column.blocks.put(BlockPos.ZERO, sponges == 2 ? SPONGE_BLOCK : WATER);
      column.blocks.put(BlockPos.ZERO.above(), sponges == 0 ? WATER : SPONGE_BLOCK);
      column.jigsaw(BlockPos.ZERO, FrontAndTop.UP_SOUTH, NS + "sponge_column", EMPTY, EMPTY);
      gen.template(NS + "sponge_column_" + sponges, column);
      spongeColumns.add(Pieces.weighted(sponges == 0 ? 4 : sponges == 1 ? 6 : 2, Pieces.single(NS + "sponge_column_" + sponges, EMPTY)));
    }
    gen.json("worldgen/template_pool", NS + "sponge_column", Pieces.pool(EMPTY, spongeColumns));

    List<String> fitters = List.of(
      doubleRoom(gen, DOUBLE_XY, linkJson(0, 0, 0, Direction.EAST) + ", " + linkJson(0, 0, 0, Direction.UP) + ", " + linkJson(1, 0, 0, Direction.UP)),
      doubleRoom(gen, DOUBLE_YZ, linkJson(0, 0, 0, Direction.SOUTH) + ", " + linkJson(0, 0, 0, Direction.UP) + ", " + linkJson(0, 0, 1, Direction.UP)),
      doubleRoom(gen, DOUBLE_Z, linkJson(0, 0, 0, Direction.SOUTH)),
      doubleRoom(gen, DOUBLE_X, linkJson(0, 0, 0, Direction.EAST)),
      doubleRoom(gen, DOUBLE_Y, linkJson(0, 0, 0, Direction.UP)),
      fitter(SPONGE, "\"closed\": [" + linkJson(0, 0, 0, Direction.WEST) + ", " + linkJson(0, 0, 0, Direction.EAST) + ", " + linkJson(0, 0, 0, Direction.NORTH) + ", " + linkJson(0, 0, 0, Direction.SOUTH) + ", " + linkJson(0, 0, 0, Direction.UP) + "], ", sponge),
      fitter(SIMPLE, "", String.join(", ", simples))
    );

    List<String> keepIce = new ArrayList<>();
    for (Block ice : List.of(Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE)) keepIce.add(Processors.rule(Processors.blockMatch(Blocks.WATER), Processors.blockMatch(ice), ice.defaultBlockState()));
    gen.json("worldgen/processor_list", SHELL_PROCESSORS, Processors.list(Processors.rules(keepIce), Pieces.fillColumnProcessor(FILL_MARKER, LIGHT)));

    gen.json("worldgen/structure", "minecraft:monument", """
      {
        "type": "structure_modernizer:room_grid",
        "biomes": "#minecraft:has_structure/ocean_monument",
        "spawn_overrides": {
          "axolotls": { "bounding_box": "full", "spawns": [] },
          "monster": {
            "bounding_box": "full",
            "spawns": [%s]
          },
          "underground_water_creature": { "bounding_box": "full", "spawns": [] }
        },
        "step": "surface_structures",
        "start_pool": "%sbody",
        "start_jigsaw_name": "%scenter",
        "size": 20,
        "start_height": { "absolute": %d },
        "max_distance_from_center": 80,
        "use_expansion_hack": false,
        "liquid_settings": "ignore_waterlogging",
        "surrounding_biomes": { "biomes": "#minecraft:required_ocean_monument_surrounding", "radius": 29, "chunk_offset": { "x": 9, "z": 9 } },
        "biome_check_heightmap": "OCEAN_FLOOR_WG",
        "piece_bounds": [%d, 0, %d, %d, 22, %d],
        "piece_bounds_chunk_offset": { "x": -29, "z": -29 },
        "grid": { "size": [5, 3, 4], "cell_size": [8, 4, 8], "offset": %s },
        "jigsaws": { "size": 1, "max_distance": 1 },
        "layout": [
          { "type": "fill", "cell": "room", "from": [0, 0, 0], "to": [4, 1, 3] },
          { "type": "fill", "cell": "room", "from": [1, 2, 0], "to": [3, 2, 1] },
          { "type": "fixed_room", "size": [1, 1, 1], "position": { "from": %s }, "variants": [%s] },
          { "type": "fixed_room", "size": [2, 2, 2], "position": { "from": [0, 0, 2], "to": [3, 0, 2] }, "variants": [%s] },
          {
            "type": "rooms",
            "carve": { "source": %s, "exits": [%s, %s, %s], "closes": 2, "attempts": 5 },
            "fitters": [%s]
          }
        ],
        "pieces": [{ "rules": [{ "room": true }] }]
      }
      """.formatted(Pieces.spawn("minecraft:guardian", 2, 4, 1), NS, NS, Y + 1, -BODY.x0(), -BODY.z0(), 57 - BODY.x0(), 57 - BODY.z0(), cellJson(BODY.local(GRID)), cellJson(ENTRY_CELL), entry, core, cellJson(ENTRY_CELL), linkJson(2, 2, 0, Direction.UP), linkJson(0, 1, 0, Direction.NORTH), linkJson(4, 1, 0, Direction.NORTH), String.join(", ", fitters)));
  }
}
