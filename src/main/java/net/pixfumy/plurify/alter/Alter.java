package net.pixfumy.plurify.alter;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.pixfumy.plurify.PlurifyMain;
import net.pixfumy.plurify.advancement.AdvancementUtil;
import net.pixfumy.plurify.advancement.IAdvancementsOwner;
import net.pixfumy.plurify.gui.ChangeAlterIconGui;
import net.pixfumy.plurify.mixin.access.*;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Alter {
    private UUID uuid;
    private Component name;

    private ServerPlayer player;
    private Inventory playerInventory;
    private PlayerEnderChestContainer enderChestInventory;

    private ServerLevel level;
    private Vec3 position;
    private Vec2 rotation;

    private ServerPlayer.RespawnConfig respawn;

    private float health = 20;
    private float absorptionAmount;

    private static final Map<Holder<Attribute>, AttributeInstance> SERVER_PLAYER_ATTRIBUTES = ((AttributeSupplierAccess) DefaultAttributes.getSupplier(EntityTypes.PLAYER)).getInstances();
    private List<AttributeInstance.Packed> attributes;

    private List<MobEffectInstance> activeEffects;

    private final Map<Identifier, AdvancementHolder> allAdvancementHolders;
    private PlayerAdvancements.Data advancements;

    private Map<Stat<?>, Integer> stats;

    private float experienceProgress = 0.0F;
    private int experienceLevel;
    private int totalExperience;

    private int foodLevel = 20;
    private float saturationLevel = 5.0F;
    private float exhaustion;
    private int foodTickTimer;

    private int remainingFireTicks;
    private int airSupply = 300;
    private int ticksFrozen;

    private boolean keepInventory;

    private ServerLevel world;

    private ItemStack icon;

    private CompoundTag vehicle;
    private CompoundTag enderPearls;
    private CompoundTag shoulderEntityLeft;
    private CompoundTag shoulderEntityRight;

    /**
     * Creates the default alter for when mod is first introduced to a world/instance.
     */
    public Alter(ServerPlayer player, boolean copyEntityDataFromPlayer) {
        this(null, player.getName().copy(), player, copyEntityDataFromPlayer);
    }

    public Alter(UUID uuid, Component name, ServerPlayer player, boolean copyEntityDataFromPlayer) {
        this.uuid = uuid == null ? UUID.randomUUID() : uuid;
        this.name = name;
        this.player = player;
        this.playerInventory = new Inventory(player, new EntityEquipment());
        this.enderChestInventory = new PlayerEnderChestContainer();
        this.attributes = new AttributeMap(ServerPlayer.createAttributes().build()).pack();
        this.activeEffects = new ArrayList<>();
        this.allAdvancementHolders = this.player.level().getServer().getAdvancements().getAllAdvancements().stream().collect(
                Collectors.toMap(AdvancementHolder::id, Function.identity())
        );
        this.advancements = new PlayerAdvancements.Data(new HashMap<>());
        this.stats = new HashMap<>();

        MinecraftServer server = player.level().getServer();

        if (copyEntityDataFromPlayer) {
            setAlterEntityDataFromPlayer();
            setAlterAdvancementsFromPlayer();
            setAlterStatsFromPlayer();
            this.keepInventory = server.getGameRules().get(GameRules.KEEP_INVENTORY);
        } else {
            this.level = server.overworld();
            BlockPos spawnPoint = BlockPos.containing(TeleportTransition.createDefault(player, TeleportTransition.DO_NOTHING).position());
            this.position = new Vec3(spawnPoint.getX() + 0.5, spawnPoint.getY(), spawnPoint.getZ() + 0.5);
            this.rotation = new Vec2(0, 0);
        }

        this.enderPearls = new CompoundTag();
        this.shoulderEntityLeft = new CompoundTag();
        this.shoulderEntityRight = new CompoundTag();

        // Initialized here in case player is new or Alter is new - if not icon gets overwritten from the json file in AltersIOHelper
        this.icon = ChangeAlterIconGui.ITEMS_FOR_ICONS.get(new Random().nextInt(ChangeAlterIconGui.ITEMS_FOR_ICONS.size()));
    }

    public UUID getUuid() {
        return uuid;
    }

    public Component getName() {
        return this.name;
    }

    public void setName(Component name) {
        this.name = name;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public void setPlayer(ServerPlayer player) {
        this.player = player;
    }

    public Inventory getPlayerInventory() {
        return this.playerInventory;
    }

    public void setPlayerInventory(Inventory playerInventory) {
        this.playerInventory = playerInventory;
    }


    public PlayerEnderChestContainer getEnderChestInventory() {
        return enderChestInventory;
    }

    public void setEnderChestInventory(PlayerEnderChestContainer enderChestInventory) {
        this.enderChestInventory = enderChestInventory;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public void setLevel(ServerLevel level) {
        this.level = level;
    }

    public Vec3 getPosition() {
        return position;
    }

    public void setPosition(Vec3 position) {
        this.position = position;
    }

    public Vec2 getRotation() {
        return rotation;
    }

    public void setRotation(Vec2 rotation) {
        this.rotation = rotation;
    }

    public ServerPlayer.RespawnConfig getRespawn() {
        return respawn;
    }

    public void setRespawn(ServerPlayer.RespawnConfig respawn) {
        this.respawn = respawn;
    }

    public int getFoodTickTimer() {
        return foodTickTimer;
    }

    public void setFoodTickTimer(int foodTickTimer) {
        this.foodTickTimer = foodTickTimer;
    }

    public float getExhaustion() {
        return exhaustion;
    }

    public void setExhaustion(float exhaustion) {
        this.exhaustion = exhaustion;
    }

    public float getSaturationLevel() {
        return saturationLevel;
    }

    public void setSaturationLevel(float saturationLevel) {
        this.saturationLevel = saturationLevel;
    }

    public int getFoodLevel() {
        return foodLevel;
    }

    public void setFoodLevel(int foodLevel) {
        this.foodLevel = foodLevel;
    }

    public float getExperienceProgress() {
        return experienceProgress;
    }

    public void setExperienceProgress(float experienceProgress) {
        this.experienceProgress = experienceProgress;
    }

    public int getTotalExperience() {
        return totalExperience;
    }

    public void setTotalExperience(int totalExperience) {
        this.totalExperience = totalExperience;
    }

    public int getExperienceLevel() {
        return experienceLevel;
    }

    public void setExperienceLevel(int experienceLevel) {
        this.experienceLevel = experienceLevel;
    }

    public float getHealth() {
        return health;
    }

    public void setHealth(float health) {
        this.health = health;
    }

    public float getAbsorptionAmount() {
        return absorptionAmount;
    }

    public void setAbsorptionAmount(float absorptionAmount) {
        this.absorptionAmount = absorptionAmount;
    }

    public int getRemainingFireTicks() {
        return remainingFireTicks;
    }

    public void setRemainingFireTicks(int remainingFireTicks) {
        this.remainingFireTicks = remainingFireTicks;
    }

    public int getAirSupply() {
        return airSupply;
    }

    public void setAirSupply(int airSupply) {
        this.airSupply = airSupply;
    }

    public int getTicksFrozen() {
        return ticksFrozen;
    }

    public void setTicksFrozen(int ticksFrozen) {
        this.ticksFrozen = ticksFrozen;
    }

    public List<AttributeInstance.Packed> getAttributes() {
        return attributes;
    }

    public void setAttributes(List<AttributeInstance.Packed> attributes) {
        this.attributes = attributes;
    }

    public List<MobEffectInstance> getActiveEffects() {
        return activeEffects;
    }

    public void setActiveEffects(List<MobEffectInstance> activeEffects) {
        this.activeEffects = activeEffects;
    }

    public PlayerAdvancements.Data getAdvancements() {
        return advancements;
    }

    public void setAdvancements(PlayerAdvancements.Data advancements) {
        this.advancements = advancements;
    }

    public Map<Stat<?>, Integer> getStats() {
        return stats;
    }

    public void setStats(Map<Stat<?>, Integer> stats) {
        this.stats = stats;
    }

    public CompoundTag getVehicle() {
        return vehicle;
    }

    public void setVehicle(CompoundTag vehicle) {
        this.vehicle = vehicle;
    }

    public CompoundTag getEnderPearls() {
        return enderPearls;
    }

    public void setEnderPearls(CompoundTag enderPearls) {
        this.enderPearls = enderPearls;
    }

    public CompoundTag getShoulderEntityLeft() {
        return shoulderEntityLeft;
    }

    public void setShoulderEntityLeft(CompoundTag shoulderEntityLeft) {
        this.shoulderEntityLeft = shoulderEntityLeft;
    }


    public CompoundTag getShoulderEntityRight() {
        return shoulderEntityRight;
    }

    public void setShoulderEntityRight(CompoundTag shoulderEntityRight) {
        this.shoulderEntityRight = shoulderEntityRight;
    }

    public boolean hasKeepInventory() {
        return keepInventory;
    }

    public void setKeepInventory(boolean keepInventory) {
        this.keepInventory = keepInventory;
    }

    public ItemStack getIcon() {
        return icon.copy();
    }

    public void setIcon(ItemStack icon) {
        this.icon = icon;
    }

    public boolean isCurrentAlter() {
        return ((IAltersOwner) player).plurify$getCurrentAlter() == this;
    }

    public void fromEntityDataCompoundTag(CompoundTag entityDataNbt) {
        ValueInput nbtReadView = TagValueInput.create(new ProblemReporter.ScopedCollector(PlurifyMain.LOGGER), player.registryAccess(), entityDataNbt);
        List<ItemStack> mainInventoryListReadView = Objects.requireNonNull(nbtReadView.listOrEmpty("Inventory", ItemStack.OPTIONAL_CODEC).stream().toList());
        for (int i = 0; i < mainInventoryListReadView.size(); i++) {
            this.getPlayerInventory().setItem(i, mainInventoryListReadView.get(i));
        }

        List<ItemStack> enderChestInventoryListReadView = Objects.requireNonNull(nbtReadView.listOrEmpty("EnderItems", ItemStack.OPTIONAL_CODEC).stream().toList());
        for (int i = 0; i < enderChestInventoryListReadView.size(); i++) {
            this.getEnderChestInventory().setItem(i, enderChestInventoryListReadView.get(i));
        }

        List<AttributeInstance.Packed> packedAttributes = Objects.requireNonNull(nbtReadView.listOrEmpty("PackedAttributes", AttributeInstance.Packed.CODEC).stream().toList());
        this.setAttributes(packedAttributes);

        List<MobEffectInstance> activeEffects = Objects.requireNonNull(nbtReadView.listOrEmpty("ActiveEffects", MobEffectInstance.CODEC).stream().toList());
        this.setActiveEffects(activeEffects);

        this.setLevel(player.level().getServer().getLevel(nbtReadView.read("World", ServerLevel.RESOURCE_KEY_CODEC).get()));
        this.setPosition(nbtReadView.read("Position", Vec3.CODEC).get());
        this.setRotation(nbtReadView.read("Rotation", Vec2.CODEC).get());

        this.setRespawn(nbtReadView.read("Respawn", ServerPlayer.RespawnConfig.CODEC).orElse(null));

        this.setHealth(nbtReadView.read("Health", Codec.FLOAT).get());
        this.setAbsorptionAmount(nbtReadView.read("AbsorptionAmount", Codec.FLOAT).get());

        this.setExperienceLevel(nbtReadView.read("ExperienceLevel", Codec.INT).get());
        this.setTotalExperience(nbtReadView.read("TotalExperience", Codec.INT).get());
        this.setExperienceProgress(nbtReadView.read("ExperienceProgress", Codec.FLOAT).get());

        this.setFoodLevel(nbtReadView.read("FoodLevel", Codec.INT).get());
        this.setSaturationLevel(nbtReadView.read("SaturationLevel", Codec.FLOAT).get());
        this.setExhaustion(nbtReadView.read("ExperienceLevel", Codec.FLOAT).get());
        this.setFoodTickTimer(nbtReadView.read("FoodTickTimer", Codec.INT).get());

        this.setRemainingFireTicks(nbtReadView.read("RemainingFireTicks", Codec.INT).get());
        this.setAirSupply(nbtReadView.read("AirSupply", Codec.INT).get());
        this.setTicksFrozen(nbtReadView.read("TicksFrozen", Codec.INT).get());

        this.setVehicle(nbtReadView.read("Vehicle", CompoundTag.CODEC).orElse(null));

        this.setEnderPearls(nbtReadView.read("EnderPearls", CompoundTag.CODEC).get());

        this.setShoulderEntityLeft(nbtReadView.read("ShoulderEntityLeft", CompoundTag.CODEC).get());
        this.setShoulderEntityRight(nbtReadView.read("ShoulderEntityRight", CompoundTag.CODEC).get());

        this.setKeepInventory(nbtReadView.read("KeepInventory", Codec.BOOL).get());
    }

    public TagValueOutput toEntityDataCompoundTag() {
        Inventory playerInventory = this.getPlayerInventory();

        TagValueOutput nbtWriteView = TagValueOutput.createWithContext(new ProblemReporter.ScopedCollector(PlurifyMain.LOGGER), player.registryAccess());
        ValueOutput.TypedOutputList<ItemStack> mainInventoryListAppender = nbtWriteView.list("Inventory", ItemStack.OPTIONAL_CODEC);
        for (int i = 0; i < playerInventory.getContainerSize(); i++) {
            mainInventoryListAppender.add(playerInventory.getItem(i));
        }

        PlayerEnderChestContainer enderChestInventory = this.getEnderChestInventory();
        ValueOutput.TypedOutputList<ItemStack> enderChestInventoryListAppender = nbtWriteView.list("EnderItems", ItemStack.OPTIONAL_CODEC);
        for (int i = 0; i < this.getEnderChestInventory().getContainerSize(); i++) {
            enderChestInventoryListAppender.add(enderChestInventory.getItem(i));
        }

        List<AttributeInstance.Packed> packedAttributes = this.getAttributes();
        ValueOutput.TypedOutputList<AttributeInstance.Packed> packedAttributeOutputList = nbtWriteView.list("PackedAttributes", AttributeInstance.Packed.CODEC);
        for (int i = 0; i < packedAttributes.size(); i++) {
            packedAttributeOutputList.add(packedAttributes.get(i));
        }

        List<MobEffectInstance> activeEffects = this.getActiveEffects();
        ValueOutput.TypedOutputList<MobEffectInstance> activeEffectsOutputList = nbtWriteView.list("ActiveEffects", MobEffectInstance.CODEC);
        for (int i = 0; i < activeEffects.size(); i++) {
            activeEffectsOutputList.add(activeEffects.get(i));
        }

        nbtWriteView.store("World", ServerLevel.RESOURCE_KEY_CODEC, this.getLevel().dimension());
        nbtWriteView.store("Position", Vec3.CODEC, this.getPosition());
        nbtWriteView.store("Rotation", Vec2.CODEC, this.getRotation());

        if (this.getRespawn() != null) {
            nbtWriteView.store("Respawn", ServerPlayer.RespawnConfig.CODEC, this.getRespawn());
        }

        nbtWriteView.store("Health", Codec.FLOAT, this.getHealth());
        nbtWriteView.store("AbsorptionAmount", Codec.FLOAT, this.getAbsorptionAmount());

        nbtWriteView.store("ExperienceLevel", Codec.INT, this.getExperienceLevel());
        nbtWriteView.store("TotalExperience", Codec.INT, this.getTotalExperience());
        nbtWriteView.store("ExperienceProgress", Codec.FLOAT, this.getExperienceProgress());

        nbtWriteView.store("FoodLevel", Codec.INT, this.getFoodLevel());
        nbtWriteView.store("SaturationLevel", Codec.FLOAT, this.getSaturationLevel());
        nbtWriteView.store("Exhaustion", Codec.FLOAT, this.getExhaustion());
        nbtWriteView.store("FoodTickTimer", Codec.INT, this.getTotalExperience());

        nbtWriteView.store("RemainingFireTicks", Codec.INT, this.getRemainingFireTicks());
        nbtWriteView.store("AirSupply", Codec.INT, this.getAirSupply());
        nbtWriteView.store("TicksFrozen", Codec.INT, this.getTicksFrozen());

        nbtWriteView.store("KeepInventory", Codec.BOOL, this.hasKeepInventory());

        CompoundTag vehicle = this.getVehicle();
        if (vehicle != null) {
            nbtWriteView.store("Vehicle", CompoundTag.CODEC, vehicle);
        }

        nbtWriteView.store("EnderPearls", CompoundTag.CODEC, this.getEnderPearls());

        nbtWriteView.store("ShoulderEntityLeft", CompoundTag.CODEC, this.getShoulderEntityLeft());
        nbtWriteView.store("ShoulderEntityRight", CompoundTag.CODEC, this.getShoulderEntityRight());
        return nbtWriteView;
    }

    public void setAlterEntityDataFromPlayer() {
        for (int i = 0; i < this.player.getInventory().getContainerSize(); i++) {
            this.playerInventory.setItem(i, this.player.getInventory().getItem(i));
        }

        for (int i = 0; i < this.player.getEnderChestInventory().getContainerSize(); i++) {
            this.enderChestInventory.setItem(i, this.player.getEnderChestInventory().getItem(i));
        }

        this.level = player.level();
        this.position = player.position();

        this.rotation = this.player.getRotationVector();

        this.respawn = player.getRespawnConfig();

        this.health = this.player.getHealth();
        this.absorptionAmount = this.player.getAbsorptionAmount();

        this.attributes = this.player.getAttributes().pack();

        this.activeEffects = new ArrayList<>(this.player.getActiveEffects());

        this.experienceProgress = this.player.experienceProgress;
        this.experienceLevel = this.player.experienceLevel;
        this.totalExperience = this.player.totalExperience;

        this.foodLevel = this.player.getFoodData().getFoodLevel();
        this.saturationLevel = this.player.getFoodData().getSaturationLevel();
        this.exhaustion = ((HungerManagerAccess) this.player.getFoodData()).getExhaustionLevel();
        this.foodTickTimer = ((HungerManagerAccess) this.player.getFoodData()).getTickTimer();

        this.remainingFireTicks = this.player.getRemainingFireTicks();
        this.airSupply = this.player.getAirSupply();
        this.ticksFrozen = this.player.getTicksFrozen();

        TagValueOutput vehicleTagValueOutput = TagValueOutput.createWithContext(new ProblemReporter.ScopedCollector(PlurifyMain.LOGGER), player.registryAccess());
        Entity vehicle = player.getVehicle();

        this.vehicle = Optional.ofNullable(vehicle).map(_ -> {
                    vehicle.save(vehicleTagValueOutput);
                    return vehicleTagValueOutput.buildResult();
                }).orElse(null);

        Tag enderPearlsListTag = NbtOps.INSTANCE.createList(this.player.getEnderPearls().stream().map(thrownEnderpearl -> {
                    TagValueOutput thrownEnderPearlValueOutput = TagValueOutput.createWithContext(new ProblemReporter.ScopedCollector(PlurifyMain.LOGGER), player.registryAccess());
                    thrownEnderpearl.save(thrownEnderPearlValueOutput);
                    thrownEnderPearlValueOutput.store("ender_pearl_dimension", Level.RESOURCE_KEY_CODEC, thrownEnderpearl.level().dimension());
                    return thrownEnderPearlValueOutput.buildResult();
        }).map(Function.identity()));

        this.enderPearls = new CompoundTag();
        this.enderPearls.put("ender_pearls", enderPearlsListTag);

        this.shoulderEntityLeft = player.getShoulderEntityLeft().copy();
        this.shoulderEntityRight = player.getShoulderEntityRight().copy();
    }

    public void setPlayerEntityDataFromAlter() {
        for (int i = 0; i < this.getPlayerInventory().getContainerSize(); ++i) {
            this.player.getInventory().setItem(i, this.getPlayerInventory().getItem(i));
        }

        for (int i = 0; i < this.getEnderChestInventory().getContainerSize(); ++i) {
            this.player.getEnderChestInventory().setItem(i, this.getEnderChestInventory().getItem(i));
        }

        Vec3 alterPos = this.getPosition();
        Vec2 alterRot = this.getRotation();

        Entity vehicleEntity = null;
        if (this.player.getVehicle() != null) {
            this.player.getVehicle().remove(Entity.RemovalReason.UNLOADED_WITH_PLAYER);
        }
        if (this.vehicle != null) {
            ValueInput vehicleTagValueInput = TagValueInput.create(new ProblemReporter.ScopedCollector(PlurifyMain.LOGGER), player.registryAccess(), this.vehicle);
            vehicleEntity = EntityType.create(vehicleTagValueInput, this.level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true)).get();
            this.level.addFreshEntity(vehicleEntity);
        }

        this.player.teleportTo(this.level,
                alterPos.x,
                alterPos.y,
                alterPos.z,
                Set.of(),
                alterRot.y,
                alterRot.x,
                false
        );

        if (vehicleEntity != null) {
            this.player.startRiding(vehicleEntity, true, false);
        }

        this.player.getEnderPearls().forEach(thrownEnderpearl -> {
            player.deregisterEnderPearl(thrownEnderpearl);
            thrownEnderpearl.remove(Entity.RemovalReason.UNLOADED_WITH_PLAYER);
        });

        ValueInput enderPearlTagValueInputList = TagValueInput.create(new ProblemReporter.ScopedCollector(PlurifyMain.LOGGER), player.registryAccess(), this.enderPearls);
        this.player.loadAndSpawnEnderPearls(enderPearlTagValueInputList);

        ((ServerPlayerAccess) this.player).invokeSetShoulderEntityLeft(this.shoulderEntityLeft);
        ((ServerPlayerAccess) this.player).invokeSetShoulderEntityRight(this.shoulderEntityRight);

        this.player.setRespawnPosition(this.respawn, false);

        this.player.setHealth(this.health);
        this.player.setAbsorptionAmount(this.absorptionAmount);

        SERVER_PLAYER_ATTRIBUTES.keySet().forEach(attributeHolder -> {
            this.player.getAttributes().resetBaseValue(attributeHolder);
        });
        this.player.getAttributes().apply(this.attributes);

        this.player.removeAllEffects();
        this.activeEffects.forEach(mobEffectInstance -> this.player.addEffect(mobEffectInstance));

        this.player.experienceProgress = this.getExperienceProgress();
        this.player.experienceLevel = this.getExperienceLevel();
        this.player.totalExperience = this.getTotalExperience();

        this.player.getFoodData().setFoodLevel(this.getFoodLevel());
        this.player.getFoodData().setSaturation(this.getSaturationLevel());
        ((HungerManagerAccess) this.player.getFoodData()).setExhaustionLevel(this.getExhaustion());
        ((HungerManagerAccess) this.player.getFoodData()).setTickTimer(this.getFoodTickTimer());

        this.player.setRemainingFireTicks(this.remainingFireTicks);
        this.player.igniteForTicks(this.remainingFireTicks);
        this.player.setAirSupply(this.airSupply);
        this.player.setTicksFrozen(this.ticksFrozen);

    }

    public void setAlterAdvancementsFromPlayer() {
        this.advancements = AdvancementUtil.deepCopyAdvancementsData(((PlayerAdvancementsAccess) player.getAdvancements()).invokeAsData());
    }

    public void setPlayerAdvancementsFromAlter() {
        PlayerAdvancements playerAdvancements = player.getAdvancements();

        for (AdvancementHolder advancementHolder : this.allAdvancementHolders.values()) {
            AdvancementProgress progress = playerAdvancements.getOrStartProgress(advancementHolder);
            if (!progress.hasProgress()) {
                continue;
            }
            for (String criterion : progress.getCompletedCriteria()) {
                playerAdvancements.revoke(advancementHolder, criterion);
            }
        }

        for (Map.Entry<Identifier, AdvancementProgress> mapEntry : this.advancements.map().entrySet()) {
            AdvancementHolder advancementHolder = this.allAdvancementHolders.get(mapEntry.getKey());
            AdvancementProgress progress = mapEntry.getValue();

            // if another mod/datapack added an advancement to the file which was since removed, advancementHolder will be null, so continue to avoid NPE
            if (progress.isDone() || advancementHolder == null) {
                continue;
            }
            for (String criterion : progress.getCompletedCriteria()) {
                ((IAdvancementsOwner) playerAdvancements).plurify$awardAdvancementSilently(advancementHolder, criterion);
            }
        }

        this.player.getAdvancements().flushDirty(player, false);
    }

    public void setAlterStatsFromPlayer() {
        this.stats.clear();
        this.stats.putAll((((StatsCounterAccess)player.getStats()).getStats()));
    }

    public void setPlayerStatsFromAlter() {
        Object2IntMap<Stat<?>> playerStats = (((StatsCounterAccess)player.getStats()).getStats());
        playerStats.forEach(((stat, count) -> player.resetStat(stat)));

        this.stats.forEach((stat, count) -> {
            player.awardStat(stat, count);
        });
    }
}

