package net.pixfumy.plurify.testclasses.server;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.pixfumy.plurify.alter.Alter;
import net.pixfumy.plurify.alter.IAltersOwner;
import net.pixfumy.plurify.gui.icon.PlurifyIconUtil;
import net.pixfumy.plurify.mixin.access.PlayerAdvancementsAccess;
import net.pixfumy.plurify.mixin.access.StatsCounterAccess;
import net.pixfumy.plurify.util.TestServerUtil;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * This gametest validates a little bit of each major component. Joining/leaving worlds, switching alters,
 * File IO (partially mocked), and GUI. More fine-grained testing of each component is done in other tests.
 */
public class ServerGeneralGameTest extends ServerGameTestBase {

    /**
     * 1. Join a world with no existing Plurify alters or alter data
     * 2. assert that a single alter is created for this player
     * 3. Create a second alter and switch to it
     * 4. Do some player actions that affect inventory, position, stats, advancements
     * 5. Switch back to the first alter and assert that only one alter reflects the player actions
     */
    @GameTest
    public void testJoinWorldWithNoPlurifyData(GameTestHelper context) {
        ServerPlayer player = createPlayerAndPutInWorld(
                context,
                "NoPlurifyData",
                UUID.fromString("00000000-0000-0001-0000-000000000000")
        );

        MinecraftServer server = player.level().getServer();

        PlayerAdvancements playerAdvancements = player.getAdvancements();
        Map<Identifier, AdvancementProgress> advancementProgressMap = ((PlayerAdvancementsAccess) playerAdvancements).invokeAsData().map();

        // assert the player data is empty
        context.assertTrue(advancementProgressMap.isEmpty(),  "Advancements should be empty");
        context.assertTrue(player.getInventory().isEmpty(), "Inventory should be empty");
        context.assertTrue(((StatsCounterAccess) player.getStats()).getStats().isEmpty(), "Stats should be empty");

        // player has one alter
        context.assertValueEqual(((IAltersOwner) player).plurify$getAlters().size(), 1, "Player Alters");

        // First alter is created with same name as player and a non-null icon
        Alter alter1 = ((IAltersOwner) player).plurify$getCurrentAlter();
        context.assertValueEqual(alter1.getName(), Component.literal("NoPlurifyData"), "Alter name");
        context.assertTrue(PlurifyIconUtil.isAnyPlurifyItem(alter1.getIcon()), "Alter should have a non-null PlurifyIcon");

        // create another alter
        Alter alter2 = TestServerUtil.createAlterThroughGui(player, "alter2");
        TestServerUtil.switchToAlterThroughGui(this, player, alter2);

        // change some player data
        AdvancementHolder acquireHardwareAdvancement = server.getAdvancements().get(Identifier.parse("story/smelt_iron"));
        player.getInventory().setItem(0, Items.FLINT_AND_STEEL.getDefaultInstance());
        player.teleportTo(server.getLevel(Level.NETHER), 1, 1, 1, Set.of(), 0, 1, false);
        player.getAdvancements().award(acquireHardwareAdvancement, "iron");
        player.awardStat(Stats.JUMP, 10);

        // assert that the player reflects the above changes, then switch alters a few times and verify the alters reflect the data
        context.assertTrue(player.level().dimension().equals(Level.NETHER), "Player is in the nether");
        context.assertValueEqual(player.getInventory().getItem(0).getItem(), Items.FLINT_AND_STEEL, "Player inventory slot 0 is Flint & Steel");
        context.assertTrue(player.getAdvancements().getOrStartProgress(acquireHardwareAdvancement).isDone(), "Player has acquire hardware");
        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) == 10, "Player Jump stat is 10");

        TestServerUtil.switchToAlterThroughGui(this, player, alter1);

        context.assertFalse(player.level().dimension().equals(Level.NETHER), "Player is no longer in the nether.");
        context.assertValueEqual(player.getInventory().getItem(0), ItemStack.EMPTY, "Player inventory slot 0 is empty");
        context.assertFalse(player.getAdvancements().getOrStartProgress(acquireHardwareAdvancement).isDone(), "Player does not have acquire hardware");
        context.assertFalse(player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) == 10, "Player Jump stat is 0");



        context.assertTrue(alter2.getLevel().dimension().equals(Level.NETHER), "Alter2 is in the nether");
        context.assertValueEqual(alter2.getPlayerInventory().getItem(0).getItem(), Items.FLINT_AND_STEEL, "Alter2 inventory slot 0 is Flint & Steel");

        AdvancementProgress alter2Advancement = alter2.getAdvancements().map().get(Identifier.parse("story/smelt_iron"));
        alter2Advancement.update(acquireHardwareAdvancement.value().requirements());
        context.assertTrue(alter2Advancement.isDone(), "Alter2 should have acquire hardware");
        context.assertValueEqual(alter2.getStats().get(Stats.CUSTOM.get(Stats.JUMP)), 10, "Alter2 Jump stat is 10");



        context.assertFalse(alter1.getLevel().dimension().equals(Level.NETHER), "Alter1 is not in the nether.");
        context.assertValueEqual(alter1.getPlayerInventory().getItem(0), ItemStack.EMPTY, "Alter1 inventory slot 0 is empty");
        context.assertTrue(alter1.getStats().isEmpty(), "Player Jump stat is 0");
        removePlayerFromWorld(player);

        acquireHardwareAdvancement.value().requirements();
        AdvancementProgress alter1Advancement = alter1.getAdvancements().map().get(Identifier.parse("story/smelt_iron"));
        if (alter1Advancement != null) {
            alter1Advancement.update(acquireHardwareAdvancement.value().requirements());
            context.assertFalse(alter1Advancement.isDone(), "Alter1 does not have acquire hardware.");
        }

        context.succeed();
    }

    /**
     * 1. Join a world with no existing Plurify alters or alter data
     * 2. assert that 2 alters are created for this player but that no world-specific data is loaded
     * 3. Switch to the 2nd alter
     * 4. Do some player actions that affect inventory, position, stats, advancements
     * 5. Switch back to the first alter and assert that only one alter reflects the player actions
     */
    @GameTest
    void testJoinWorldWithAltersConfigButNoWorldData(GameTestHelper context) {
        ServerPlayer player = createPlayerAndPutInWorld(
                context,
                "AltersConfigNoWorldData",
                UUID.fromString("00000000-0000-0000-0000-000000000000")
        );

        MinecraftServer server = player.level().getServer();

        PlayerAdvancements playerAdvancements = player.getAdvancements();
        Map<Identifier, AdvancementProgress> advancementProgressMap = ((PlayerAdvancementsAccess) playerAdvancements).invokeAsData().map();

        context.assertTrue(advancementProgressMap.isEmpty(),  "Advancements should be empty");
        context.assertTrue(player.getInventory().isEmpty(), "Inventory should be empty");
        context.assertTrue(((StatsCounterAccess) player.getStats()).getStats().isEmpty(), "Stats should be empty");

        context.assertValueEqual(((IAltersOwner) player).plurify$getAlters().size(), 2, "Player Alters");

        Alter alter1 = ((IAltersOwner) player).plurify$getCurrentAlter();
        context.assertValueEqual(alter1.getName(), Component.literal("Alter1"), "Alter1 name");
        context.assertTrue(PlurifyIconUtil.isAnyPlurifyItem(alter1.getIcon()), "Alter should have a non-null PlurifyIcon");

        // get the other alter, the one that isn't current
        Alter alter2 = ((IAltersOwner) player).plurify$getAlters().values().stream().reduce(alter1, (a1, a2) ->
                a1.isCurrentAlter() ? a2 : a1);

        context.assertValueEqual(alter2.getName(), Component.literal("Alter2"), "Alter name");
        context.assertTrue(PlurifyIconUtil.isAnyPlurifyItem(alter2.getIcon()), "Alter should have a non-null PlurifyIcon");

        TestServerUtil.switchToAlterThroughGui(this, player, alter2);

        AdvancementHolder acquireHardwareAdvancement = server.getAdvancements().get(Identifier.parse("story/smelt_iron"));
        player.getInventory().setItem(0, Items.FLINT_AND_STEEL.getDefaultInstance());
        player.teleportTo(server.getLevel(Level.NETHER), 1, 1, 1, Set.of(), 0, 1, false);
        player.getAdvancements().award(acquireHardwareAdvancement, "iron");
        player.awardStat(Stats.JUMP, 10);

        context.assertTrue(player.level().dimension().equals(Level.NETHER), "Player is in the nether");
        context.assertValueEqual(player.getInventory().getItem(0).getItem(), Items.FLINT_AND_STEEL, "Player inventory slot 0 is Flint & Steel");
        context.assertTrue(player.getAdvancements().getOrStartProgress(acquireHardwareAdvancement).isDone(), "Player has acquire hardware");
        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) == 10, "Player Jump stat is 10");

        TestServerUtil.switchToAlterThroughGui(this, player, alter1);

        context.assertFalse(player.level().dimension().equals(Level.NETHER), "Player is no longer in the nether.");
        context.assertValueEqual(player.getInventory().getItem(0), ItemStack.EMPTY, "Player inventory slot 0 is empty");
        context.assertFalse(player.getAdvancements().getOrStartProgress(acquireHardwareAdvancement).isDone(), "Player does not have acquire hardware");
        context.assertFalse(player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) == 10, "Player Jump stat is 0");



        context.assertTrue(alter2.getLevel().dimension().equals(Level.NETHER), "Alter2 is in the nether");
        context.assertValueEqual(alter2.getPlayerInventory().getItem(0).getItem(), Items.FLINT_AND_STEEL, "Alter2 inventory slot 0 is Flint & Steel");

        AdvancementProgress alter2Advancement = alter2.getAdvancements().map().get(Identifier.parse("story/smelt_iron"));
        alter2Advancement.update(acquireHardwareAdvancement.value().requirements());
        context.assertTrue(alter2Advancement.isDone(), "Alter2 should have acquire hardware");
        context.assertValueEqual(alter2.getStats().get(Stats.CUSTOM.get(Stats.JUMP)), 10, "Alter2 Jump stat is 10");



        context.assertFalse(alter1.getLevel().dimension().equals(Level.NETHER), "Alter1 is not in the nether.");
        context.assertValueEqual(alter1.getPlayerInventory().getItem(0), ItemStack.EMPTY, "Alter1 inventory slot 0 is empty");
        context.assertTrue(alter1.getStats().isEmpty(), "Player Jump stat is 0");
        removePlayerFromWorld(player);

        acquireHardwareAdvancement.value().requirements();
        AdvancementProgress alter1Advancement = alter1.getAdvancements().map().get(Identifier.parse("story/smelt_iron"));
        if (alter1Advancement != null) {
            alter1Advancement.update(acquireHardwareAdvancement.value().requirements());
            context.assertFalse(alter1Advancement.isDone(), "Alter1 does not have acquire hardware.");
        }

        context.succeed();
    }

    /**
     * 1. Join a world with 1 existing Plurify alter and alter data
     * 2. assert that 1 alter is created for this player
     * 3. Create and switch to a 2nd alter
     * 4. Do some assertions on the 2nd alter
     * 5. Switch back to the first alter and assert that it sitll has the player data loaded from the file
     */
    @GameTest
    void testJoinWorldWithAllExistingPlurifyData(GameTestHelper context) {
        ServerPlayer player = createPlayerAndPutInWorld(context,
                "AllExistingPlurifyData",
                UUID.fromString("00000000-0000-0000-0000-000000000010")
        );
        MinecraftServer server = player.level().getServer();

        context.assertValueEqual(((IAltersOwner) player).plurify$getAlters().size(), 1, "Player Alters");

        context.assertTrue(player.getInventory().getItem(0).getItem() == Items.DIAMOND_SWORD,
                "Alter1 Inventory slot 0 is diamond sword");
        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 600000,
                "Alter1 has a significant amount of playtime :p");

        ServerAdvancementManager serverAdvancementManager = server.getAdvancements();
        AdvancementHolder enterEndAdvancement = serverAdvancementManager.get(Identifier.parse("story/enter_the_end"));
        context.assertTrue(player.getAdvancements().getOrStartProgress(enterEndAdvancement).isDone(),
                "Alter1 has enter end advancement");

        player.getInventory().setItem(1, Items.ENDER_DRAGON_SPAWN_EGG.getDefaultInstance());

        Alter alter1 = ((IAltersOwner) player).plurify$getCurrentAlter();
        Alter alter2 = TestServerUtil.createAlterThroughGui(player, "Alter2");

        context.assertValueEqual(((IAltersOwner) player).plurify$getAlters().size(), 2, "Player Alters");

        TestServerUtil.switchToAlterThroughGui(this, player, alter2);

        context.assertValueEqual(alter2.getName(), Component.literal("Alter2"), "Alter name");
        context.assertTrue(PlurifyIconUtil.isAnyPlurifyItem(alter2.getIcon()), "Alter should have a non-null PlurifyIcon");

        context.assertTrue(player.getInventory().getItem(0).isEmpty(),
                "Alter2 Inventory slot 0 is empty");
        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) == 0,
                "Alter2 has 0 playtime");

        context.assertFalse(player.getAdvancements().getOrStartProgress(enterEndAdvancement).isDone(),
                "Alter2 does not have enter end advancement");

        TestServerUtil.switchToAlterThroughGui(this, player, alter1);

        context.assertTrue(player.getInventory().getItem(0).getItem() == Items.DIAMOND_SWORD,
                "Alter1 Inventory slot 0 is diamond sword");
        context.assertTrue(player.getInventory().getItem(1).getItem() == Items.ENDER_DRAGON_SPAWN_EGG,
        "Alter1 still has the Ender Dragon egg we gave it earlier.");

        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 600000,
                "Alter1 has a significant amount of playtime :p");

        context.assertTrue(player.getAdvancements().getOrStartProgress(enterEndAdvancement).isDone(),
                "Alter1 has enter end advancement");

        removePlayerFromWorld(player);

        context.succeed();
    }

    /**
     * 1. Join a world with 2 existing Plurify alters and alter data
     * 2. assert that 2 alters are created for this player
     * 3. switch to 2nd alter
     * 4. Do some assertions on the 2nd alter
     * 5. Switch back to the first alter and assert that it sitll has the player data loaded from the file
     */
    @GameTest
    void testJoinWorldWithAllExistingPlurifyDataMultipleAlters(GameTestHelper context) {
        ServerPlayer player = createPlayerAndPutInWorld(context,
                "AllExistingPlurifyDataMultipleAlters",
                UUID.fromString("00000000-0000-0000-0000-000000000020")
        );
        MinecraftServer server = player.level().getServer();

        context.assertValueEqual(((IAltersOwner) player).plurify$getAlters().size(), 2, "Player Alters");

        context.assertTrue(player.getInventory().getItem(0).getItem() == Items.DIAMOND_SWORD,
                "Alter1 Inventory slot 0 is diamond sword");
        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 600000,
                "Alter1 has a significant amount of playtime :p");

        ServerAdvancementManager serverAdvancementManager = server.getAdvancements();
        AdvancementHolder enterEndAdvancement = serverAdvancementManager.get(Identifier.parse("story/enter_the_end"));
        context.assertTrue(player.getAdvancements().getOrStartProgress(enterEndAdvancement).isDone(),
                "Alter1 has enter end advancement");

        player.getInventory().setItem(1, Items.ENDER_DRAGON_SPAWN_EGG.getDefaultInstance());

        Alter alter1 = ((IAltersOwner) player).plurify$getCurrentAlter();

        // get the other alter, the one that isn't current
        Alter alter2 = ((IAltersOwner) player).plurify$getAlters().values().stream().reduce(alter1, (a1, a2) ->
                a1.isCurrentAlter() ? a2 : a1);

        TestServerUtil.switchToAlterThroughGui(this, player, alter2);

        context.assertTrue(player.getInventory().getItem(0).getItem() == Items.DIAMOND_PICKAXE,
                "Alter2 Inventory slot 0 is diamond pickaxe");
        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) == 300000,
                "Alter2 has 300000 playtime");

        context.assertFalse(player.getAdvancements().getOrStartProgress(enterEndAdvancement).isDone(),
                "Alter2 does not have enter end advancement");
        AdvancementHolder enterNetherAdvancement = serverAdvancementManager.get(Identifier.parse("story/enter_the_nether"));
        context.assertTrue(player.getAdvancements().getOrStartProgress(enterNetherAdvancement).isDone(),
                "Alter2 has enter nether advancement");

        TestServerUtil.switchToAlterThroughGui(this, player, alter1);

        context.assertTrue(player.getInventory().getItem(0).getItem() == Items.DIAMOND_SWORD,
                "Alter1 Inventory slot 0 is diamond sword");
        context.assertTrue(player.getInventory().getItem(1).getItem() == Items.ENDER_DRAGON_SPAWN_EGG,
                "Alter1 still has the Ender Dragon egg we gave it earlier.");

        context.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 600000,
                "Alter1 has a significant amount of playtime :p");

        context.assertTrue(player.getAdvancements().getOrStartProgress(enterEndAdvancement).isDone(),
                "Alter1 has enter end advancement");

        removePlayerFromWorld(player);

        context.succeed();
    }

}