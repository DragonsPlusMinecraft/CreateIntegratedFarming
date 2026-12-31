/*
 * Copyright (C) 2025  DragonsPlus
 * SPDX-License-Identifier: LGPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package plus.dragons.createintegratedfarming.integration.bountifulfares.farming.harvest;

import java.util.HashMap;
import java.util.Map;
import net.hecco.bountifulfares.definition.block.custom.HangingFruitBlock;
import net.hecco.bountifulfares.definition.block.custom.HangingGoldenAppleBlock;
import net.hecco.bountifulfares.definition.platform.Services;
import net.hecco.bountifulfares.registry.content.BFBlocks;
import net.hecco.bountifulfares.registry.content.BFItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.jetbrains.annotations.Nullable;
import plus.dragons.createintegratedfarming.common.CIFCommon;
import plus.dragons.createintegratedfarming.common.farming.harvest.ArmHarvestInteractionPoint;
import plus.dragons.createintegratedfarming.common.farming.harvest.ArmHarvestInteractionPoint.Pick;
import plus.dragons.createintegratedfarming.common.ranching.roost.display.RoostingLootTableParser;

public final class HangingFruitArmInteractionPointType extends ArmHarvestInteractionPoint.Type {
    private final boolean usesLootTables;
    private final Map<Block, ItemStack> outputs = new HashMap<>();

    public HangingFruitArmInteractionPointType(boolean usesLootTables) {
        this.usesLootTables = usesLootTables;
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    protected boolean supports(BlockState state) {
        return Fruits.ITEMS.containsKey(state.getBlock());
    }

    @Override
    protected @Nullable Pick pick(BlockState state) {
        boolean golden = state.is(BFBlocks.HANGING_GOLDEN_APPLE.get());
        var age = golden ? HangingGoldenAppleBlock.AGE : HangingFruitBlock.AGE;
        if (state.getValue(age) != (golden ? 5 : 4))
            return null;

        BlockState after = Services.PLATFORM.get().getBoolConfigValue("fruitReplaceWhenPicked")
                ? state.setValue(age, 0)
                : state.getFluidState().createLegacyBlock();
        return new Pick(after, outputs.getOrDefault(state.getBlock(), ItemStack.EMPTY));
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        refresh(event.getServer());
    }

    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null && usesLootTables)
            refresh(event.getPlayerList().getServer());
    }

    private void refresh(MinecraftServer server) {
        outputs.clear();
        var parser = new RoostingLootTableParser(server);
        Fruits.ITEMS.forEach((block, item) -> {
            if (!usesLootTables) {
                outputs.put(block, new ItemStack(item));
                return;
            }
            var id = BuiltInRegistries.BLOCK.getKey(block).withPrefix("gameplay/");
            ItemStack result = parser.guaranteedSingleItem(ResourceKey.create(Registries.LOOT_TABLE, id));
            if (result.isEmpty())
                CIFCommon.LOGGER.warn("Mechanical Arms will skip {}: expected one guaranteed item from {}", block, id);
            else
                outputs.put(block, result);
        });
    }

    // Bountiful Fares 3.0 awards these items directly. 3.1 uses the corresponding gameplay tables.
    private static final class Fruits {
        private static final Map<Block, Item> ITEMS = Map.of(
                BFBlocks.HANGING_APPLE.get(), Items.APPLE,
                BFBlocks.HANGING_ORANGE.get(), BFItems.ORANGE.get(),
                BFBlocks.HANGING_LEMON.get(), BFItems.LEMON.get(),
                BFBlocks.HANGING_PLUM.get(), BFItems.PLUM.get(),
                BFBlocks.HANGING_HOARY_APPLE.get(), BFItems.HOARY_APPLE.get(),
                BFBlocks.HANGING_GOLDEN_APPLE.get(), Items.GOLDEN_APPLE);
    }
}
