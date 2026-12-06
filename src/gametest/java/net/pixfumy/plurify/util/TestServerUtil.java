package net.pixfumy.plurify.util;

import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.gui.SignGui;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.pixfumy.plurify.alter.Alter;
import net.pixfumy.plurify.alter.IAltersOwner;
import net.pixfumy.plurify.gui.MainAltersGui;
import net.pixfumy.plurify.gui.PlurifyChestGui;
import net.pixfumy.plurify.testclasses.server.ServerGameTestBase;

import java.util.Optional;

public class TestServerUtil {
    public static void switchToAlterThroughGui(ServerGameTestBase serverGameTestBase, ServerPlayer player, Alter alter) {
        runCommandAsPlayer(player, "alters");
        Object currentGui = SguiUtils.getCurrentGui(player);
        if (currentGui instanceof MainAltersGui) {
            MainAltersGui mainAltersGui = (MainAltersGui) currentGui;
            for (int i = 0; i < mainAltersGui.getSize(); i++) {
                if (mainAltersGui.getGuiElement(i).getItemStack().getItemName().equals(alter.getName())) {
                    sendClickToGui(player, i, ClickType.MOUSE_LEFT);
                    return;
                }
            }
        }
    }

    protected static void runCommandAsPlayer(ServerPlayer player, String command) {
        MinecraftServer server = player.level().getServer();
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
    }

    protected static boolean sendClickToGui(ServerPlayer player, int clickSlot, ClickType clickType) {
        return Optional.ofNullable(SguiUtils.getCurrentGui(player))
                .filter(guiLike -> guiLike instanceof PlurifyChestGui)
                .map(guiLike -> ((PlurifyChestGui) guiLike).sendClick(clickSlot, clickType))
                .orElse(false);
    }

    protected static void enterStringToSignGui(ServerPlayer player, String line) {
        Optional.ofNullable(SguiUtils.getCurrentGui(player))
                .filter(guiLike -> guiLike instanceof SignGui)
                .ifPresent(guiLike -> ((SignGui) guiLike).setLine(0, Component.literal(line)));
    }

    protected static void closeCurrentGui(ServerPlayer player) {
        Optional.ofNullable(SguiUtils.getCurrentGui(player))
                .ifPresent(guiLike -> guiLike.close());
    }

    public static Alter createAlterThroughGui(ServerPlayer player, String alterName) {
        runCommandAsPlayer(player, "alters");
        sendClickToGui(player, 49, ClickType.MOUSE_LEFT);
        enterStringToSignGui(player, alterName);
        closeCurrentGui(player);
        return ((IAltersOwner) player).plurify$getAlters().values().stream().filter(alter -> alter.getName().getString().equals(alterName))
                .findFirst().orElse(null);
    }
}
