package net.pixfumy.plurify.util;

import eu.pb4.sgui.api.ClickType;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.pixfumy.plurify.mixin.AbstractContainerScreenAccess;

public class TestClientUtil {

    public static void sendClickToInventoryGuiAtSlot(ClickType clickType, AbstractContainerScreen screen, int slot) {
        int clickX = screen.getMenu().slots.get(slot).x + ((AbstractContainerScreenAccess) screen).getLeftPos();
        int clickY = screen.getMenu().slots.get(slot).y + ((AbstractContainerScreenAccess) screen).getTopPos();

        int modifiers = clickType.shift ? 4097 : 4096;

        screen.mouseClicked(new MouseButtonEvent(clickX, clickY, new MouseButtonInfo(1, modifiers)), false);
    }
}
