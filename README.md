<p align="center"><img src="logo.png" width="600" alt="Structure Modernizer"></p>

<p align="center">
  <a href="https://modrinth.com/mod/structure-modernizer"><img src="https://img.shields.io/modrinth/dt/structure-modernizer?logo=modrinth&label=Modrinth&color=00AF5C" alt="Modrinth"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/structure-modernizer"><img src="https://img.shields.io/curseforge/dt/1863625?logo=curseforge&label=CurseForge&color=F16436" alt="CurseForge"></a>
</p>

# Structure Modernizer

This mod turns Minecraft's hardcoded structures into datapack files, so you can edit them like any other jigsaw structure!

Each structure is rebuilt from templates, template pools and processor lists, and keeps its vanilla id. They follow the same rules as vanilla and look the same on average, but a seed will not give the exact same layout as vanilla. See [differences from vanilla](#differences-from-vanilla).

## Requirements

| Minecraft | Loaders | Java |
|---|---|---|
| 26.4.1 | Fabric, NeoForge | 25 |
| 26.4 | Fabric | 25 |
| 26.1 to 26.3 | Fabric, NeoForge | 25 |
| 1.20.6 to 1.21.11 | Fabric, NeoForge | 21 |
| 1.20.5 | Fabric | 21 |
| 1.20.4 | Fabric, NeoForge | 17 |
| 1.20.3 | Fabric | 17 |
| 1.20.2 | Fabric, NeoForge | 17 |
| 1.20.1 | Fabric, Forge | 17 |
| 1.20 | Fabric | 17 |
| 1.19.2 to 1.19.4 | Fabric, Forge | 17 |
| 1.19 to 1.19.1 | Fabric | 17 |

Put the jar for your Minecraft version and loader in your `mods` folder. Fabric also needs Fabric API.

## Converted structures

| Structure | Ids |
|---|---|
| Swamp hut | `minecraft:swamp_hut` |
| Desert pyramid | `minecraft:desert_pyramid` |
| Jungle temple | `minecraft:jungle_pyramid` |
| Buried treasure | `minecraft:buried_treasure` |
| Igloo | `minecraft:igloo` |
| Shipwreck | `minecraft:shipwreck`, `minecraft:shipwreck_beached` |
| Ocean ruins | `minecraft:ocean_ruin_cold`, `minecraft:ocean_ruin_warm` |
| Ruined portal | `minecraft:ruined_portal` and its `_desert`, `_jungle`, `_mountain`, `_nether`, `_ocean` and `_swamp` variants |
| Nether fossil | `minecraft:nether_fossil` |
| End city | `minecraft:end_city` |
| Mineshaft | `minecraft:mineshaft`, `minecraft:mineshaft_mesa` |
| Nether fortress | `minecraft:fortress` |
| Stronghold | `minecraft:stronghold` |
| Ocean monument | `minecraft:monument` |
| Woodland mansion | `minecraft:mansion` |
| Dungeon | `minecraft:monster_room` (feature) |
| Desert well, 26.2 and older | `minecraft:desert_well` (feature) |
| End spikes | `minecraft:end_spike` (feature) |
| End gateway | `minecraft:end_gateway_return`, `minecraft:end_gateway_delayed` (features) |
| Exit portal | `minecraft:end_podium_active`, `minecraft:end_podium_inactive` (features). On 26.2 and older the ids are `structure_modernizer:end_podium_active` and `structure_modernizer:end_podium_inactive` |

## Editing a structure

All the files are in the mod's built-in datapack. To change one, put a file at the same path in your own datapack.

- The structure JSON is at `data/minecraft/worldgen/structure/<id>.json`. This controls where and how the structure generates.
- The pools, processor lists and templates are in the `structure_modernizer` namespace.

For example, this file swaps the swamp hut for your own template, saved at `data/my_pack/structure/my_hut.nbt`:

`data/structure_modernizer/worldgen/template_pool/swamp_hut.json`

```json
{
  "elements": [
    {
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "my_pack:my_hut",
        "processors": "minecraft:empty",
        "projection": "rigid"
      },
      "weight": 1
    }
  ],
  "fallback": "minecraft:empty"
}
```

The [editing guide](docs/README.md) lists the files for each structure.

## Documentation

- [Editing guide](docs/README.md): where each structure's files are, and the terms the other pages use
- [Structure types](docs/structure-types/README.md): the `type` values used in structure JSON
- [Pool elements](docs/pool-elements.md): the extra pool element types
- [Processors](docs/processors.md): the extra processors
- [Features](docs/features.md): the feature types and placement modifiers

## Differences from vanilla

Structures generate at the same X and Z as vanilla, and the structure sets are unchanged. Heights and layouts follow the same rules as vanilla, but use different random rolls. This means a world will not match vanilla seed for seed. Chest counts and stronghold counts are the same as vanilla.

The ocean monument also matches vanilla on average, but monuments facing south or west are flipped compared to vanilla. Vanilla mirrors the building to face those ways, while this mod rotates it.

## Compatibility with other mods and datapacks

If another mod or datapack changes one of these structures, that structure falls back to vanilla. This means it uses vanilla's own code and files instead of this mod's. The log says which structures fell back and what caused it.

A structure falls back when any of these are true at world load:

- A datapack or mod replaces one of its vanilla files: its structure JSON, its feature JSON (`worldgen/configured_feature` or `worldgen/placed_feature` on 26.2 and older, `worldgen/feature` on 26.3 and newer), or a vanilla template that vanilla's code uses for it and this mod does not.
- A mod has a mixin into a vanilla class that generates it. When several structures share the class, such as `TemplateStructurePiece`, only the structures that use a method the mixin changes fall back.
- A mod has a mixin that reads its vanilla `StructureType` or `Feature`. Mods that replace a structure do this to turn the vanilla one off.
- On NeoForge or Forge, a mod changes a vanilla class that generates it with a coremod, or on NeoForge 1.21.9 and newer a class processor.
- With Lithostitched installed, a datapack replaces the processor list or template list Lithostitched applies to it, or edits one of them with an `add_processor_list_processors` or `add_structure_templates` worldgen modifier.

These never cause a fall back:

- A structure or feature JSON that uses one of this mod's types. It just replaces the mod's file, whatever the pack order.
- Lithostitched's own structure mixins.
- C2ME's worldgen threading fixes.

The ids in each row of the [converted structures](#converted-structures) table always fall back together.
