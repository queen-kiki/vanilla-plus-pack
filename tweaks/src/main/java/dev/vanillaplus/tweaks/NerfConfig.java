package dev.vanillaplus.tweaks;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The server decides these, and players get its values when they join. */
public final class NerfConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.push("movement");
    }

    public static final ModConfigSpec.BooleanValue INBREEDING = BUILDER
            .comment("Foals of closely related horses (parent and child, or a shared parent) are slower, jump lower and have less health.")
            .define("inbreedingSickness", true);
    public static final ModConfigSpec.BooleanValue NETHER_ICE_MELTS = BUILDER
            .comment("Ice melts in the Nether when it's placed, and when a boat is on it.")
            .define("netherIceMelts", true);
    public static final ModConfigSpec.BooleanValue NO_ELYTRA_ROCKETS = BUILDER
            .comment("Firework rockets don't work while gliding.")
            .define("noElytraRockets", true);
    public static final ModConfigSpec.DoubleValue ELYTRA_MAX_SPEED = BUILDER
            .comment("Top speed while gliding, in blocks per second. 0 turns the limit off.")
            .defineInRange("elytraMaxSpeed", 30.0, 0.0, 200.0);

    static {
        BUILDER.pop().push("farms");
    }

    public static final ModConfigSpec.BooleanValue NO_IRON_FARMS = BUILDER
            .comment("Only iron golems that a player built drop iron.")
            .define("noIronFarms", true);
    public static final ModConfigSpec.IntValue RAID_COOLDOWN = BUILDER
            .comment("Minutes until the same player can start another raid. 0 turns the wait off.")
            .defineInRange("raidCooldownMinutes", 60, 0, 10080);
    public static final ModConfigSpec.BooleanValue NO_BOOK_TRADES = BUILDER
            .comment("Villagers don't offer enchanted books. Trades they already have stay.")
            .define("noEnchantedBookTrades", true);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private NerfConfig() {
    }
}
