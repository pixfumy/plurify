package net.pixfumy.plurify.gui;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerModelType;
import net.pixfumy.plurify.skin.ISkinOwner;
import net.pixfumy.plurify.skin.MojangSkinChangeClient;
import net.pixfumy.plurify.skin.SkinsIOHelper;
import net.pixfumy.plurify.network.skinchange.CloseAlterSkinScreenC2SPacket;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class AlterSkinScreen extends Screen {
    private final LocalPlayer player;

    private final String alterId;
    private final RemotePlayer previewPlayer;
    private int frame = 0;
    private Button switchClientButton;
    private Button switchGlobalButton;
    private Button skinTypeButton;
    private Button doneButton;

    private final Model.Simple wideModel = new Model.Simple(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), RenderTypes::entityTranslucent);
    private final Model.Simple slimModel = new Model.Simple(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), RenderTypes::entityTranslucent);

    private NativeImage skinAsNativeImage;
    private PlayerModelType skinType;

    public AlterSkinScreen(LocalPlayer player, String alterId, String alterName) {
        super(Component.nullToEmpty(alterName));
        this.player = player;
        this.previewPlayer = new RemotePlayer(minecraft.level, new GameProfile(UUID.randomUUID(), "previewPlayer"));

        this.alterId = alterId;
        this.skinAsNativeImage = ((ISkinOwner) player).plurify$getSkinTextureAsNativeImage();
        this.skinType = Optional.ofNullable(((ISkinOwner) player).plurify$getPlayerSkinType())
                .orElse(PlayerModelType.WIDE);
    }

    @Override
    public void init() {
        this.previewPlayer.setId(-1);
        this.previewPlayer.getEntityData().set(Avatar.DATA_PLAYER_MODE_CUSTOMISATION,
                player.getEntityData().get(Avatar.DATA_PLAYER_MODE_CUSTOMISATION)
        );

        this.switchClientButton = Button.builder(Component.translatable("plurify.gui.alter_skin_screen.switch_client_only"),
                        button -> {
                            ((ISkinOwner) player).plurify$writeSkinToFile(this.skinAsNativeImage, skinType, alterId);
                            ((ISkinOwner) player).plurify$setCustomSkin(this.skinAsNativeImage, skinType, alterId);
                        })
                .pos(width / 2 - 60, 63)
                .size(120, 20)
                .build();

        switchClientButton.active = false;
        this.addRenderableWidget(switchClientButton);

        this.switchGlobalButton = Button.builder(Component.translatable("plurify.gui.alter_skin_screen.switch_globally"), button -> {

            ((ISkinOwner) player).plurify$writeSkinToFile(this.skinAsNativeImage, skinType, alterId);
            ((ISkinOwner) player).plurify$setCustomSkin(this.skinAsNativeImage, skinType, alterId);

            MojangSkinChangeClient.setSkinTextureGlobal(
                    SkinsIOHelper.getPlayerAlterSkinFile(player, alterId),
                    ((ISkinOwner) player).plurify$getPlayerSkinType()
            );
        })
                .pos(width / 2 - 60, 85)
                .size(120, 20)
                .build();

        // Show the Switching To as the player's custom skin if it exists
        switchGlobalButton.active = false;
        if (skinAsNativeImage != null) {
            switchGlobalButton.active = true;
            ((ISkinOwner) previewPlayer).plurify$setCustomSkin(skinAsNativeImage, skinType,alterId + "_preview");
        }

        this.addRenderableWidget(switchGlobalButton);

        this.skinTypeButton = Button.builder(getLabelForSkinTypeToggle(),
                button -> {
                    skinType = skinType == PlayerModelType.WIDE ? PlayerModelType.SLIM : PlayerModelType.WIDE;
                    button.setMessage(getLabelForSkinTypeToggle());
                    ((ISkinOwner) previewPlayer).plurify$setCustomSkin(skinAsNativeImage, skinType,alterId + "_preview");
                    this.switchClientButton.active = true;
        })
                .pos(55, height - 50)
                .size(62, 20)
                .build();

        skinTypeButton.active = skinAsNativeImage != null;
        this.addRenderableWidget(skinTypeButton);

        this.doneButton = Button.builder(Component.translatable("gui.done"),
                        button -> this.onClose())
                .pos(width / 2 - 50, height - 50)
                .size(100, 20)
                .build();

        this.addRenderableWidget(doneButton);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, 20, CommonColors.WHITE);
        graphics.centeredText(this.font, Component.translatable("plurify.gui.alter_skin_screen.drag_and_drop"), this.width / 2, 32, CommonColors.WHITE);

        // Render preview

        graphics.fill(25,  60, 150, height - 50, CommonColors.BLACK);
        graphics.outline(25,  60, 125, height - 110, CommonColors.WHITE);
        graphics.pose().pushMatrix();
        drawEntity(graphics, 25, 60, 150, height/2 + 56, 50, previewPlayer);
        graphics.pose().popMatrix();
        graphics.centeredText(this.font, Component.translatable("plurify.gui.alter_skin_screen.preview_skin"), 87, 45, CommonColors.WHITE);

        // Render current player skin
        graphics.fill(width - 150,  60, width - 25, height - 50, CommonColors.BLACK);
        graphics.outline(width - 150,  60, 125, height - 110, CommonColors.WHITE);
        graphics.pose().pushMatrix();
        drawEntity(graphics,  width - 150,  60,  width - 25,  height - 50, 55, player);
        graphics.pose().popMatrix();
        graphics.centeredText(this.font, Component.translatable("plurify.gui.alter_skin_screen.current_skin"), width - 150 + 62, 45, CommonColors.YELLOW);

        ++frame;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void onClose() {
        ClientPlayNetworking.send(new CloseAlterSkinScreenC2SPacket(alterId));
        super.onClose();
    }

    @Override
    public void onFilesDrop(List<Path> paths) {
        File droppedFile = paths.getFirst().toFile();
        try {
            NativeImage nativeImage = NativeImage.read(new FileInputStream(droppedFile));
            if (nativeImage != null) {
                this.skinAsNativeImage = nativeImage;

                this.skinType = SkinsIOHelper.determinePlayerSkinType(skinAsNativeImage);
                this.skinTypeButton.active = true;
                this.skinTypeButton.setMessage(getLabelForSkinTypeToggle());

                ((ISkinOwner) previewPlayer).plurify$setCustomSkin(skinAsNativeImage, skinType, alterId + "_preview");
                this.switchClientButton.active = true;
                this.switchGlobalButton.active = true;
            }
        } catch (IOException e) {
            player.sendSystemMessage(Component.literal("Error reading skin"));
        }
    }

    public void drawEntity(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int size, AbstractClientPlayer player) {
        Quaternionf quaternionf = new Quaternionf().rotateZ((float) Math.PI);
        EntityRenderState entityRenderState = getEntityRenderState(player);
        if (entityRenderState instanceof LivingEntityRenderState livingEntityRenderState) {
            livingEntityRenderState.bodyRot = this.frame;
            livingEntityRenderState.yRot = 0;
            livingEntityRenderState.xRot = 0;

            livingEntityRenderState.boundingBoxWidth = livingEntityRenderState.boundingBoxWidth / livingEntityRenderState.scale;
            livingEntityRenderState.boundingBoxHeight = livingEntityRenderState.boundingBoxHeight / livingEntityRenderState.scale;
            livingEntityRenderState.scale = 1.0F;
            livingEntityRenderState.walkAnimationPos = frame;
        }

        Vector3f vector3f = new Vector3f(0.0F, entityRenderState.boundingBoxHeight / 2.0F, 0.0F);

        Model.Simple modelSimple = ((ISkinOwner) player).plurify$getPlayerSkinType() == PlayerModelType.WIDE ?
                wideModel : slimModel;

        if (player instanceof RemotePlayer) {
            graphics.skin(modelSimple,
                    player.getSkin().body().texturePath(),
                    size,
                    player.getXRot(),
                    player.getYRot() + frame,
                    -1.0625f,
                    x1,
                    y1,
                    x2,
                    y2
            );
        } else {
            graphics.entity(entityRenderState, size, vector3f, quaternionf, quaternionf, x1, y1, x2, y2);
        }
    }

    private EntityRenderState getEntityRenderState(AbstractClientPlayer player) {
        EntityRenderDispatcher entityRenderManager = Minecraft.getInstance().getEntityRenderDispatcher();
        AvatarRenderer<AbstractClientPlayer> entityRenderer = (AvatarRenderer<AbstractClientPlayer>) entityRenderManager.getRenderer(player);
        EntityRenderState entityRenderState = entityRenderer.createRenderState(player, 1.0F);
        entityRenderState.lightCoords = 15728880;
        entityRenderState.shadowPieces.clear();
        entityRenderState.outlineColor = 0;
        return entityRenderState;
    }

    private Component getLabelForSkinTypeToggle() {
        return Component.translatable("plurify.gui.alter_skin_screen.model." + this.skinType.getSerializedName());
    }
}
