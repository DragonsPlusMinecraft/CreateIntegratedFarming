# Developer Integration

This document describes the Java-facing integration APIs provided by Create: Integrated Farming. Modpack and datapack authors should use [MODPACK_README.md](MODPACK_README.md).

The examples below target Minecraft 1.21.1, Create 6.0.10, and Create: Integrated Farming 1.5.0.

## Dependency

Use the DragonsPlus Maven repository for released builds.

```groovy
repositories {
    maven { url = "https://maven.dragons.plus/releases" }
}

dependencies {
    compileOnly("plus.dragons.createintegratedfarming:create-integrated-farming-1.21.1:1.5.0")

    // Useful in a NeoForge ModDev development environment.
    localRuntime("plus.dragons.createintegratedfarming:create-integrated-farming-1.21.1:1.5.0")
}
```

If your integration is optional, isolate every direct reference to this API behind your normal mod-presence check so those classes are never loaded without Create: Integrated Farming.

## Harvester API Overview

The API has two harvesting paths:

1. `CustomHarvestBehaviour.harvest(...)` handles Create's moving Mechanical Harvester.
2. `CustomHarvestBehaviour.harvestInArea(...)` handles stationary and Contraption-mounted area harvesters, including the Vacuum Harvester.

`harvest(...)` remains the single abstract method, so existing lambda implementations stay source-compatible. `harvestInArea(...)` defaults to `false`; a custom crop must opt in explicitly because applying a generic fallback to a structured or multi-block crop can corrupt it.

Once a block has a registered `CustomHarvestBehaviour`, area harvesting does not fall back to the standard crop handler. Returning `false` means that nothing was harvested; it does not request the generic implementation.

Do not register ordinary `CropBlock` crops unless they require special drops or post-harvest states. The standard area handler already supports mature `CropBlock` crops, Cocoa, Sweet Berry Bushes, Nether Wart, and simple non-solid bushes with an integer `age` property.

To disable mechanical harvesting instead of customizing it, add the block to `#create:non_harvestable`.

## Registering a Crop Behaviour

Register behaviours during common setup. A direct registration takes priority over providers:

```java
@SubscribeEvent
public static void commonSetup(FMLCommonSetupEvent event) {
    CustomHarvestBehaviour.REGISTRY.register(
            MyBlocks.FRUITING_BUSH.get(),
            new FruitingBushHarvestBehaviour());
}
```

Use a provider when one implementation applies to a block class or several related blocks:

```java
CustomHarvestBehaviour.REGISTRY.registerProvider(block ->
        block instanceof MyFruitingBushBlock bush
                ? new FruitingBushHarvestBehaviour(bush)
                : null);
```

Provider results are cached by Create's `SimpleRegistry`. A provider should return `null` for unsupported blocks and should not depend on mutable state unless it also invalidates the registry cache.

## Implementing Both Harvesting Paths

The following example uses the crop's loot table, preserves the current block's properties, and resets its age after harvesting:

```java
public final class FruitingBushHarvestBehaviour implements CustomHarvestBehaviour {
    private static final int RIPE_AGE = 3;
    private static final int RESET_AGE = 1;

    @Override
    public void harvest(
            HarvesterMovementBehaviour behaviour,
            MovementContext context,
            BlockPos pos,
            BlockState state) {
        if (!isReady(state, CustomHarvestBehaviour.partial()))
            return;

        CustomHarvestBehaviour.harvestBlock(
                context.world,
                pos,
                state.setValue(MyFruitingBushBlock.AGE, RESET_AGE),
                null,
                CustomHarvestBehaviour.getHarvestTool(context),
                1.0F,
                stack -> behaviour.collectOrDropItem(context, stack));
    }

    @Override
    public boolean harvestInArea(
            AreaHarvestContext context,
            BlockPos pos,
            BlockState state) {
        if (!isReady(state, context.harvestPartiallyGrown()))
            return false;

        CustomHarvestBehaviour.harvestBlock(
                context.level(),
                pos,
                state.setValue(MyFruitingBushBlock.AGE, RESET_AGE),
                null,
                context.tool(),
                1.0F,
                context::collect);
        return true;
    }

    private static boolean isReady(BlockState state, boolean partial) {
        int age = state.getValue(MyFruitingBushBlock.AGE);
        return partial ? age > RESET_AGE : age == RIPE_AGE;
    }
}
```

`CustomHarvestBehaviour.harvestBlock(...)` evaluates the original block's loot table and then applies the supplied result state. When removing a crop, use its original `state.getFluidState().createLegacyBlock()` to preserve any fluid at that position.

For a crop with explicit right-click-style drops, call `behaviour.collectOrDropItem(...)` in the moving path and `context.collect(...)` in the area path, then update the world state yourself.

## `AreaHarvestContext`

`AreaHarvestContext` supplies everything an area-compatible crop behaviour needs:

- `level()`: the world being modified.
- `replant()`: whether the caller requested replanting.
- `harvestPartiallyGrown()`: whether partially grown crops may be handled.
- `tool()` or `tool(fallback)`: a defensive copy of the harvesting tool.
- `collect(stack)`: sends output to the caller's inventory or overflow policy.
- `extractSeed(predicate, amount)`: removes planting material from the caller when replanting requires it.
- `claimHarvest(anchor)`: returns `true` only the first time a plant's anchor is claimed during this operation. Validate all required segments and maturity first, then claim immediately before modifying the plant. Every segment of a multi-block plant must use the same anchor.

Create a fresh context for each area scan. A context retains its claimed anchors for its lifetime, preventing a second segment from harvesting the same plant again during that scan.

Never spawn output `ItemEntity` instances directly from `harvestInArea(...)`. Passing every result to `collect(...)` lets the area harvester preserve overflow without loss or duplication.

When replanting a destructive crop, first consume a matching seed from the generated drops or through `extractSeed(...)`. If no seed is available, leave the crop removed. Crops that reset in place, such as berry bushes, normally do not consume a seed.

## Calling the Dispatcher from an Area Harvester

Area-harvester implementations can create one context for their current operation and pass candidate blocks through the canonical dispatcher:

```java
AreaHarvestContext harvestContext = new AreaHarvestContext(
        level,
        replant,
        harvestPartiallyGrown,
        tool,
        this::storeOrQueueDrop,
        (predicate, amount) -> extractFromStorage(predicate, amount));

boolean harvested = StandardAreaHarvests.harvest(
        harvestContext,
        targetPos,
        level.getBlockState(targetPos));
```

The drop collector owns all insertion and overflow handling. The seed extractor must remove and return up to the requested amount, returning `ItemStack.EMPTY` when nothing matches.

Only call the dispatcher on the logical server thread and on loaded positions. The dispatcher checks `#create:non_harvestable`, delegates registered custom behaviours first, and otherwise applies the safe standard-crop rules.

## Behaviour Requirements

A custom implementation should:

- Return `true` from `harvestInArea(...)` only after it has actually harvested or reset the target.
- Perform no mutation and return `false` for immature, malformed, or unsupported states.
- Preserve relevant properties such as facing, axis, waterlogging, trellis connections, and unrelated block-state values.
- Validate every required segment before modifying multi-block crops.
- Check that every affected position is loaded and is not in `#create:non_harvestable`, including segments outside the original scan bounds. Snapshot all destructive-harvest loot before changing any segment, then apply the final states before notifying neighbours.
- Avoid player-only effects such as advancements and mined-block statistics during mechanical harvesting.
- Use the real loot table when the upstream crop is broken, or reproduce the upstream interaction exactly for right-click harvests.
- Test both the Mechanical Harvester path and the area-harvester path, including repeated calls and full inventories.

Reference implementations are available in:

- [Farmer's Delight tomato harvesting](src/integration/farmersdelight/java/plus/dragons/createintegratedfarming/integration/farmersdelight/farming/harvest/TomatoHarvestBehaviour.java)
- [Windswept wild berry harvesting](src/integration/windswept/java/plus/dragons/createintegratedfarming/integration/windswept/farming/harvest/WildBerryHarvestBehaviour.java)
- [Nether's Exoticism pitaya harvesting](src/integration/nethersexoticism/java/plus/dragons/createintegratedfarming/integration/nethersexoticism/farming/harvest/PitayaHarvestBehaviour.java)
- [Cobblemon crops](src/integration/cobblemon/java/plus/dragons/createintegratedfarming/integration/cobblemon/farming/harvest/CobblemonHarvestBehaviour.java) share an `AreaCompatibleHarvestBehaviour` across both machines. Hearty Grains use a single root anchor. Berries use the existing block entity's harvest method so mutations survive collection.

## Mechanical Arm inputs

For a single block with a fixed yield, start with the [arm harvest data map](MODPACK_README.md#mechanical-arm-picking). The generic interaction point has priority `-1`, below Create's default priority of `0`. A dedicated point can handle a crop that depends on another mod's settings or loot tables.

Create can simulate extraction multiple times before it finds an output. Keep simulation free of world changes, random rolls, and item spawns. On the server, recheck the current state before committing and return the item only when the state update succeeds.

The [arm interaction point](src/main/java/plus/dragons/createintegratedfarming/common/farming/harvest/ArmHarvestInteractionPoint.java) handles selection, targeting, and transfer. The [Bountiful Fares adapter](src/integration/bountifulfares/java/plus/dragons/createintegratedfarming/integration/bountifulfares/farming/harvest/HangingFruitArmInteractionPointType.java) resolves the six fruit yields at server startup and refreshes table-based yields on datapack reload.

## Saw Tag Constants

| `SawableBlockTags` constant | Block tag | Purpose |
| --- | --- | --- |
| `VERTICAL_PLANTS` | `#create:vertical_plants` | Recognize vertical plants as saw targets. |
| `FRAGILE_VERTICAL_PLANTS` | `#create:vertical_plants/fragile` | Handle segments that would break when the root is cut. |
| `FAST_SAWING` | `#create_integrated_farming:fast_sawing` | Cap the hardness used for cutting progress on already eligible blocks. |

See the [datapack guide](MODPACK_README.md#vertical-plant-tags) for defaults and overrides.

## Output Item Tags

[CIFItemTags](src/main/java/plus/dragons/createintegratedfarming/common/registry/CIFItemTags.java) defines two [datapack filters](MODPACK_README.md#fishing-net-and-roost-output-tags). Use `stack.is(tag)` at the point of use so changes take effect on `/reload`.

* `FISHING_NET_DISALLOWED` applies after the catch provider and the cancellable `ItemFishedEvent`. Providers should return the original roll. The net filters catches and captured-creature drops before routing them to storage or overflow.
* `ROOST_DISALLOWED` applies to production loot and to the outputs in the server's JEI snapshot. The server rebuilds the snapshot on datapack reload. Feeding inputs and `using_converts_to` stacks stay independent of the production filter.
