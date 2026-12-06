package net.pixfumy.plurify.util;

import net.pixfumy.plurify.testclasses.server.ServerGameTestBase;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class TestResourceUtil {

    public static Path loadTestResourceAsPath(String resourceName) {
        try {
            return Paths.get(TestResourceUtil.class.getClassLoader().getResource(resourceName).toURI());
        } catch (URISyntaxException | NullPointerException e) {
            ServerGameTestBase.LOGGER.info("Could not find resource " + resourceName + ", defaulting to null");
            return null;
        }
    }

}
