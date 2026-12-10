# Pool elements

Both element types take every `minecraft:single_pool_element` field (`location`, `processors`, `projection` and `override_liquid_settings`), plus the fields below. On 1.20.6 and older `override_liquid_settings` is read but has no effect. See the [editing guide](README.md#terms) for the terms used here.

## `structure_modernizer:limited_pool_element`

A single pool element that can be capped, spaced out, kept to certain depths, limited to some rotations, or mirrored.

Used by: nether fortress, stronghold, mineshafts, ocean ruins.

### Fields for any jigsaw structure

These work in any structure that uses vanilla's jigsaw placement: `minecraft:jigsaw`, [`structure_modernizer:jigsaw`](structure-types/jigsaw.md), [`limited_jigsaw`](structure-types/limited_jigsaw.md), and the jigsaws of [`room_grid`](structure-types/room_grid.md).

| Field | Type | Default | Description |
|---|---|---|---|
| `group` | string | none | Name the element is counted under. Elements with the same `group` share one count |
| `allow_in_row` | boolean | `true` | When `false`, the element cannot be placed straight after another piece of its `group`. Only pieces with a `group` or `available_while_below` count as the piece before. Needs `group` |
| `available_while_below` | map of group to int, 1 or more | `{}` | The element can only be placed while at least one of these groups has fewer pieces than the number given. Empty means no limit |
| `min_depth` | int, 0 or more | `0` | Shallowest depth the element can be placed at |
| `max_depth` | int, 0 or more | no limit | Deepest depth the element can be placed at. Cannot be less than `min_depth` |
| `rotations` | list of rotations | all four | Rotations the element can be placed with. Also works in [`depth_first_jigsaw`](structure-types/depth_first_jigsaw.md) |
| `mirror` | `none`, `left_right` or `front_back` | `none` | Mirrors the template. Also works in `depth_first_jigsaw` and [`branching_jigsaw`](structure-types/branching_jigsaw.md) |

`group` is also read by `required_pieces` in `limited_jigsaw`, by `depth_first_jigsaw`, and by `around_group` in [`scatter`](structure-types/jigsaw.md#scatter).

A piece placed by [`legacy_placement`](structure-types/jigsaw.md#legacy_placement) uses the mirror of the picked orientation instead of `mirror`, unless its `sampling` is `column`.

### Fields for `limited_jigsaw` and `depth_first_jigsaw`

These only work in `limited_jigsaw` with `misfit_continues_down_pool` on. `only_after_group_misfit` also works in `depth_first_jigsaw`. Anywhere else they do nothing, and the element is picked like any other.

| Field | Type | Default | Description |
|---|---|---|---|
| `only_after_group_misfit` | boolean | `false` | The element is never picked from the pool directly. It is only tried right after an element of the same `group` and `mirror` was picked and did not fit |
| `fills_gap_within` | int, 1 or more | none | For fallback pools. The element is only tried when nothing from the main pool fitted, and another piece with its floor at the same height is within this many blocks ahead of the jigsaw. It is placed even when it overlaps other pieces |
| `list` | `{ "name": string, "weight": int }` | none | Puts the element in a named list in its pool. Each jigsaw picks one list by weight and only uses that list's elements. `weight` is 1 or more, and every element in the same list has to give the same `weight` |

With `shuffled_fallback` on, `fills_gap_within` elements are tried like any other fallback element, and can still overlap other pieces.

```json
{
  "element": {
    "element_type": "structure_modernizer:limited_pool_element",
    "location": "structure_modernizer:fortress/stairs_room",
    "processors": "structure_modernizer:fortress/pillars",
    "projection": "rigid",
    "group": "stairs_room",
    "allow_in_row": false,
    "available_while_below": {
      "stairs_room": 3
    },
    "list": { "name": "bridge", "weight": 1 },
    "mirror": "front_back",
    "rotations": ["180", "counterclockwise_90"]
  },
  "weight": 10
}
```

## `structure_modernizer:branch_pool_element`

A single pool element with the branch rules of [`branching_jigsaw`](structure-types/branching_jigsaw.md). In any other structure type it works like `minecraft:single_pool_element`.

Used by: end city. On 26.2 and older the end city elements use the `structure_modernizer:end_city` processor list.

| Field | Type | Default | Description |
|---|---|---|---|
| `branch` | boolean | `false` | The element starts a new branch, one depth deeper |
| `required` | boolean | `false` | If the element cannot be placed, the whole branch it is in fails |
| `intangible` | boolean | `false` | The piece is never checked for overlaps |
| `blocks_branch` | boolean | `false` | A branch growing from this piece's branch cannot overlap this piece. Without it, a new branch is only checked against the branches placed before it |
| `collision_boxes` | list of `[min_x, min_y, min_z, max_x, max_y, max_z]` | the template's bounding box | Boxes, in template coordinates, that are used to check for overlaps |
| `min_depth` | int | `0` | Shallowest branch depth the piece can be placed at |
| `max_depth` | int | no limit | Deepest branch depth the piece can be placed at |
| `max_per_structure` | int, 1 or more | no limit | How many times the template can be placed in one structure |
| `first_pick_chance_by_depth` | list of at least 1 float, 0 to 1 | none | The chance, by the branch depth of the jigsaw, that this element is picked before the rest of the pool. The last value is used for any deeper branches. With this set, the element is never picked any other way |

```json
{
  "element": {
    "element_type": "structure_modernizer:branch_pool_element",
    "location": "structure_modernizer:end_city/house/one_floor",
    "processors": "minecraft:empty",
    "projection": "rigid",
    "branch": true,
    "required": true,
    "collision_boxes": [
      [1, 1, 1, 10, 4, 10],
      [0, 5, 0, 11, 6, 11],
      [4, 0, 11, 8, 5, 12]
    ]
  },
  "weight": 1
}
```
