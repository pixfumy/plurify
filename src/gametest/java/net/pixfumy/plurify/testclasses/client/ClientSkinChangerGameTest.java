package net.pixfumy.plurify.testclasses.client;

import com.mojang.blaze3d.platform.InputConstants;
import eu.pb4.sgui.api.ClickType;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.pixfumy.plurify.alter.IAltersOwner;
import net.pixfumy.plurify.util.TestClientUtil;
import net.pixfumy.plurify.util.TestResourceUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;

public class ClientSkinChangerGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientSkinChangerGameTest.class);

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
                throw new AssertionError("Current Screen should be Main Alters Gui.");
            }

            LOGGER.info("✅ Accessed Main Alters GUI through Plurify hotkey (K).");

            ContainerScreen mainAltersGui = (ContainerScreen) currentScreen;

            TestClientUtil.sendClickToInventoryGuiAtSlot(ClickType.MOUSE_LEFT_SHIFT, mainAltersGui, 0);

            clientGameTestContext.waitTicks(10);

            currentScreen = clientGameTestContext.computeOnClient(minecraft -> minecraft.gui.screen());
            clientGameTestContext.takeScreenshot("alter_details_gui");

            if (currentScreen == null || !(currentScreen instanceof ContainerScreen)) {
                throw new AssertionError("Current Screen should be Alter Details Gui.");
            }

            ContainerScreen alterDetailsGui = (ContainerScreen) currentScreen;

            LOGGER.info("✅ Accessed Alter Details Gui through Main Alters Gui.");

            TestClientUtil.sendClickToInventoryGuiAtSlot(ClickType.MOUSE_LEFT,  alterDetailsGui, 28);

            clientGameTestContext.waitTicks(10);

            currentScreen = clientGameTestContext.computeOnClient(minecraft -> minecraft.gui.screen());

            if (currentScreen == null) {
                throw new AssertionError("Current Screen should be Skin Changer");
            }
            clientGameTestContext.takeScreenshot("alter_skin_screen");

            LOGGER.info("✅ Accessed Alter Skin Changer");

            clientGameTestContext.waitTicks(10);

            Path phosSkin = TestResourceUtil.loadTestResourceAsPath("ClientSkinChangerGameTest/phos.png");

            clientGameTestContext.runOnClient(minecraft -> minecraft.gui.screen().onFilesDrop(List.of(phosSkin)));

            clientGameTestContext.waitTicks(20);
        }
    }
}
