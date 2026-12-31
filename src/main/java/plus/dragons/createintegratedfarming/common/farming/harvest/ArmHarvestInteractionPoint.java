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

package plus.dragons.createintegratedfarming.common.farming.harvest;

import com.simibubi.create.AllTags.AllBlockTags;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import plus.dragons.createintegratedfarming.common.registry.CIFDataMaps;

public final class ArmHarvestInteractionPoint extends ArmInteractionPoint {
    private ArmHarvestInteractionPoint(Type type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
        mode = Mode.TAKE;
    }

    @Override
    public Mode getMode() {
        return Mode.TAKE;
    }

    @Override
    public void cycleMode() {}

    @Override
    public void updateCachedState() {
        BlockState previous = cachedState;
        super.updateCachedState();
        if (previous != cachedState)
            cachedAngles = null;
    }

    @Override
    protected Vec3 getInteractionPositionVector() {
        var shape = cachedState.getShape(level, pos);
        return shape.isEmpty() ? super.getInteractionPositionVector()
                : shape.bounds().getCenter().add(Vec3.atLowerCornerOf(pos));
    }

    @Override
    public int getSlotCount(ArmBlockEntity arm) {
        return 1;
    }

    @Override
    public ItemStack insert(ArmBlockEntity arm, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extract(ArmBlockEntity arm, int slot, int amount, boolean simulate) {
        if (slot != 0 || amount <= 0 || !(level instanceof ServerLevel server) || !server.isLoaded(pos)
                || server.restoringBlockSnapshots || !server.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))
            return ItemStack.EMPTY;

        BlockState state = server.getBlockState(pos);
        if (!type.canCreatePoint(server, pos, state))
            return ItemStack.EMPTY;
        Pick pick = ((Type) type).pick(state);
        if (pick == null || pick.result().isEmpty() || pick.result().getCount() != 1 || pick.after() == state
                || !pick.after().canSurvive(server, pos))
            return ItemStack.EMPTY;
        if (!simulate) {
            if (!server.setBlockAndUpdate(pos, pick.after()))
                return ItemStack.EMPTY;
            server.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(pick.after()));
        }
        return pick.result().copy();
    }

    public record Pick(BlockState after, ItemStack result) {}

    public static class Type extends ArmInteractionPointType {
        @Override
        public int getPriority() {
            return -1;
        }

        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return !state.isAir() && !state.liquid() && !state.hasBlockEntity()
                    && !AllBlockTags.NON_HARVESTABLE.matches(state) && supports(state);
        }

        protected boolean supports(BlockState state) {
            ArmHarvestRule rule = state.getBlockHolder().getData(CIFDataMaps.ARM_HARVEST);
            return rule != null && rule.supports(state);
        }

        protected @Nullable Pick pick(BlockState state) {
            ArmHarvestRule rule = state.getBlockHolder().getData(CIFDataMaps.ARM_HARVEST);
            if (rule == null || rule.mature().apply(state) != state)
                return null;
            BlockState after = rule.reset().map(reset -> reset.apply(state))
                    .orElseGet(() -> state.getFluidState().createLegacyBlock());
            return new Pick(after, rule.result());
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ArmHarvestInteractionPoint(this, level, pos, state);
        }
    }
}
