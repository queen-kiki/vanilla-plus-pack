package dev.vanillaplus.tweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

import java.util.List;
import java.util.UUID;

/** Tones down the fastest ways to travel and to farm. Every part has a switch in vanillaplus_tweaks-server.toml. */
@EventBusSubscriber(modid = VanillaPlusTweaks.MOD_ID)
public final class Nerfs {
    private static final String PARENT_A = "vanillaplus_parent_a";
    private static final String PARENT_B = "vanillaplus_parent_b";
    private static final String NEXT_RAID = "vanillaplus_next_raid";

    private Nerfs() {
    }

    // Horses: foals of close relatives are weaker, and it adds up over generations

    @SubscribeEvent(priority = EventPriority.LOW)
    static void onFoal(BabyEntitySpawnEvent event) {
        if (!(event.getChild() instanceof AbstractHorse foal)) return;
        Mob a = event.getParentA();
        Mob b = event.getParentB();
        // Remembered even while the switch is off, so it works for older horses once it's on
        foal.getPersistentData().putUUID(PARENT_A, a.getUUID());
        foal.getPersistentData().putUUID(PARENT_B, b.getUUID());
        if (!NerfConfig.INBREEDING.get() || !related(a, b)) return;
        weaken(foal, Attributes.MOVEMENT_SPEED, 0.75, 0.08);
        weaken(foal, Attributes.JUMP_STRENGTH, 0.75, 0.3);
        weaken(foal, Attributes.MAX_HEALTH, 0.6, 6);
        foal.setHealth(foal.getMaxHealth());
        if (event.getCausedByPlayer() != null) {
            event.getCausedByPlayer().displayClientMessage(Component.literal("The parents are related. This foal is weaker."), true);
        }
    }

    private static boolean related(Mob a, Mob b) {
        return isParent(a.getUUID(), b) || isParent(b.getUUID(), a)
                || sharesParent(a, b, PARENT_A) || sharesParent(a, b, PARENT_B);
    }

    private static boolean isParent(UUID id, Mob child) {
        CompoundTag data = child.getPersistentData();
        return data.hasUUID(PARENT_A) && data.getUUID(PARENT_A).equals(id)
                || data.hasUUID(PARENT_B) && data.getUUID(PARENT_B).equals(id);
    }

    private static boolean sharesParent(Mob a, Mob b, String key) {
        return a.getPersistentData().hasUUID(key) && isParent(a.getPersistentData().getUUID(key), b);
    }

    private static void weaken(AbstractHorse foal, Holder<Attribute> attribute, double factor, double min) {
        AttributeInstance value = foal.getAttribute(attribute);
        if (value != null) value.setBaseValue(Math.min(value.getBaseValue(), Math.max(min, value.getBaseValue() * factor)));
    }

    // Ice melts in the Nether: when somebody places it, and under boats, which also gets old ice roads

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !iceMeltsIn(level) || !event.getPlacedBlock().is(BlockTags.ICE)) return;
        BlockPos pos = event.getPos().immutable();
        level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> melt(level, pos)));
    }

    @SubscribeEvent
    static void onBoatTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Boat boat) || !(boat.level() instanceof ServerLevel level) || !iceMeltsIn(level)) return;
        AABB box = boat.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 0.1, box.minZ),
                BlockPos.containing(box.maxX, box.minY - 0.1, box.maxZ))) {
            melt(level, pos);
        }
    }

    private static boolean iceMeltsIn(ServerLevel level) {
        return level.dimensionType().ultraWarm() && NerfConfig.NETHER_ICE_MELTS.get();
    }

    private static void melt(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.ICE)) return;
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0);
    }

    // Elytra: no rockets, and a top speed. Runs on both sides, because the player's own game moves the player

    @SubscribeEvent
    static void onRocket(PlayerInteractEvent.RightClickItem event) {
        if (event.getItemStack().is(Items.FIREWORK_ROCKET) && event.getEntity().isFallFlying() && NerfConfig.NO_ELYTRA_ROCKETS.get()) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onGlide(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.isFallFlying()) return;
        double max = NerfConfig.ELYTRA_MAX_SPEED.get() / 20.0;
        Vec3 speed = player.getDeltaMovement();
        if (max > 0 && speed.lengthSqr() > max * max) player.setDeltaMovement(speed.normalize().scale(max));
    }

    // Farms

    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof IronGolem golem && !golem.isPlayerCreated() && NerfConfig.NO_IRON_FARMS.get()) {
            event.getDrops().removeIf(drop -> drop.getItem().is(Items.IRON_INGOT));
        }
    }

    @SubscribeEvent
    static void onRaidOmen(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getEffectInstance().is(MobEffects.RAID_OMEN)) return;
        long left = kept(player).getLong(NEXT_RAID) - player.serverLevel().getGameTime();
        if (NerfConfig.RAID_COOLDOWN.get() > 0 && left > 0) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            player.displayClientMessage(Component.literal("The raiders need " + (left / 1200 + 1) + " more minutes to regroup."), true);
        }
    }

    @SubscribeEvent
    static void onRaidOmenAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffectInstance().is(MobEffects.RAID_OMEN)) {
            kept(player).putLong(NEXT_RAID, player.serverLevel().getGameTime() + NerfConfig.RAID_COOLDOWN.get() * 1200L);
        }
    }

    /** Player data that survives death. */
    private static CompoundTag kept(ServerPlayer player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG)) all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onTrades(VillagerTradesEvent event) {
        for (List<VillagerTrades.ItemListing> level : event.getTrades().values()) {
            // A trade that gives nothing is skipped, and the villager picks another one
            level.replaceAll(trade -> (villager, random) -> {
                MerchantOffer offer = trade.getOffer(villager, random);
                return offer != null && offer.getResult().is(Items.ENCHANTED_BOOK) && NerfConfig.NO_BOOK_TRADES.get() ? null : offer;
            });
        }
    }
}
