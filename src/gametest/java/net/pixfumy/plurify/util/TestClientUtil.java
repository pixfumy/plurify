package net.pixfumy.plurify.util;

import com.mojang.blaze3d.platform.InputConstants;
import eu.pb4.sgui.api.ClickType;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.pixfumy.plurify.mixin.AbstractContainerScreenAccess;
import org.slf4j.Logger;

public class TestClientUtil {

    public static void sendClickToInventoryGuiAtSlot(ClickType clickType, AbstractContainerScreen screen, int slot) {
        int clickX = screen.getMenu().slots.get(slot).x + ((AbstractContainerScreenAccess) screen).getLeftPos();
        int clickY = screen.getMenu().slots.get(slot).y + ((AbstractContainerScreenAccess) screen).getTopPos();

        int modifiers = clickType.shift ? 4097 : 4096;

        screen.mouseClicked(new MouseButtonEvent(clickX, clickY, new MouseButtonInfo(1, modifiers)), false);
    }

    public static void switchToAlterThroughGui(ClientGameTestContext clientGameTestContext, Logger logger, int alterIndex) {
        clientGameTestContext.getInput().holdKeyFor(InputConstants.KEY_K, 10);

        clientGameTestContext.waitTicks(5);

        Screen currentScreen = clientGameTestContext.computeOnClient(minecraft -> minecraft.gui.screen());
        if (currentScreen == null || !(currentScreen instanceof ContainerScreen)) {
            throw new AssertionError("Current Screen should be Main Alters Gui");
        }

        logger.info("✅ Accessed Main Alters GUI through Plurify hotkey (K).");

        ContainerScreen mainAltersGui = (ContainerScreen) currentScreen;

        TestClientUtil.sendClickToInventoryGuiAtSlot(ClickType.MOUSE_LEFT, mainAltersGui, alterIndex);

        clientGameTestContext.getInput().holdKeyFor(InputConstants.KEY_ESCAPE, 10);

        clientGameTestContext.waitTicks(5);
    }

}
