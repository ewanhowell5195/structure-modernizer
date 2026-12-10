# Features

These are the feature types this mod adds. See the [editing guide](README.md#terms) for the terms used here.

| Feature type | What it places | Used by |
|---|---|---|
| [`enclosed_room`](#structure_modernizerenclosed_room) | A room from a pool, where the spot is closed in | Dungeon |
| [`template`](#structure_modernizertemplate) | One template. 26.2 and older | Desert well |
| [`overlay`](#structure_modernizeroverlay) | Several placed features at one position. 26.2 and older | Desert well |
| [`end_spikes`](#structure_modernizerend_spikes) | The obsidian pillars around the main End island | End spikes |
| [`anchored_template`](#structure_modernizeranchored_template) | Templates lined up on an anchor position | End gateways, exit portal |

On 26.3 and newer a feature JSON is at `data/minecraft/worldgen/feature/<name>.json`, with its fields at the top level. On 26.2 and older it is a configured feature, and its fields go in a `config` object.

## `structure_modernizer:enclosed_room`

Places a room picked from a pool, if the spot is closed in. The room is centred on the feature's position with its floor one block below it, and is never rotated.

The room is only placed if:

- Every block in the bottom and top layers of the room's box is solid.
- The room has between `min_openings` and `max_openings` openings. An opening is a position on the edge of the box, one block above the floor, where that block and the one above it are both air.

Used by: dungeon (`minecraft:monster_room`).

| Field | Type | Default | Description |
|---|---|---|---|
| `rooms` | pool | required | Pool the room is picked from |
| `min_openings` | int, 0 or more | required | Fewest openings allowed |
| `max_openings` | int, 0 or more | required | Most openings allowed |

`data/minecraft/worldgen/feature/monster_room.json`:

```json
{
  "type": "structure_modernizer:enclosed_room",
  "max_openings": 5,
  "min_openings": 1,
  "rooms": "structure_modernizer:dungeon"
}
```

On 26.2 and older, at `data/minecraft/worldgen/configured_feature/monster_room.json`:

```json
{
  "type": "structure_modernizer:enclosed_room",
  "config": {
    "max_openings": 5,
    "min_openings": 1,
    "rooms": "structure_modernizer:dungeon"
  }
}
```

Each entry in the dungeon pool is a `minecraft:list_pool_element` of a room template and a spawner template, each with its own processor list. The spawner's mob comes from the `structure_modernizer:dungeon/spawner` processor list. It does not use NeoForge's `neoforge:monster_room_mobs` data map.

```json
{
  "element": {
    "element_type": "minecraft:list_pool_element",
    "elements": [
      {
        "element_type": "minecraft:single_pool_element",
        "location": "structure_modernizer:dungeon/room_5x5",
        "processors": "structure_modernizer:dungeon/room",
        "projection": "rigid"
      },
      {
        "element_type": "minecraft:single_pool_element",
        "location": "structure_modernizer:dungeon/spawner_5x5",
        "processors": "structure_modernizer:dungeon/spawner",
        "projection": "rigid"
      }
    ],
    "projection": "rigid"
  },
  "weight": 1
}
```

## `structure_modernizer:template`

26.2 and older. Places one template, centred on the feature's position on X and Z, with its bottom layer at the position's Y.

Used by: desert well (`minecraft:desert_well`).

| Field | Type | Default | Description |
|---|---|---|---|
| `templates` | weighted list of at least 1 template | required | Each entry is `{ "data": { "id": template }, "weight": int }`. One is picked by weight and placed with a random rotation |
| `processors` | processor list | none | Processors run on the template |
| `liquid_settings` | `apply_waterlogging` or `ignore_waterlogging` | `apply_waterlogging` | Whether placed blocks become waterlogged when there is already water there |
| `update_shapes` | boolean | `true` | Placed blocks, and the blocks next to them, update their shapes. With `false`, blocks are placed exactly as saved and the blocks next to them are left alone |

## `structure_modernizer:overlay`

26.2 and older. Places every feature in `features` at the feature's position, in order.

Used by: desert well (`minecraft:desert_well`).

| Field | Type | Default | Description |
|---|---|---|---|
| `features` | placed feature, list or tag, at least 1 | required | The features that are placed. Each one runs its own placement modifiers, starting from the position |

`data/minecraft/worldgen/configured_feature/desert_well.json`, cut down to the well and the first of its two suspicious sand features:

```json
{
  "type": "structure_modernizer:overlay",
  "config": {
    "features": [
      {
        "feature": {
          "type": "structure_modernizer:template",
          "config": {
            "templates": [{ "data": { "id": "structure_modernizer:desert_well/well" }, "weight": 1 }],
            "liquid_settings": "ignore_waterlogging",
            "update_shapes": false
          }
        },
        "placement": [
          { "type": "structure_modernizer:offset", "x": 0, "y": -2, "z": 0 }
        ]
      },
      {
        "feature": {
          "type": "structure_modernizer:template",
          "config": {
            "templates": [{ "data": { "id": "structure_modernizer:desert_well/suspicious_sand" }, "weight": 1 }],
            "liquid_settings": "ignore_waterlogging",
            "update_shapes": false,
            "processors": {
              "processors": [
                {
                  "processor_type": "minecraft:rule",
                  "rules": [
                    {
                      "input_predicate": { "predicate_type": "minecraft:block_match", "block": "minecraft:suspicious_sand" },
                      "location_predicate": { "predicate_type": "minecraft:always_true" },
                      "output_state": { "Name": "minecraft:suspicious_sand" },
                      "block_entity_modifier": { "type": "minecraft:append_loot", "loot_table": "minecraft:archaeology/desert_well" }
                    }
                  ]
                }
              ]
            }
          }
        },
        "placement": [
          {
            "type": "structure_modernizer:randomly_selected",
            "placements": [
              { "type": "structure_modernizer:offset", "x": 0, "y": -1, "z": 0 },
              { "type": "structure_modernizer:offset", "x": 1, "y": -1, "z": 0 },
              { "type": "structure_modernizer:offset", "x": 0, "y": -1, "z": 1 },
              { "type": "structure_modernizer:offset", "x": -1, "y": -1, "z": 0 },
              { "type": "structure_modernizer:offset", "x": 0, "y": -1, "z": -1 }
            ]
          }
        ]
      }
    ]
  }
}
```

On 1.19.4 and older the list holds only the well.

The placed feature `minecraft:desert_well` finds the spot. After vanilla's rarity, square and heightmap placement, it:

1. Moves up one block.
2. Moves down to the first block that is not air.
3. Only places the well there if that block is sand, and none of the 25 columns under the well has air in both of the two blocks below the sand's level.

## `structure_modernizer:end_spikes`

Places the obsidian pillars around the main End island, each with an end crystal on top. The pillars are vanilla's for the world's seed: ten in a ring around 0, 0, each one of ten sizes with its own radius and height, and two of them caged. It places each pillar when the feature runs in the chunk that holds that pillar's centre.

It places the template for the pillar's size without rotation. The template's north-west corner goes at the pillar's centre minus its radius on X and Z, and its top layer goes 10 blocks above the pillar's height. It then spawns the crystal one block above the pillar's height, on bedrock and in fire. On 1.20.1 and older there is no fire.

Used by: end spikes (`minecraft:end_spike`). When the dragon is respawned, the dragon fight rebuilds the pillars with the same templates.

| Field | Type | Default | Description |
|---|---|---|---|
| `pillars` | list of 10 templates | required | The template for each size, shortest first |
| `crystal_invulnerable` | boolean | `false` | Whether the crystals take no damage |
| `crystal_beam_target` | block position | none | Where the crystals' beams point |

`data/minecraft/worldgen/feature/end_spike.json`, cut down to the first two pillars:

```json
{
  "type": "structure_modernizer:end_spikes",
  "pillars": [
    "structure_modernizer:end_spike/pillar_0",
    "structure_modernizer:end_spike/pillar_1"
  ]
}
```

## `structure_modernizer:anchored_template`

Places one or more templates without rotation, so the `anchor` position in them lands on the feature's position.

Used by:

- End gateways (`minecraft:end_gateway_return` and `minecraft:end_gateway_delayed`).
- The exit portal (`minecraft:end_podium_active` and `minecraft:end_podium_inactive`, or `structure_modernizer:end_podium_active` and `structure_modernizer:end_podium_inactive` on 26.2 and older).

The dragon fight builds the exit portal from the `end_podium` features, and new gateways from `end_gateway_delayed`. When a player enters a gateway, the game builds its partner from `end_gateway_delayed`, with an exit back to the first gateway.

| Field | Type | Default | Description |
|---|---|---|---|
| `anchor` | block position | required | The position in the templates that is placed at the feature's position |
| `layers` | list of at least 1 layer | required | Templates placed in order. Each is `{ "template": template, "drop_replaced": blocks }` |
| `exit` | block position | none | Where every end gateway in the layers leads |
| `exact` | boolean | `false` | Players leaving those gateways arrive exactly at `exit`, instead of on the highest block near it |

`drop_replaced` is empty by default. Where a layer would place one of those blocks over a different block, it breaks the block already there first, and that block drops its items.

`data/minecraft/worldgen/feature/end_podium_active.json`:

```json
{
  "type": "structure_modernizer:anchored_template",
  "anchor": [4, 1, 4],
  "layers": [
    {
      "template": "structure_modernizer:end_podium/active",
      "drop_replaced": ["minecraft:air", "minecraft:end_portal", "minecraft:end_stone"]
    },
    { "template": "structure_modernizer:end_podium/pillar" }
  ]
}
```

On 1.21.4 and older the exit portal has no `drop_replaced`.

# Placement modifiers

These are 26.2 and older.

## `structure_modernizer:offset`

Moves the position by a number of blocks on each axis.

| Field | Type | Default | Description |
|---|---|---|---|
| `x` | int provider, -16 to 16 | required | Blocks moved on X |
| `y` | int provider, -16 to 16 | required | Blocks moved on Y |
| `z` | int provider, -16 to 16 | required | Blocks moved on Z |

```json
{ "type": "structure_modernizer:offset", "x": 0, "y": -2, "z": 0 }
```

## `structure_modernizer:randomly_selected`

Runs one placement modifier, picked at random with an equal chance for each.

| Field | Type | Default | Description |
|---|---|---|---|
| `placements` | list of at least 1 placement modifier | required | The modifiers one is picked from |

```json
{
  "type": "structure_modernizer:randomly_selected",
  "placements": [
    { "type": "structure_modernizer:offset", "x": 0, "y": -1, "z": 0 },
    { "type": "structure_modernizer:offset", "x": 1, "y": -1, "z": 0 }
  ]
}
```
