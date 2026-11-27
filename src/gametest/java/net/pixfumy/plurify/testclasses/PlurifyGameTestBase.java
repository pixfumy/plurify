package net.pixfumy.plurify.testclasses;

import com.mojang.authlib.GameProfile;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.gui.SignGui;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.pixfumy.plurify.alter.Alter;
import net.pixfumy.plurify.alter.IAltersOwner;
import net.pixfumy.plurify.gui.MainAltersGui;
import net.pixfumy.plurify.gui.PlurifyChestGui;
import net.pixfumy.plurify.util.MockitoUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

/**
 * Implements generic invokeTestMethod that uses defined Mocks, as well as containing other helper logic
 * for game tests.
 */
public abstract class PlurifyGameTestBase implements CustomTestMethodInvoker {

    public static final Logger LOGGER = LoggerFactory.getLogger("PlurifyGameTestBase");

    /**
     * Invoke the test method with mocked Plurify classes plus any other mocked library classes.
     *
     * ReflectiveOperationExceptions are caught and propagated as normal, while any other Exceptions
     * are caught and wrapped with ReflectiveOperationException to conform with this Override method's
     * signature.
     */
    @Override
    public void invokeTestMethod(GameTestHelper context, Method method) throws ReflectiveOperationException {
        LOGGER.info("Starting game test " + method.getName());
        try {
            MockitoUtil.runWithMocks(getClass().getSimpleName() + "/" + method.getName(), () -> method.invoke(this, context));
            LOGGER.info("Finished game test " + method.getName());
        } catch (ReflectiveOperationException e) {
            LOGGER.info("Caught error in game test " + method.getName());
            throw e;
        } catch (Exception e) {
            LOGGER.info("Caught error in game test " + method.getName());
            throw new ReflectiveOperationException(e);
        }
    }

    /**
     * TODO: this copies a deprecated mojang method GameTestHelper$makeMockServerPlayerInLevel but I couldn't find
     * any docs on why it's deprecated or on what to use as an alternative. Keep it for now and see if they
     * have an alternative in 26.4.
     *
     * This creates a player whose UUID is the same result as UUID.nameUUIDFromBytes(playerName.getBytes(StandardCharsets.UTF_8)),
     * for "Player" this gives fcf69378-f34a-3979-8462-592d9f1cf355
     */
    protected ServerPlayer createPlayerAndPutInWorld(GameTestHelper context, String playerName, UUID playerUuid) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(playerUuid, playerName), false);

        ServerPlayer player = new ServerPlayer(context.getLevel().getServer(), context.getLevel(), cookie.gameProfile(), cookie.clientInformation());

        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        context.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);

        return player;
    }

    protected void removePlayerFromWorld(ServerPlayer player) {
        PlayerList playerList = player.level().getServer().getPlayerList();
        playerList.remove(player);
    }

    protected void runCommandAsPlayer(ServerPlayer player, String command) {
        MinecraftServer server = player.level().getServer();
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
    }

    protected boolean sendClickToGui(ServerPlayer player, int clickSlot, ClickType clickType) {
        return Optional.ofNullable(SguiUtils.getCurrentGui(player))
                .filter(guiLike -> guiLike instanceof PlurifyChestGui)
                .map(guiLike -> ((PlurifyChestGui) guiLike).sendClick(clickSlot, clickType))
                .orElse(false);
    }

    protected void enterStringToSignGui(ServerPlayer player, String line) {
        Optional.ofNullable(SguiUtils.getCurrentGui(player))
                .filter(guiLike -> guiLike instanceof SignGui)
                .ifPresent(guiLike -> ((SignGui) guiLike).setLine(0, Component.literal(line)));
    }

    protected void closeCurrentGui(ServerPlayer player) {
        Optional.ofNullable(SguiUtils.getCurrentGui(player))
                .ifPresent(guiLike -> guiLike.close());
    }

    protected Alter createAlterThroughGui(ServerPlayer player, String alterName) {
        runCommandAsPlayer(player, "alters");
        sendClickToGui(player, 49, ClickType.MOUSE_LEFT);
        enterStringToSignGui(player, alterName);
        closeCurrentGui(player);
        return ((IAltersOwner) player).plurify$getAlters().values().stream().filter(alter -> alter.getName().getString().equals(alterName))
                .findFirst().orElse(null);
    }

    protected void switchToAlterThroughGui(ServerPlayer player, Alter alter) {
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
}
