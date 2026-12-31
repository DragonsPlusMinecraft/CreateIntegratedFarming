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

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;

/** An explicit single-item harvest for simple, single-block crops. */
public record ArmHarvestRule(BlockItemStateProperties mature, ItemStack result, Optional<BlockItemStateProperties> reset) {

    public static final Codec<ArmHarvestRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockItemStateProperties.CODEC.fieldOf("mature").forGetter(ArmHarvestRule::mature),
            ItemStack.STRICT_CODEC.validate(stack -> stack.getCount() == 1
                    ? DataResult.success(stack)
                    : DataResult.error(() -> "Arm harvests must yield one item"))
                    .fieldOf("result").forGetter(ArmHarvestRule::result),
            BlockItemStateProperties.CODEC.optionalFieldOf("reset").forGetter(ArmHarvestRule::reset))
            .apply(instance, ArmHarvestRule::new));
    public boolean supports(BlockState state) {
        if (mature.isEmpty() || !validProperties(state, mature))
            return false;
        if (reset.isEmpty())
            return true;
        // A reset must leave the crop unripe, even if a data pack specifies unrelated properties.
        BlockState picked = reset.get().apply(mature.apply(state));
        return validProperties(state, reset.get()) && mature.apply(picked) != picked;
    }

    private static boolean validProperties(BlockState state, BlockItemStateProperties values) {
        for (String name : values.properties().keySet()) {
            var property = state.getBlock().getStateDefinition().getProperty(name);
            if (property == null || values.get(property) == null)
                return false;
        }
        return true;
    }
}
