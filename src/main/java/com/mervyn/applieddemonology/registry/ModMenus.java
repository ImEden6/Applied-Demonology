package com.mervyn.applieddemonology.registry;

import java.util.function.Supplier;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.menu.PactTerminalMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, AppliedDemonology.MODID);

    public static final Supplier<MenuType<PactTerminalMenu>> PACT_TERMINAL =
            MENUS.register("pact_terminal", () -> IMenuTypeExtension.create(PactTerminalMenu::new));
}
