package net.pixfumy.plurify.pluralkit;

import kong.unirest.*;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerPlayer;
import net.pixfumy.plurify.alter.Alter;
import net.pixfumy.plurify.alter.IAltersOwner;
import net.pixfumy.plurify.alter.PlayerAltersConfig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PluralKitApiClientTest {

    @Test
    void testThatSuccessfulPluralKitResponseIsParsed() {
        executeWithMockHttp("PluralKitResponseSuccess.json", true, () -> {
            ServerPlayer player = getMockPlayer();
            PlayerAltersConfig playerAltersConfig = PluralKitApiClient.requestSystemMembersFromPluralKit(player, "abcde");
            assertEquals(2, playerAltersConfig.alters().size(), "PK Response parses two alters into PlayerAltersConfig.");
            assertEquals("Member1", playerAltersConfig.alters().get(0).name(), "1st alter from PK is named Member1");
            assertEquals(UUID.fromString("4e9f73cf-14c6-4842-98f4-0500f547e585"), playerAltersConfig.alters().get(0).uuid(), "1st alter from PK has correct UUID");
            assertEquals("Member2", playerAltersConfig.alters().get(1).name(), "2nd alter from PK is named Member2");
            assertEquals(UUID.fromString("f31e75a6-58b1-4538-8c8d-858f29de7790"), playerAltersConfig.alters().get(1).uuid(), "2nd alter from PK has correct UUID");
            return null;
        });
    }

    @Test
    void testThatEmptyPluralKitResponseReturnsEmptyConfig() {
        executeWithMockHttp("PluralKitResponseEmpty.json", true, () -> {
            ServerPlayer player = getMockPlayer();
            PlayerAltersConfig playerAltersConfig = PluralKitApiClient.requestSystemMembersFromPluralKit(player, "abcde");
            assertNotNull(playerAltersConfig, "PlayerAltersConfig is non-null");
            assertTrue(playerAltersConfig.alters().isEmpty(), "PlayerAltersConfig.alters() is empty");
            return null;
        });
    }

    @Test
    void testThatFailedPluralKitResponseReturnsNull() {
        executeWithMockHttp("PluralKitResponseFailed.json", false, () -> {
            ServerPlayer player = getMockPlayer();
            PlayerAltersConfig playerAltersConfig = PluralKitApiClient.requestSystemMembersFromPluralKit(player, "abcde");
            assertNull(playerAltersConfig, "PlayerAltersConfig is null");
            return null;
        });
    }

    @Test
    void testThatSystemIdCanContainDashes() {
        executeWithMockHttp("PluralKitResponseSuccess.json", true, () -> {
            ServerPlayer player = getMockPlayer();
            PlayerAltersConfig playerAltersConfig = PluralKitApiClient.requestSystemMembersFromPluralKit(player, "abc-def");
            assertNotNull(playerAltersConfig, "PlayerAltersConfig is null");
            return null;
        });
    }

    @Test
    void testThatNonAlphabeticSystemIdReturnsNull() {
        executeWithMockHttp("PluralKitResponseSuccess.json", true, () -> {
            ServerPlayer player = getMockPlayer();
            PlayerAltersConfig playerAltersConfig = PluralKitApiClient.requestSystemMembersFromPluralKit(player, "abcd1");
            assertNull(playerAltersConfig, "PlayerAltersConfig is null");
            return null;
        });
    }

    @Test
    void testThatWhiteSpaceInSystemIdReturnsNull() {
        executeWithMockHttp("PluralKitResponseSuccess.json", true, () -> {
            ServerPlayer player = getMockPlayer();
            PlayerAltersConfig playerAltersConfig = PluralKitApiClient.requestSystemMembersFromPluralKit(player, "abc de");
            assertNull(playerAltersConfig, "PlayerAltersConfig is null");
            return null;
        });
    }

    @BeforeAll
    static void beforeAll() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private void executeWithMockHttp(String resourceName, boolean successful, Callable<Void> callable) {
        try (InputStream is = PluralKitApiClientTest.class.getResourceAsStream("/" + resourceName);
             MockedStatic<Unirest> mockUnirest = mockStatic(Unirest.class)) {

            String pkResponseBody = new String(is.readAllBytes());

            HttpResponse mockPkResponse = mock(StringResponse.class);

            when(mockPkResponse.ifFailure(any())).thenCallRealMethod();
            when(mockPkResponse.ifSuccess(any())).thenCallRealMethod();

            when(mockPkResponse.getBody()).thenReturn(pkResponseBody);
            when(mockPkResponse.isSuccess()).thenReturn(successful);

            GetRequest mockGetRequest = mock(GetRequest.class);
            when(mockGetRequest.routeParam(anyString(), anyString())).thenReturn(mockGetRequest);
            when(mockGetRequest.asString()).thenReturn(mockPkResponse);

            mockUnirest.when(() -> Unirest.get(anyString())).thenReturn(mockGetRequest);

            callable.call();
        } catch (Exception e) {
            fail(e);
        }
    }

    private ServerPlayer getMockPlayer() {
        ServerPlayer player = mock(ServerPlayer.class, withSettings().extraInterfaces(IAltersOwner.class));
        when(player.getScoreboardName()).thenReturn("TestPlayer");
        when(player.getUUID()).thenReturn(UUID.nameUUIDFromBytes("TestPlayer".getBytes(StandardCharsets.UTF_8)));

        Alter mockAlter = mock(Alter.class);
        when(mockAlter.getUuid()).thenReturn(UUID.nameUUIDFromBytes("Alter".getBytes(StandardCharsets.UTF_8)));
        when(((IAltersOwner) player).plurify$getCurrentAlter()).thenReturn(mockAlter);

        return player;
    }

}