# `structure_modernizer:limited_jigsaw`

A jigsaw structure with more control over how it grows:

- The order pieces grow in.
- How many elements each jigsaw tries.
- How far the structure can spread.
- Which pieces it must contain.

Its pools use [`limited_pool_element`](../pool-elements.md#structure_modernizerlimited_pool_element) to cap and space out pieces. It never uses the expansion hack, pool aliases or dimension padding.

Used by: nether fortress, stronghold.

It takes the [common fields](README.md#common-fields), plus:

| Field | Type | Default | Description |
|---|---|---|---|
| `start_pool` | pool | required | Pool of the start piece |
| `start_jigsaw_name` | id | none | Same as `minecraft:jigsaw` |
| `chunk_offset` | offset | `0, 0` | Where the start goes, from the chunk's north-west corner |
| `size` | int, 0 to 64 | required | Deepest depth a piece can be placed at |
| `start_height` | height provider | required | Y of the start |
| `max_distance_from_center` | int, 1 to 256 | required | How far pieces can reach sideways from the start piece |
| `max_vertical_distance_from_center` | int, 1 to 256 | same as `max_distance_from_center` | How far pieces can reach up or down from the start piece |
| `vertical_placement` | object | none | Moves the finished structure up or down. See [`vertical_placement`](shared.md#vertical_placement) |
| `uniform_random_expansion_order` | boolean | `false` | Each piece grows after a random delay from the piece it came from, instead of in order |
| `attempts_per_exit` | int, 0 to 150 | `0` | How many elements each jigsaw tries. `0` tries the whole pool, like vanilla |
| `misfit_continues_down_pool` | boolean | `false` | Changes how `attempts_per_exit` picks elements, see below. Does nothing while `attempts_per_exit` is `0` |
| `max_exit_distance` | int, 0 to 256 | `0` | Jigsaws further than this on X or Z from the start piece's north-west corner place nothing. `0` turns this off |
| `fallback_beyond_exit_distance` | boolean | `false` | Jigsaws past `max_exit_distance` still try their fallback pool. Needs `max_exit_distance` |
| `shuffled_fallback` | boolean | `false` | The fallback pool is shuffled like vanilla, instead of tried in file order. Needs `misfit_continues_down_pool` |
| `required_pieces` | map of group to int, 1 or more | `{}` | The structure must have at least this many pieces of each [group](../pool-elements.md#structure_modernizerlimited_pool_element). The layout is rebuilt, up to 1000 times, until it has them. After that the last layout is used |
| `skip_if_missing` | boolean | `false` | When no layout gets the required pieces, nothing generates. Needs `required_pieces` |
| `piece_margin` | int, 0 to 16 | `0` | Grows every piece's bounding box by this many blocks, so pieces stay further apart |
| `liquid_settings` | liquid settings | `apply_waterlogging` | Same as `minecraft:jigsaw` |

An element "runs out" when its [`available_while_below`](../pool-elements.md#structure_modernizerlimited_pool_element) limit is reached.

When `attempts_per_exit` is above 0 and `misfit_continues_down_pool` is off, each jigsaw shuffles its pool, removes elements that have run out, and tries only the first `attempts_per_exit`.

When `attempts_per_exit` is above 0 and `misfit_continues_down_pool` is on, each jigsaw works like this:

1. If any element in the pool has a `list`, the jigsaw picks one list by weight. Only that list's elements are used, and elements without a `list` are left out.
2. Each attempt picks an element by weight. Elements that share a `group` count as one entry, and one of them is then picked by weight. Elements that have run out are left out.
3. If the picked element does not fit, it tries the elements after it in the pool file, in order.
4. If the pick lands on an element blocked by `allow_in_row`, `min_depth` or `max_depth`, that attempt is used up.
5. A `minecraft:empty_pool_element` entry leaves the jigsaw empty, with the chance its weight gives it.
6. After placing an element that has `rotations`, it also tries the other elements of its group that have `rotations`.
7. It tries the fallback pool in file order, unless `shuffled_fallback` is on.

`only_after_group_misfit` and `fills_gap_within` elements only work with this setup.

```json
{
  "type": "structure_modernizer:limited_jigsaw",
  "attempts_per_exit": 5,
  "biomes": "#minecraft:has_structure/stronghold",
  "chunk_offset": { "x": 4, "z": 4 },
  "fallback_beyond_exit_distance": true,
  "liquid_settings": "ignore_waterlogging",
  "max_distance_from_center": 144,
  "max_exit_distance": 112,
  "max_vertical_distance_from_center": 54,
  "misfit_continues_down_pool": true,
  "piece_margin": 1,
  "required_pieces": {
    "portal_room": 1
  },
  "size": 51,
  "spawn_overrides": {},
  "start_height": { "absolute": 65 },
  "start_jigsaw_name": "structure_modernizer:stronghold/start_anchor",
  "start_pool": "structure_modernizer:stronghold/start",
  "step": "surface_structures",
  "terrain_adaptation": "bury",
  "uniform_random_expansion_order": true,
  "vertical_placement": {
    "type": "below_sea_level",
    "offset": 10
  }
}
```
