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

package plus.dragons.createintegratedfarming.integration.bountifulfares;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.common.NeoForge;
import plus.dragons.createintegratedfarming.common.CIFCommon;
import plus.dragons.createintegratedfarming.common.registry.CIFArmInteractionPoints;
import plus.dragons.createintegratedfarming.integration.ModIntegration;
import plus.dragons.createintegratedfarming.integration.bountifulfares.farming.harvest.HangingFruitArmInteractionPointType;

@Mod(CIFCommon.ID)
public class BountifulFaresIntegration {
    public BountifulFaresIntegration(IEventBus modBus) {
        ModList.get().getModContainerById(ModIntegration.BOUNTIFUL_FARES.id()).ifPresent(container -> {
            var version = container.getModInfo().getVersion();
            if (version.getMajorVersion() == 3)
                modBus.addListener((FMLConstructModEvent event) -> {
                    var type = new HangingFruitArmInteractionPointType(version.getMinorVersion() >= 1);
                    CIFArmInteractionPoints.register(CIFArmInteractionPoints.holder("hanging_fruit"), () -> type);
                    NeoForge.EVENT_BUS.register(type);
                });
        });
    }
}
