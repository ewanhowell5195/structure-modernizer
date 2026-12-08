# `structure_modernizer:depth_first_jigsaw`

A jigsaw structure that follows each jigsaw to the end of its chain before going back for the next one.

- Each jigsaw picks one element from its pool by weight. If it does not fit, the jigsaw tries the `only_after_group_misfit` elements of its group. If none of those fit either, the jigsaw stays empty.
- It does not use fallback pools.
- It does not rotate the start piece, unless `rotate_start` is on.
- It moves the finished structure up or down as a whole.
- If the start pool picks `minecraft:empty_pool_element`, the structure does not generate.

From [`limited_pool_element`](../pool-elements.md#structure_modernizerlimited_pool_element) it uses `group`, `only_after_group_misfit`, `mirror` and `rotations`.

Used by: mineshafts.

It takes the [common fields](README.md#common-fields), plus:

| Field | Type | Default | Description |
|---|---|---|---|
| `start_pool` | pool | required | Pool of the start piece |
| `chunk_offset` | offset | `0, 0` | Where the start goes, from the chunk's north-west corner |
| `start_height` | height provider | required | Height the structure is built at, before it is moved |
| `biome_check_offset` | offset | required | Where the biome is checked, from the chunk's north-west corner. The Y is `start_height` after the structure is moved |
| `size` | int, 0 to 64 | required | Pieces deeper than this are not placed |
| `pool_depth` | map of pool id to int, 1 to 64 | `{}` | How much depth a piece from each pool adds. Pools that are not listed add 1 |
| `max_distance_from_center` | int, 1 to 256 | required | Jigsaws that lead further than this on X or Z from the start piece's north-west corner are not expanded |
| `floor_depth` | int, 0 to 16 | `0` | This many bottom layers of every piece are ignored when checking for overlaps, and the start piece is placed this much lower |
| `vertical_placement` | object | required | Moves the finished structure up or down. See [`vertical_placement`](shared.md#vertical_placement) |
| `alternative_exits` | boolean | `false` | When several jigsaws in one piece share a `name`, only one of them is picked at random and expanded. Jigsaws named `minecraft:empty`, or with the pool `minecraft:empty`, are not affected |
| `rotate_start` | boolean | `false` | Gives the start piece a random rotation around the start |
| `liquid_settings` | liquid settings | `apply_waterlogging` | Same as `minecraft:jigsaw` |

```json
{
  "type": "structure_modernizer:depth_first_jigsaw",
  "alternative_exits": true,
  "biome_check_offset": { "x": 8, "z": 0 },
  "biomes": "#minecraft:has_structure/mineshaft",
  "chunk_offset": { "x": 2, "z": 2 },
  "floor_depth": 1,
  "liquid_settings": "ignore_waterlogging",
  "max_distance_from_center": 80,
  "pool_depth": {
    "structure_modernizer:mineshaft/side_pieces": 2
  },
  "size": 9,
  "spawn_overrides": {},
  "start_height": { "absolute": 50 },
  "start_pool": "structure_modernizer:mineshaft/rooms",
  "step": "underground_structures",
  "vertical_placement": {
    "type": "below_sea_level",
    "offset": 10
  }
}
```
