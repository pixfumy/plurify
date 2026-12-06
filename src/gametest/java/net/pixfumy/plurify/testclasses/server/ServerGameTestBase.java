package net.pixfumy.plurify.testclasses.server;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.pixfumy.plurify.util.MockitoUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Implements generic invokeTestMethod that uses defined Mocks, as well as containing other helper logic
 * for game tests.
 */
public abstract class ServerGameTestBase implements CustomTestMethodInvoker {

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

}
