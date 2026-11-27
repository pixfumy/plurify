package net.pixfumy.plurify.testclasses;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.pixfumy.plurify.alter.IAltersOwner;

public class ClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext clientGameTestContext) {
        try (TestSingleplayerContext singleplayer = clientGameTestContext.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            clientGameTestContext.getInput().holdKeyFor(26, 20);
            clientGameTestContext.getInput().holdKeyFor(14, 10);
            clientGameTestContext.takeScreenshot("example-mod-singleplayer-test");

            singleplayer.getServer().runOnServer(minecraftServer -> {
                if (!((IAltersOwner) minecraftServer.getPlayerList().getPlayers().get(0)).plurify$isClientLoaded()) {
                    throw new AssertionError("Plurify Handshake should be true");
                }
            });
        }
    }
}
