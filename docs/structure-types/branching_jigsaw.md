# `structure_modernizer:branching_jigsaw`

A jigsaw structure built in branches.

- A [`branch_pool_element`](../pool-elements.md#structure_modernizerbranch_pool_element) with `branch` set starts a new branch.
- It builds each branch in full, then throws it away if it overlaps anything already placed.
- It does not check pieces in the same branch for overlaps with each other.
- Each jigsaw places one element from its pool. It does not use fallback pools.

Its [`footprint`](shared.md#footprint) places the start.

Used by: end city.

It takes the [common fields](README.md#common-fields), plus:

| Field | Type | Default | Description |
|---|---|---|---|
| `start_pool` | pool | required | Pool of the start piece |
| `start_jigsaw_name` | id | none | The start piece is moved so this jigsaw is at the start |
| `chunk_offset` | offset | `0, 0` | Where the start goes, from the chunk's north-west corner |
| `size` | int, 0 to 64 | required | Deepest branch depth |
| `footprint` | object | required | See [`footprint`](shared.md#footprint) |
| `vertical_placement` | object | none | Moves the finished structure up or down. See [`vertical_placement`](shared.md#vertical_placement) |

```json
{
  "type": "structure_modernizer:branching_jigsaw",
  "biomes": "#minecraft:has_structure/end_city",
  "chunk_offset": { "x": 7, "z": 7 },
  "footprint": { "min_height": 60, "size_x": 5, "size_z": 5 },
  "size": 8,
  "spawn_overrides": {},
  "start_jigsaw_name": "structure_modernizer:end_city/anchor",
  "start_pool": "structure_modernizer:end_city/start",
  "step": "surface_structures"
}
```
