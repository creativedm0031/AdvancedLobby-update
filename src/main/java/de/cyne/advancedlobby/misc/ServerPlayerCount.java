package de.cyne.advancedlobby.misc;

import de.cyne.advancedlobby.AdvancedLobby;
import de.cyne.advancedlobby.inventories.Inventories;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitTask;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Asks the BungeeCord/Velocity proxy for the player count of every server used by a teleporter item
 * (BungeeCord plugin messaging, subchannel "PlayerCount"). The counts are shown in the teleporter
 * with the placeholder %online%.
 * <p>
 * Plugin messages can only be sent through an online player, so counts are refreshed while at
 * least one player is on this server.
 */
public final class ServerPlayerCount implements PluginMessageListener {

    public static final String CHANNEL = "BungeeCord";
    public static final String PLACEHOLDER = "%online%";

    private static final Map<String, Integer> COUNTS = new ConcurrentHashMap<>();
    private static BukkitTask task;

    private ServerPlayerCount() {
    }

    public static void start() {
        stop();
        if (!AdvancedLobby.cfg.getBoolean("inventories.teleporter.player_count.enabled")) return;
        long interval = Math.max(1, AdvancedLobby.cfg.getInt("inventories.teleporter.player_count.update_interval")) * 20L;
        task = Bukkit.getScheduler().runTaskTimer(AdvancedLobby.getInstance(), ServerPlayerCount::requestAll, 20L, interval);
    }

    public static void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public static void register() {
        Bukkit.getMessenger().registerIncomingPluginChannel(AdvancedLobby.getInstance(), CHANNEL, new ServerPlayerCount());
    }

    /**
     * @return the last known player count, or the configured "unknown" text if none was received yet
     */
    public static String get(String server) {
        Integer count = server == null ? null : COUNTS.get(server.toLowerCase());
        if (count != null) return String.valueOf(count);
        return AdvancedLobby.cfg.getString("inventories.teleporter.player_count.unknown", "?");
    }

    private static Set<String> configuredServers() {
        Set<String> servers = new TreeSet<>();
        if (AdvancedLobby.cfg.getConfigurationSection("inventories.teleporter.items") == null) return servers;
        for (String item : AdvancedLobby.cfg.getConfigurationSection("inventories.teleporter.items").getKeys(false)) {
            String server = AdvancedLobby.cfg.getString("inventories.teleporter.items." + item + ".server", "").trim();
            if (!server.isEmpty()) servers.add(server);
        }
        return servers;
    }

    private static void requestAll() {
        Player carrier = null;
        for (Player player : Bukkit.getOnlinePlayers()) {
            carrier = player;
            break;
        }
        if (carrier == null) return;
        for (String server : configuredServers()) {
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bytes);
                out.writeUTF("PlayerCount");
                out.writeUTF(server);
                carrier.sendPluginMessage(AdvancedLobby.getInstance(), CHANNEL, bytes.toByteArray());
            } catch (IOException ignored) {
                // ByteArrayOutputStream does not throw
            }
        }
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel)) return;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
            if (!"PlayerCount".equals(in.readUTF())) return;
            String server = in.readUTF();
            int count = in.readInt();
            Integer previous = COUNTS.put(server.toLowerCase(), count);
            if (previous == null || previous != count) {
                Inventories.refreshOpenCompassInventories();
            }
        } catch (IOException ignored) {
            // message of another subchannel or incomplete
        }
    }
}
