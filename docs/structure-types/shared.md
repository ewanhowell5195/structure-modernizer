# Shared fields

These fields are used by more than one [structure type](README.md).

## `surrounding_biomes`

Requires every biome around the structure to be one of a set. Without it, only vanilla's biome check applies.

| Field | Type | Default | Description |
|---|---|---|---|
| `biomes` | biome, list or tag | required | Every biome within `radius`, at sea level, has to be one of these |
| `radius` | int, 0 to 256 | required | Radius in blocks |
| `chunk_offset` | offset | `0, 0` | Centre of the check, from the chunk's north-west corner |

```json
"surrounding_biomes": {
  "biomes": "#minecraft:required_ocean_monument_surrounding",
  "radius": 29,
  "chunk_offset": { "x": 9, "z": 9 }
}
```
## `vertical_placement`

Moves a finished structure up or down as a whole. Used by `limited_jigsaw`, `depth_first_jigsaw`, `branching_jigsaw` and `room_grid`.

| Field | Type | Default | Description |
|---|---|---|---|
| `type` | string | required | One of the types below |
| `offset` | int | `0` | How many blocks below sea level `below_sea_level` and `sea_level_to_surface` measure from |
| `min`, `max` | anchor | required for `inside_heights` | Y range for `inside_heights`. Not allowed with the other types |

| `type` | Where the structure goes |
|---|---|
| `below_sea_level` | Its top goes at a random height below sea level minus `offset`, staying above the bottom of the world |
| `sea_level_to_surface` | Its centre goes at a random height between sea level minus `offset` and the `WORLD_SURFACE_WG` height at its centre |
| `inside_heights` | Its bottom goes at a random height where the whole structure fits between `min` and `max`. If it does not fit, its bottom goes at `min` |

```json
"vertical_placement": {
  "type": "inside_heights",
  "max": 70,
  "min": 48
}
```
## `footprint`

Places the start of a `branching_jigsaw` or `room_grid` structure. The structure gets a random rotation, and the start's height is read from the four corners of the footprint. The footprint reaches out from the start and turns with the structure.

| Field | Type | Default | Description |
|---|---|---|---|
| `size_x`, `size_z` | int | required | Size of the footprint |
| `min_height` | anchor | required | The structure does not generate if the start height is below this |
| `max_height` | anchor | none | The structure does not generate if the start height is above this |
| `heightmap` | heightmap | `WORLD_SURFACE_WG` | Heightmap read at the corners |
| `sampling` | `lowest` or `mean` | `lowest` | Uses the lowest corner, or the mean of the four rounded down |

```json
"footprint": { "min_height": 60, "size_x": 5, "size_z": 5 }
```
