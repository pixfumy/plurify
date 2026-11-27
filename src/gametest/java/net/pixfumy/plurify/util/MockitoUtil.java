package net.pixfumy.plurify.util;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.Player;
import net.pixfumy.plurify.fileio.AltersIOHelper;
import org.mockito.MockedStatic;
import org.mockito.stubbing.Answer;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Callable;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.internal.stubbing.answers.DoesNothing.doesNothing;

public class MockitoUtil {

    /**
     * Runs a GameTest within a mocked environment. try-with-resources is used so that separate tests can run asynchronously
     * using different mocked resources while not violating the principle of at most 1 mock per class.
     *
     * Test method name is passed into this method and used as an identifier to locate test resources for a specific
     * test case, or any other case-specific mock logic we need.
     */
    public static void runWithMocks(String methodName, Callable callable) throws Exception {
        try (MockedStatic<AltersIOHelper> mockAltersIOHelper = setupMockAltersIOHelper(methodName)){
            callable.call();
        }
    }

    /**
     * Mock the AltersIOHelper since test cases shouldn't depend on their env's file system. Instead, we load
     * alter data from /resources, ensuring multiple tests can run at the same time independent of the file system state.
     *
     * In practice this is very similar to AltersIOHelper but we never write,
     */
    private static MockedStatic<AltersIOHelper> setupMockAltersIOHelper(String methodName) throws URISyntaxException {
        MockedStatic<AltersIOHelper> mockAltersIOHelper = mockStatic(AltersIOHelper.class, CALLS_REAL_METHODS);

        mockAltersIOHelper.when(() -> AltersIOHelper.getPlayerAltersConfigFile((UUID) any())).thenAnswer(
                (Answer<Path>) invocation -> {

                    UUID playerUuid = invocation.getArgument(0);

                    Path testResourcePathForMethod = TestResourceUtil.loadTestResourceAsPath(methodName);
                    if (testResourcePathForMethod == null) {
                        return FabricLoader.getInstance().getGameDir().resolve(".plurifyTest");
                    }
                    return testResourcePathForMethod.resolve("config/" + playerUuid + "/alter_data.json");

                }
        );

        mockAltersIOHelper.when(() -> AltersIOHelper.getPlurifyWorldPlayerDir(any())).thenAnswer(
                (Answer<Path>) invocation -> {

                    Player player = invocation.getArgument(0);

                    Path testResourcePathForMethod = TestResourceUtil.loadTestResourceAsPath(methodName);
                    if (testResourcePathForMethod == null) {
                        return FabricLoader.getInstance().getGameDir().resolve(".plurifyTest");
                    }
                    return testResourcePathForMethod.resolve("world/plurify/" + player.getStringUUID());

                }
        );

        /* Cancel all file writes since we're not referencing them anyway. Instead, we separately test the pure parts
        of the write logic, i.e. serialization logic. */
        mockAltersIOHelper.when(() -> AltersIOHelper.writePlayerAltersToFile(any())).thenAnswer(doesNothing());

        return mockAltersIOHelper;
    }
}
