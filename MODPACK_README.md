# Modpack and Datapack Integration

This document covers data-driven customization for Create: Integrated Farming. Java integration authors should use [DEV_README.md](DEV_README.md) instead.

## Crop Harvesting

The Vacuum Harvester automatically supports mature `CropBlock` crops, Cocoa, Sweet Berry Bushes, Nether Wart, and simple non-solid bushes with an integer `age` property. Structured or multi-block crops that need custom drops or post-harvest states require the [Java API](DEV_README.md).

The Mechanical Harvester and both stationary and moving Vacuum Harvesters also share these built-in rules.

| Crop | Ready when | With replanting enabled |
| --- | --- | --- |
| Cobblemon berries | Fruiting at age 5 | Pick the actual berries, including mutations, and return the plant to age 3. |
| Cobblemon Hearty Grains | Both halves are present at age 6 | Harvest the upper half once and keep the root at age 3 with its waterlogged state. No seed is consumed. |
| Cobblemon mint (all six colours) | Age 7 | Consume one matching seed and reset the age to 0. Wild plants stay wild. |
| Cobblemon Medicinal Leek | Age 3 | Consume one leek and keep the water source or waterlogged support below it. |
| Confluence herbs and grains listed below | Maximum age | Use the crop's own loot table and consume its matching seed. |

With replanting disabled, berry plants stay in place while mint and Medicinal Leek are removed. Both halves of Hearty Grains drop loot and retain their original fluids. Hearty Grains are available in Cobblemon 1.7.3 and 1.8.x. Older versions without this crop still support the other rules.

The supported Confluence crops are Stellar Blossom, Cloudweaver, Floating Wheat, Waterleaf, Fireblossom, Moonglow, Blinkroot, Shiverthorn, Daybloom, and Deathweed. Glimmer Rice is excluded.

With partial harvesting enabled, harvesters can pick the ten Confluence crops, mint, and Medicinal Leek above age 0. Berries and Hearty Grains always wait for maturity.

### Preventing Mechanical Harvesting

Add a block to `#create:non_harvestable` to exclude it from the Mechanical Harvester, the Vacuum Harvester, and the Mechanical Arm picking rules described below.

For example, this `data/create/tags/block/non_harvestable.json` keeps hanging golden apples on the tree. The entry is optional so the pack also loads without Bountiful Fares.

```json
{
  "replace": false,
  "values": [
    { "id": "bountifulfares:hanging_golden_apple", "required": false }
  ]
}
```

### Vacuum Harvester Range and Pressure Cycle

The server config key `farming.vacuumHarvesterRange` controls the horizontal radius of stationary and Contraption-mounted Vacuum Harvesters. It defaults to `10` and accepts values from `1` through `16`. The vertical range is always one block above and below the harvester.

`farming.vacuumHarvesterChargeTime` controls the base pressure-charging time and defaults to `600` ticks. A stationary Vacuum Harvester takes `max(20, ceil(configuredTicks * 64 / abs(RPM)))` ticks to charge. A Contraption-mounted Vacuum Harvester uses the configured time directly, continues charging while its Contraption is stationary, and pauses only while disabled by Contraption Controls.

At the end of each charge, the Vacuum Harvester scans and harvests every mature crop in its current configured area. Its stress impact is configured separately at `stressValues.v1.impact.vacuum_harvester` and defaults to `8 SU/RPM`.

## Mechanical Arm picking

Select the fruit block itself as an input and assign an output such as a Depot. You can select an unripe fruit. The arm waits until it is ripe and the output has room, then takes one item. The tree and neighbouring fruit stay in place. Turning off `doTileDrops` also stops picking.

### Bountiful Fares

Apples, oranges, lemons, plums, and hoary apples ripen at age 4. Golden apples ripen at age 5. Walnuts and withered golden apples have different interactions and are excluded from the built-in adapter.

The server's Bountiful Fares setting `fruit_replace_when_picked` controls regrowth. When enabled, picking resets the selected fruit to age 0. When disabled, picking removes it. If the arm is loaded while that position is empty, Create can discard the input. Select the new fruit again if necessary.

Bountiful Fares 3.0 uses fixed items. With 3.1, the arm reads the hand-picking tables under `data/bountifulfares/loot_table/gameplay/hanging_*.json` at startup and on `/reload`. Use one guaranteed item per pick. A missing table, random choice, conditional drop, or multiple items makes the arm skip that fruit and log the table ID.

### Adding a picking rule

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

Apply changes with `/reload`. The arm skips invalid property names and values, block entities, and blocks in `#create:non_harvestable`. Dedicated interaction points, including Bountiful Fares fruit, take priority. Use [a Java adapter](DEV_README.md#mechanical-arm-inputs) for crops that need custom logic.

## Vertical Plant Tags

`#create:vertical_plants` includes `#create:vertical_plants/fragile`.

Use `#create:vertical_plants/fragile` for plants whose upper segments break when the root is cut. The saw handles those segments before removing the root.

### Fast sawing

`#create_integrated_farming:fast_sawing` caps the hardness used by stationary and moving Mechanical Saws at `0.1` for eligible blocks. It leaves the block's normal hardness, player tools, drills, and sawmill recipes unchanged. The target must already be sawable and pass Create's breaking checks.

The only default entry is the optional My Nether's Delight block `mynethersdelight:powdery_cannon`. The thinner `powdery_cane` and `bullet_pepper` already break instantly. To restore normal saw speeds, put the following in `data/create_integrated_farming/tags/block/fast_sawing.json` and run `/reload`.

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
| `#create_integrated_farming:fishing_net_disallowed` | Water and lava catches, drops from captured creatures, and experience nuggets. This also covers nets on Sable sublevels. |
| `#create_integrated_farming:roost_disallowed` | New products from every [Roost production loot table](#roost-production-loot-tables). |

For example, put this in `data/create_integrated_farming/tags/item/fishing_net_disallowed.json` to keep Starcatcher's own epic and legendary fish out of nets. The optional entries let the pack load without Starcatcher.

```json
{
  "replace": false,
  "values": [
    { "id": "#starcatcher:epic_starcaught_fishes", "required": false },
    { "id": "#starcatcher:legendary_starcaught_fishes", "required": false }
  ]
}
```

To include fish from other mods covered by Starcatcher, use `#starcatcher:epic_fishes` and `#starcatcher:legendary_fishes` instead.

To stop Roosts from producing vanilla eggs, put this in `data/create_integrated_farming/tags/item/roost_disallowed.json`.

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

Chicken Roost feeding is controlled by synced data maps:

- `create_integrated_farming:chicken_food` on items
- `create_integrated_farming:chicken_food` on fluids

Place overrides in `data/create_integrated_farming/data_maps/item/chicken_food.json` or `data/create_integrated_farming/data_maps/fluid/chicken_food.json`, respectively.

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

The generated item data map includes `#minecraft:chicken_food` with `2400` progress and a `400`–`800` tick cooldown. The generated fluid data map applies the same progress and cooldown to every fluid in `#c:plantoil`, consuming `100` mB per feeding operation. This includes Create Crafts & Additions Seed Oil, Create: Diesel Generators Plant Oil, and compatible fluids added by other mods.

Vanilla Backport temperate, warm, and cold Chicken Roosts all use these same chicken-food item and fluid data maps.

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
