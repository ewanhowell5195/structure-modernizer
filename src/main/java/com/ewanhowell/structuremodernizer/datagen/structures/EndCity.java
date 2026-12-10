package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

public final class EndCity {
  private static final String ID = "structure_modernizer:end_city/";
  private static final String NONE = "minecraft:empty";
  //? if >=26.3 {
  private static final String PROCESSORS = NONE;
  //?} else
  /*private static final String PROCESSORS = "structure_modernizer:end_city";*/
  private static final int MAX_GEN_DEPTH = 8;
  private static final int SHIP_CHANCE_BASE = 10;
  private static final int TOWER_OFFSETS = 2;
  private static final int SHIP_OFFSETS_X = 8;
  private static final int SHIP_OFFSETS_Z = 10;
  private static final int SHIP_NEAREST_GAP = 31;
  private static final BlockPos BRIDGE_END_OUTER = new BlockPos(2, 0, 0);
  private static final BlockPos BRIDGE_END_INNER = new BlockPos(2, 0, 1);
  private record Door(Rotation rotation, BlockPos offset, Direction facing) {
    BlockPos cell(BlockPos piece, BlockPos local) {
      return piece.offset(offset).offset(rotate(local, rotation));
    }
  }

  private static final List<Door> TOWER_DOORS = List.of(
    new Door(Rotation.NONE, new BlockPos(1, -1, 0), Direction.NORTH),
    new Door(Rotation.CLOCKWISE_90, new BlockPos(6, -1, 1), Direction.EAST),
    new Door(Rotation.COUNTERCLOCKWISE_90, new BlockPos(0, -1, 5), Direction.WEST),
    new Door(Rotation.CLOCKWISE_180, new BlockPos(5, -1, 6), Direction.SOUTH)
  );
  private static final List<Door> FAT_TOWER_DOORS = List.of(
    new Door(Rotation.NONE, new BlockPos(4, -1, 0), Direction.NORTH),
    new Door(Rotation.CLOCKWISE_90, new BlockPos(12, -1, 4), Direction.EAST),
    new Door(Rotation.COUNTERCLOCKWISE_90, new BlockPos(0, -1, 8), Direction.WEST),
    new Door(Rotation.CLOCKWISE_180, new BlockPos(8, -1, 12), Direction.SOUTH)
  );

  private record Segment(String name, String template, int length, int rise, int weight) {}

  private static final List<Segment> SEGMENTS = List.of(
    new Segment("piece", "bridge_piece", 4, 0, 2),
    new Segment("steep_stairs", "bridge_steep_stairs", 4, 4, 1),
    new Segment("gentle_stairs", "bridge_gentle_stairs", 8, 4, 1)
  );
  private static final int MAX_BRIDGE_SEGMENTS = 4;
  private static final int DOOR_TOWER_WEIGHT = 11;
  private static final int PLAIN_TOWER_WEIGHT = 7;

  private static final class Canvas {
    final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    final Map<BlockPos, CompoundTag> nbt = new HashMap<>();
    final List<Template.EntityInfo> entities = new ArrayList<>();
    final List<BoundingBox> boxes = new ArrayList<>();

    Canvas place(Template piece, BlockPos origin, Rotation rotation, boolean overwrite) {
      List<BlockPos> chests = new ArrayList<>();
      boxes.add(BoundingBox.fromCorners(origin, origin.offset(rotate(piece.size.offset(-1, -1, -1), rotation))));
      piece.blocks.forEach((local, state) -> {
        BlockPos pos = origin.offset(rotate(local, rotation));
        if (state.is(Blocks.STRUCTURE_BLOCK) || !overwrite && state.is(Blocks.AIR)) return;
        blocks.put(pos, state.rotate(rotation));
        CompoundTag tag = piece.blockNbt.get(local);
        if (tag == null) nbt.remove(pos);
        else nbt.put(pos, tag.copy());
      });
      piece.dataMarkers().forEach((local, metadata) -> marker(metadata, origin.offset(rotate(local, rotation)), rotation, chests));
      for (BlockPos chest : chests) {
        if (!blocks.get(chest).is(Blocks.CHEST)) throw new IllegalStateException("no chest below the chest marker at " + chest);
        nbt.get(chest).putString("LootTable", "minecraft:chests/end_city_treasure");
      }
      return this;
    }

    Canvas place(Template piece, int x, int y, int z, boolean overwrite) {
      return place(piece, new BlockPos(x, y, z), Rotation.NONE, overwrite);
    }

    private void marker(String metadata, BlockPos pos, Rotation rotation, List<BlockPos> chests) {
      if (metadata.startsWith("Chest")) {
        chests.add(pos.below());
      } else if (metadata.startsWith("Sentry")) {
        entities.add(Pieces.mob(pos, "minecraft:shulker", false));
      } else if (metadata.startsWith("Elytra")) {
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:elytra");
        item.putInt("count", 1);
        CompoundTag frame = new CompoundTag();
        frame.putString("id", "minecraft:item_frame");
        frame.putByte("Facing", (byte) rotation.rotate(Direction.SOUTH).get3DDataValue());
        frame.put("Item", item);
        //? if >=1.21.5 {
        frame.putIntArray("block_pos", new int[] {pos.getX(), pos.getY(), pos.getZ()});
        //?} else {
        /*frame.putInt("TileX", pos.getX());
        frame.putInt("TileY", pos.getY());
        frame.putInt("TileZ", pos.getZ());
        *///?}
        entities.add(new Template.EntityInfo(Vec3.atCenterOf(pos), frame));
      } else {
        throw new IllegalStateException("unknown data marker " + metadata);
      }
    }

    List<List<Integer>> collisionBoxes(Cut cut) {
      List<List<Integer>> list = new ArrayList<>();
      BlockPos min = cut.min();
      for (BoundingBox box : boxes) list.add(List.of(box.minX() - min.getX(), box.minY() - min.getY(), box.minZ() - min.getZ(), box.maxX() - min.getX(), box.maxY() - min.getY(), box.maxZ() - min.getZ()));
      return list;
    }

    Cut cut(int x1, int y1, int z1, int x2, int y2, int z2) {
      BoundingBox box = new BoundingBox(x1, y1, z1, x2, y2, z2);
      BlockPos min = new BlockPos(x1, y1, z1);
      Template template = new Template();
      blocks.forEach((pos, state) -> {
        if (!box.isInside(pos)) return;
        BlockPos local = pos.subtract(min);
        template.blocks.put(local, state);
        CompoundTag tag = nbt.get(pos);
        if (tag != null) template.blockNbt.put(local, tag.copy());
      });
      for (Template.EntityInfo entity : entities) {
        //? if >=1.19.4 {
        if (!box.isInside(BlockPos.containing(entity.pos()))) continue;
        //?} else
        /*if (!box.isInside(new BlockPos(entity.pos()))) continue;*/
        CompoundTag tag = entity.nbt().copy();
        if (tag.contains("TileX")) {
          tag.putInt("TileX", Compat.integer(tag, "TileX") - x1);
          tag.putInt("TileY", Compat.integer(tag, "TileY") - y1);
          tag.putInt("TileZ", Compat.integer(tag, "TileZ") - z1);
        }
        template.entities.add(new Template.EntityInfo(entity.pos().subtract(x1, y1, z1), tag));
      }
      template.size = new BlockPos(box.getXSpan(), box.getYSpan(), box.getZSpan());
      return new Cut(template, min);
    }
  }

  private record Cut(Template template, BlockPos min) {
    Cut jigsaw(BlockPos pos, FrontAndTop orientation, String name, String target, String pool) {
      BlockPos local = pos.subtract(min);
      if (local.getX() < 0 || local.getY() < 0 || local.getZ() < 0 || local.getX() >= template.size.getX() || local.getY() >= template.size.getY() || local.getZ() >= template.size.getZ()) throw new IllegalStateException("jigsaw outside the template at " + pos);
      template.blocks.putIfAbsent(local, Blocks.STRUCTURE_VOID.defaultBlockState());
      template.jigsaw(local, orientation, qualify(name), qualify(target), qualify(pool));
      return this;
    }

    Cut jigsaw(int x, int y, int z, FrontAndTop orientation, String name, String target, String pool) {
      return jigsaw(new BlockPos(x, y, z), orientation, name, target, pool);
    }

    Cut selectionPriority(BlockPos pos, int priority) {
      template.blockNbt.get(pos.subtract(min)).putInt("selection_priority", priority);
      return this;
    }

    Cut requireEmpty(BlockPos pos) {
      BlockState state = template.blocks.get(pos.subtract(min));
      if (state != null && !state.is(Blocks.AIR)) throw new IllegalStateException("expected air at " + pos + " but found " + state);
      return this;
    }
  }

  private final Gen gen;
  private final Map<String, Template> vanilla = new HashMap<>();

  private EndCity(Gen gen) {
    this.gen = gen;
  }

  public static void generate(Gen gen) {
    EndCity city = new EndCity(gen);
    //? if <26.3
    /*gen.json("worldgen/processor_list", PROCESSORS, "{ \"processors\": [{ \"processor_type\": \"structure_modernizer:attach_entities\" }] }");*/
    city.houses();
    city.towers();
    city.fatTowers();
    city.bridges();
    city.ship();
    city.structure();
  }

  private static BlockPos rotate(BlockPos pos, Rotation rotation) {
    return StructureTemplate.transform(pos, Mirror.NONE, rotation, BlockPos.ZERO);
  }

  private static String qualify(String name) {
    return name.equals(NONE) ? NONE : ID + name;
  }

  private Template piece(String name) {
    return vanilla.computeIfAbsent(name, n -> gen.vanillaTemplate("minecraft:end_city/" + n));
  }

  private String write(String name, Cut cut) {
    gen.template(ID + name, cut.template());
    return name;
  }

  private static String element(String name, Object... options) {
    return Pieces.element("structure_modernizer:branch_pool_element", ID + name, PROCESSORS, Pieces.options(options));
  }

  private void pool(String name, List<String> entries) {
    gen.json("worldgen/template_pool", ID + name, Pieces.pool(NONE, entries));
  }

  private void pool(String name, String... entries) {
    pool(name, List.of(entries));
  }

  private void towerSocket(Cut house, BlockPos roof) {
    house.jigsaw(roof.offset(6, -3, 6), FrontAndTop.UP_NORTH, NONE, "tower_foot", "tower_foot");
  }

  private Cut towerFoot(Canvas canvas, String towerPool) {
    Cut foot = canvas.cut(0, 0, 0, 6, 4, 6);
    for (int x = 0; x < TOWER_OFFSETS; x++) for (int z = 0; z < TOWER_OFFSETS; z++) foot.jigsaw(3 - x, 1, 3 - z, FrontAndTop.DOWN_NORTH, "tower_foot", NONE, NONE);
    return towerPool == null ? foot : foot.jigsaw(3, 4, 3, FrontAndTop.UP_NORTH, NONE, "tower", towerPool);
  }

  private Cut bridgeEnd() {
    return new Canvas().place(piece("bridge_end"), new BlockPos(4, 0, 0), Rotation.CLOCKWISE_180, true).cut(0, 0, -1, 4, 5, 0);
  }

  private void houses() {
    Canvas startCanvas = new Canvas()
      .place(piece("base_floor"), 0, 0, 0, true)
      .place(piece("second_floor_1"), -1, 0, -1, false)
      .place(piece("third_floor_1"), -2, 4, -2, false)
      .place(piece("third_roof"), -3, 12, -3, true);
    Cut start = startCanvas.cut(-3, 0, -3, 12, 13, 12).jigsaw(0, 0, 0, FrontAndTop.DOWN_NORTH, "anchor", NONE, NONE);
    towerSocket(start, new BlockPos(-3, 12, -3));
    write("house/start", start);
    pool("start", Pieces.weighted(1, element("house/start")));

    List<String> exits = new ArrayList<>();
    exits.add(house("house/one_floor", new Canvas()
      .place(piece("base_floor"), -3, 1, -11, true)
      .place(piece("base_roof"), -4, 5, -12, true), new BoundingBox(-4, 0, -12, 7, 6, 0), null, false));
    exits.add(house("house/two_floors", new Canvas()
      .place(piece("base_floor"), -3, 1, -11, true)
      .place(piece("second_floor_2"), -4, 1, -12, false)
      .place(piece("second_roof"), -5, 9, -13, false), new BoundingBox(-5, 0, -13, 8, 10, 0), new BlockPos(-5, 9, -13), false));
    Canvas threeCanvas = new Canvas()
      .place(piece("base_floor"), -3, 1, -11, true)
      .place(piece("second_floor_2"), -4, 1, -12, false)
      .place(piece("third_floor_2"), -5, 5, -13, false)
      .place(piece("third_roof"), -6, 13, -14, true);
    exits.add(house("house/three_floors", threeCanvas, new BoundingBox(-6, 0, -14, 9, 14, 0), new BlockPos(-6, 13, -14), true));
    exits.add(Pieces.weighted(1, element("ship/dock", "max_per_structure", 1, "first_pick_chance_by_depth", IntStream.rangeClosed(0, MAX_GEN_DEPTH).mapToObj(depth -> 1.0 / (SHIP_CHANCE_BASE - depth)).toList())));
    pool("bridge_exit", exits);
    write("house/roof_edge", threeCanvas.cut(-6, 13, 1, 9, 14, 1).jigsaw(2, 13, 1, FrontAndTop.NORTH_UP, "roof_edge", NONE, NONE));
    pool("house/roof_edge", Pieces.weighted(1, element("house/roof_edge")));

    write("tower/foot", towerFoot(new Canvas().place(piece("tower_base"), 0, 0, 0, true), "tower"));
    write("tower/foot_last", towerFoot(new Canvas().place(piece("tower_base"), 0, 0, 0, true), "tower_with_doors"));
    write("tower/no_foot", towerFoot(new Canvas(), null));
    pool("tower_foot",
      Pieces.weighted(DOOR_TOWER_WEIGHT + PLAIN_TOWER_WEIGHT, element("tower/foot", "branch", true, "min_depth", 0, "max_depth", MAX_GEN_DEPTH - 1)),
      Pieces.weighted(DOOR_TOWER_WEIGHT, element("tower/foot_last", "branch", true, "min_depth", MAX_GEN_DEPTH, "max_depth", MAX_GEN_DEPTH)),
      Pieces.weighted(PLAIN_TOWER_WEIGHT, element("tower/no_foot", "intangible", true, "min_depth", MAX_GEN_DEPTH - 1, "max_depth", MAX_GEN_DEPTH - 1))
    );
  }

  private String house(String name, Canvas canvas, BoundingBox box, BlockPos roof, boolean roofEdge) {
    canvas.place(bridgeEnd().template(), 0, 0, -1, true);
    Cut house = canvas.cut(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).jigsaw(2, 0, 0, FrontAndTop.SOUTH_UP, "bridge_exit", NONE, NONE);
    if (roofEdge) house.jigsaw(2, roof.getY(), 0, FrontAndTop.SOUTH_UP, NONE, "roof_edge", "house/roof_edge");
    if (roof != null) towerSocket(house, roof);
    write(name, house);
    return Pieces.weighted(1, element(name, "branch", true, "required", true, "collision_boxes", canvas.collisionBoxes(house)));
  }

  private void towers() {
    List<String> towers = new ArrayList<>();
    List<String> doorTowers = new ArrayList<>();
    int[] plainWeights = {8, 4, 2};
    int[][] bridgeWeights = {{4}, {2, 6}, {1, 3, 6}};
    for (int height = 1; height <= 3; height++) {
      int top = 7 + 4 * height + 3;
      Canvas canvas = new Canvas().place(piece("tower_base"), 0, 0, 0, true);
      for (int i = 0; i <= height; i++) canvas.place(piece("tower_piece"), 0, 7 + 4 * i, 0, true);
      for (int level = -1; level < height; level++) {
        Cut tower = canvas.cut(0, 5, 0, 6, top, 6)
          .requireEmpty(new BlockPos(3, 5, 3))
          .jigsaw(3, 5, 3, FrontAndTop.DOWN_NORTH, "tower", NONE, NONE)
          .requireEmpty(new BlockPos(3, top, 3))
          .jigsaw(3, top, 3, FrontAndTop.UP_NORTH, NONE, "tower_cap", level < 0 ? "tower_cap" : "tower_top");
        if (level >= 0) {
          BlockPos doors = new BlockPos(3, 7 + 4 * level, 3);
          tower.requireEmpty(doors).requireEmpty(doors.above()).jigsaw(doors, FrontAndTop.UP_NORTH, NONE, "tower_doors", "tower_doors");
        }
        String name = write("tower/" + (height + 1) + "_pieces" + (level < 0 ? "" : "_doors_" + (level + 1)), tower);
        String entry = Pieces.weighted(level < 0 ? plainWeights[height - 1] : bridgeWeights[height - 1][level], element(name));
        towers.add(entry);
        if (level >= 0) doorTowers.add(entry);
      }
    }
    pool("tower", towers);
    pool("tower_with_doors", doorTowers);

    write("tower/top", new Canvas().place(piece("tower_top"), 0, 0, 0, true).cut(0, 0, 0, 8, 4, 8).requireEmpty(new BlockPos(4, 0, 4)).jigsaw(4, 0, 4, FrontAndTop.DOWN_NORTH, "tower_cap", NONE, NONE));
    pool("tower_top", Pieces.weighted(1, element("tower/top")));

    List<String> rings = new ArrayList<>();
    for (int mask = 1; mask < 1 << TOWER_DOORS.size(); mask++) {
      Canvas canvas = new Canvas();
      List<String> names = new ArrayList<>();
      for (int i = 0; i < TOWER_DOORS.size(); i++) {
        if ((mask & 1 << i) == 0) continue;
        Door door = TOWER_DOORS.get(i);
        canvas.place(piece("bridge_end"), door.offset(), door.rotation(), true);
        names.add(door.facing().getName());
      }
      Cut cut = canvas.cut(0, -1, 0, 6, 4, 6).jigsaw(3, 1, 3, FrontAndTop.DOWN_NORTH, "tower_doors", NONE, NONE);
      for (int i = 0; i < TOWER_DOORS.size(); i++) {
        if ((mask & 1 << i) == 0) continue;
        Door door = TOWER_DOORS.get(i);
        BlockPos exit = door.cell(BlockPos.ZERO, BRIDGE_END_OUTER);
        cut.jigsaw(exit, FrontAndTop.fromFrontAndTop(door.facing(), Direction.UP), NONE, "bridge", "bridge").selectionPriority(exit, TOWER_DOORS.size() - i);
      }
      rings.add(Pieces.weighted(1, element(write("tower/doors_" + String.join("_", names), cut))));
    }
    rings.add(Pieces.weighted(1, Pieces.EMPTY_ELEMENT));
    pool("tower_doors", rings);
  }

  private void fatTowers() {
    List<String> towers = new ArrayList<>();
    int[] weights = {3, 2, 4};
    for (int levels = 0; levels <= 2; levels++) {
      Canvas canvas = new Canvas().place(piece("fat_tower_base"), 0, 0, 0, true).place(piece("fat_tower_middle"), 0, 4, 0, true);
      for (int i = 1; i <= levels; i++) canvas.place(piece("fat_tower_middle"), 0, 4 + 8 * i, 0, true);
      int top = 11 + 8 * levels;
      Cut tower = canvas.cut(0, 0, 0, 12, top, 12)
        .requireEmpty(new BlockPos(6, 0, 6))
        .jigsaw(6, 0, 6, FrontAndTop.DOWN_NORTH, "tower_cap", NONE, NONE)
        .requireEmpty(new BlockPos(6, top, 6))
        .jigsaw(6, top, 6, FrontAndTop.UP_NORTH, NONE, "fat_tower_top", "fat_tower_top");
      int priority = levels * FAT_TOWER_DOORS.size();
      for (int i = 1; i <= levels; i++) {
        for (Door door : FAT_TOWER_DOORS) {
          BlockPos socket = door.cell(new BlockPos(0, 4 + 8 * i, 0), BRIDGE_END_INNER).relative(door.facing().getOpposite());
          tower.requireEmpty(socket).jigsaw(socket, FrontAndTop.fromFrontAndTop(door.facing(), Direction.UP), NONE, "fat_tower_door", "fat_tower_door").selectionPriority(socket, priority--);
        }
      }
      String name = write("fat_tower/" + (levels == 0 ? "no_door_levels" : levels == 1 ? "one_door_level" : "two_door_levels"), tower);
      towers.add(Pieces.weighted(weights[levels], element(name, "branch", true, "required", true, "min_depth", 0, "max_depth", MAX_GEN_DEPTH - 1)));
    }
    towers.add(Pieces.weighted(1, element("tower/top", "min_depth", MAX_GEN_DEPTH - 1, "max_depth", MAX_GEN_DEPTH - 1)));
    pool("tower_cap", towers);

    Cut door = new Canvas().place(piece("bridge_end"), 0, 0, 0, true).cut(0, 0, 0, 4, 5, 1)
      .jigsaw(BRIDGE_END_INNER, FrontAndTop.SOUTH_UP, "fat_tower_door", NONE, NONE)
      .jigsaw(BRIDGE_END_OUTER, FrontAndTop.NORTH_UP, NONE, "bridge", "bridge");
    write("fat_tower/door", door);
    pool("fat_tower_door", Pieces.weighted(1, element("fat_tower/door")), Pieces.weighted(1, Pieces.EMPTY_ELEMENT));

    write("fat_tower/top", new Canvas().place(piece("fat_tower_top"), 0, 0, 0, true).cut(0, 0, 0, 16, 5, 16).jigsaw(8, 0, 8, FrontAndTop.DOWN_NORTH, "fat_tower_top", NONE, NONE));
    pool("fat_tower_top", Pieces.weighted(1, element("fat_tower/top")));
  }

  private void bridges() {
    Cut start = new Canvas().place(piece("bridge_piece"), 0, 0, 0, true).cut(0, 0, 0, 4, 5, 3)
      .jigsaw(2, 0, 3, FrontAndTop.SOUTH_UP, "bridge", NONE, NONE)
      .jigsaw(2, 0, 0, FrontAndTop.NORTH_UP, NONE, "bridge_segment", "bridge/segment_1");
    write("bridge/start", start);
    pool("bridge", Pieces.weighted(1, element("bridge/start", "branch", true, "blocks_branch", true)));

    for (int index = 1; index <= MAX_BRIDGE_SEGMENTS; index++) {
      List<String> segments = new ArrayList<>();
      for (Segment segment : SEGMENTS) {
        Template template = piece(segment.template());
        Canvas canvas = new Canvas().place(template, 0, 0, 0, true);
        int maxY = template.size.getY() - 1;
        if (index < MAX_BRIDGE_SEGMENTS) {
          Cut middle = canvas.cut(0, 0, 0, 4, maxY, segment.length() - 1)
            .jigsaw(2, 0, segment.length() - 1, FrontAndTop.SOUTH_UP, "bridge_segment", NONE, NONE)
            .jigsaw(2, segment.rise(), 0, FrontAndTop.NORTH_UP, NONE, "bridge_segment", "bridge/segment_" + (index + 1));
          segments.add(Pieces.weighted((MAX_BRIDGE_SEGMENTS - index) * segment.weight(), element(write("bridge/" + segment.name() + "_" + index, middle))));
        }
        Cut last = canvas.cut(0, 0, 1, 4, maxY, segment.length() - 1)
          .jigsaw(2, 0, segment.length() - 1, FrontAndTop.SOUTH_UP, "bridge_segment", NONE, NONE)
          .jigsaw(2, segment.rise(), 1, FrontAndTop.NORTH_UP, NONE, "bridge_exit", "bridge_exit");
        if (index == 1) write("bridge/" + segment.name() + "_last", last);
        segments.add(Pieces.weighted(segment.weight(), element("bridge/" + segment.name() + "_last")));
      }
      pool("bridge/segment_" + index, segments);
    }
  }

  private void ship() {
    write("ship/dock", bridgeEnd()
      .jigsaw(2, 0, 0, FrontAndTop.SOUTH_UP, "bridge_exit", NONE, NONE)
      .jigsaw(2, 0, -1, FrontAndTop.NORTH_UP, NONE, "ship_gap", "ship/gap"));

    List<String> gaps = new ArrayList<>();
    for (int i = 0; i < SHIP_OFFSETS_Z; i++) {
      int length = SHIP_NEAREST_GAP + i;
      Template gap = new Template();
      gap.size = new BlockPos(1, 1, length);
      Cut cut = new Cut(gap, BlockPos.ZERO)
        .jigsaw(0, 0, length - 1, FrontAndTop.SOUTH_UP, "ship_gap", NONE, NONE)
        .jigsaw(0, 0, 0, FrontAndTop.NORTH_UP, NONE, "ship", "ship");
      gaps.add(Pieces.weighted(1, element(write("ship/gap_" + length, cut), "intangible", true)));
    }
    pool("ship/gap", gaps);

    Template template = piece("ship");
    Cut ship = new Canvas().place(template, 0, 0, 0, true).cut(0, 0, 0, template.size.getX() - 1, template.size.getY() - 1, template.size.getZ() - 1);
    for (int i = 0; i < SHIP_OFFSETS_X; i++) ship.jigsaw(3 + i, 0, template.size.getZ() - 1, FrontAndTop.SOUTH_UP, "ship", NONE, NONE);
    write("ship/ship", ship);
    pool("ship", Pieces.weighted(1, element("ship/ship")));
  }

  private void structure() {
    gen.json("worldgen/structure", "minecraft:end_city", """
      {
        "type": "structure_modernizer:branching_jigsaw",
        "biomes": "#minecraft:has_structure/end_city",
        "spawn_overrides": {},
        "step": "surface_structures",
        "start_pool": "%sstart",
        "start_jigsaw_name": "%sanchor",
        "size": %d,
        "chunk_offset": { "x": 7, "z": 7 },
        "footprint": { "size_x": 5, "size_z": 5, "min_height": 60 }
      }
      """.formatted(ID, ID, MAX_GEN_DEPTH));
  }
}
