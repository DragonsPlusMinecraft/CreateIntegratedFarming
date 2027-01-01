# Modpack and Datapack Integration

This document covers data-driven customization for Create: Integrated Farming. Java integration authors should use [DEV_README.md](DEV_README.md) instead.

## Crop Harvesting

For the Mechanical Harvester, set `harvestPartiallyGrown` and `harvesterReplants` under `[kinetics.contraptions]` in `create-server.toml`. By default, it waits for maturity and replants after harvesting.

Vacuum Harvesters always wait for maturity and try to replant, even on a Contraption. For standard crops, the harvester looks for a seed in the drops first, then in its inventory or the Contraption's storage. If no seed is available, it leaves the crop unplanted.

The Vacuum Harvester recognises `CropBlock` crops, Cocoa, Sweet Berry Bushes, Nether Wart, and simple non-solid bushes with an integer `age` property. Use the [Java API](DEV_README.md#harvester-api-overview) to add crops that need custom drops or regrowth rules.

### Preventing Mechanical Harvesting

Add a block to `#create:non_harvestable` to exclude it from the Mechanical Harvester, the Vacuum Harvester, and the Mechanical Arm picking rules described below.

For example, to leave wheat for manual harvesting, put this in `data/create/tags/block/non_harvestable.json` and run `/reload`.

```json
{
  "replace": false,
  "values": ["minecraft:wheat"]
}
```

### Vacuum Harvester Range and Pressure Cycle

The server config key `farming.vacuumHarvesterRange` controls the horizontal radius of stationary and Contraption-mounted Vacuum Harvesters. It defaults to `10` and accepts values from `1` through `16`. The vertical range is always one block above and below the harvester.

`farming.vacuumHarvesterChargeTime` controls the base pressure-charging time and defaults to `600` ticks. A stationary Vacuum Harvester takes `max(20, ceil(configuredTicks * 64 / abs(RPM)))` ticks to charge. A Contraption-mounted Vacuum Harvester uses the configured time directly, continues charging while its Contraption is stationary, and pauses only while disabled by Contraption Controls.

At the end of each charge, the Vacuum Harvester scans and harvests every mature crop in its current configured area. Its stress impact is configured separately at `stressValues.v1.impact.vacuum_harvester` and defaults to `8 SU/RPM`.

## Mechanical Arm Picking

Select a supported crop or hanging fruit as an input and assign an output such as a Depot. You can select the block before it ripens. The arm waits for maturity and space at the output, then picks one item. Turning off `doTileDrops` stops picking.

### Adding a Picking Rule

Use the synced block data map `data/create_integrated_farming/data_maps/block/arm_harvest.json` for simple crops. This example lets an arm pick one sweet berry from a ripe bush and one glow berry from a cave vine.

```json
{
  "values": {
    "minecraft:sweet_berry_bush": {
      "mature": { "age": "3" },
      "result": { "id": "minecraft:sweet_berries" },
      "reset": { "age": "1" }
    },
    "minecraft:cave_vines": {
      "mature": { "berries": "true" },
      "result": { "id": "minecraft:glow_berries" },
      "reset": { "berries": "false" }
    }
  }
}
```

* `mature` lists the required block properties as strings. All listed properties must match. Include at least one property.
* `result` is an item stack with a count of one. The arm receives it directly.
* `reset` changes only the named properties. The resulting state must survive at that position and must no longer match `mature`. **Omit `reset` to remove the crop and restore its fluid.**

Apply changes with `/reload`. The arm skips invalid property names and values, block entities, and blocks in `#create:non_harvestable`. If Create loses an input because the block was removed, select it again after it grows back.

[Dedicated interaction points](DEV_README.md#mechanical-arm-inputs) take priority over the data map. For example, Bountiful Fares controls regrowth with `fruit_replace_when_picked`. In version 3.1, the arm skips fruit and logs the table ID if its hand-picking table (`data/bountifulfares/loot_table/gameplay/hanging_*.json`) fails to guarantee exactly one item.

## Vertical Plant Tags

`#create:vertical_plants` includes `#create:vertical_plants/fragile`.

Use `#create:vertical_plants/fragile` for plants whose upper segments break when the root is cut. The saw handles those segments before removing the root.

### Fast Sawing

`#create_integrated_farming:fast_sawing` caps the hardness used by stationary and moving Mechanical Saws at `0.1` for eligible blocks. It leaves the block's normal hardness, player tools, drills, and sawmill recipes unchanged. The target must already be sawable and pass Create's breaking checks.

The only default entry is `mynethersdelight:powdery_cannon`, when present. To restore normal saw speeds, put the following in `data/create_integrated_farming/tags/block/fast_sawing.json` and run `/reload`.

```json
{
  "replace": true,
  "values": []
}
```

## Fishing Net and Roost Output Tags

Both item tags are empty by default. Add item IDs or nested item tags to either file in your datapack and run `/reload`. No server config change is needed.

| Item tag | Applies to |
| --- | --- |
| `#create_integrated_farming:fishing_net_disallowed` | Water and lava catches, including drops and experience nuggets from captured creatures. |
| `#create_integrated_farming:roost_disallowed` | New products from every [Roost production loot table](#roost-production-loot-tables). |

To exclude every item in a tag, prefix its ID with `#`. This example for `data/create_integrated_farming/tags/item/fishing_net_disallowed.json` uses `"required": false` so the pack also loads when the referenced tag is absent.

```json
{
  "replace": false,
  "values": [
    { "id": "#starcatcher:epic_fishes", "required": false }
  ]
}
```

To exclude a single item, use its ID without `#`. For example, put this in `data/create_integrated_farming/tags/item/roost_disallowed.json` to stop Roosts from producing vanilla eggs.

```json
{
  "replace": false,
  "values": ["minecraft:egg"]
}
```

Machines discard matching stacks before storage or overflow, without rerolling the loot. If a tag excludes the entire roll, the machine starts its next cycle on schedule. Nets still consume captured creatures. Fishing by hand, items already in storage, and containers returned by feeding are unaffected.

After `/reload`, JEI updates the Roost recipes for connected players. It hides excluded products from the output slot and item lookups, keeps feeding information visible, and shows `?` when no output can be listed. Dynamic drops are still checked when the Roost produces them.

## Roost Feeding

### Chicken Food Data Maps

All Chicken Roost variants share the synced `create_integrated_farming:chicken_food` data maps. Place item overrides in `data/create_integrated_farming/data_maps/item/chicken_food.json` and fluid overrides in `data/create_integrated_farming/data_maps/fluid/chicken_food.json`.

Item entries use:

- `progress`: ticks removed from the Roost's production timer. This accepts Minecraft integer-provider formats.
- `cooldown`: ticks before the Roost can be fed again. This accepts Minecraft integer-provider formats.
- `using_converts_to`: optional single item stack dropped at the Roost after the food item is consumed.

Example item data map:

```json
{
  "values": {
    "examplemod:rich_chicken_feed": {
      "progress": 3600,
      "cooldown": {
        "type": "minecraft:uniform",
        "min_inclusive": 400,
        "max_inclusive": 800
      },
      "using_converts_to": {
        "id": "minecraft:bowl"
      }
    }
  }
}
```

Fluid entries use:

- `progress`: ticks removed from the Roost's production timer.
- `cooldown`: ticks before the Roost can be fed again.
- `amount`: millibuckets consumed by one Spout feeding operation.

Example fluid data map:

```json
{
  "values": {
    "examplemod:seed_slurry": {
      "progress": 2400,
      "cooldown": {
        "type": "minecraft:uniform",
        "min_inclusive": 400,
        "max_inclusive": 800
      },
      "amount": 100
    }
  }
}
```

By default, one item from `#minecraft:chicken_food` or `100` mB of any fluid in `#c:plantoil` advances production by `2400` ticks and starts a `400`–`800` tick feeding cooldown.

### Other Poultry Food Tags

Optional poultry Roosts use a source-mod breeding-food tag or an established Minecraft food tag. Adding an item to one of these tags makes it valid Roost food as well:

| Roost | Food tag |
| --- | --- |
| Untitled Duck duck | `#untitledduckmod:duck_breeding_food` |
| Untitled Duck goose | `#untitledduckmod:goose_breeding_food` |
| Environmental duck | `#environmental:duck_food` |
| Autumnity turkey | `#autumnity:turkey_food` |
| Confluence mallard/common duck | `#minecraft:fishes` |

Each accepted item removes `2400` ticks from the production timer and applies a random `400`–`800` tick feeding cooldown.

## Roost Production Loot Tables

Roost production uses block-context loot tables. Datapacks can replace these tables to tune products or add extra drops.

| Roost | Loot table | Default product | Required mod |
| --- | --- | --- | --- |
| Chicken | `create_integrated_farming:gameplay/roost/chicken` | `minecraft:egg` | None |
| Vanilla Backport warm chicken | `create_integrated_farming:gameplay/roost/vanillabackport_chicken_warm` | `minecraft:brown_egg` | Vanilla Backport |
| Vanilla Backport cold chicken | `create_integrated_farming:gameplay/roost/vanillabackport_chicken_cold` | `minecraft:blue_egg` | Vanilla Backport |
| Confluence mallard/common duck | `create_integrated_farming:gameplay/roost/chicken` | `minecraft:egg` | Confluence |
| Untitled Duck duck | `create_integrated_farming:gameplay/roost/duck` | `untitledduckmod:duck_egg` | Untitled Duck |
| Untitled Duck goose | `create_integrated_farming:gameplay/roost/goose` | `untitledduckmod:goose_egg` | Untitled Duck |
| Environmental duck | `create_integrated_farming:gameplay/roost/environmental_duck` | `environmental:duck_egg` | Environmental |
| Autumnity turkey | `create_integrated_farming:gameplay/roost/autumnity_turkey` | `autumnity:turkey_egg` | Autumnity |

Vanilla Backport temperate or unknown chicken variants use the normal Chicken Roost and its base loot table. Confluence's two duck variants also deliberately reuse the base chicken table, so replacing that table affects normal chickens and both Confluence ducks.

Optional-mod-specific loot tables use a root-level `neoforge:mod_loaded` condition. Datapack replacements that reference optional-mod items should retain the corresponding condition so they can still load when that mod is absent.
