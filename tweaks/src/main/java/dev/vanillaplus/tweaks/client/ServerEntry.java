package dev.vanillaplus.tweaks.client;

import com.mojang.logging.LogUtils;
import dev.vanillaplus.tweaks.VanillaPlusTweaks;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.neoforged.fml.loading.FMLPaths;

/** Puts kikinet.ch at the end of the multiplayer list, once per install. Somebody who deletes it doesn't get it back. */
final class ServerEntry {
    private static final String ADDRESS = "kikinet.ch";

    private ServerEntry() {
    }

    static void addOnce(Minecraft mc) {
        Path done = FMLPaths.CONFIGDIR.get().resolve(VanillaPlusTweaks.MOD_ID + "-server-added.txt");
        if (Files.exists(done)) return;
        try {
            // Read it here first: ServerList takes a list that it can't read for an empty one, and would then save over it.
            Path file = mc.gameDirectory.toPath().resolve("servers.dat");
            boolean there = false;
            if (Files.exists(file)) {
                CompoundTag list = NbtIo.read(file);
                if (list == null || !list.contains("servers", Tag.TAG_LIST)) return;
                for (Tag entry : list.getList("servers", Tag.TAG_COMPOUND)) {
                    String address = ((CompoundTag) entry).getString("ip").trim().toLowerCase(Locale.ROOT);
                    there |= address.equals(ADDRESS) || address.equals(ADDRESS + ":25565");
                }
            }
            if (!there) {
                ServerList servers = new ServerList(mc);
                servers.load();
                servers.add(new ServerData(ADDRESS, ADDRESS, ServerData.Type.OTHER), false);
                servers.save();
            }
            Files.writeString(done, "The server " + ADDRESS + " was put in the multiplayer list once. Delete this file to get it again.\n");
        } catch (Exception e) {
            LogUtils.getLogger().warn("Left the multiplayer list alone", e);
        }
    }
}
