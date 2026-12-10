package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

public record RoomGridSettings(Grid grid, Optional<Jigsaws> jigsaws, List<Step> layout, List<Pass> pieces) {
  private static final Codec<Direction> HORIZONTAL = Compat.validate(Direction.CODEC, direction -> direction.getAxis().isHorizontal() ? DataResult.success(direction) : DataResult.error(() -> "expected a horizontal direction, got " + direction));

  public static final MapCodec<RoomGridSettings> CODEC = Compat.validate(RecordCodecBuilder.<RoomGridSettings>mapCodec(i -> i.group(
    Grid.CODEC.fieldOf("grid").forGetter(RoomGridSettings::grid),
    Jigsaws.CODEC.optionalFieldOf("jigsaws").forGetter(RoomGridSettings::jigsaws),
    Step.CODEC.listOf().fieldOf("layout").forGetter(RoomGridSettings::layout),
    Pass.CODEC.listOf().fieldOf("pieces").forGetter(RoomGridSettings::pieces)
  ).apply(i, RoomGridSettings::new)), RoomGridSettings::validate);

  private static Codec<Vec3i> range(int min, int max) {
    return Compat.validate(Vec3i.CODEC, v -> v.getX() < min || v.getY() < min || v.getZ() < min || v.getX() > max || v.getY() > max || v.getZ() > max ? DataResult.error(() -> "expected each value from " + min + " to " + max + ", got " + v.toShortString()) : DataResult.success(v));
  }

  public record Jigsaws(int size, int maxDistance) {
    public static final Codec<Jigsaws> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.intRange(0, 20).fieldOf("size").forGetter(Jigsaws::size),
      Codec.intRange(1, 128).fieldOf("max_distance").forGetter(Jigsaws::maxDistance)
    ).apply(i, Jigsaws::new));
  }

  public record Grid(Vec3i size, Vec3i cellSize, Vec3i offset, Optional<List<Integer>> layerY) {
    public static final Codec<Grid> CODEC = Compat.validate(RecordCodecBuilder.<Grid>create(i -> i.group(
      range(1, 64).fieldOf("size").forGetter(Grid::size),
      range(1, 64).fieldOf("cell_size").forGetter(Grid::cellSize),
      Vec3i.CODEC.optionalFieldOf("offset", Vec3i.ZERO).forGetter(Grid::offset),
      Codec.INT.listOf().optionalFieldOf("layer_y").forGetter(Grid::layerY)
    ).apply(i, Grid::new)), grid -> grid.layerY().isPresent() && grid.layerY().get().size() != grid.size().getY() ? DataResult.error(() -> "layer_y has " + grid.layerY().get().size() + " values but the grid has " + grid.size().getY() + " layers") : DataResult.success(grid));

    public boolean contains(Vec3i cell) {
      return cell.getX() >= 0 && cell.getY() >= 0 && cell.getZ() >= 0 && cell.getX() < size.getX() && cell.getY() < size.getY() && cell.getZ() < size.getZ();
    }

    public BlockPos position(Vec3i cell) {
      int y = layerY.map(list -> list.get(cell.getY())).orElse(cell.getY() * cellSize.getY());
      return new BlockPos(offset.getX() + cell.getX() * cellSize.getX(), offset.getY() + y, offset.getZ() + cell.getZ() * cellSize.getZ());
    }
  }

  public enum CellType implements StringRepresentable {
    EMPTY, BLOCKED, CORRIDOR, ROOM, HALL, STAIRS, LANDING;

    public static final Codec<CellType> CODEC = StringRepresentable.fromEnum(CellType::values);

    public boolean building() {
      return this != EMPTY && this != BLOCKED;
    }

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public record Box(Vec3i from, Vec3i to) {
    public static final Codec<Box> CODEC = Compat.validate(RecordCodecBuilder.<Box>create(i -> i.group(
      Vec3i.CODEC.fieldOf("from").forGetter(Box::from),
      Vec3i.CODEC.optionalFieldOf("to").forGetter(box -> box.to().equals(box.from()) ? Optional.empty() : Optional.of(box.to()))
    ).apply(i, (from, to) -> new Box(from, to.orElse(from)))), Box::validate);

    private DataResult<Box> validate() {
      return to.getX() < from.getX() || to.getY() < from.getY() || to.getZ() < from.getZ() ? DataResult.error(() -> "box to " + to.toShortString() + " is below from " + from.toShortString()) : DataResult.success(this);
    }

    public List<BlockPos> positions() {
      return BlockPos.betweenClosedStream(pos(from), pos(to)).map(BlockPos::immutable).toList();
    }

    public boolean contains(Vec3i cell) {
      return cell.getX() >= from.getX() && cell.getY() >= from.getY() && cell.getZ() >= from.getZ() && cell.getX() <= to.getX() && cell.getY() <= to.getY() && cell.getZ() <= to.getZ();
    }
  }

  public record Link(Vec3i cell, Direction side) {
    public static final Codec<Link> CODEC = RecordCodecBuilder.create(i -> i.group(
      Vec3i.CODEC.fieldOf("cell").forGetter(Link::cell),
      Direction.CODEC.fieldOf("side").forGetter(Link::side)
    ).apply(i, Link::new));
  }

  public record Walk(int depth, int turnAttempts, Map<Direction, Integer> turnOneIn) {
    public static final MapCodec<Walk> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Codec.intRange(0, 64).fieldOf("depth").forGetter(Walk::depth),
      Codec.intRange(0, 64).optionalFieldOf("turn_attempts", 8).forGetter(Walk::turnAttempts),
      Codec.unboundedMap(HORIZONTAL, Codec.intRange(2, 1024)).optionalFieldOf("turn_one_in", Map.of()).forGetter(Walk::turnOneIn)
    ).apply(i, Walk::new));
  }

  public enum StepType implements StringRepresentable {
    FILL(Fill.CODEC),
    CORRIDOR_WALK(CorridorWalk.CODEC),
    FILL_ENCLOSED(FillEnclosed.CODEC),
    COPY_LAYER_BELOW(CopyLayerBelow.CODEC),
    CLIP_TO_LAYER_BELOW(ClipToLayerBelow.CODEC),
    STAIRWELL(Stairwell.CODEC),
    FIXED_ROOM(FixedRoom.CODEC),
    ROOMS(Rooms.CODEC);

    public static final Codec<StepType> CODEC = StringRepresentable.fromEnum(StepType::values);

    private final MapCodec<? extends Step> codec;

    StepType(MapCodec<? extends Step> codec) {
      this.codec = codec;
    }

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public sealed interface Step permits Fill, CorridorWalk, FillEnclosed, CopyLayerBelow, ClipToLayerBelow, Stairwell, FixedRoom, Rooms {
    Codec<Step> CODEC = StepType.CODEC.dispatch(Step::type, type -> type.codec);

    StepType type();
  }

  public record Fill(CellType cell, Box box) implements Step {
    public static final MapCodec<Fill> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      CellType.CODEC.fieldOf("cell").forGetter(Fill::cell),
      Vec3i.CODEC.fieldOf("from").forGetter(fill -> fill.box().from()),
      Vec3i.CODEC.optionalFieldOf("to").forGetter(fill -> fill.box().to().equals(fill.box().from()) ? Optional.empty() : Optional.of(fill.box().to()))
    ).apply(i, (cell, from, to) -> new Fill(cell, new Box(from, to.orElse(from)))));

    @Override
    public StepType type() {
      return StepType.FILL;
    }
  }

  public record CorridorWalk(Vec3i start, Direction direction, Walk walk) implements Step {
    public static final MapCodec<CorridorWalk> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Vec3i.CODEC.fieldOf("start").forGetter(CorridorWalk::start),
      HORIZONTAL.fieldOf("direction").forGetter(CorridorWalk::direction),
      Walk.CODEC.forGetter(CorridorWalk::walk)
    ).apply(i, CorridorWalk::new));

    @Override
    public StepType type() {
      return StepType.CORRIDOR_WALK;
    }
  }

  public record FillEnclosed(int layer, int neighbors, int cornerNeighbors, int cornerMaxDiagonals) implements Step {
    public static final MapCodec<FillEnclosed> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Codec.intRange(0, 63).fieldOf("layer").forGetter(FillEnclosed::layer),
      Codec.intRange(1, 5).fieldOf("neighbors").forGetter(FillEnclosed::neighbors),
      Codec.intRange(1, 5).optionalFieldOf("corner_neighbors", 5).forGetter(FillEnclosed::cornerNeighbors),
      Codec.intRange(0, 4).optionalFieldOf("corner_max_diagonals", 0).forGetter(FillEnclosed::cornerMaxDiagonals)
    ).apply(i, FillEnclosed::new));

    @Override
    public StepType type() {
      return StepType.FILL_ENCLOSED;
    }
  }

  public record CopyLayerBelow(int layer) implements Step {
    public static final MapCodec<CopyLayerBelow> CODEC = Codec.intRange(1, 63).fieldOf("layer").xmap(CopyLayerBelow::new, CopyLayerBelow::layer);

    @Override
    public StepType type() {
      return StepType.COPY_LAYER_BELOW;
    }
  }

  public record ClipToLayerBelow(int layer) implements Step {
    public static final MapCodec<ClipToLayerBelow> CODEC = Codec.intRange(1, 63).fieldOf("layer").xmap(ClipToLayerBelow::new, ClipToLayerBelow::layer);

    @Override
    public StepType type() {
      return StepType.CLIP_TO_LAYER_BELOW;
    }
  }

  public record Stairwell(int layer, List<Vec3i> sizes, Walk walk) implements Step {
    public static final MapCodec<Stairwell> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Codec.intRange(1, 63).fieldOf("layer").forGetter(Stairwell::layer),
      Compat.listOf(range(1, 64), 1, 64).fieldOf("sizes").forGetter(Stairwell::sizes),
      Walk.CODEC.forGetter(Stairwell::walk)
    ).apply(i, Stairwell::new));

    @Override
    public StepType type() {
      return StepType.STAIRWELL;
    }
  }

  public record FixedRoom(Vec3i size, Box position, List<Variant> variants) implements Step {
    public static final MapCodec<FixedRoom> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      range(1, 64).fieldOf("size").forGetter(FixedRoom::size),
      Box.CODEC.fieldOf("position").forGetter(FixedRoom::position),
      Compat.listOf(Variant.CODEC, 1, 256).fieldOf("variants").forGetter(FixedRoom::variants)
    ).apply(i, FixedRoom::new));

    @Override
    public StepType type() {
      return StepType.FIXED_ROOM;
    }
  }

  public record Carve(Vec3i source, List<Link> exits, int closes, int attempts) {
    public static final Codec<Carve> CODEC = RecordCodecBuilder.create(i -> i.group(
      Vec3i.CODEC.fieldOf("source").forGetter(Carve::source),
      Link.CODEC.listOf().optionalFieldOf("exits", List.of()).forGetter(Carve::exits),
      Codec.intRange(0, 64).fieldOf("closes").forGetter(Carve::closes),
      Codec.intRange(0, 64).fieldOf("attempts").forGetter(Carve::attempts)
    ).apply(i, Carve::new));
  }

  public record Door(List<CellType> to) {
    public static final Codec<Door> CODEC = RecordCodecBuilder.create(i -> i.group(
      Compat.listOf(CellType.CODEC, 1, 7).fieldOf("to").forGetter(Door::to)
    ).apply(i, Door::new));
  }

  public record Rooms(Optional<Integer> layer, Optional<Carve> carve, List<Fitter> fitters, Optional<Door> door) implements Step {
    public static final MapCodec<Rooms> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Codec.intRange(0, 63).optionalFieldOf("layer").forGetter(Rooms::layer),
      Carve.CODEC.optionalFieldOf("carve").forGetter(Rooms::carve),
      Compat.listOf(Fitter.CODEC, 1, 256).fieldOf("fitters").forGetter(Rooms::fitters),
      Door.CODEC.optionalFieldOf("door").forGetter(Rooms::door)
    ).apply(i, Rooms::new));

    @Override
    public StepType type() {
      return StepType.ROOMS;
    }
  }

  public enum Corner implements StringRepresentable {
    SOUTH_EAST(true, true),
    SOUTH_WEST(false, true),
    NORTH_WEST(false, false),
    NORTH_EAST(true, false);

    public static final Codec<Corner> CODEC = StringRepresentable.fromEnum(Corner::values);

    public final boolean east;
    public final boolean south;

    Corner(boolean east, boolean south) {
      this.east = east;
      this.south = south;
    }

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public record Fitter(Vec3i size, List<Corner> extend, boolean turns, List<Link> open, List<Link> closed, float chance, List<Variant> variants) {
    public static final Codec<Fitter> CODEC = Compat.validate(RecordCodecBuilder.<Fitter>create(i -> i.group(
      range(1, 64).fieldOf("size").forGetter(Fitter::size),
      Compat.listOf(Corner.CODEC, 1, 4).optionalFieldOf("extend", List.of(Corner.SOUTH_EAST)).forGetter(Fitter::extend),
      Codec.BOOL.optionalFieldOf("turns", false).forGetter(Fitter::turns),
      Link.CODEC.listOf().optionalFieldOf("open", List.of()).forGetter(Fitter::open),
      Link.CODEC.listOf().optionalFieldOf("closed", List.of()).forGetter(Fitter::closed),
      Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Fitter::chance),
      Compat.listOf(Variant.CODEC, 1, 256).fieldOf("variants").forGetter(Fitter::variants)
    ).apply(i, Fitter::new)), fitter -> fitter.turns() && (!fitter.open().isEmpty() || !fitter.closed().isEmpty()) ? DataResult.error(() -> "a fitter with turns cannot use open or closed") : DataResult.success(fitter));

    public List<Vec3i> sizes() {
      return turns && size.getX() != size.getZ() ? List.of(size, new Vec3i(size.getZ(), size.getY(), size.getX())) : List.of(size);
    }
  }

  public record DoorMatch(Optional<Link> link) {
    private static final Codec<String> NONE = Compat.validate(Codec.STRING, s -> s.equals("none") ? DataResult.success(s) : DataResult.error(() -> "expected none or a link, got " + s));

    public static final Codec<DoorMatch> CODEC = Codec.either(NONE, Link.CODEC).xmap(either -> new DoorMatch(either.right()), match -> match.link().<Either<String, Link>>map(Either::right).orElse(Either.left("none")));
  }

  public record When(Optional<Vec3i> size, Optional<DoorMatch> door, Optional<Boolean> stairs) {
    public static final When ANY = new When(Optional.empty(), Optional.empty(), Optional.empty());

    public static final Codec<When> CODEC = RecordCodecBuilder.create(i -> i.group(
      range(1, 64).optionalFieldOf("size").forGetter(When::size),
      DoorMatch.CODEC.optionalFieldOf("door").forGetter(When::door),
      Codec.BOOL.optionalFieldOf("stairs").forGetter(When::stairs)
    ).apply(i, When::new));
  }

  public record Side(Vec3i cell, Direction side, Holder<StructureTemplatePool> closed) {
    public static final Codec<Side> CODEC = RecordCodecBuilder.create(i -> i.group(
      Vec3i.CODEC.fieldOf("cell").forGetter(Side::cell),
      Direction.CODEC.fieldOf("side").forGetter(Side::side),
      StructureTemplatePool.CODEC.fieldOf("closed").forGetter(Side::closed)
    ).apply(i, Side::new));
  }

  public record Extra(Holder<StructureTemplatePool> pool, float chance, List<Link> closed, int minOpenings) {
    public static final Codec<Extra> CODEC = RecordCodecBuilder.create(i -> i.group(
      StructureTemplatePool.CODEC.fieldOf("pool").forGetter(Extra::pool),
      Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Extra::chance),
      Link.CODEC.listOf().optionalFieldOf("closed", List.of()).forGetter(Extra::closed),
      Codec.intRange(0, 4096).optionalFieldOf("min_openings", 0).forGetter(Extra::minOpenings)
    ).apply(i, Extra::new));
  }

  public record Variant(When when, Holder<StructureTemplatePool> pool, Vec3i offset, Rotation rotation, Mirror mirror, List<Side> sides, List<Extra> extras) {
    public static final Codec<Variant> CODEC = RecordCodecBuilder.create(i -> i.group(
      When.CODEC.optionalFieldOf("when", When.ANY).forGetter(Variant::when),
      StructureTemplatePool.CODEC.fieldOf("pool").forGetter(Variant::pool),
      Vec3i.CODEC.optionalFieldOf("offset", Vec3i.ZERO).forGetter(Variant::offset),
      Rotation.CODEC.optionalFieldOf("rotation", Rotation.NONE).forGetter(Variant::rotation),
      Mirror.CODEC.optionalFieldOf("mirror", Mirror.NONE).forGetter(Variant::mirror),
      Side.CODEC.listOf().optionalFieldOf("sides", List.of()).forGetter(Variant::sides),
      Extra.CODEC.listOf().optionalFieldOf("extras", List.of()).forGetter(Variant::extras)
    ).apply(i, Variant::new));
  }

  public record Condition(Vec3i cell, Optional<List<CellType>> is, Optional<Boolean> sameRoom, Optional<Direction> door, Optional<Box> within, boolean invert) {
    public static final Codec<Condition> CODEC = Compat.validate(RecordCodecBuilder.<Condition>create(i -> i.group(
      Vec3i.CODEC.optionalFieldOf("cell", Vec3i.ZERO).forGetter(Condition::cell),
      Compat.listOf(CellType.CODEC, 1, 7).optionalFieldOf("is").forGetter(Condition::is),
      Codec.BOOL.optionalFieldOf("same_room").forGetter(Condition::sameRoom),
      HORIZONTAL.optionalFieldOf("door").forGetter(Condition::door),
      Box.CODEC.optionalFieldOf("within").forGetter(Condition::within),
      Codec.BOOL.optionalFieldOf("invert", false).forGetter(Condition::invert)
    ).apply(i, Condition::new)), c -> c.is().isEmpty() && c.sameRoom().isEmpty() && c.door().isEmpty() && c.within().isEmpty() ? DataResult.error(() -> "a condition needs is, same_room, door or within") : DataResult.success(c));
  }

  public record Rule(Optional<Holder<StructureTemplatePool>> pool, boolean room, Vec3i offset, Rotation rotation, Mirror mirror, List<Condition> when) {
    public static final Codec<Rule> CODEC = Compat.validate(RecordCodecBuilder.<Rule>create(i -> i.group(
      StructureTemplatePool.CODEC.optionalFieldOf("pool").forGetter(Rule::pool),
      Codec.BOOL.optionalFieldOf("room", false).forGetter(Rule::room),
      Vec3i.CODEC.optionalFieldOf("offset", Vec3i.ZERO).forGetter(Rule::offset),
      Rotation.CODEC.optionalFieldOf("rotation", Rotation.NONE).forGetter(Rule::rotation),
      Mirror.CODEC.optionalFieldOf("mirror", Mirror.NONE).forGetter(Rule::mirror),
      Condition.CODEC.listOf().optionalFieldOf("when", List.of()).forGetter(Rule::when)
    ).apply(i, Rule::new)), Rule::validate);

    private DataResult<Rule> validate() {
      if (room == pool.isPresent()) return DataResult.error(() -> "a rule needs either pool or room: true");
      if (room && (!offset.equals(Vec3i.ZERO) || rotation != Rotation.NONE || mirror != Mirror.NONE)) return DataResult.error(() -> "a room rule cannot use offset, rotation or mirror");
      return DataResult.success(this);
    }
  }

  public record Pass(Optional<Integer> layer, List<Rule> rules) {
    public static final Codec<Pass> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.intRange(0, 63).optionalFieldOf("layer").forGetter(Pass::layer),
      Compat.listOf(Rule.CODEC, 1, 1024).fieldOf("rules").forGetter(Pass::rules)
    ).apply(i, Pass::new));
  }

  private static BlockPos pos(Vec3i v) {
    return new BlockPos(v.getX(), v.getY(), v.getZ());
  }

  private static boolean inside(Vec3i cell, Vec3i size) {
    return cell.getX() >= 0 && cell.getY() >= 0 && cell.getZ() >= 0 && cell.getX() < size.getX() && cell.getY() < size.getY() && cell.getZ() < size.getZ();
  }

  private static String checkLinks(String what, List<Link> links, Vec3i size) {
    for (Link link : links) {
      if (!inside(link.cell(), size)) return what + " link cell " + link.cell().toShortString() + " is outside the room size " + size.toShortString();
    }
    return null;
  }

  private static String checkOutward(String what, Vec3i cell, Direction side, Vec3i size) {
    if (!inside(cell, size)) return what + " cell " + cell.toShortString() + " is outside the room size " + size.toShortString();
    if (inside(cell.relative(side), size)) return what + " " + cell.toShortString() + " " + side.getSerializedName() + " faces into the room";
    return null;
  }

  private static String checkVariants(String what, List<Variant> variants, List<Vec3i> sizes) {
    for (Variant variant : variants) {
      Optional<Vec3i> size = variant.when().size();
      if (size.isPresent() && !sizes.contains(size.get())) return what + " has a variant for unused size " + size.get().toShortString();
      for (Vec3i room : size.map(List::of).orElse(sizes)) {
        Optional<Link> door = variant.when().door().flatMap(DoorMatch::link);
        if (door.isPresent()) {
          if (!door.get().side().getAxis().isHorizontal()) return what + " variant door side has to be horizontal";
          String error = checkOutward(what + " variant door", door.get().cell(), door.get().side(), room);
          if (error != null) return error;
        }
        Set<Link> seen = new HashSet<>();
        for (Side side : variant.sides()) {
          String error = checkOutward(what + " side", side.cell(), side.side(), room);
          if (error != null) return error;
          if (!seen.add(new Link(side.cell(), side.side()))) return what + " lists side " + side.cell().toShortString() + " " + side.side().getSerializedName() + " twice";
        }
        for (Extra extra : variant.extras()) {
          String error = checkLinks(what + " extra closed", extra.closed(), room);
          if (error != null) return error;
        }
      }
    }
    return null;
  }

  private DataResult<RoomGridSettings> validate() {
    for (int n = 0; n < layout.size(); n++) {
      Step step = layout.get(n);
      String name = "layout step " + n + " (" + step.type().getSerializedName() + ")";
      String error;
      if (step instanceof Fill fill) error = grid.contains(fill.box().from()) && grid.contains(fill.box().to()) ? null : name + " reaches outside the grid";
      else if (step instanceof CorridorWalk walk) error = grid.contains(walk.start()) ? null : name + " starts outside the grid";
      else if (step instanceof FillEnclosed enclosed) error = layer(name, enclosed.layer());
      else if (step instanceof CopyLayerBelow copy) error = layer(name, copy.layer());
      else if (step instanceof ClipToLayerBelow clip) error = layer(name, clip.layer());
      else if (step instanceof Stairwell stairwell) error = layer(name, stairwell.layer());
      else if (step instanceof FixedRoom fixed) error = checkVariants(name, fixed.variants(), List.of(fixed.size()));
      else if (step instanceof Rooms rooms) error = rooms(name, rooms);
      else throw new IllegalStateException("no room grid step check for " + step);
      if (error != null) return DataResult.error(() -> error);
    }
    for (Pass pass : pieces) {
      String error = pass.layer().map(layer -> layer("a pieces pass", layer)).orElse(null);
      if (error != null) return DataResult.error(() -> error);
    }
    return DataResult.success(this);
  }

  private String layer(String name, int layer) {
    return layer < grid.size().getY() ? null : name + " uses layer " + layer + " but the grid has " + grid.size().getY() + " layers";
  }

  private String rooms(String name, Rooms rooms) {
    String error = rooms.layer().map(layer -> layer(name, layer)).orElse(null);
    if (error != null) return error;
    if (rooms.carve().isPresent()) {
      Carve carve = rooms.carve().get();
      if (!grid.contains(carve.source())) return name + " carve source is outside the grid";
      Set<Link> exits = new HashSet<>();
      for (Link exit : carve.exits()) {
        if (!grid.contains(exit.cell())) return name + " exit cell " + exit.cell().toShortString() + " is outside the grid";
        if (!exits.add(exit)) return name + " lists exit " + exit.cell().toShortString() + " " + exit.side().getSerializedName() + " twice";
      }
    }
    for (int n = 0; n < rooms.fitters().size(); n++) {
      Fitter fitter = rooms.fitters().get(n);
      String fitterName = name + " fitter " + n;
      error = checkLinks(fitterName + " open", fitter.open(), fitter.size());
      if (error == null) error = checkLinks(fitterName + " closed", fitter.closed(), fitter.size());
      if (error == null) error = checkVariants(fitterName, fitter.variants(), fitter.sizes());
      if (error != null) return error;
    }
    return null;
  }
}
