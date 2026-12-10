# Editing guide

## Where the files are

Each structure has a structure JSON (or a feature JSON for features) in the `minecraft` namespace. Its pools, processor lists and templates are in the `structure_modernizer` namespace, using the names below. A name ending in `/` is a folder.

| Structure | Structure or feature JSON | Pools | Processor lists | Templates |
|---|---|---|---|---|
| Swamp hut | `swamp_hut` | `swamp_hut` | `swamp_hut` | `swamp_hut` |
| Desert pyramid | `desert_pyramid` | `desert_pyramid` | `desert_pyramid/` | `desert_pyramid/` |
| Jungle temple | `jungle_pyramid` | `jungle_temple` | `jungle_temple` | `jungle_temple` |
| Buried treasure | `buried_treasure` | `buried_treasure` | `buried_treasure` | `buried_treasure` |
| Igloo | `igloo` | `igloo/` | `update_shapes` | `igloo/` |
| Shipwreck | `shipwreck`, `shipwreck_beached` | `shipwreck`, `shipwreck_beached` | `update_shapes` | `shipwreck/` |
| Ocean ruins | `ocean_ruin_cold`, `ocean_ruin_warm` | `ocean_ruin/` | `ocean_ruin/` | `ocean_ruin/` |
| Ruined portal | `ruined_portal`, `ruined_portal_<variant>` | `ruined_portal/` | `ruined_portal/` | vanilla's `minecraft:ruined_portal/` |
| Nether fossil | `nether_fossil` | `nether_fossil` | `nether_fossil` | `nether_fossil/` |
| End city | `end_city` | `end_city/` | `end_city` (26.2 and older) | `end_city/` |
| Mineshaft | `mineshaft` | `mineshaft/` | `mineshaft/` | `mineshaft/` |
| Mesa mineshaft | `mineshaft_mesa` | `mineshaft_mesa/` | `mineshaft_mesa/` | `mineshaft_mesa/` |
| Nether fortress | `fortress` | `fortress/` | `fortress/` | `fortress/` |
| Stronghold | `stronghold` | `stronghold/` | `stronghold/` | `stronghold/` |
| Ocean monument | `monument` | `monument/` | `monument/` | `monument/` |
| Woodland mansion | `mansion` | `woodland_mansion/` | `woodland_mansion/` | `woodland_mansion/` |
| Dungeon | `monster_room` (feature) | `dungeon` | `dungeon/` | `dungeon/` |
| Desert well, 26.2 and older | `desert_well` (feature) | none | none | `desert_well/` |
| End spikes | `end_spike` (feature) | none | none | `end_spike/` |
| End gateway | `end_gateway_return`, `end_gateway_delayed` (features) | none | none | `end_gateway/` |
| Exit portal | `end_podium_active`, `end_podium_inactive` (features) | none | none | `end_podium/` |

The full paths are:

| File | Path |
|---|---|
| Structure JSON | `data/minecraft/worldgen/structure/<name>.json` |
| Feature JSON on 26.3 and newer | `data/minecraft/worldgen/feature/<name>.json` |
| Feature JSON on 26.2 and older | `data/minecraft/worldgen/configured_feature/<name>.json`, and `placed_feature` for the desert well. The exit portal is at `data/structure_modernizer/worldgen/configured_feature/<name>.json` |
| Pools | `data/structure_modernizer/worldgen/template_pool/<name>` |
| Processor lists | `data/structure_modernizer/worldgen/processor_list/<name>` |
| Templates | `data/structure_modernizer/structure/<name>`, or `structures` on 1.20.6 and older |
| Tags | `data/structure_modernizer/tags/<type>/<name>.json`, or `tags/blocks` and `tags/fluids` on 1.20.6 and older |

The biome tags and structure sets are vanilla's, and the mod does not change them.

## What to edit

| To change | Edit |
|---|---|
| The buildings or rooms that are placed | The templates, or the pools that pick them |
| Which blocks are swapped, aged or removed when it generates | The processor lists |
| Where it generates, its height, size or layout rules | The structure JSON. Its `type` is explained in [structure types](structure-types/README.md) |
| Which biomes it generates in | Vanilla's `#minecraft:has_structure/<name>` biome tag |
| How often it generates | Vanilla's structure set |

A lot of templates have marker blocks in them, such as coloured stained glass. A processor turns these into something else when the structure generates. `/place template` does not run processors, so it shows the raw markers. Use `/place structure` to see the finished result.

## Terms

| Term | Meaning |
|---|---|
| Template | An `.nbt` structure file |
| Piece | One template placed in a structure |
| Start piece | The first piece of a structure. Every other piece grows from it |
| Pool | A template pool. It lists the templates a jigsaw can place, each with a weight |
| Element | One entry in a pool |
| Jigsaw | A jigsaw block in a template, where another piece can attach |
| Depth | How many pieces away from the start piece a piece is. The start piece is depth 0, a piece attached to it is depth 1, and so on |
| Fallback pool | The pool a jigsaw tries when nothing from its main pool fits |
| Fits | A piece fits when it does not overlap any piece already placed |
| North-west corner | The corner with the lowest X and lowest Z, of a chunk or a box |
| Marker | A placeholder block in a template that a processor replaces |
| The chunk being generated | The chunk a piece is being placed into. A piece that crosses several chunks is placed one chunk at a time |

## Value formats

| Type | Format |
|---|---|
| Blocks | A block id, a list of block ids, or a block tag such as `"#minecraft:logs"` |
| Block state | On 26.3 and newer, a block id, or `{ "id": id, "properties": { ... } }`. On 26.2 and older, `{ "Name": id, "Properties": { ... } }`. Properties that are left out use their defaults. The examples in these docs use the 26.3 format |
| Block state provider | A vanilla block state provider. On 26.2 and older the `minecraft:simple` and `minecraft:weighted` types are `minecraft:simple_state_provider` and `minecraft:weighted_state_provider` |
| Offset | `{ "x": int, "z": int }`, both required |
| Cell or position | `[x, y, z]`, or `[x, y]` for a 2D grid |
| Anchor | An absolute Y as an int, or a vertical anchor such as `{ "above_bottom": 20 }` |
| Int provider | A vanilla int provider: a plain int, or an object such as `{ "type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 2 }`. On 1.20.4 and older, a `uniform`, `biased_to_bottom`, `clamped` or `clamped_normal` provider has its fields in a `value` object: `{ "type": "minecraft:uniform", "value": { "min_inclusive": 0, "max_inclusive": 2 } }` |
| Height provider | A vanilla height provider, as used by `start_height` in `minecraft:jigsaw` |
| Heightmap | A heightmap name such as `WORLD_SURFACE_WG` or `OCEAN_FLOOR_WG` |
