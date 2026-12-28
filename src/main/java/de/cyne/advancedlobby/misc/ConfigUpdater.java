package de.cyne.advancedlobby.misc;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.file.YamlConfigurationOptions;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Adds settings that are new in a plugin update to existing configuration files.
 *
 * <ul>
 *     <li>Missing keys always fall back to the bundled default values in memory.</li>
 *     <li>On servers whose YAML API keeps comments (1.18.1+), missing keys are also written into the
 *     file. A backup of the old file is created first.</li>
 *     <li>User-defined entries (e.g. teleporter items) are never added, changed or removed.</li>
 * </ul>
 */
public final class ConfigUpdater {

    /**
     * Sections whose entries are defined by the user. Their bundled example entries are never merged.
     */
    private static final String[] USER_SECTIONS = {"inventories.teleporter.items"};

    private ConfigUpdater() {
    }

    public static void update(JavaPlugin plugin, String resource, File file, FileConfiguration config) {
        YamlConfiguration defaults = loadDefaults(plugin, resource);
        if (defaults == null) return;
        for (String section : USER_SECTIONS) {
            defaults.set(section, null);
        }

        config.setDefaults(defaults);
        config.options().copyDefaults(false);

        List<String> missing = new ArrayList<>();
        for (String key : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(key)) continue;
            if (!config.isSet(key)) missing.add(key);
        }
        if (missing.isEmpty()) return;

        if (!keepsComments(config)) {
            plugin.getLogger().info(resource + ": " + missing.size() + " new setting(s) use their default value: "
                    + String.join(", ", missing) + " (add them to " + resource + " to change them)");
            return;
        }

        File backup = new File(file.getParentFile(), resource.replace(".yml", "") + "-backup-before-v"
                + plugin.getDescription().getVersion() + ".yml");
        try {
            if (!backup.exists()) {
                Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
            }
            List<String> newPaths = new ArrayList<>();
            for (String key : missing) {
                // remember the sections that are created by this key so that their comments are copied too
                String path = key;
                while (true) {
                    if (!config.contains(path, true) && !newPaths.contains(path)) newPaths.add(path);
                    int dot = path.lastIndexOf('.');
                    if (dot < 0) break;
                    path = path.substring(0, dot);
                }
            }
            for (String key : missing) {
                config.set(key, defaults.get(key));
            }
            for (String path : newPaths) {
                copyComments(defaults, config, path);
            }
            config.save(file);
            plugin.getLogger().info(resource + ": added " + missing.size() + " new setting(s): "
                    + String.join(", ", missing) + " (backup: " + backup.getName() + ")");
        } catch (IOException e) {
            plugin.getLogger().warning("Could not update " + resource + ": " + e.getMessage());
        }
    }

    /**
     * ConfigurationSection#getComments/#setComments exist since 1.18.1 (called by reflection because
     * the plugin is compiled against the 1.17 API).
     */
    @SuppressWarnings("unchecked")
    private static void copyComments(YamlConfiguration from, FileConfiguration to, String path) {
        try {
            java.lang.reflect.Method get = from.getClass().getMethod("getComments", String.class);
            java.lang.reflect.Method set = to.getClass().getMethod("setComments", String.class, List.class);
            List<String> comments = (List<String>) get.invoke(from, path);
            if (comments != null && !comments.isEmpty()) set.invoke(to, path, comments);
        } catch (ReflectiveOperationException ignored) {
            // comments are optional
        }
    }

    private static YamlConfiguration loadDefaults(JavaPlugin plugin, String resource) {
        try (InputStream in = plugin.getResource(resource)) {
            if (in == null) return null;
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * YamlConfiguration only keeps comments when saving since 1.18.1 (parseComments option).
     * On older servers saving would remove every comment from the user's file.
     */
    private static boolean keepsComments(FileConfiguration config) {
        try {
            YamlConfigurationOptions.class.getMethod("parseComments");
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
