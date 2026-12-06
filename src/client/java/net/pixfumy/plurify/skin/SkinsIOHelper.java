package net.pixfumy.plurify.skin;

import net.minecraft.client.player.LocalPlayer;
import net.pixfumy.plurify.PlurifyClient;
import net.pixfumy.plurify.fileio.AltersIOHelper;
import org.apache.commons.io.FileUtils;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerModelType;

public class SkinsIOHelper {
    public static NativeImage readPlayerAlterSkinFromFile(AbstractClientPlayer player, String alterId) {
        File skinFile = getPlayerAlterSkinFile(player, alterId.toString());
        try {
            return NativeImage.read(new FileInputStream(skinFile));
        } catch (IOException e) {
            PlurifyClient.LOGGER.warn("File " + skinFile + " does not exist or could not be converted to a skin texture. " +
                    "Using the default skin for this account.");
        }
        return null;
    }

    public static void writePlayerAlterSkinToFile(AbstractClientPlayer player, String alterId, NativeImage nativeImage) {
        File dest = getPlayerAlterSkinFile(player, alterId.toString());
        try {
            nativeImage.writeToFile(dest);
        } catch (IOException e) {
            PlurifyClient.LOGGER.error("Could not write file " + dest + ".");
        }
    }

    public static PlayerModelType readPlayerAlterSkinTypeFromFile(LocalPlayer player, String alterId) {
        File skinTypeFile = getPlayerAlterSkinTypeFile(player, alterId.toString());
        try {
            String skinType = Files.readString(skinTypeFile.toPath());
            return Arrays.stream(PlayerModelType.values())
                    .filter(playerModelType -> playerModelType.getSerializedName().equals(skinType))
                    .findFirst()
                    .orElseThrow(IOException::new);
        } catch (IOException e) {
            PlurifyClient.LOGGER.warn("File " + skinTypeFile + " does not exist or could not be converted to a skin texture. " +
                    "Using the default skin for this account.");
        }
        return null;
    }

    public static void writePlayerAlterSkinTypeToFile(AbstractClientPlayer player, String alterId, PlayerModelType skinType) {
        File skinTypeDest = getPlayerAlterSkinTypeFile(player, alterId.toString());
        try {
            Files.writeString(skinTypeDest.toPath(), skinType.getSerializedName());
        } catch (IOException e) {
            PlurifyClient.LOGGER.error("Could not write file " + skinTypeDest + ".");
        }
    }

    public static File getPlayerAlterSkinFile(AbstractClientPlayer player, String alterId) {
        Path playerConfigDir = AltersIOHelper.getPlayerConfigDir(player);
        playerConfigDir.toFile().mkdir();
        return playerConfigDir.resolve(alterId + ".png").toFile();
    }

    public static File getPlayerAlterSkinTypeFile(AbstractClientPlayer player, String alterId) {
        Path playerConfigDir = AltersIOHelper.getPlayerConfigDir(player);
        playerConfigDir.toFile().mkdir();
        return playerConfigDir.resolve(alterId + ".skinType").toFile();
    }

    /**
     * Sample the player's arm (a la blood test) to determine if it's wide or slim
     */
    public static PlayerModelType determinePlayerSkinType(NativeImage skinAsNativeImage) {
        int armSample = (skinAsNativeImage.getPixel(55, 22) >> 24) & 0xFF;
        if (armSample == 0) {
            return PlayerModelType.SLIM;
        } else {
            return PlayerModelType.WIDE;
        }
    }
}
