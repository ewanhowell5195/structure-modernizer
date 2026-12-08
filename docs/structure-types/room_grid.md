# `structure_modernizer:room_grid`

Builds a structure on a 3D grid of cells.

1. The start is placed, either on the terrain with a `footprint` or as a jigsaw structure.
2. The `layout` steps run in order. They mark what each cell is and group cells into rooms.
3. Each pass in `pieces` goes through the cells and places a template wherever one of its rules matches.
4. The jigsaws in each placed template expand, using `jigsaws`.

Used by: woodland mansion, ocean monument.

It takes the [common fields](README.md#common-fields), plus:

| Field | Type | Default | Description |
|---|---|---|---|
| `footprint` | object | none | Places the start on the terrain with a random rotation. See [`footprint`](shared.md#footprint) |
| `chunk_offset` | offset | `0, 0` | Where the start goes, from the chunk's north-west corner. Only with `footprint` |
| `vertical_placement` | object | none | Moves the finished structure up or down. See [`vertical_placement`](shared.md#vertical_placement) |
| `grid` | object | required | See [Grid](#grid) |
| `layout` | list of steps | required | See [Layout steps](#layout-steps) |
| `pieces` | list of passes | required | See [Pieces](#pieces) |
| `jigsaws` | object | none | How far jigsaws in each placed template expand. `size` (int, 0 to 20) is the depth, and `max_distance` (int, 1 to 128) is the reach in blocks around the template. Both are required |

Without `footprint`, it takes every `minecraft:jigsaw` field instead, and the grid is placed at the jigsaw's start piece, with its rotation. The start piece has to come from a pool. These fields are also allowed then:

| Field | Type | Default | Description |
|---|---|---|---|
| `biome_check_heightmap` | heightmap | none | Moves the biome check to the chunk's centre, at this heightmap's height |
| `piece_bounds` | `[min_x, min_y, min_z, max_x, max_y, max_z]` | none | A box relative to the start, turned with it. Every piece that crosses it is cut off at its edges |
| `piece_bounds_chunk_offset` | offset | none | Before cutting, moves the whole structure so the north-west corner of `piece_bounds` is at this offset from the chunk's north-west corner. Needs `piece_bounds` |

Templates use the jigsaw's `liquid_settings`. With a `footprint`, they waterlog as vanilla templates do.

Every pool can only hold `single_pool_element`, `list_pool_element` and `empty_pool_element` entries, or types built on `single_pool_element`. An empty element places nothing.

## Grid

| Field | Type | Default | Description |
|---|---|---|---|
| `size` | `[x, y, z]`, each 1 to 64 | required | Size of the grid in cells |
| `cell_size` | `[x, y, z]`, each 1 to 64 | required | Size of a cell in blocks |
| `offset` | `[x, y, z]` | `[0, 0, 0]` | Where cell `[0, 0, 0]` is, from the start |
| `layer_y` | list of ints | none | Height of each layer, from the bottom up, added to `offset`. One value per layer. Without it, each layer is `cell_size` higher than the one below |

Cells are written `[x, y, z]`, with X east, Y up and Z south, before the structure is rotated. Each Y value is a layer.

- A box is `{ "from": [x, y, z], "to": [x, y, z] }`. `to` defaults to `from`.
- A link is `{ "cell": [x, y, z], "side": direction }`.

Every cell starts as `empty`, and cells outside the grid count as `blocked`.

| Cell | Meaning |
|---|---|
| `empty` | Not part of the structure yet |
| `blocked` | Never part of the structure |
| `corridor` | A corridor |
| `room` | A cell the [`rooms`](#rooms) step can group into a room |
| `hall` | Part of the structure, but never in a room |
| `stairs`, `landing` | A stairwell. See `stairwell` in [Layout steps](#layout-steps) |

On this page, "building cells" means every cell that is not `empty` or `blocked`.

A side of a cell is open when the cell is a building cell, the side has not been closed by carving, and it is an exit or leads to another building cell.

## Layout steps

Each step is an object with a `type`. A `layer` field is the Y value of the layer the step works on.

| `type` | Fields | What it does |
|---|---|---|
| `fill` | `cell` (cell type, required), `from` (`[x, y, z]`, required), `to` (`[x, y, z]`, defaults to `from`) | Sets every cell from `from` to `to` |
| `corridor_walk` | `start` (`[x, y, z]`, required), `direction` (horizontal direction, required), and the walk fields | Grows a corridor from `start`, on its layer |
| `fill_enclosed` | `layer` (required), `neighbors` (int, 1 to 5, required), `corner_neighbors` (int, 1 to 5, default `5`), `corner_max_diagonals` (int, 0 to 4, default `0`) | Turns `empty` cells into `room` cells, repeating until nothing changes. A cell changes when it has at least `neighbors` building cells next to it, or exactly `corner_neighbors` next to it and at most `corner_max_diagonals` diagonal to it |
| `copy_layer_below` | `layer` (required) | Copies the cells of the layer below |
| `clip_to_layer_below` | `layer` (required) | Every cell above a cell that is not a building cell becomes `blocked` |
| `stairwell` | `layer` (required), `sizes` (list of `[x, y, z]`, required), and the walk fields | Picks a random room on the layer below that has a door and one of `sizes`, and gives it stairs. On this layer, the cell above its door becomes `stairs` and the cells above the rest of it become `landing`. A corridor walk then starts from a random `empty` cell next to a `landing` cell. If there is no such room or cell, the whole layer becomes `blocked` |
| `fixed_room` | `size` (`[x, y, z]`, each 1 to 64, required), `position` (box, required), `variants` (list of 1 to 256 [variants](#variants), required) | Makes a room at a random cell of `position`, which becomes its north-west bottom cell. Every cell of the room has to be a `room` cell that is not in a room yet |
| `rooms` | See [`rooms`](#rooms) | Groups `room` cells into rooms |

The walk fields:

| Field | Type | Default | Description |
|---|---|---|---|
| `depth` | int, 0 to 64 | required | Number of corridor segments |
| `turn_attempts` | int, 0 to 64 | `8` | How many random directions each segment tries when looking for the next one |
| `turn_one_in` | map of horizontal direction to int, 2 to 1024 | `{}` | A turn in a listed direction is only taken one time in this many |

Each segment takes 2 cells in its direction, and the `empty` cells beside it become `room` cells. The walk never turns back on itself, and stops when none of the directions it tries has 2 `empty` cells ahead.

## `rooms`

| Field | Type | Default | Description |
|---|---|---|---|
| `layer` | int | none | The layer to group. Without it, every layer is grouped together |
| `carve` | object | none | Closes sides between cells first. See below |
| `fitters` | list of 1 to 256 fitters | required | See [Fitter](#fitter) |
| `door` | object | none | `to` (list of cell types, required). Gives each room a door to one of these cells |

1. The `room` cells are shuffled.
2. With `carve`, each cell in that order tries up to `attempts` of its sides at random, closing them until `closes` are closed. A side is only closed if both cells on it can still reach `source`. Exits and sides that are already closed are skipped, but still use up an attempt.
3. In the same order, each cell that is not in a room yet tries the fitters in list order. The first fitter that fits becomes a room. A cell where nothing fits stays out of any room.
4. With `door`, each new room checks its corner cells, starting from a random one, then the one opposite, then the other two. The first corner cell next to one of the `to` cells gets the door, on a random side that leads to one. A room with no such corner has no door.

`carve`:

| Field | Type | Default | Description |
|---|---|---|---|
| `source` | `[x, y, z]` | required | The cell every other cell has to stay connected to |
| `exits` | list of links | `[]` | Sides that always stay open and lead out of the grid |
| `closes` | int, 0 to 64 | required | How many sides each cell tries to close |
| `attempts` | int, 0 to 64 | required | How many sides each cell tries |

## Fitter

| Field | Type | Default | Description |
|---|---|---|---|
| `size` | `[x, y, z]`, each 1 to 64 | required | Room size in cells |
| `extend` | list of 1 to 4 corners | `["south_east"]` | Directions the room can grow from the cell: `south_east`, `south_west`, `north_west` and `north_east` |
| `turns` | boolean | `false` | Also tries the size with X and Z swapped. Cannot be used with `open` or `closed` |
| `open` | list of links | `[]` | Links that have to be open |
| `closed` | list of links | `[]` | Links that have to be closed |
| `chance` | float, 0 to 1 | `1` | Chance the fitter is used when it fits |
| `variants` | list of 1 to 256 variants | required | See [Variants](#variants) |

It tries each `extend` corner in order, and for each one the size, then the swapped size. It fits when every cell is a `room` cell that is not in a room yet, and the links match.

Links in fitters, variants and extras are relative to the room's north-west bottom cell, and have to be inside the room.

## Variants

| Field | Type | Default | Description |
|---|---|---|---|
| `when` | object | none | The rooms this variant is for. See below |
| `pool` | pool | required | The room template, built with every side open |
| `offset` | `[x, y, z]` | `[0, 0, 0]` | Where the template goes, in blocks from the room's north-west bottom cell |
| `rotation` | rotation | `none` | Turns the template around its corner at `offset` |
| `mirror` | mirror | `none` | Mirrors the template around its corner at `offset` |
| `sides` | list of sides | `[]` | Each is `{ "cell": [x, y, z], "side": direction, "closed": pool }`. When that side is not open, the `closed` template is added to the room. The side has to face out of the room |
| `extras` | list of extras | `[]` | Templates added when their conditions pass. See below |

`when`, all optional:

| Field | Type | Description |
|---|---|---|
| `size` | `[x, y, z]` | The room is this size. Has to be a size its fitter makes |
| `door` | `none` or link | The room has no door, or its door is on this cell and side |
| `stairs` | boolean | The room was or was not given stairs by a `stairwell` |

A room picks at random from the variants whose `when` matches. Every room has to match at least one.

An extra:

| Field | Type | Default | Description |
|---|---|---|---|
| `pool` | pool | required | Template added to the room |
| `chance` | float, 0 to 1 | `1` | Chance it is added when its conditions pass |
| `closed` | list of links | `[]` | Links that have to be closed |
| `min_openings` | int, 0 to 4096 | `0` | How many open sides leading out of the room, exits included, the room needs |

All of a room's templates are placed together as one piece.

## Pieces

Each pass is an object:

| Field | Type | Default | Description |
|---|---|---|---|
| `layer` | int | none | The layer it goes through. Without it, it goes through every layer from the bottom up |
| `rules` | list of 1 to 1024 rules | required | See below |

Passes run in order. Each pass goes through its cells north to south, then west to east, and on each cell places every rule that matches, in list order. Where templates overlap, the one placed last wins.

A rule:

| Field | Type | Default | Description |
|---|---|---|---|
| `pool` | pool | none | Template placed at the cell |
| `room` | boolean | `false` | Places the cell's room instead, on the cell with its door, or on its north-west bottom cell when it has no door |
| `offset` | `[x, y, z]` | `[0, 0, 0]` | Where the template goes, in blocks from the cell's north-west bottom corner |
| `rotation` | rotation | `none` | Turns the template around its corner at `offset` |
| `mirror` | mirror | `none` | Mirrors the template around its corner at `offset` |
| `when` | list of conditions | `[]` | All of them have to pass |

A rule needs either `pool` or `room`. A `room` rule cannot use `offset`, `rotation` or `mirror`, as the room's variant sets them.

A condition:

| Field | Type | Default | Description |
|---|---|---|---|
| `cell` | `[x, y, z]` | `[0, 0, 0]` | The cell it checks, from the current cell |
| `is` | list of cell types | none | The cell is one of these |
| `same_room` | boolean | none | The cell is or is not in the same room as the current cell. Two cells in no room count as the same room |
| `door` | horizontal direction | none | The cell has its room's door, on this side |
| `within` | box | none | The cell is inside this box, in grid cells |
| `invert` | boolean | `false` | The condition passes when the checks fail |

A condition needs at least one of `is`, `same_room`, `door` and `within`, and all of the ones it has have to pass.

## Examples

A building on the terrain, cut down from `data/minecraft/worldgen/structure/mansion.json`. The real file has three floors, a variant for every door position, and passes for the walls, roof, corridors and interior walls.

```json
{
  "type": "structure_modernizer:room_grid",
  "biomes": "#minecraft:has_structure/woodland_mansion",
  "chunk_offset": { "x": 7, "z": 7 },
  "footprint": { "min_height": 60, "size_x": 5, "size_z": 5 },
  "grid": { "size": [11, 3, 11], "cell_size": [8, 8, 8], "offset": [-64, 0, -32], "layer_y": [-1, 8, 19] },
  "jigsaws": { "max_distance": 16, "size": 1 },
  "layout": [
    { "type": "fill", "cell": "hall", "from": [7, 0, 4], "to": [8, 0, 5] },
    { "type": "fill", "cell": "blocked", "from": [9, 0, 2], "to": [10, 0, 7] },
    { "type": "corridor_walk", "start": [7, 0, 2], "direction": "west", "depth": 6, "turn_attempts": 8, "turn_one_in": { "east": 2 } },
    { "type": "fill_enclosed", "layer": 0, "neighbors": 3, "corner_neighbors": 2, "corner_max_diagonals": 1 },
    {
      "type": "rooms",
      "layer": 0,
      "door": { "to": ["corridor"] },
      "fitters": [
        {
          "size": [1, 1, 1],
          "variants": [
            { "when": { "door": "none" }, "pool": "structure_modernizer:woodland_mansion/ground_floor/rooms/1x1_secret" },
            { "when": { "door": { "cell": [0, 0, 0], "side": "east" } }, "pool": "structure_modernizer:woodland_mansion/ground_floor/rooms/1x1" },
            { "when": { "door": { "cell": [0, 0, 0], "side": "north" } }, "pool": "structure_modernizer:woodland_mansion/ground_floor/rooms/1x1", "offset": [0, 0, 6], "rotation": "counterclockwise_90" }
          ]
        }
      ]
    }
  ],
  "pieces": [
    {
      "layer": 0,
      "rules": [
        {
          "pool": "structure_modernizer:woodland_mansion/ground_floor/corridor",
          "when": [{ "is": ["corridor"] }]
        },
        {
          "pool": "structure_modernizer:woodland_mansion/ground_floor/wall",
          "offset": [7, 0, 0],
          "when": [{ "is": ["corridor", "room", "hall"] }, { "cell": [1, 0, 0], "is": ["empty", "blocked"] }]
        },
        { "room": true }
      ]
    }
  ],
  "spawn_overrides": {},
  "step": "surface_structures"
}
```

A maze inside a jigsaw shell, cut down from `data/minecraft/worldgen/structure/monument.json`. The real file has more fitters, a side on every outward face of each room, and a fixed entry room.

```json
{
  "type": "structure_modernizer:room_grid",
  "biomes": "#minecraft:has_structure/ocean_monument",
  "start_pool": "structure_modernizer:monument/body",
  "start_jigsaw_name": "structure_modernizer:monument/center",
  "start_height": { "absolute": 40 },
  "size": 20,
  "max_distance_from_center": 80,
  "liquid_settings": "ignore_waterlogging",
  "piece_bounds": [-9, 0, -22, 48, 22, 35],
  "piece_bounds_chunk_offset": { "x": -29, "z": -29 },
  "grid": { "size": [5, 3, 4], "cell_size": [8, 4, 8] },
  "jigsaws": { "max_distance": 1, "size": 1 },
  "layout": [
    { "type": "fill", "cell": "room", "from": [0, 0, 0], "to": [4, 1, 3] },
    { "type": "fill", "cell": "room", "from": [1, 2, 0], "to": [3, 2, 1] },
    {
      "type": "fixed_room",
      "size": [2, 2, 2],
      "position": { "from": [0, 0, 2], "to": [3, 0, 2] },
      "variants": [{ "pool": "structure_modernizer:monument/room/core" }]
    },
    {
      "type": "rooms",
      "carve": {
        "source": [2, 0, 0],
        "exits": [
          { "cell": [2, 2, 0], "side": "up" },
          { "cell": [0, 1, 0], "side": "north" },
          { "cell": [4, 1, 0], "side": "north" }
        ],
        "closes": 2,
        "attempts": 5
      },
      "fitters": [
        {
          "size": [2, 1, 1],
          "open": [{ "cell": [0, 0, 0], "side": "east" }],
          "variants": [
            {
              "pool": "structure_modernizer:monument/room/double_x/open",
              "sides": [
                { "cell": [0, 0, 0], "side": "west", "closed": "structure_modernizer:monument/room/double_x/closed_000_west" },
                { "cell": [1, 0, 0], "side": "east", "closed": "structure_modernizer:monument/room/double_x/closed_100_east" }
              ]
            }
          ]
        },
        {
          "size": [1, 1, 1],
          "variants": [
            {
              "pool": "structure_modernizer:monument/room/simple_2/open",
              "sides": [
                { "cell": [0, 0, 0], "side": "north", "closed": "structure_modernizer:monument/room/simple_2/closed_north" }
              ],
              "extras": [
                {
                  "pool": "structure_modernizer:monument/room/simple_pillar",
                  "chance": 0.5,
                  "closed": [{ "cell": [0, 0, 0], "side": "up" }, { "cell": [0, 0, 0], "side": "down" }],
                  "min_openings": 2
                }
              ]
            }
          ]
        }
      ]
    }
  ],
  "pieces": [{ "rules": [{ "room": true }] }],
  "spawn_overrides": {},
  "step": "surface_structures"
}
```
