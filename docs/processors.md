# Processors

Every processor here is in the `structure_modernizer` namespace. A lot of them replace [marker blocks](README.md#what-to-edit) in the template. See the [editing guide](README.md#value-formats) for the value formats, such as blocks and block state.

| Processor | What it does |
|---|---|
| [`fill_column`](#fill_column) | Builds a column down from each marker to the ground |
| [`floor_matching`](#floor_matching) | Moves each column of a piece onto the floor, such as an uneven cave floor |
| [`bury`](#bury) | Covers a template with the terrain around it |
| [`ground_spread`](#ground_spread) | Spreads blocks over the ground around a template |
| [`grow_above`](#grow_above) | Places a block above some of the template's blocks |
| [`vines`](#vines) | Hangs vines on a template |
| [`support_column`](#support_column) | Holds up a marker with a pillar below it or a chain above it |
| [`require`](#require) | Keeps a block only when a test passes |
| [`require_ceiling`](#require_ceiling) | Keeps a group of blocks only when all of it is under a ceiling |
| [`below_surface`](#below_surface) | Keeps a block only when it is underground |
| [`first_below_terrain`](#first_below_terrain) | Keeps a block only when the template before it is not buried |
| [`avoid_liquid`](#avoid_liquid) | Drops a piece that touches liquid, or is in certain biomes |
| [`random_attempts`](#random_attempts) | Keeps a few of the listed blocks and removes the rest |
| [`random_marker_block`](#random_marker_block) | Places one block at one random marker |
| [`seeded_rule`](#seeded_rule) | `minecraft:rule`, with its randomness tied to the block position |
| [`weighted_list`](#weighted_list) | Runs one processor list picked by weight |
| [`temperature`](#temperature) | Runs different processors in cold and warm biomes |
| [`spawn_entity`](#spawn_entity) | Spawns an entity at each marker |
| [`attach_entities`](#attach_entities) | Attaches item frames and similar to the block they are placed at |
| [`post_process`](#post_process) | Schedules shape updates and ticks for placed blocks |
| [`update_shapes`](#update_shapes) | Updates block shapes as the template is placed |

A piece that crosses several chunks gets processed once for each chunk. "The chunk being generated" below means the chunk currently being processed.

The random rolls of a processor come from the world seed, its own settings and a position. That position is the block's for `seeded_rule`, and the piece's for every other processor. Two processors with the same settings make the same rolls at the same position.

## Terrain

### `fill_column`

Fills the column under each marker down through `replaceable` blocks, until it reaches something else. It does not place the marker itself.

Used by: swamp hut, desert pyramid, nether fortress, ocean monument, woodland mansion.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Marker blocks the columns start at |
| `pillar` | block state | required | Block the column is made of |
| `replaceable` | blocks | required | Blocks the column can go through |
| `start_below` | boolean | `false` | The column starts one block below the marker, instead of at it |
| `cap` | block state | none | Block placed at the marker. Needs `start_below`. Without it, the marker's position keeps whatever the world has there |

```json
{
  "processor_type": "structure_modernizer:fill_column",
  "blocks": "minecraft:red_nether_bricks",
  "cap": "minecraft:nether_bricks",
  "start_below": true,
  "pillar": "minecraft:nether_bricks",
  "replaceable": "#structure_modernizer:column_replaceable"
}
```

### `floor_matching`

Moves each column of a piece up or down so it sits on the floor at that column. Unlike `minecraft:terrain_matching`, it reads the blocks in the world, so it follows cave floors.

The template's bottom layer lines up with the floor block, and the layer above it sits on the floor. For each column, it checks the world at the piece's bottom layer:

- If that block is open, it searches down for the first block that is not.
- Otherwise, it searches up for the last block below an open one.

Open blocks are air, and replaceable blocks without liquid, such as grass and glow lichen. The block found must have a sturdy top face, or be in `onto`. If it is not, or nothing is found within `max_distance`, the column is removed.

With `jigsaw` set, the whole piece moves together instead, by the amount found under the jigsaw block with that name. If no floor is found there, the whole piece is removed. The jigsaw can have pool `minecraft:empty`, so it only marks the column.

| Field | Type | Default | Description |
|---|---|---|---|
| `max_distance` | integer, 1 to 64 | required | How far a column can move up or down |
| `offset` | integer | `0` | Blocks added to the height of every column |
| `onto` | list of block ids | `[]` | Extra blocks that count as a floor |
| `jigsaw` | id | none | Name of the jigsaw block that the whole piece is measured under. The template must have exactly one jigsaw with this name |

```json
{
  "processor_type": "structure_modernizer:floor_matching",
  "max_distance": 8
}
```

### `bury`

Covers a template with the terrain around it.

- A marker that lands in an `open` block becomes a copy of the world block at the position of the template block next to it. If that world block is open too, the marker becomes `otherwise`.
- If the block under the marker is open, it copies the world block under that template block instead. Markers on top of the template skip this.
- A marker that lands in any other block is not placed, so the world block stays.

Used by: buried treasure.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Marker blocks the template is wrapped in |
| `otherwise` | block state | required | Used when there is no terrain to copy |
| `open` | blocks on 26.1 and newer, list of block states on 1.21.11 and older | required | Blocks that count as open. On 1.21.11 and older a state only matches when every property is equal, and the mod lists water and lava at level 0 |

```json
{
  "processor_type": "structure_modernizer:bury",
  "blocks": "minecraft:sand",
  "otherwise": "minecraft:sand",
  "open": ["minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:water", "minecraft:lava"]
}
```

### `ground_spread`

Spreads blocks over the ground around the template, getting thinner further out, and grows roots of them down into the ground.

Used by: ruined portal.

| Field | Type | Default | Description |
|---|---|---|---|
| `heightmap` | heightmap | required | Heightmap for the surface |
| `follow_surface` | boolean | required | `true` places on the surface of each column. `false` places at the bottom of the template, or at the surface where that is lower |
| `chance_by_distance` | list of at least 1 float, 0 to 1 | required | The chance to place in a column, by its distance from the template's centre (X distance plus Z distance). Columns past the end of the list get nothing |
| `full_width` | int, 0 or more | required | The template width the spread is sized for. Narrower templates pull the spread in by a random amount |
| `max_height_difference` | int, 0 or more | required | Columns where the block would be placed further than this from the bottom of the template are skipped |
| `state` | block state provider | required | Block that is placed |
| `immune` | blocks | required | Blocks that are never replaced. Air is never replaced either |
| `roots` | object | required | See below |

`roots`:

| Field | Type | Default | Description |
|---|---|---|---|
| `from` | blocks | required | Blocks in the template's bottom layer that also grow roots |
| `chance` | float, 0 to 1 | required | Chance of each further block down |
| `max_depth` | int, 0 or more | required | Most blocks a root goes down |
| `replace_all` | boolean | `false` | Roots can replace any block, including air and `immune` blocks. The mod sets it on 26.2 and older |

```json
{
  "processor_type": "structure_modernizer:ground_spread",
  "heightmap": "WORLD_SURFACE_WG",
  "follow_surface": false,
  "chance_by_distance": [1, 1, 1, 1, 1, 1, 1, 0.9, 0.9, 0.8, 0.7, 0.6, 0.4, 0.2],
  "full_width": 16,
  "max_height_difference": 3,
  "immune": "#structure_modernizer:ruined_portal/spread_immune",
  "roots": {
    "from": "minecraft:netherrack",
    "chance": 0.5,
    "max_depth": 8
  },
  "state": {
    "type": "minecraft:weighted",
    "entries": [
      { "data": "minecraft:netherrack", "weight": 93 },
      { "data": "minecraft:magma_block", "weight": 7 }
    ]
  }
}
```

### `grow_above`

Places a block in the air above some of the template's blocks.

Used by: ruined portal.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Blocks it can grow on |
| `state` | block state | required | Block that is placed |
| `chance` | float, 0 to 1 | required | Chance for each block |

```json
{
  "processor_type": "structure_modernizer:grow_above",
  "blocks": "minecraft:netherrack",
  "chance": 0.5,
  "state": {
    "id": "minecraft:jungle_leaves",
    "properties": {
      "distance": "7",
      "persistent": "true",
      "waterlogged": "false"
    }
  }
}
```

### `vines`

Hangs vines on the template. Each block in the template's box picks one random horizontal side, and gets a vine there if that side is a full face with air next to it.

Used by: ruined portal.

| Field | Type | Default | Description |
|---|---|---|---|
| `vine` | block id | required | Vine block. It needs `north`, `east`, `south` and `west` properties |

```json
{
  "processor_type": "structure_modernizer:vines",
  "vine": "minecraft:vine"
}
```

### `support_column`

Holds up each marker that is over a gap.

1. The marker becomes `cap`.
2. It looks down for a floor and up for a ceiling at the same time, through `replaceable` blocks.
3. If it reaches a floor first, it builds a pillar down to it. If it reaches a ceiling first, it places a post above the marker and a chain from the post up to the ceiling.

A marker that is on a world block with a sturdy top is removed.

Used by: mineshafts.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Marker blocks |
| `cap` | block state | required | Block placed at the marker |
| `pillar` | block state | required | Block of the pillar going down |
| `max_pillar_height` | int | required | How far down it looks for a floor |
| `post` | block state | required | Block placed above the marker when it hangs from a ceiling |
| `chain` | block state | required | Block between the post and the ceiling |
| `max_chain_height` | int | required | How far up it looks for a ceiling |
| `replaceable` | blocks | required | Blocks it looks through |
| `pillar_avoids` | blocks | `[]` | Blocks that stop the search downwards, so no pillar is built onto them |

```json
{
  "processor_type": "structure_modernizer:support_column",
  "blocks": ["minecraft:black_stained_glass"],
  "cap": "minecraft:oak_planks",
  "pillar": "minecraft:oak_log",
  "max_pillar_height": 20,
  "post": "minecraft:oak_fence",
  "chain": "minecraft:iron_chain",
  "max_chain_height": 50,
  "replaceable": "#structure_modernizer:column_replaceable",
  "pillar_avoids": ["minecraft:lava"]
}
```

## Conditions

These keep a block only when a check passes. A block that fails becomes `otherwise`, or is not placed if there is no `otherwise`.

### `require`

Keeps a block only when a test passes at its position. A block that passes becomes `state`, if that is set.

Used by: dungeon, mineshafts.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Blocks that are checked |
| `test` | object | required | A test with a `type`, see below |
| `state` | block state | the block itself | Block placed when the test passes |
| `otherwise` | block state | none | Block placed when the test fails |

| Test `type` | Fields | Passes when |
|---|---|---|
| `block` | `side` (`self` or `below`, required), `predicate` (`solid`, `solid_render` or `not_air`, required), `include_piece` (boolean, default `false`) | The block at `side` is solid, a full opaque block, or anything but air. `self` is the block being replaced, and `below` is the one under it. Normally only blocks already in the world are tested. With `include_piece`, the template's own block is tested where it has one |
| `sturdy_neighbors` | `min` (int, 0 to 6, required) | At least `min` of the six blocks next to it have a sturdy face towards it. Blocks that are one of `blocks` do not count, and neither do world blocks outside the chunk being generated |
| `face_sturdy` | `face` (direction, required) | The world block at the position has a sturdy face on `face` |
| `attached` | `blocks` (blocks, required) | The block it hangs from is one of `blocks`. That is the block on the opposite side to its `facing`. The template's own block is tested where it has one, otherwise the block in the world. A block with no `facing` is an error |
| `always` | none | Always |
| `not` | `test` (test, required) | `test` fails |

```json
{
  "processor_type": "structure_modernizer:require",
  "blocks": ["minecraft:rail"],
  "test": {
    "type": "block",
    "side": "below",
    "predicate": "solid_render",
    "include_piece": true
  },
  "otherwise": "minecraft:cave_air"
}
```

```json
{
  "processor_type": "structure_modernizer:require",
  "blocks": ["minecraft:brown_stained_glass"],
  "test": {
    "type": "not",
    "test": { "type": "face_sturdy", "face": "up" }
  },
  "state": "minecraft:oak_planks"
}
```

### `require_ceiling`

Checks connected groups of the listed blocks together, and the whole group passes or fails. A group fails if:

- Any block in it has air above it, or a position above it outside the chunk being generated.
- It spans fewer than `min_span` blocks on both X and Z.

Used by: mineshafts.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Blocks that are checked |
| `links` | blocks | none | Blocks that join groups together and count towards the checks, but are never replaced |
| `min_span` | int | `0` | Fewest blocks a group has to span on X or Z |
| `otherwise` | block state | none | Block placed when the check fails |

```json
{
  "processor_type": "structure_modernizer:require_ceiling",
  "blocks": ["minecraft:oak_planks", "minecraft:oak_fence"],
  "links": ["minecraft:green_stained_glass", "minecraft:light_blue_stained_glass"],
  "min_span": 3,
  "otherwise": "minecraft:cave_air"
}
```

### `below_surface`

Keeps a block only when it is below the top block of its column.

Used by: mineshafts.

| Field | Type | Default | Description |
|---|---|---|---|
| `heightmap` | heightmap | required | Heightmap for the surface |
| `blocks` | blocks | required | Blocks that are checked |
| `otherwise` | block state | none | Block placed when the check fails |

```json
{
  "processor_type": "structure_modernizer:below_surface",
  "heightmap": "OCEAN_FLOOR_WG",
  "blocks": ["minecraft:brown_stained_glass", "minecraft:black_stained_glass"]
}
```

### `first_below_terrain`

From each listed block, it steps backwards through the template by `step` at a time. The block fails if any of those earlier positions is below the generator's base terrain.

Used by: mineshafts.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Blocks that are checked |
| `step` | `[x, y, z]` | required | Distance between the positions checked, in template coordinates. No value can be negative, and they cannot all be `0` |
| `heightmap` | heightmap | required | Heightmap for the terrain |
| `otherwise` | block state | none | Block placed when the check fails |

```json
{
  "processor_type": "structure_modernizer:first_below_terrain",
  "blocks": ["minecraft:red_stained_glass"],
  "step": [0, 0, 5],
  "heightmap": "OCEAN_FLOOR_WG",
  "otherwise": "minecraft:cyan_stained_glass"
}
```

### `avoid_liquid`

Places nothing from the piece if it touches liquid, or if it is in one of the listed biomes. It checks the faces of a box one block bigger than the piece on each side and above. It checks once per chunk, on the part of the piece inside that chunk.

Used by: mineshafts.

| Field | Type | Default | Description |
|---|---|---|---|
| `depth` | int | `1` | How far below the piece the box reaches |
| `biomes` | biome, list or tag | none | Biomes the piece is never placed in |

```json
{
  "processor_type": "structure_modernizer:avoid_liquid",
  "depth": 1,
  "biomes": "#minecraft:mineshaft_blocking"
}
```

## Random picks

### `random_attempts`

Keeps a few of the listed blocks, and turns the rest into `otherwise`. It makes `count` attempts. Each attempt tries up to `tries` random candidates, and keeps the first one that has exactly `solid_neighbors` solid blocks on its four sides.

Used by: dungeon.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Candidate blocks |
| `count` | int, 0 or more | required | Number of attempts, which is the most blocks that are kept |
| `tries` | int, 1 or more | required | Candidates tried in each attempt |
| `solid_neighbors` | int, 0 to 4 | required | How many solid blocks a candidate needs on its four sides |
| `face_away` | boolean | `false` | A kept block with one solid neighbour is turned to face away from it. The blocks need a horizontal `facing` |
| `otherwise` | block state | required | Block every other candidate becomes |

```json
{
  "processor_type": "structure_modernizer:random_attempts",
  "blocks": "minecraft:chest",
  "count": 2,
  "tries": 3,
  "solid_neighbors": 1,
  "face_away": true,
  "otherwise": "minecraft:cave_air"
}
```

### `random_marker_block`

Removes every marker, then places one block at one randomly picked marker. It only places the block in air that the template does not fill.

Used by: nether fossil, on 1.21.6 and newer.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Marker blocks |
| `state` | block state | required | Block that is placed |
| `chance` | float, 0 to 1 | `1` | Chance that anything is placed |
| `offset` | `[x, y, z]` | `[0, 0, 0]` | Offset from the marker to the placed block |
| `random_rotation` | boolean | `false` | Gives the block a random rotation |

```json
{
  "processor_type": "structure_modernizer:random_marker_block",
  "blocks": "minecraft:structure_void",
  "state": "minecraft:dried_ghast",
  "chance": 0.5,
  "offset": [0, 1, 0],
  "random_rotation": true
}
```

### `seeded_rule`

Works like `minecraft:rule`, but its random rolls come from the world seed and the block's position.

Used by: dungeon, mineshafts, stronghold.

| Field | Type | Default | Description |
|---|---|---|---|
| `rules` | list of processor rules | required | Same as `minecraft:rule` |

```json
{
  "processor_type": "structure_modernizer:seeded_rule",
  "rules": [
    {
      "input_predicate": {
        "predicate_type": "minecraft:random_block_match",
        "block": "minecraft:mossy_cobblestone",
        "probability": 0.25
      },
      "location_predicate": {
        "predicate_type": "minecraft:always_true"
      },
      "output_state": "minecraft:cobblestone"
    }
  ]
}
```

On 1.19.4 and older, processor rules have `output_nbt` instead of `block_entity_modifier`, in `seeded_rule` and `minecraft:rule` alike. Two keys in it stand in for the newer modifiers:

| `output_nbt` | Same as |
|---|---|
| `{ "structure_modernizer:keep": true }` | `minecraft:passthrough` |
| `{ "structure_modernizer:append": <nbt> }` | `minecraft:append_static` with that nbt |

Any other `output_nbt` replaces the block's nbt, and leaving it out clears it, as in vanilla.

### `weighted_list`

Picks one processor list by weight for the whole piece, and runs it.

Used by: mineshafts.

| Field | Type | Default | Description |
|---|---|---|---|
| `lists` | list of at least 1 entry | required | Each entry is `{ "processors": processor list, "weight": int }` |

```json
{
  "processor_type": "structure_modernizer:weighted_list",
  "lists": [
    { "processors": "structure_modernizer:mineshaft/corridor_plain", "weight": 132 },
    { "processors": "structure_modernizer:mineshaft/corridor_rails", "weight": 69 },
    { "processors": "structure_modernizer:mineshaft/corridor_spider_0", "weight": 2 }
  ]
}
```

### `temperature`

Runs one of two lists of processors, depending on whether the biome at the piece is cold enough to snow.

Used by: ruined portal.

| Field | Type | Default | Description |
|---|---|---|---|
| `cold` | list of processors | `[]` | Processors for cold biomes |
| `warm` | list of processors | `[]` | Processors for every other biome |

```json
{
  "processor_type": "structure_modernizer:temperature",
  "cold": [],
  "warm": [
    {
      "processor_type": "minecraft:rule",
      "rules": [
        {
          "input_predicate": {
            "predicate_type": "minecraft:random_block_match",
            "block": "minecraft:netherrack",
            "probability": 0.07
          },
          "location_predicate": {
            "predicate_type": "minecraft:always_true"
          },
          "output_state": "minecraft:magma_block"
        }
      ]
    }
  ]
}
```

## Entities

### `spawn_entity`

Spawns an entity at each marker inside the chunk being generated. A mob gets the same setup as any mob a structure spawns, then `entity` goes on top of that. Add `"PersistenceRequired": true` to `entity` for a mob that never despawns.

Used by: mineshafts, ocean ruins.

| Field | Type | Default | Description |
|---|---|---|---|
| `blocks` | blocks | required | Marker blocks |
| `entity` | entity NBT | required | Entity data, with its type in `id` |
| `state` | block state | none | Block the marker becomes. Without it, the marker becomes air above sea level, and water at or below it |

```json
{
  "processor_type": "structure_modernizer:spawn_entity",
  "blocks": ["minecraft:yellow_stained_glass"],
  "entity": {
    "id": "minecraft:chest_minecart",
    "LootTable": "minecraft:chests/abandoned_mineshaft"
  },
  "state": "minecraft:rail"
}
```

### `attach_entities`

26.2 and older. For each template entity that has `TileX`, `TileY` and `TileZ`, such as an item frame, sets them to the block the entity is placed at. It has no fields.

Used by: end city.

```json
{ "processor_type": "structure_modernizer:attach_entities" }
```

## Updates

### `post_process`

Schedules updates for the placed blocks inside the chunk being generated.

Used by: nether fortress, stronghold, mineshafts, ocean ruins.

| Field | Type | Default | Description |
|---|---|---|---|
| `update_shapes` | blocks | none | These blocks update their shape after the chunk generates, so they connect to the blocks around them |
| `block_ticks` | object | none | `blocks` (blocks, required) get a block tick after `delay` ticks (int, 0 or more, default `0`) |
| `fluid_ticks` | object | none | Placed blocks holding one of `fluids` (fluids, required) get a fluid tick, so the fluid starts flowing |

```json
{
  "processor_type": "structure_modernizer:post_process",
  "update_shapes": "#structure_modernizer:shape_check",
  "fluid_ticks": {
    "fluids": "#structure_modernizer:flow_check"
  }
}
```

```json
{
  "processor_type": "structure_modernizer:post_process",
  "block_ticks": {
    "blocks": ["minecraft:sand", "minecraft:gravel", "minecraft:suspicious_gravel"],
    "delay": 2
  }
}
```

### `update_shapes`

Places the template the same way vanilla places its template structures. The placed blocks and the blocks around them update their shapes as the template is placed, so fences and bars connect to the terrain and grass under snow turns snowy. Without it, blocks keep the shapes saved in the template, like in jigsaw structures.

Used by: shipwreck, ocean ruins, igloo, nether fossil, ruined portal, woodland mansion.

| Field | Type | Default | Description |
|---|---|---|---|
| `skip` | blocks | `[]` | Placed blocks that do not update their own shape or the shapes of the blocks around them |

```json
{
  "processor_type": "structure_modernizer:update_shapes",
  "skip": ["minecraft:chest"]
}
```

## Tags

The mod ships these tags for its processors.

| Tag | Type | Values | Used for |
|---|---|---|---|
| `structure_modernizer:shape_check` | block | nether brick, oak, spruce, dark oak, pale oak (1.21.2 and newer), acacia, birch and jungle fences, iron bars, torches, wall torches, ladders | `update_shapes` in `post_process`, and `post_process` in `legacy_placement` |
| `structure_modernizer:flow_check` | fluid | `#minecraft:water`, `#minecraft:lava` | `fluid_ticks` in `post_process` |
| `structure_modernizer:column_replaceable` | block | air, cave air, void air, water, lava, bubble columns, glow lichen, seagrass, tall seagrass | `replaceable` in `fill_column` and `support_column` |
| `structure_modernizer:mineshaft/supports` | block | oak planks, oak fences, oak logs, iron chains (chains on 1.21.8 and older) | Blocks protected by `minecraft:protected_blocks` in mineshafts |
| `structure_modernizer:mineshaft_mesa/supports` | block | dark oak planks, dark oak fences, dark oak logs, iron chains (chains on 1.21.8 and older) | The same, for mesa mineshafts |
| `structure_modernizer:ruined_portal/spread_immune` | block | `#minecraft:features_cannot_replace`, obsidian, lava | `immune` in `ground_spread` |
| `structure_modernizer:ruined_portal/spread_immune_nether` | block | `#minecraft:features_cannot_replace`, obsidian | `immune` in `ground_spread`, in the nether |
