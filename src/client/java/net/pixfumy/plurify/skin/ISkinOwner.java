package net.pixfumy.plurify.skin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.world.entity.player.PlayerModelType;

public interface ISkinOwner {
    PlayerModelType plurify$getPlayerSkinType();

    void plurify$writeSkinToFile(NativeImage nativeImage, PlayerModelType skinType, String alterUuid);

    NativeImage plurify$getSkinTextureAsNativeImage();

    void plurify$setCustomSkin(NativeImage image, PlayerModelType skinType, String alterUuid);

    String plurify$getAlterId();
}
