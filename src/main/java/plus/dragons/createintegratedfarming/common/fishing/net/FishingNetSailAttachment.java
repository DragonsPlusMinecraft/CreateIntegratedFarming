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

package plus.dragons.createintegratedfarming.common.fishing.net;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Allows fishing nets to attach to contraptions like windmill sails, without needing super glue. */
public final class FishingNetSailAttachment {
    private FishingNetSailAttachment() {}

    public static void register() {
        BlockMovementChecks.registerAttachedCheck(FishingNetSailAttachment::isAttachedTowards);
        BlockMovementChecks.registerNotSupportiveCheck(FishingNetSailAttachment::isNotSupportive);
    }

    private static CheckResult isAttachedTowards(BlockState state, Level level, BlockPos pos, Direction direction) {
        if (!isFishingNet(state))
            return CheckResult.PASS;
        return CheckResult.of(direction.getAxis() != state.getValue(DirectionalBlock.FACING).getAxis());
    }

    private static CheckResult isNotSupportive(BlockState state, Direction direction) {
        if (!isFishingNet(state))
            return CheckResult.PASS;
        return CheckResult.of(direction.getAxis() == state.getValue(DirectionalBlock.FACING).getAxis());
    }

    private static boolean isFishingNet(BlockState state) {
        return state.getBlock() instanceof FishingNetBlock || state.getBlock() instanceof LavaFishingNetBlock;
    }
}
