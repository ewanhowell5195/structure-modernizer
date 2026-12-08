# `structure_modernizer:jigsaw`

A `minecraft:jigsaw` structure with three optional extras. With none of them set, it works exactly like `minecraft:jigsaw`.

Used by: swamp hut, desert pyramid, jungle temple, buried treasure, igloo, shipwrecks, ocean ruins, nether fossil.

It takes every `minecraft:jigsaw` field, plus:

| Field | Type | Default | Description |
|---|---|---|---|
| `legacy_placement` | object | none | Places the start piece at a fixed spot in the chunk, and lets each piece find its own height. See [`legacy_placement`](#legacy_placement) |
| `scatter` | object | none | Places extra pieces around the start piece. See [`scatter`](#scatter) |
| `floor` | object | none | Starts the structure on a floor or under a ceiling. See [`floor`](#floor) |

`scatter` needs `legacy_placement`, with any `height.sampling` other than `column`. `legacy_placement` and `floor` cannot be used together.

## `legacy_placement`

When `legacy_placement` is set:

- `start_height`, `project_start_to_heightmap`, `start_jigsaw_name` and `dimension_padding` are ignored.
- The pools can only hold `single_pool_element` and `list_pool_element` entries, or types built on `single_pool_element`.
- Every piece except those placed with `column` sampling schedules a tick for each fluid block it places, unless its processors include [`update_shapes`](../processors.md#update_shapes).

| Field | Type | Default | Description |
|---|---|---|---|
| `orientations` | list of at least 1 orientation | never rotated or mirrored | One is picked at random. Each is `{ "rotation": ..., "mirror": ... }`, both defaulting to `none` |
| `chunk_offset` | offset | `0, 0` | Where the structure's north-west corner goes, from the chunk's north-west corner |
| `pivot` | offset | none | When set, the template's origin goes at `chunk_offset` plus this offset, turned by the picked rotation. When not set, the rotated template is moved so its north-west corner is at `chunk_offset` |
| `origin_y` | int | required | Which layer of the template lands on the sampled height. The template is placed this many blocks lower |
| `biome_check_heightmap` | heightmap | required | Heightmap that gives the Y of the biome check, at the chunk's centre |
| `height` | object | required | How the height is found. See [`height`](#height) |
| `lower_by` | int provider | `0` | Blocks the structure is lowered by after its height is found |
| `above_sea_level` | `{ size_x, size_z }` | none | The structure only generates when the north-west corner of a footprint this size is at or above sea level |
| `post_process` | blocks | none | Placed blocks of these types update their shape after the chunk generates. Cannot be used with `column` sampling |

## `height`

| Field | Type | Default | Description |
|---|---|---|---|
| `sampling` | string | required | How the height is found, see below |
| `heightmap` | heightmap | required | Heightmap that is read |
| `column` | offset | `0, 0` | The template column read by `descend`, `settled` and `column` |
| `onto` | list of block ids | `[]` | Blocks `descend` stops on |
| `sink` | float, 0 to 1 | `0` | Lowers the piece by this fraction of its own height |
| `per_chunk` | boolean | `false` | Finds the height again in every chunk the piece crosses, so each chunk's part of it sits at its own height |

| `sampling` | Height used |
|---|---|
| `average` | The mean height of the piece's columns inside the chunk being generated |
| `mean` | The mean height of every column under the piece |
| `lowest` | The lowest height under the piece |
| `descend` | Starts at the heightmap at `column` and moves down until the block below is one of `onto`. The piece is not placed if it finds none |
| `settled` | The height at `column`. If enough of the piece would hang more than 2 blocks over air, water or ice, it is one block above the lowest ground under the piece instead |
| `column` | The height at `column`, read when the structure is planned instead of when it generates. Cannot be used with mirrored orientations |

`average`, `mean`, `lowest` and `settled` only read columns within 16 blocks of the chunk being generated.

With `column` sampling, the start piece's jigsaws are expanded like a normal jigsaw structure. With every other mode, each piece finds its own height, and pieces made only of jigsaw blocks are left out. When any orientation is mirrored, the start templates cannot have jigsaw blocks.

```json
{
  "type": "structure_modernizer:jigsaw",
  "biomes": "#minecraft:has_structure/shipwreck_beached",
  "legacy_placement": {
    "biome_check_heightmap": "WORLD_SURFACE_WG",
    "height": {
      "heightmap": "WORLD_SURFACE_WG",
      "sampling": "lowest",
      "sink": 0.5
    },
    "lower_by": {
      "type": "minecraft:uniform",
      "max_inclusive": 2,
      "min_inclusive": 0
    },
    "orientations": [
      { "rotation": "none" },
      { "rotation": "clockwise_90" },
      { "rotation": "180" },
      { "rotation": "counterclockwise_90" }
    ],
    "origin_y": 0,
    "pivot": { "x": 4, "z": 15 }
  },
  "liquid_settings": "apply_waterlogging",
  "max_distance_from_center": 80,
  "size": 1,
  "spawn_overrides": {},
  "start_height": { "absolute": 0 },
  "start_pool": "structure_modernizer:shipwreck_beached",
  "step": "surface_structures",
  "use_expansion_hack": false
}
```

## `scatter`

Places extra pieces in the 8 cells around the start piece, like the small ruins around a large ocean ruin. Each piece gets a random free cell, a random rotation and a random template from `pool`, and finds its own height the same way as the start piece. A piece that would overlap the start piece is not placed.

| Field | Type | Default | Description |
|---|---|---|---|
| `pool` | pool | required | Pool the pieces are picked from |
| `chance` | float, 0 to 1 | `1` | Chance that anything is scattered at all |
| `count` | int provider | required | How many pieces are tried, up to 8 |
| `cell_size` | int, 1 or more | required | Size of each cell in blocks. Cells are measured from the start piece's north-west corner |
| `jitter` | int provider | `0` | Random offset added to each cell's X and Z |
| `around_group` | string | none | Only scatters when the start element is a [`limited_pool_element`](../pool-elements.md#structure_modernizerlimited_pool_element) with this `group` |
| `mirror_chance` | float, 0 to 1 | `0` | Chance that each piece is mirrored `front_back` |

```json
"scatter": {
  "around_group": "large",
  "cell_size": 16,
  "chance": 0.9,
  "count": { "type": "minecraft:uniform", "max_inclusive": 8, "min_inclusive": 4 },
  "jitter": { "type": "minecraft:uniform", "max_inclusive": 8, "min_inclusive": 1 },
  "pool": "structure_modernizer:ocean_ruin/cold_small"
}
```

## `floor`

Starts the structure on a floor, or hanging from a ceiling. `project_start_to_heightmap` is ignored.

1. It picks a random column in the chunk, and starts at the Y `start_height` gives.
2. It moves in `direction` until it finds air next to a block with a sturdy face towards it, or next to a block in `onto`.
3. The structure starts at that air block. If it reaches `stop_at` first, the structure does not generate.

For a structure that hangs from a ceiling, use `up` and put the `start_jigsaw_name` jigsaw at the top of the start template.

| Field | Type | Default | Description |
|---|---|---|---|
| `onto` | list of block ids | `[]` | Extra blocks that count as a floor |
| `direction` | `down` or `up` | `down` | Which way it searches |
| `stop_at` | anchor | sea level for `down`, the top of the world for `up` | Height where it gives up |

```json
{
  "type": "structure_modernizer:jigsaw",
  "biomes": "#minecraft:has_structure/nether_fossil",
  "floor": {
    "onto": ["minecraft:soul_sand"]
  },
  "max_distance_from_center": 80,
  "size": 1,
  "spawn_overrides": {},
  "start_height": {
    "type": "minecraft:uniform",
    "max_inclusive": { "below_top": 2 },
    "min_inclusive": { "absolute": 32 }
  },
  "start_pool": "structure_modernizer:nether_fossil",
  "step": "underground_decoration",
  "terrain_adaptation": "beard_thin",
  "use_expansion_hack": false
}
```
