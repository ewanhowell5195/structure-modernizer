package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;

public final class Mineshaft {
  private static final BlockState CAVE_AIR = Blocks.CAVE_AIR.defaultBlockState();
  private static final BlockState COBWEB = Blocks.COBWEB.defaultBlockState();
  private static final BlockState RAIL = Blocks.RAIL.defaultBlockState();
  private static final BlockState RAIL_ACROSS = RAIL.setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
  private static final BlockState TORCH = Blocks.WALL_TORCH.defaultBlockState();
  private static final BlockState CEILING = Compat.stainedGlass(DyeColor.WHITE).defaultBlockState();
  private static final BlockState FLOOR = Compat.stainedGlass(DyeColor.BROWN).defaultBlockState();
  private static final BlockState PILLAR = Compat.stainedGlass(DyeColor.BLACK).defaultBlockState();
  private static final BlockState BEAM = Compat.stainedGlass(DyeColor.ORANGE).defaultBlockState();
  private static final BlockState BEAM_OPEN = Compat.stainedGlass(DyeColor.GREEN).defaultBlockState();
  private static final BlockState BEAM_UNCUT = Compat.stainedGlass(DyeColor.LIGHT_BLUE).defaultBlockState();
  private static final BlockState WEB_NEAR = Compat.stainedGlass(DyeColor.LIGHT_GRAY).defaultBlockState();
  private static final BlockState WEB_FAR = Compat.stainedGlass(DyeColor.GRAY).defaultBlockState();
  private static final BlockState TRACK = Compat.stainedGlass(DyeColor.CYAN).defaultBlockState();
  private static final BlockState TRACK_OPEN = Compat.stainedGlass(DyeColor.BLUE).defaultBlockState();
  private static final BlockState CHEST = Compat.stainedGlass(DyeColor.YELLOW).defaultBlockState();
  private static final BlockState CHEST_OPEN = Compat.stainedGlass(DyeColor.PINK).defaultBlockState();
  private static final BlockState CHEST_ACROSS = Compat.stainedGlass(DyeColor.LIME).defaultBlockState();
  private static final List<BlockState> SPAWNERS = List.of(Compat.stainedGlass(DyeColor.RED).defaultBlockState(), Compat.stainedGlass(DyeColor.MAGENTA).defaultBlockState(), Compat.stainedGlass(DyeColor.PURPLE).defaultBlockState());
  //? if >=1.21.10 {
  private static final String CHAIN = "minecraft:iron_chain";
  //?} else
  /*private static final String CHAIN = "minecraft:chain";*/
  private static final String LEVEL = "structure_modernizer:mineshaft/level";
  private static final String OFFSET = "structure_modernizer:mineshaft/offset";
  private static final String NONE = "minecraft:empty";
  private static final int SOLID = 100000;
  private static final int CAVE_FLOOR = -5;
  private static final int ROOM_SIZES = 6;
  private static final int ROOM_STEPS = 200000;
  private static final List<Direction> ROOM_WALLS = List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
  private static final int MAX_SECTIONS = 4;
  private static final List<String> ENDS = List.of("straight", "left", "right");

  private final Gen gen;
  private final MineshaftStructure.Type type;
  private final String ns;
  private final BlockState planks;
  private final BlockState fence;
  private final BlockState log;

  private Mineshaft(Gen gen, MineshaftStructure.Type type) {
    this.gen = gen;
    this.type = type;
    this.ns = "structure_modernizer:" + (type == MineshaftStructure.Type.MESA ? "mineshaft_mesa" : "mineshaft");
    this.planks = type.getPlanksState();
    this.fence = type.getFenceState();
    this.log = type.getWoodState();
  }

  public static void generate(Gen gen) {
    for (MineshaftStructure.Type type : MineshaftStructure.Type.values()) new Mineshaft(gen, type).run();
  }

  private void run() {
    List<String> rooms = new ArrayList<>();
    List<RoomPlan> plans = roomPlans();
    for (int i = 0; i < plans.size(); i++) {
      gen.template(ns + "/room_" + i, room(plans.get(i)));
      rooms.add(Pieces.weighted(1, Pieces.single(ns + "/room_" + i, ns + "/carve")));
    }

    Set<String> spawnerData = new HashSet<>();
    List<String> pieces = new ArrayList<>();
    int total = 0;
    for (int sections = 1; sections <= MAX_SECTIONS; sections++) {
      for (int end = 0; end < ENDS.size(); end++) {
        gen.template(ns + "/corridor_" + sections + "_" + ENDS.get(end), corridor(sections, end, false, spawnerData));
        gen.template(ns + "/corridor_" + sections + "_" + ENDS.get(end) + "_flush", corridor(sections, end, true, spawnerData));
        if (sections == 1) continue;
        int weight = end == 0 ? 14 : 7;
        total += weight;
        String group = "corridor_" + sections + "_" + ENDS.get(end);
        pieces.add(Pieces.weighted(weight, corridorElement(sections, end, group, false, false)));
        pieces.add(Pieces.weighted(1, corridorElement(sections, end, group, true, true)));
        for (int shorter = sections - 1; shorter >= 1; shorter--) {
          pieces.add(Pieces.weighted(1, corridorElement(shorter, end, group, true, false)));
          pieces.add(Pieces.weighted(1, corridorElement(shorter, end, group, true, true)));
        }
      }
    }
    gen.template(ns + "/stairs", stairs());
    pieces.add(Pieces.weighted(12, Pieces.single(ns + "/stairs", ns + "/carve")));
    for (String height : List.of("", "_tall")) {
      gen.template(ns + "/crossing" + height, crossing(!height.isEmpty(), false));
      gen.template(ns + "/crossing" + height + "_sides_first", crossing(!height.isEmpty(), true));
      pieces.add(Pieces.weighted(height.isEmpty() ? 18 : 6, crossingElement(height, false)));
      pieces.add(Pieces.weighted(1, crossingElement(height, true)));
    }
    total += 12 + 18 + 6;

    gen.json("worldgen/template_pool", ns + "/rooms", Pieces.pool(NONE, rooms));
    gen.json("worldgen/template_pool", ns + "/pieces", Pieces.pool(NONE, pieces));
    gen.json("worldgen/template_pool", ns + "/side_pieces", Pieces.pool(NONE, withEmpty(pieces, total * 3 / 4, 2)));
    gen.json("worldgen/template_pool", ns + "/upper_pieces", Pieces.pool(NONE, withEmpty(pieces, total, 1)));

    gen.json("tags/block", ns + "/supports", "{ \"values\": [%s, %s, %s, \"%s\"] }".formatted(Pieces.block(planks), Pieces.block(fence), Pieces.block(log), CHAIN));
    if (spawnerData.size() != 1) throw new IllegalStateException("spider corridor spawners differ: " + spawnerData);
    processors(spawnerData.iterator().next());
    structure();
  }

  private String corridorElement(int sections, int end, String group, boolean afterMisfit, boolean flush) {
    Map<String, Object> options = Pieces.options("group", group, "rotations", flush ? List.of("180", "clockwise_90") : List.of("none", "counterclockwise_90"));
    if (afterMisfit) options.put("only_after_group_misfit", true);
    return Pieces.element("structure_modernizer:limited_pool_element", ns + "/corridor_" + sections + "_" + ENDS.get(end) + (flush ? "_flush" : ""), ns + "/corridor", options);
  }

  private String crossingElement(String height, boolean sidesFirst) {
    Map<String, Object> options = Pieces.options("group", "crossing" + height, "rotations", sidesFirst ? List.of("clockwise_90", "counterclockwise_90") : List.of("none", "180"));
    if (sidesFirst) options.put("only_after_group_misfit", true);
    return Pieces.element("structure_modernizer:limited_pool_element", ns + "/crossing" + height + (sidesFirst ? "_sides_first" : ""), ns + "/crossing", options);
  }

  private static Capture capture(CannedRandom random, int groundY) {
    Capture capture = new Capture(random) {
      @Override
      public WorldGenLevel level() {
        WorldGenLevel inner = super.level();
        InvocationHandler handler = Proxy.getInvocationHandler(inner);
        Holder<Object> biome = Compat.directHolder(new Object());
        return (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[]{ WorldGenLevel.class }, (proxy, method, args) -> method.getName().equals("getBiome") ? biome : handler.invoke(inner, method, args));
      }
    };
    capture.groundY = groundY;
    capture.heightmapY = 1000;
    return capture;
  }

  private static Capture capture(StructurePiece piece, CannedRandom random, int groundY) {
    Capture capture = capture(random, groundY);
    capture.postProcess(piece);
    return capture;
  }

  private static CannedRandom canned(float value) {
    CannedRandom random = new CannedRandom(value, true);
    random.intVal = 1;
    return random;
  }

  private MineshaftPieces.MineShaftCorridor corridorPiece(CannedRandom random, int sections) {
    return new MineshaftPieces.MineShaftCorridor(1, random, new BoundingBox(0, 0, 0, 2, 2, sections * 5 - 1), Direction.SOUTH, type);
  }

  private Capture corridorRun(int sections, float value, int groundY, String flag, int... script) {
    CannedRandom random = canned(value);
    MineshaftPieces.MineShaftCorridor piece = corridorPiece(random, sections);
    if (flag != null) Pieces.setField(piece, MineshaftPieces.MineShaftCorridor.class, flag, true);
    random.script(script);
    return capture(piece, random, groundY);
  }

  private static Set<BlockPos> cells(Map<BlockPos, BlockState> blocks, Block block) {
    return blocks.entrySet().stream().filter(e -> e.getValue().is(block)).map(Map.Entry::getKey).collect(Collectors.toSet());
  }

  private static int[] script(int sections, int index) {
    return IntStream.range(0, sections * 3).map(i -> (index < 0 ? i % 3 == 0 : i == index) ? 0 : 1).toArray();
  }

  private Template corridor(int sections, int end, boolean flush, Set<String> spawnerData) {
    int length = sections * 5;
    Map<BlockPos, BlockState> full = corridorRun(sections, 0f, SOLID, null).placed;
    Set<BlockPos> nearWebs = cells(corridorRun(sections, 0.07f, SOLID, null).placed, Blocks.COBWEB);
    Map<BlockPos, BlockState> bare = corridorRun(sections, 0.9f, SOLID, null).placed;
    Set<BlockPos> brokenPlanks = cells(corridorRun(sections, 0.9f, SOLID, null, script(sections, -1)).placed, planks.getBlock());
    Map<BlockPos, BlockState> cave = corridorRun(sections, 0.9f, CAVE_FLOOR, null).placed;

    Template template = new Template();
    full.forEach((pos, state) -> {
      if (state.is(Blocks.COBWEB)) state = nearWebs.contains(pos) ? WEB_NEAR : WEB_FAR;
      else if (state.is(planks.getBlock()) && !brokenPlanks.contains(pos)) state = BEAM;
      else if (state == CAVE_AIR && !bare.containsKey(pos)) state = CEILING;
      template.blocks.put(pos, state);
    });
    for (BlockPos pos : cells(cave, planks.getBlock())) template.blocks.put(pos, cave.containsKey(pos.below()) ? PILLAR : FLOOR);

    for (BlockPos pos : cells(corridorRun(sections, 0f, SOLID, "hasRails").placed, Blocks.RAIL)) template.blocks.put(pos, TRACK);

    for (int i = 0; i < SPAWNERS.size(); i++) {
      Capture spider = corridorRun(sections, 0.9f, SOLID, "spiderCorridor", 1, 1, 1, i);
      BlockPos pos = cells(spider.placed, Blocks.SPAWNER).iterator().next();
      for (int section = 0; section < sections; section++) template.blocks.put(pos.south(section * 5), SPAWNERS.get(i));
      CompoundTag tag = spider.blockEntityTag(pos, gen.registries);
      tag.remove("id");
      spawnerData.add(NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, tag).toString());
    }

    for (int spot = 0; spot < sections * 2; spot++) {
      CannedRandom chestRandom = canned(0.9f);
      MineshaftPieces.MineShaftCorridor chestPiece = corridorPiece(chestRandom, sections);
      chestRandom.script(script(sections, spot / 2 * 3 + 1 + spot % 2));
      Capture chest = capture(chestRandom, SOLID);
      try {
        chest.postProcess(chestPiece);
      } catch (RuntimeException e) {
        if (cells(chest.placed, Blocks.RAIL).isEmpty()) throw e;
      }
      Set<BlockPos> rails = cells(chest.placed, Blocks.RAIL);
      if (rails.size() != 1) throw new IllegalStateException("expected one chest minecart rail, got " + rails);
      template.blocks.put(rails.iterator().next(), CHEST);
    }

    entries(template, BlockPos.ZERO);
    int turn = length - (flush ? 3 : 4);
    if (end == 0) exit(template, new BlockPos(0, 0, length), Direction.SOUTH, OFFSET, ns + "/pieces");
    if (end == 1) exit(template, new BlockPos(3, 0, turn), Direction.EAST, OFFSET, ns + "/pieces");
    if (end == 2) exit(template, new BlockPos(-1, 0, turn), Direction.WEST, OFFSET, ns + "/pieces");
    for (int z = flush ? 4 : 3; z + 3 <= length; z += 5) {
      exit(template, new BlockPos(-1, 0, z), Direction.WEST, ns + "/side_" + z / 5, LEVEL, ns + "/side_pieces");
      exit(template, new BlockPos(3, 0, z), Direction.EAST, ns + "/side_" + z / 5, LEVEL, ns + "/side_pieces");
    }
    return template.inBox(new BoundingBox(0, -1, 0, 2, 2, length - 1));
  }

  private Template stairs() {
    MineshaftPieces.MineShaftStairs piece = new MineshaftPieces.MineShaftStairs(1, new BoundingBox(0, 0, 0, 2, 7, 8), Direction.SOUTH, type);
    Template template = new Template();
    template.blocks.putAll(capture(piece, canned(0.9f), SOLID).placed);
    entries(template, new BlockPos(0, 5, 0));
    exit(template, new BlockPos(0, 0, 9), Direction.SOUTH, LEVEL, ns + "/pieces");
    BoundingBox box = piece.getBoundingBox();
    return template.inBox(new BoundingBox(box.minX(), box.minY() - 1, box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
  }

  private Template crossing(boolean tall, boolean sidesFirst) {
    BoundingBox box = new BoundingBox(0, 0, 0, 4, tall ? 6 : 2, 4);
    Template template = new Template();
    template.blocks.putAll(capture(new MineshaftPieces.MineShaftCrossing(1, box, Direction.SOUTH, type), canned(0.9f), SOLID).placed);
    Map<BlockPos, BlockState> cave = capture(new MineshaftPieces.MineShaftCrossing(1, box, Direction.SOUTH, type), canned(0.9f), CAVE_FLOOR).placed;
    for (BlockPos pos : cells(cave, planks.getBlock())) template.blocks.put(pos, FLOOR);
    entries(template, new BlockPos(1, 0, 0));
    if (!sidesFirst) exit(template, new BlockPos(1, 0, 5), Direction.SOUTH, LEVEL, ns + "/pieces");
    exit(template, new BlockPos(-1, 0, 1), Direction.WEST, LEVEL, ns + "/pieces");
    exit(template, new BlockPos(5, 0, 1), Direction.EAST, LEVEL, ns + "/pieces");
    if (sidesFirst) exit(template, new BlockPos(1, 0, 5), Direction.SOUTH, LEVEL, ns + "/pieces");
    if (tall) {
      exit(template, new BlockPos(1, 4, -1), Direction.NORTH, LEVEL, ns + "/upper_pieces");
      exit(template, new BlockPos(-1, 4, 1), Direction.WEST, LEVEL, ns + "/upper_pieces");
      exit(template, new BlockPos(5, 4, 1), Direction.EAST, LEVEL, ns + "/upper_pieces");
      exit(template, new BlockPos(1, 4, 5), Direction.SOUTH, LEVEL, ns + "/upper_pieces");
    }
    return template.inBox(new BoundingBox(0, -1, 0, 4, box.maxY(), 4));
  }

  private record RoomExit(Direction direction, int pos, int y) {}

  private record RoomPlan(int width, int height, int depth, List<RoomExit> exits) {}

  private static List<RoomPlan> roomPlans() {
    double[][] expected = new double[ROOM_SIZES][];
    for (int size = 0; size < ROOM_SIZES; size++) expected[size] = exitCounts(8 + size, 0);
    RandomSource random = new LegacyRandomSource(1);
    List<RoomPlan> plans = new ArrayList<>();
    for (int width = 0; width < ROOM_SIZES; width++) {
      for (int depth = 0; depth < ROOM_SIZES; depth++) {
        int height = (width + depth) % ROOM_SIZES;
        List<RoomExit> exits = new ArrayList<>();
        for (Direction direction : ROOM_WALLS) exits.addAll(wallExits(random, direction, width, height, depth));
        plans.add(new RoomPlan(width, height, depth, exits));
      }
    }
    double score = roomScore(plans, expected);
    for (int step = 0; step < ROOM_STEPS; step++) {
      List<RoomPlan> changed = new ArrayList<>(plans);
      Direction direction = ROOM_WALLS.get(random.nextInt(ROOM_WALLS.size()));
      for (int change = random.nextInt(3); change >= 0; change--) {
        int index = random.nextInt(changed.size());
        RoomPlan old = changed.get(index);
        List<RoomExit> exits = new ArrayList<>(old.exits);
        exits.removeIf(exit -> exit.direction == direction);
        exits.addAll(wallExits(random, direction, old.width, old.height, old.depth));
        exits.sort(Comparator.comparingInt(exit -> ROOM_WALLS.indexOf(exit.direction)));
        changed.set(index, new RoomPlan(old.width, old.height, old.depth, exits));
      }
      double changedScore = roomScore(changed, expected);
      if (changedScore >= score) continue;
      plans = changed;
      score = changedScore;
    }
    return plans;
  }

  private static List<RoomExit> wallExits(RandomSource random, Direction direction, int width, int height, int depth) {
    List<RoomExit> exits = new ArrayList<>();
    int span = 8 + (direction.getAxis() == Direction.Axis.Z ? width : depth);
    int pos = 0;
    while (pos < span) {
      pos += random.nextInt(span);
      if (pos + 3 > span) break;
      exits.add(new RoomExit(direction, pos, random.nextInt(height + 1) + 1));
      pos += 4;
    }
    return exits;
  }

  private static double[] exitCounts(int span, int pos) {
    double[] counts = new double[5];
    if (pos >= span) {
      counts[0] = 1;
      return counts;
    }
    for (int step = 0; step < span; step++) {
      if (pos + step + 3 > span) {
        counts[0] += 1.0 / span;
        continue;
      }
      double[] rest = exitCounts(span, pos + step + 4);
      for (int i = 0; i + 1 < counts.length; i++) counts[i + 1] += rest[i] / span;
    }
    return counts;
  }

  private static double roomScore(List<RoomPlan> plans, double[][] expectedCounts) {
    double score = 0;
    for (Direction direction : ROOM_WALLS) {
      double heightError = 0;
      double firstHeightError = 0;
      double totalHeightError = 0;
      double totalFirstHeightError = 0;
      double heightSpreadError = 0;
      double countError = 0;
      double emptyError = 0;
      for (int size = 0; size < ROOM_SIZES; size++) {
        double[] expected = expectedCounts[size];
        double[] seen = new double[expected.length];
        for (RoomPlan plan : plans) {
          if ((direction.getAxis() == Direction.Axis.Z ? plan.width : plan.depth) != size) continue;
          int count = 0;
          double meanHeight = (plan.height + 2) / 2.0;
          for (int i = 1; i < expected.length; i++) totalHeightError -= i * expected[i] * meanHeight;
          totalFirstHeightError -= (1 - expected[0]) * meanHeight;
          for (RoomExit exit : plan.exits) {
            if (exit.direction != direction) continue;
            count++;
            totalHeightError += exit.y;
            if (count == 1) totalFirstHeightError += exit.y;
            heightError += exit.y - meanHeight;
            if (count == 1) firstHeightError += exit.y - meanHeight;
            heightSpreadError += exit.y * exit.y - (plan.height + 2) * (2 * plan.height + 3) / 6.0;
          }
          seen[count]++;
        }
        for (int i = 0; i < expected.length; i++) {
          score += Math.pow(seen[i] - ROOM_SIZES * expected[i], 2);
          countError += i * (seen[i] - ROOM_SIZES * expected[i]);
        }
        emptyError += seen[0] - ROOM_SIZES * expected[0];
      }
      score += countError * countError * 25 + emptyError * emptyError * 5 + heightError * heightError * 2 + firstHeightError * firstHeightError * 2 + totalHeightError * totalHeightError * 2 + totalFirstHeightError * totalFirstHeightError * 2 + heightSpreadError * heightSpreadError / 10;
    }
    return score;
  }

  @SuppressWarnings("unchecked")
  private Template room(RoomPlan plan) {
    CannedRandom canned = canned(0.9f).script(plan.width, plan.height, plan.depth);
    MineshaftPieces.MineShaftRoom piece = new MineshaftPieces.MineShaftRoom(0, canned, 0, 0, type);
    BoundingBox box = piece.getBoundingBox();
    record Exit(BlockPos foot, Direction direction, BoundingBox entrance) {}
    List<Exit> exits = new ArrayList<>();
    for (RoomExit exit : plan.exits) {
      int pos = exit.pos;
      int y = box.minY() + exit.y;
      exits.add(switch (exit.direction) {
        case NORTH -> new Exit(new BlockPos(box.minX() + pos, y, box.minZ() - 1), exit.direction, new BoundingBox(box.minX() + pos, y, box.minZ(), box.minX() + pos + 2, y + 2, box.minZ() + 1));
        case SOUTH -> new Exit(new BlockPos(box.minX() + pos, y, box.maxZ() + 1), exit.direction, new BoundingBox(box.minX() + pos, y, box.maxZ() - 1, box.minX() + pos + 2, y + 2, box.maxZ()));
        case WEST -> new Exit(new BlockPos(box.minX() - 1, y, box.minZ() + pos), exit.direction, new BoundingBox(box.minX(), y, box.minZ() + pos, box.minX() + 1, y + 2, box.minZ() + pos + 2));
        default -> new Exit(new BlockPos(box.maxX() + 1, y, box.minZ() + pos), exit.direction, new BoundingBox(box.maxX() - 1, y, box.minZ() + pos, box.maxX(), y + 2, box.minZ() + pos + 2));
      });
    }
    if (box.getXSpan() != 8 + plan.width || box.getYSpan() != 5 + plan.height || box.getZSpan() != 8 + plan.depth) throw new IllegalStateException("room size " + box + " does not match " + plan);
    List<BoundingBox> entrances = (List<BoundingBox>) Pieces.getField(piece, MineshaftPieces.MineShaftRoom.class, "childEntranceBoxes");
    for (Exit exit : exits) entrances.add(exit.entrance());
    Template template = new Template();
    template.blocks.putAll(capture(piece, canned, SOLID).placed);
    for (Exit exit : exits) exit(template, exit.foot(), exit.direction(), LEVEL, ns + "/pieces");
    return template.inBox(new BoundingBox(box.minX(), box.minY() - 1, box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
  }

  private static void jigsaw(Template template, BlockPos pos, Direction facing, String name, String target, String pool) {
    template.jigsaw(pos, FrontAndTop.fromFrontAndTop(facing, Direction.UP), name, target, pool);
  }

  private static void entries(Template template, BlockPos foot) {
    jigsaw(template, foot.east(), Direction.NORTH, LEVEL, NONE, NONE);
    for (int y = 0; y < 3; y++) jigsaw(template, foot.above(y), Direction.NORTH, OFFSET, NONE, NONE);
  }

  private static void exit(Template template, BlockPos foot, Direction direction, String target, String pool) {
    exit(template, foot, direction, NONE, target, pool);
  }

  private static void exit(Template template, BlockPos foot, Direction direction, String name, String target, String pool) {
    BlockPos origin = switch (direction) {
      case NORTH -> foot.east(2);
      case EAST -> foot.south(2);
      default -> foot;
    };
    BlockPos cell = target.equals(LEVEL) ? origin.relative(direction.getCounterClockWise()) : origin.above();
    BlockPos pos = cell.relative(direction.getOpposite());
    int exits = (int) template.blockNbt.values().stream().filter(tag -> Compat.integer(tag, "selection_priority") > 0).count();
    jigsaw(template, pos, direction, name, target, pool);
    template.blockNbt.get(pos).putInt("selection_priority", 100 - exits);
  }

  private static List<String> withEmpty(List<String> pieces, int weight, int times) {
    List<String> out = new ArrayList<>(pieces);
    for (int i = 0; i < times; i++) out.add(Pieces.weighted(weight, Pieces.EMPTY_ELEMENT));
    return out;
  }

  private static String chance(BlockState block, double probability) {
    return Processors.randomBlockMatch(block.getBlock(), probability);
  }

  private static String always(BlockState block) {
    return Processors.blockMatch(block.getBlock());
  }

  private static String blocks(BlockState... states) {
    return Arrays.stream(states).map(Pieces::block).collect(Collectors.joining(", ", "[", "]"));
  }

  private static String belowSurface(String otherwise, BlockState... states) {
    return "{ \"processor_type\": \"structure_modernizer:below_surface\", \"heightmap\": \"OCEAN_FLOOR_WG\", \"blocks\": " + blocks(states) + (otherwise == null ? "" : ", \"otherwise\": " + otherwise) + " }";
  }

  private List<String> sharedRules() {
    List<String> rules = new ArrayList<>();
    for (BlockState web : List.of(WEB_NEAR, WEB_FAR)) {
      double keep = web == WEB_NEAR ? 0.1 : 0.05;
      rules.add(Processors.rule(chance(web, (1 - keep) * 0.8), CAVE_AIR));
      rules.add(Processors.rule(chance(web, (1 - keep) * 0.2 / (1 - (1 - keep) * 0.8)), CEILING));
    }
    rules.add(Processors.rule(chance(TORCH, 0.95 * 0.8), CAVE_AIR));
    rules.add(Processors.rule(chance(TORCH, 0.95 * 0.2 / (1 - 0.95 * 0.8)), CEILING));
    rules.add(Processors.rule(chance(CEILING, 0.8), CAVE_AIR));
    rules.add(Processors.rule(chance(BEAM, 0.25 * 0.8), BEAM_OPEN));
    rules.add(Processors.rule(chance(BEAM, 0.25 * 0.2 / (1 - 0.25 * 0.8)), BEAM_UNCUT));
    rules.add(Processors.rule(always(BEAM), planks));
    rules.add(Processors.rule(chance(CHEST, 0.99), CAVE_AIR));
    rules.add(Processors.rule(chance(CHEST, 0.5), CHEST_ACROSS));
    rules.add(Processors.rule(chance(CHEST_OPEN, 0.99), CAVE_AIR));
    rules.add(Processors.rule(chance(CHEST_OPEN, 0.5), CHEST_ACROSS));
    rules.add(Processors.rule(always(CHEST_OPEN), CHEST));
    return rules;
  }

  private void processors(String spawnerData) {
    List<String> plain = sharedRules();
    List<String> rails = sharedRules();
    plain.add(Processors.rule(always(TRACK), CAVE_AIR));
    plain.add(Processors.rule(always(TRACK_OPEN), CAVE_AIR));
    rails.add(Processors.rule(chance(TRACK, 0.7), RAIL));
    rails.add(Processors.rule(always(TRACK), CAVE_AIR));
    rails.add(Processors.rule(chance(TRACK_OPEN, 0.9), RAIL));
    rails.add(Processors.rule(always(TRACK_OPEN), CAVE_AIR));
    for (BlockState spawner : SPAWNERS) {
      plain.add(Processors.rule(always(spawner), CAVE_AIR));
      rails.add(Processors.rule(chance(spawner, 0.7), RAIL));
      rails.add(Processors.rule(always(spawner), CAVE_AIR));
    }
    gen.json("worldgen/processor_list", ns + "/corridor_plain", Processors.list(Processors.seededRules(plain)));
    gen.json("worldgen/processor_list", ns + "/corridor_rails", Processors.list(Processors.seededRules(rails)));

    List<String> variants = new ArrayList<>();
    variants.add("{ \"weight\": 132, \"processors\": \"" + ns + "/corridor_plain\" }");
    variants.add("{ \"weight\": 69, \"processors\": \"" + ns + "/corridor_rails\" }");
    for (int i = 0; i < SPAWNERS.size(); i++) {
      List<String> spider = sharedRules();
      spider.addFirst(Processors.rule(chance(CHEST, 0.6), COBWEB));
      spider.add(Processors.rule(always(TRACK_OPEN), CAVE_AIR));
      spider.add(Processors.rule(always(SPAWNERS.get(i)), Blocks.SPAWNER.defaultBlockState(), "{ \"type\": \"minecraft:append_static\", \"data\": " + spawnerData + " }"));
      for (BlockState open : List.of(CAVE_AIR, TRACK, SPAWNERS.get(0), SPAWNERS.get(1), SPAWNERS.get(2))) {
        spider.add(Processors.rule(chance(open, 0.6), COBWEB));
        if (open != CAVE_AIR) spider.add(Processors.rule(always(open), CAVE_AIR));
      }
      String firstSpawner = "{ \"processor_type\": \"structure_modernizer:first_below_terrain\", \"blocks\": " + blocks(SPAWNERS.get(i)) + ", \"step\": [0, 0, 5], \"heightmap\": \"OCEAN_FLOOR_WG\", \"otherwise\": " + Pieces.stateJson(TRACK) + " }";
      gen.json("worldgen/processor_list", ns + "/corridor_spider_" + i, Processors.list(firstSpawner, Processors.seededRules(spider)));
      variants.add("{ \"weight\": 2, \"processors\": \"" + ns + "/corridor_spider_" + i + "\" }");
    }

    String caveAir = Pieces.stateJson(CAVE_AIR);
    String protect = "{ \"processor_type\": \"minecraft:protected_blocks\", \"value\": \"#" + ns + "/supports\" }";
    String avoidLiquid = "{ \"processor_type\": \"structure_modernizer:avoid_liquid\", \"depth\": %d, \"biomes\": \"#minecraft:mineshaft_blocking\" }";
    String otherwise = ", \"otherwise\": " + caveAir;
    String require = "{ \"processor_type\": \"structure_modernizer:require\", \"blocks\": %s, \"test\": %s%s }";
    String sturdy = "{ \"type\": \"sturdy_neighbors\", \"min\": 2 }";
    String bridge = require.formatted(blocks(FLOOR), "{ \"type\": \"not\", \"test\": { \"type\": \"face_sturdy\", \"face\": \"up\" } }", ", \"state\": " + Pieces.stateJson(planks));
    String chestCart = "{ \"processor_type\": \"structure_modernizer:spawn_entity\", \"blocks\": %s, \"state\": %s, \"entity\": { \"id\": \"minecraft:chest_minecart\", \"LootTable\": \"minecraft:chests/abandoned_mineshaft\" } }";

    gen.json("worldgen/processor_list", ns + "/carve", Processors.list(protect, avoidLiquid.formatted(1)));

    gen.json("worldgen/processor_list", ns + "/crossing", Processors.list(
      protect,
      belowSurface(null, FLOOR),
      avoidLiquid.formatted(0),
      "{ \"processor_type\": \"structure_modernizer:require_ceiling\", \"blocks\": " + blocks(planks) + otherwise + " }",
      bridge
    ));

    gen.json("worldgen/processor_list", ns + "/corridor", Processors.list(
      protect,
      belowSurface(null, FLOOR, PILLAR),
      belowSurface(Pieces.stateJson(TRACK_OPEN), TRACK, SPAWNERS.get(0), SPAWNERS.get(1), SPAWNERS.get(2)),
      belowSurface(Pieces.stateJson(CEILING), WEB_NEAR, WEB_FAR),
      belowSurface(Pieces.stateJson(CHEST_OPEN), CHEST),
      "{ \"processor_type\": \"structure_modernizer:weighted_list\", \"lists\": [" + String.join(", ", variants) + "] }",
      belowSurface(caveAir, COBWEB),
      "{ \"processor_type\": \"minecraft:block_ignore\", \"blocks\": [" + Pieces.stateJson(CEILING) + "] }",
      avoidLiquid.formatted(0),
      "{ \"processor_type\": \"structure_modernizer:require_ceiling\", \"blocks\": " + blocks(planks, fence) + otherwise + ", \"links\": " + blocks(BEAM_OPEN, BEAM_UNCUT) + ", \"min_span\": 3 }",
      require.formatted(blocks(BEAM_OPEN), "{ \"type\": \"always\" }", ", \"state\": " + caveAir),
      require.formatted(blocks(BEAM_UNCUT), "{ \"type\": \"not\", \"test\": { \"type\": \"always\" } }", ""),
      bridge,
      require.formatted(blocks(RAIL), "{ \"type\": \"block\", \"side\": \"below\", \"predicate\": \"solid_render\", \"include_piece\": true }", otherwise),
      require.formatted(blocks(CHEST, CHEST_ACROSS), "{ \"type\": \"block\", \"side\": \"below\", \"predicate\": \"not_air\" }", otherwise),
      "{ \"processor_type\": \"structure_modernizer:support_column\", \"blocks\": " + blocks(PILLAR) + ", \"cap\": " + Pieces.stateJson(planks) + ", \"pillar\": " + Pieces.stateJson(log) + ", \"max_pillar_height\": 20, \"post\": " + Pieces.stateJson(fence) + ", \"chain\": " + Pieces.state(CHAIN) + ", \"max_chain_height\": 50, \"replaceable\": \"#structure_modernizer:column_replaceable\", \"pillar_avoids\": [\"minecraft:lava\"] }",
      require.formatted(blocks(WEB_NEAR, WEB_FAR), sturdy, ", \"state\": " + Pieces.state("minecraft:cobweb") + otherwise),
      require.formatted(blocks(TORCH), "{ \"type\": \"attached\", \"blocks\": " + blocks(planks) + " }", otherwise),
      chestCart.formatted(blocks(CHEST), Pieces.stateJson(RAIL)),
      chestCart.formatted(blocks(CHEST_ACROSS), Pieces.stateJson(RAIL_ACROSS)),
      Processors.MARK_SHAPES
    ));
  }

  private void structure() {
    boolean mesa = type == MineshaftStructure.Type.MESA;
    gen.json("worldgen/structure", mesa ? "minecraft:mineshaft_mesa" : "minecraft:mineshaft", """
      {
        "type": "structure_modernizer:depth_first_jigsaw",
        "biomes": "#minecraft:has_structure/%s",
        "spawn_overrides": {},
        "step": "underground_structures",
        "start_pool": "%s/rooms",
        "chunk_offset": { "x": 2, "z": 2 },
        "start_height": { "absolute": 50 },
        "biome_check_offset": { "x": 8, "z": 0 },
        "size": 9,
        "pool_depth": { "%s/side_pieces": 2 },
        "max_distance_from_center": 80,
        "floor_depth": 1,
        "vertical_placement": { "type": "%s", "offset": %d },
        "alternative_exits": true,
        "liquid_settings": "ignore_waterlogging"
      }
      """.formatted(mesa ? "mineshaft_mesa" : "mineshaft", ns, ns, mesa ? "sea_level_to_surface" : "below_sea_level", mesa ? 0 : 10));
  }
}
