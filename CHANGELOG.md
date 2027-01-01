## Create: Integrated Farming 1.5.0

### Features

* Mechanical Harvesters and Vacuum Harvesters can now pick Cobblemon berries with their mutations, harvest both halves of Hearty Grains as one plant, and replant all six mint colours while preserving wild plants. Medicinal Leek also works with waterlogged supports. ([#72](https://github.com/DragonsPlusMinecraft/CreateIntegratedFarming/issues/72))
* Mechanical Arms can pick six types of hanging fruit from Bountiful Fares, one fruit at a time. Select the fruit as an input. The arm waits for it to ripen and for space at the output, then follows the mod's regrowth setting. Datapacks can add single-item picking rules with the `create_integrated_farming:arm_harvest` block data map. ([#78](https://github.com/DragonsPlusMinecraft/CreateIntegratedFarming/issues/78))
* Datapacks can exclude items from Fishing Nets and Roosts with `#create_integrated_farming:fishing_net_disallowed` and `#create_integrated_farming:roost_disallowed`. Both tags start empty. Run `/reload` to update production and JEI's Roost recipes. ([#85](https://github.com/DragonsPlusMinecraft/CreateIntegratedFarming/issues/85))

### Changes

* Stationary and moving Mechanical Saws now cut Powdery Cannon from My Nether's Delight faster. Datapacks can adjust the list of affected blocks with `#create_integrated_farming:fast_sawing`. ([#73](https://github.com/DragonsPlusMinecraft/CreateIntegratedFarming/issues/73))

### Fixes

* Chicken Roosts now return the configured container on every feeding and keep it visible in JEI.
* Fixed missing sprite warnings when optional bird mods are absent and corrected the foot textures on duck and goose roosts. Moved the Farmer's Delight licence out of the texture directory to fix an invalid resource path. ([#87](https://github.com/DragonsPlusMinecraft/CreateIntegratedFarming/issues/87))
