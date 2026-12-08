# `structure_modernizer:settled_template`

Places one template, without expanding its jigsaws.

1. It picks a setup by weight, then a template from that setup's `start_pool`.
2. It places the template at the chunk's north-west corner, with a random rotation around its centre.
3. The template starts at the height its `placement` gives, then moves down until enough of its corners are on the ground.

The chunk that holds the template's centre places all of it.

Used by: ruined portals.

It takes the [common fields](README.md#common-fields), plus:

| Field | Type | Default | Description |
|---|---|---|---|
| `setups` | list of at least 1 setup | required | See below |
| `mirror_chance` | float, 0 to 1 | `0` | Chance that the template is mirrored `front_back` |

A setup:

| Field | Type | Default | Description |
|---|---|---|---|
| `weight` | int, 1 or more | `1` | Chance of this setup being picked, against the others |
| `start_pool` | pool | required | Pool the template is picked from. Only `single_pool_element` entries, and types built on it, work |
| `placement` | object | required | See below |

`placement` sets the starting height with one of `height`, `buried_down_to` or `exposed`. Only one can be set. With none of them, the template starts on the surface at its centre.

| Field | Type | Default | Description |
|---|---|---|---|
| `heightmap` | heightmap | required | Heightmap for the surface, and for what counts as ground under the corners |
| `height` | height provider | none | Starting Y |
| `buried_down_to` | anchor | none | Starting Y is random, between this and the Y where the top of the template is level with the surface |
| `exposed` | int provider | none | Starting Y leaves this many blocks of the template above the surface |
| `floor` | anchor | required | The template is never lowered below this |
| `corners_on_ground` | int, 1 to 4 | required | The template moves down until this many of its 4 corners are on the ground |

```json
{
  "type": "structure_modernizer:settled_template",
  "biomes": "#minecraft:has_structure/ruined_portal_standard",
  "mirror_chance": 0.5,
  "setups": [
    {
      "placement": {
        "buried_down_to": { "above_bottom": 15 },
        "corners_on_ground": 3,
        "floor": { "above_bottom": 15 },
        "heightmap": "WORLD_SURFACE_WG"
      },
      "start_pool": "structure_modernizer:ruined_portal/underground",
      "weight": 1
    },
    {
      "placement": {
        "corners_on_ground": 3,
        "floor": { "above_bottom": 15 },
        "heightmap": "WORLD_SURFACE_WG"
      },
      "start_pool": "structure_modernizer:ruined_portal/surface",
      "weight": 1
    }
  ],
  "spawn_overrides": {},
  "step": "surface_structures"
}
```
