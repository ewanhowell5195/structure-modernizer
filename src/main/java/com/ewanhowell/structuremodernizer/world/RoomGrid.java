package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.world.RoomGridSettings.CellType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

public class RoomGrid {
  private static final Direction[] SIDES = Direction.values();

  public static final class Room {
    public final BlockPos min;
    private final BlockPos max;
    public final BlockPos origin;
    public final Direction door;
    public final List<RoomGridSettings.Variant> variants;
    private boolean stairs;

    private Room(BlockPos min, Vec3i size, BlockPos origin, Direction door, List<RoomGridSettings.Variant> variants) {
      this.min = min;
      this.max = min.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
      this.origin = origin;
      this.door = door;
      this.variants = variants;
    }

    public Vec3i size() {
      return new Vec3i(max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1);
    }

    public boolean stairs() {
      return stairs;
    }

    private List<BlockPos> cells() {
      return BlockPos.betweenClosedStream(min, max).map(BlockPos::immutable).toList();
    }
  }

  private final RoomGridSettings.Grid grid;
  private final RandomSource random;
  private final CellType[] types;
  private final int[] owner;
  private final boolean[] closed;
  private final boolean[] exit;
  private final List<Room> rooms = new ArrayList<>();

  public RoomGrid(RoomGridSettings settings, RandomSource random) {
    this.grid = settings.grid();
    this.random = random;
    int count = grid.size().getX() * grid.size().getY() * grid.size().getZ();
    types = new CellType[count];
    Arrays.fill(types, CellType.EMPTY);
    owner = new int[count];
    Arrays.fill(owner, -1);
    closed = new boolean[count * 6];
    exit = new boolean[count * 6];
    for (RoomGridSettings.Step step : settings.layout()) apply(step);
  }

  private int index(int x, int y, int z) {
    return (y * grid.size().getZ() + z) * grid.size().getX() + x;
  }

  private int index(Vec3i cell) {
    return index(cell.getX(), cell.getY(), cell.getZ());
  }

  private int face(Vec3i cell, Direction side) {
    return index(cell) * 6 + side.get3DDataValue();
  }

  private BlockPos cell(int index) {
    int x = index % grid.size().getX();
    int z = index / grid.size().getX() % grid.size().getZ();
    int y = index / (grid.size().getX() * grid.size().getZ());
    return new BlockPos(x, y, z);
  }

  private boolean contains(int x, int y, int z) {
    return x >= 0 && y >= 0 && z >= 0 && x < grid.size().getX() && y < grid.size().getY() && z < grid.size().getZ();
  }

  private CellType type(int x, int y, int z) {
    return contains(x, y, z) ? types[index(x, y, z)] : CellType.BLOCKED;
  }

  public CellType type(Vec3i cell) {
    return type(cell.getX(), cell.getY(), cell.getZ());
  }

  private void set(int x, int y, int z, CellType type) {
    if (contains(x, y, z)) types[index(x, y, z)] = type;
  }

  private void setIf(int x, int y, int z, CellType ifType, CellType type) {
    if (type(x, y, z) == ifType) set(x, y, z, type);
  }

  private void fillLayer(int y, CellType type) {
    for (int z = 0; z < grid.size().getZ(); z++) {
      for (int x = 0; x < grid.size().getX(); x++) set(x, y, z, type);
    }
  }

  public int owner(Vec3i cell) {
    return grid.contains(cell) ? owner[index(cell)] : -1;
  }

  public Room room(Vec3i cell) {
    int id = owner(cell);
    return id == -1 ? null : rooms.get(id);
  }

  public boolean isOpen(Vec3i cell, Direction side) {
    if (!type(cell).building() || closed[face(cell, side)]) return false;
    return exit[face(cell, side)] || type(cell.relative(side)).building();
  }

  private boolean isExit(Vec3i cell, Direction side) {
    return grid.contains(cell) && exit[face(cell, side)];
  }

  private void setClosed(BlockPos cell, Direction side, boolean value) {
    closed[face(cell, side)] = value;
    closed[face(cell.relative(side), side.getOpposite())] = value;
  }

  private void apply(RoomGridSettings.Step step) {
    if (step instanceof RoomGridSettings.Fill fill) {
      for (BlockPos cell : fill.box().positions()) set(cell.getX(), cell.getY(), cell.getZ(), fill.cell());
    } else if (step instanceof RoomGridSettings.CorridorWalk walk) {
      walk(walk.start().getX(), walk.start().getY(), walk.start().getZ(), walk.direction(), walk.walk().depth(), walk.walk());
    } else if (step instanceof RoomGridSettings.FillEnclosed enclosed) {
      while (fillEnclosed(enclosed)) {}
    } else if (step instanceof RoomGridSettings.CopyLayerBelow copy) {
      for (int z = 0; z < grid.size().getZ(); z++) {
        for (int x = 0; x < grid.size().getX(); x++) set(x, copy.layer(), z, type(x, copy.layer() - 1, z));
      }
    } else if (step instanceof RoomGridSettings.ClipToLayerBelow clip) {
      for (int z = 0; z < grid.size().getZ(); z++) {
        for (int x = 0; x < grid.size().getX(); x++) {
          if (!type(x, clip.layer() - 1, z).building()) set(x, clip.layer(), z, CellType.BLOCKED);
        }
      }
    } else if (step instanceof RoomGridSettings.Stairwell stairwell) {
      stairwell(stairwell);
    } else if (step instanceof RoomGridSettings.FixedRoom fixed) {
      List<BlockPos> anchors = fixed.position().positions();
      BlockPos anchor = anchors.get(random.nextInt(anchors.size()));
      claim(new Room(anchor, fixed.size(), anchor, null, fixed.variants()));
    } else if (step instanceof RoomGridSettings.Rooms rooms) {
      rooms(rooms);
    } else {
      throw new IllegalStateException("no room grid step handler for " + step);
    }
  }

  private void walk(int x, int y, int z, Direction heading, int depth, RoomGridSettings.Walk settings) {
    if (depth <= 0) return;
    set(x, y, z, CellType.CORRIDOR);
    setIf(x + heading.getStepX(), y, z + heading.getStepZ(), CellType.EMPTY, CellType.CORRIDOR);
    for (int attempts = 0; attempts < settings.turnAttempts(); attempts++) {
      Direction next = Direction.from2DDataValue(random.nextInt(4));
      if (next == heading.getOpposite()) continue;
      Integer oneIn = settings.turnOneIn().get(next);
      if (oneIn != null && random.nextInt(oneIn) != 0) continue;
      int nx = x + heading.getStepX();
      int nz = z + heading.getStepZ();
      if (type(nx + next.getStepX(), y, nz + next.getStepZ()) == CellType.EMPTY && type(nx + next.getStepX() * 2, y, nz + next.getStepZ() * 2) == CellType.EMPTY) {
        walk(nx + next.getStepX(), y, nz + next.getStepZ(), next, depth - 1, settings);
        break;
      }
    }
    Direction cw = heading.getClockWise();
    Direction ccw = heading.getCounterClockWise();
    setIf(x + cw.getStepX(), y, z + cw.getStepZ(), CellType.EMPTY, CellType.ROOM);
    setIf(x + ccw.getStepX(), y, z + ccw.getStepZ(), CellType.EMPTY, CellType.ROOM);
    setIf(x + heading.getStepX() + cw.getStepX(), y, z + heading.getStepZ() + cw.getStepZ(), CellType.EMPTY, CellType.ROOM);
    setIf(x + heading.getStepX() + ccw.getStepX(), y, z + heading.getStepZ() + ccw.getStepZ(), CellType.EMPTY, CellType.ROOM);
    setIf(x + heading.getStepX() * 2, y, z + heading.getStepZ() * 2, CellType.EMPTY, CellType.ROOM);
    setIf(x + cw.getStepX() * 2, y, z + cw.getStepZ() * 2, CellType.EMPTY, CellType.ROOM);
    setIf(x + ccw.getStepX() * 2, y, z + ccw.getStepZ() * 2, CellType.EMPTY, CellType.ROOM);
  }

  private boolean fillEnclosed(RoomGridSettings.FillEnclosed settings) {
    int y = settings.layer();
    boolean touched = false;
    for (int z = 0; z < grid.size().getZ(); z++) {
      for (int x = 0; x < grid.size().getX(); x++) {
        if (type(x, y, z) != CellType.EMPTY) continue;
        int direct = count(x + 1, y, z) + count(x - 1, y, z) + count(x, y, z + 1) + count(x, y, z - 1);
        if (direct >= settings.neighbors()) {
          set(x, y, z, CellType.ROOM);
          touched = true;
        } else if (direct == settings.cornerNeighbors()) {
          int diagonal = count(x + 1, y, z + 1) + count(x - 1, y, z + 1) + count(x + 1, y, z - 1) + count(x - 1, y, z - 1);
          if (diagonal <= settings.cornerMaxDiagonals()) {
            set(x, y, z, CellType.ROOM);
            touched = true;
          }
        }
      }
    }
    return touched;
  }

  private int count(int x, int y, int z) {
    return type(x, y, z).building() ? 1 : 0;
  }

  private void stairwell(RoomGridSettings.Stairwell settings) {
    int y = settings.layer();
    List<Room> candidates = new ArrayList<>();
    for (int z = 0; z < grid.size().getZ(); z++) {
      for (int x = 0; x < grid.size().getX(); x++) {
        BlockPos cell = new BlockPos(x, y - 1, z);
        Room room = room(cell);
        if (room != null && room.origin.equals(cell) && room.door != null && settings.sizes().contains(room.size())) candidates.add(room);
      }
    }
    if (candidates.isEmpty()) {
      fillLayer(y, CellType.BLOCKED);
      return;
    }
    Room room = candidates.get(random.nextInt(candidates.size()));
    room.stairs = true;
    for (int z = room.min.getZ(); z <= room.max.getZ(); z++) {
      for (int x = room.min.getX(); x <= room.max.getX(); x++) set(x, y, z, x == room.origin.getX() && z == room.origin.getZ() ? CellType.STAIRS : CellType.LANDING);
    }
    List<RoomGridSettings.Link> exits = new ArrayList<>();
    for (int z = room.min.getZ(); z <= room.max.getZ(); z++) {
      for (int x = room.min.getX(); x <= room.max.getX(); x++) {
        if (x == room.origin.getX() && z == room.origin.getZ()) continue;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
          BlockPos next = new BlockPos(x, y, z).relative(direction);
          if (type(next) == CellType.EMPTY) exits.add(new RoomGridSettings.Link(next, direction));
        }
      }
    }
    if (exits.isEmpty()) {
      fillLayer(y, CellType.BLOCKED);
      room.stairs = false;
      return;
    }
    RoomGridSettings.Link start = exits.get(random.nextInt(exits.size()));
    walk(start.cell().getX(), y, start.cell().getZ(), start.side(), settings.walk().depth(), settings.walk());
  }

  private void claim(Room room) {
    for (BlockPos cell : room.cells()) {
      if (type(cell) != CellType.ROOM) throw new IllegalStateException("room cell " + cell.toShortString() + " is " + type(cell).getSerializedName() + ", not room");
      if (owner[index(cell)] != -1) throw new IllegalStateException("room cell " + cell.toShortString() + " is already taken");
      owner[index(cell)] = rooms.size();
    }
    rooms.add(room);
  }

  private void rooms(RoomGridSettings.Rooms settings) {
    int fromY = settings.layer().orElse(0);
    int toY = settings.layer().orElse(grid.size().getY() - 1);
    List<BlockPos> cells = new ArrayList<>();
    for (int y = fromY; y <= toY; y++) {
      for (int z = 0; z < grid.size().getZ(); z++) {
        for (int x = 0; x < grid.size().getX(); x++) {
          if (type(x, y, z) == CellType.ROOM) cells.add(new BlockPos(x, y, z));
        }
      }
    }
    Util.shuffle(cells, random);
    settings.carve().ifPresent(carve -> carve(carve, cells));
    for (BlockPos cell : cells) {
      if (owner[index(cell)] != -1) continue;
      for (RoomGridSettings.Fitter fitter : settings.fitters()) {
        BlockPos[] box = fit(cell, fitter);
        if (box == null) continue;
        if (fitter.chance() < 1 && random.nextFloat() >= fitter.chance()) continue;
        Vec3i size = box[1].subtract(box[0]).offset(1, 1, 1);
        if (settings.door().isEmpty()) claim(new Room(box[0], size, box[0], null, fitter.variants()));
        else claimWithDoor(box[0], box[1], size, settings.door().get().to(), fitter.variants());
        break;
      }
    }
  }

  private BlockPos[] fit(BlockPos cell, RoomGridSettings.Fitter fitter) {
    for (RoomGridSettings.Corner corner : fitter.extend()) {
      for (Vec3i size : fitter.sizes()) {
        int x0 = corner.east ? cell.getX() : cell.getX() - size.getX() + 1;
        int z0 = corner.south ? cell.getZ() : cell.getZ() - size.getZ() + 1;
        BlockPos min = new BlockPos(x0, cell.getY(), z0);
        BlockPos max = min.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
        if (free(min, max) && matches(min, fitter.open(), fitter.closed())) return new BlockPos[]{min, max};
      }
    }
    return null;
  }

  private boolean free(BlockPos min, BlockPos max) {
    for (int y = min.getY(); y <= max.getY(); y++) {
      for (int z = min.getZ(); z <= max.getZ(); z++) {
        for (int x = min.getX(); x <= max.getX(); x++) {
          if (type(x, y, z) != CellType.ROOM || owner[index(x, y, z)] != -1) return false;
        }
      }
    }
    return true;
  }

  private void claimWithDoor(BlockPos min, BlockPos max, Vec3i size, List<CellType> to, List<RoomGridSettings.Variant> variants) {
    int y = min.getY();
    int doorX = random.nextBoolean() ? min.getX() : max.getX();
    int doorZ = random.nextBoolean() ? min.getZ() : max.getZ();
    int otherX = doorX == min.getX() ? max.getX() : min.getX();
    int otherZ = doorZ == min.getZ() ? max.getZ() : min.getZ();
    for (BlockPos corner : List.of(new BlockPos(doorX, y, doorZ), new BlockPos(otherX, y, otherZ), new BlockPos(otherX, y, doorZ), new BlockPos(doorX, y, otherZ))) {
      List<Direction> sides = new ArrayList<>();
      for (Direction direction : Direction.Plane.HORIZONTAL) {
        if (to.contains(type(corner.relative(direction)))) sides.add(direction);
      }
      if (sides.isEmpty()) continue;
      claim(new Room(min, size, corner, sides.get(random.nextInt(sides.size())), variants));
      return;
    }
    claim(new Room(min, size, min, null, variants));
  }

  private void carve(RoomGridSettings.Carve settings, List<BlockPos> cells) {
    for (RoomGridSettings.Link link : settings.exits()) exit[face(link.cell(), link.side())] = true;
    int source = index(settings.source());
    for (BlockPos cell : cells) {
      int closes = 0;
      int attempts = 0;
      while (closes < settings.closes() && attempts < settings.attempts()) {
        attempts++;
        Direction side = SIDES[random.nextInt(SIDES.length)];
        if (!isOpen(cell, side) || isExit(cell, side)) continue;
        BlockPos other = cell.relative(side);
        setClosed(cell, side, true);
        boolean[] reached = reachable(source);
        if (reached[index(cell)] && reached[index(other)]) closes++;
        else setClosed(cell, side, false);
      }
    }
  }

  private boolean[] reachable(int source) {
    boolean[] reached = new boolean[types.length];
    ArrayDeque<Integer> queue = new ArrayDeque<>();
    reached[source] = true;
    queue.add(source);
    while (!queue.isEmpty()) {
      BlockPos cell = cell(queue.poll());
      for (Direction side : SIDES) {
        if (!isOpen(cell, side) || isExit(cell, side)) continue;
        int next = index(cell.relative(side));
        if (reached[next]) continue;
        reached[next] = true;
        queue.add(next);
      }
    }
    return reached;
  }

  private boolean matches(BlockPos anchor, List<RoomGridSettings.Link> open, List<RoomGridSettings.Link> closed) {
    for (RoomGridSettings.Link link : open) {
      if (!isOpen(anchor.offset(link.cell()), link.side())) return false;
    }
    for (RoomGridSettings.Link link : closed) {
      if (isOpen(anchor.offset(link.cell()), link.side())) return false;
    }
    return true;
  }

  public boolean matches(Room room, RoomGridSettings.Extra extra) {
    return matches(room.min, List.of(), extra.closed()) && openings(room) >= extra.minOpenings();
  }

  private int openings(Room room) {
    int count = 0;
    int self = owner[index(room.min)];
    for (BlockPos cell : room.cells()) {
      for (Direction side : SIDES) {
        if (isOpen(cell, side) && (isExit(cell, side) || owner(cell.relative(side)) != self)) count++;
      }
    }
    return count;
  }
}
