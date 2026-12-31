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

package plus.dragons.createintegratedfarming.integration.cobblemon.farming.harvest;

import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.HeartyGrainsBlock;
import com.cobblemon.mod.common.block.MintBlock;
import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jetbrains.annotations.Nullable;
import plus.dragons.createintegratedfarming.api.harvester.AreaHarvestContext;
import plus.dragons.createintegratedfarming.common.farming.harvest.AreaCompatibleHarvestBehaviour;
import plus.dragons.createintegratedfarming.common.farming.harvest.HarvestOperations;
import plus.dragons.createintegratedfarming.integration.ModIntegration;

public final class CobblemonHarvestBehaviour extends AreaCompatibleHarvestBehaviour {
    private static final CobblemonHarvestBehaviour INSTANCE = new CobblemonHarvestBehaviour();
    // Cobblemon 1.6 has berries and mints but no HeartyGrainsBlock class.
    private static final ResourceKey<Block> HEARTY_GRAINS = ResourceKey.create(
            Registries.BLOCK, ModIntegration.COBBLEMON.asResource("hearty_grains"));

    public static @Nullable CobblemonHarvestBehaviour forBlock(Block block) {
        return block instanceof BerryBlock || block instanceof MintBlock || block.defaultBlockState().is(HEARTY_GRAINS)
                ? INSTANCE
                : null;
    }

    @Override
    public boolean harvestInArea(AreaHarvestContext context, BlockPos pos, BlockState state) {
        if (!(context.level() instanceof ServerLevel level) || !level.isLoaded(pos) || level.getBlockState(pos) != state)
            return false;

        if (state.getBlock() instanceof BerryBlock) {
            if (state.getValue(BerryBlock.Companion.getAGE()) != BerryBlock.FRUIT_AGE
                    || !HarvestOperations.canHarvest(context, List.of(pos)))
                return false;
            // Level#getBlockEntity would create an empty plant if the original entity was lost.
            if (!(level.getChunkAt(pos).getBlockEntity(pos) instanceof BerryBlockEntity plant)
                    || !context.claimHarvest(pos))
                return false;
            // Cobblemon owns the mixed berry yield, mulch and the next growth cycle.
            var drops = plant.harvest(level, state, pos);
            if (HarvestOperations.dropsEnabled(context))
                drops.forEach(context::collect);
            return true;
        }

        if (state.is(HEARTY_GRAINS) && state.getBlock() instanceof CropBlock grains) {
            var half = HeartyGrainsBlock.Companion.getHALF();
            BlockPos root = state.getValue(half) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            BlockPos top = root.above();
            if (!level.isLoaded(root) || !level.isLoaded(top))
                return false;
            BlockState lower = level.getBlockState(root);
            BlockState upper = level.getBlockState(top);
            if (!lower.is(grains) || lower.getValue(half) != DoubleBlockHalf.LOWER || !grains.isMaxAge(lower)
                    || !upper.is(grains) || upper.getValue(half) != DoubleBlockHalf.UPPER || !grains.isMaxAge(upper))
                return false;
            return HarvestOperations.harvestGrowingPlant(context, List.of(root, top), root,
                    lower.setValue(HeartyGrainsBlock.Companion.getAGE(), HeartyGrainsBlock.AGE_AFTER_HARVEST));
        }

        if (state.getBlock() instanceof MintBlock mint
                && (context.harvestPartiallyGrown() ? mint.getAge(state) > 0 : mint.isMaxAge(state)))
            return HarvestOperations.harvestPlant(context, List.of(pos), pos, state.setValue(CropBlock.AGE, 0), mint.asItem());
        return false;
    }
}
