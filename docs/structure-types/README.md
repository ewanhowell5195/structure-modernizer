# Structure types

These are the structure types this mod adds, for the `type` field of a structure JSON. See the [editing guide](../README.md#terms) for the terms and value formats used in these pages.

| Type | What it builds | Used by |
|---|---|---|
| [`jigsaw`](jigsaw.md) | A vanilla jigsaw structure, with extra options for placing the start piece | Swamp hut, desert pyramid, jungle temple, buried treasure, igloo, shipwrecks, ocean ruins, nether fossil |
| [`settled_template`](settled_template.md) | One template, lowered until it sits on the ground | Ruined portals |
| [`limited_jigsaw`](limited_jigsaw.md) | A jigsaw structure with limits on how many of each piece it places | Nether fortress, stronghold |
| [`depth_first_jigsaw`](depth_first_jigsaw.md) | A jigsaw structure that follows each branch to its end before starting the next | Mineshafts |
| [`branching_jigsaw`](branching_jigsaw.md) | A jigsaw structure built in branches that are kept or thrown away whole | End city |
| [`room_grid`](room_grid.md) | Rooms, corridors and walls laid out on a 3D grid of cells | Woodland mansion, ocean monument |

## Common fields

Every type takes the vanilla structure fields (`biomes`, `step`, `spawn_overrides` and `terrain_adaptation`), plus an optional [`surrounding_biomes`](shared.md#surrounding_biomes).

Some types also use these [shared fields](shared.md):

- [`vertical_placement`](shared.md#vertical_placement): moves the finished structure up or down
- [`footprint`](shared.md#footprint): places the start on the terrain and gives it a random rotation

## Piece types

The mod also registers the structure piece types `bounded_pool_element`, `legacy_template`, `room_grid` and `whole_template`. These are how its pieces are saved in chunks, and have nothing to set.
