package net.pixfumy.plurify.testclasses.client;

import com.mojang.blaze3d.platform.InputConstants;
import eu.pb4.sgui.api.ClickType;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.pixfumy.plurify.alter.IAltersOwner;
import net.pixfumy.plurify.util.TestClientUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClientGeneralGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientGeneralGameTest.class);

    @Override
    public void runTest(ClientGameTestContext clientGameTestContext) {
        try (TestSingleplayerContext singleplayer = clientGameTestContext.worldBuilder().create()) {

            singleplayer.getServer().runOnServer(minecraftServer -> {
                if (!((IAltersOwner) minecraftServer.getPlayerList().getPlayers().get(0)).plurify$isClientLoaded()) {
                    throw new AssertionError("Plurify Handshake should be true");
                }
            });

            singleplayer.getConnection().waitForChunksRender();

            LOGGER.info("✅ Plurify handshake has been received.");

            clientGameTestContext.getInput().holdKeyFor(InputConstants.KEY_K, 10);

            Screen currentScreen = clientGameTestContext.computeOnClient(minecraft -> minecraft.gui.screen());
            clientGameTestContext.takeScreenshot("main_alters_gui");

            if (currentScreen == null || !(currentScreen instanceof ContainerScreen)) {
                throw new AssertionError("Current Screen should be Main Alters Gui");
            }

            LOGGER.info("✅ Accessed Main Alters GUI through Plurify hotkey (K).");

            ContainerScreen mainAltersGui = (ContainerScreen) currentScreen;

            TestClientUtil.sendClickToInventoryGuiAtSlot(ClickType.MOUSE_LEFT, mainAltersGui, 49);
            clientGameTestContext.waitTicks(5);

            clientGameTestContext.clickScreenButton("gui.done");
            clientGameTestContext.waitTicks(5);

            singleplayer.getServer().runOnServer(minecraftServer -> {
                if (((IAltersOwner) minecraftServer.getPlayerList().getPlayers().get(0)).plurify$getAlters().size() != 2) {
                    throw new AssertionError("Player should have 2 alters.");
                }
            });

            LOGGER.info("✅ Successfully created a new alter.");

            mainAltersGui = (ContainerScreen) clientGameTestContext.computeOnClient(minecraft -> minecraft.gui.screen());
            clientGameTestContext.waitTicks(5);

            clientGameTestContext.takeScreenshot("main_alters_gui_2_alters");

            for (int i = 0; i < 5; i++) {
                TestClientUtil.sendClickToInventoryGuiAtSlot(ClickType.MOUSE_LEFT, mainAltersGui, i % 2);
                clientGameTestContext.waitTicks(5);
            }

            clientGameTestContext.getInput().holdKeyFor(InputConstants.KEY_ESCAPE, 10);

            clientGameTestContext.runOnClient(
                    minecraft -> {
                        minecraft.player.setXRot(90);
                    }
            );

            clientGameTestContext.getInput().holdMouseFor(InputConstants.MOUSE_BUTTON_LEFT, 50);

            singleplayer.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.addItem(Items.IRON_INGOT.getDefaultInstance());
                player.giveExperiencePoints(500);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 10, 10));
            });

            clientGameTestContext.waitTicks(10);

            clientGameTestContext.takeScreenshot("Alter1");

            clientGameTestContext.getInput().holdKeyFor(InputConstants.KEY_K, 10);

            clientGameTestContext.waitTicks(5);

            currentScreen = clientGameTestContext.computeOnClient(minecraft -> minecraft.gui.screen());
            if (currentScreen == null || !(currentScreen instanceof ContainerScreen)) {
                throw new AssertionError("Current Screen should be Main Alters Gui");
            }

            LOGGER.info("✅ Accessed Main Alters GUI through Plurify hotkey (K).");

            mainAltersGui = (ContainerScreen) currentScreen;

            TestClientUtil.sendClickToInventoryGuiAtSlot(ClickType.MOUSE_LEFT, mainAltersGui, 1);

            clientGameTestContext.waitTicks(5);

            clientGameTestContext.getInput().holdKeyFor(InputConstants.KEY_ESCAPE, 10);

            clientGameTestContext.waitTicks(5);

            clientGameTestContext.takeScreenshot("Alter2");

        }
    }
}
