package merlin.plugin.money.player;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Keeps the data of all players in players.yml, apart from the settings in config.yml.
 * Entries are stored as plain sections and read by this class, so that an unreadable entry
 * is reported and written back unchanged instead of being dropped.
 * If the file cannot be read at all, nothing is saved, so that it is never overwritten.
 */
public class PlayerDataStore {
    private static final String LEGACY_CONFIG_SECTION = "player-coins";
    private static final String UNREADABLE_PREFIX = "unreadable-";
    private static final String SERIALIZED_TYPE_MARKER = "==:";

    private final JavaPlugin plugin;
    private final Logger logger;
    private final File file;
    private final Map<UUID, PlayerData> players = new HashMap<>();
    private final Map<String, Object> unreadableEntries = new LinkedHashMap<>();
    private boolean loaded = false;

    public PlayerDataStore(final JavaPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        loaded = false;
        players.clear();
        unreadableEntries.clear();

        if (!file.exists()) {
            loaded = true;
            migrateFromConfig();
            return;
        }

        final YamlConfiguration yaml = new YamlConfiguration();

        try {
            if (Files.readString(file.toPath()).contains(SERIALIZED_TYPE_MARKER)) {
                backUpOldFormat();
            }

            yaml.load(file);
        } catch (IOException | InvalidConfigurationException exception) {
            logger.log(Level.SEVERE, "Could not read " + file.getName() + ". Player data will not be saved until the file is fixed.", exception);
            return;
        }

        readEntries(yaml);
        loaded = true;
        logger.info("Loaded the data of " + players.size() + " players.");
    }

    /**
     * Earlier versions stored entries with Bukkit's type marker, and Bukkit drops such entries
     * without a trace when it cannot read them. A copy keeps them before the file is rewritten.
     */
    private void backUpOldFormat() throws IOException {
        final Path copy = file.toPath().resolveSibling(file.getName() + ".before-format-change");

        if (!Files.exists(copy)) {
            Files.copy(file.toPath(), copy);
            logger.info("Saved a copy of " + file.getName() + " in its old format as " + copy.getFileName() + ".");
        }
    }

    /**
     * Writes all player data to a temporary file first and then replaces players.yml,
     * keeping the previous version as players.yml.bak.
     * @return True if the data was saved, otherwise false.
     */
    public boolean save() {
        if (!loaded) {
            logger.warning("Player data was not loaded correctly, so it is not saved, to protect " + file.getName() + ".");
            return false;
        }

        final YamlConfiguration yaml = new YamlConfiguration();

        // A player whose entry was unreadable gets new data on joining; the old entry is then kept under another key.
        unreadableEntries.forEach((key, value) -> {
            final boolean replacedByNewData = isUuid(key) && players.containsKey(UUID.fromString(key));
            yaml.set(replacedByNewData ? UNREADABLE_PREFIX + key : key, value);
        });
        players.forEach((uuid, data) -> yaml.set(uuid.toString(), data.serialize()));

        final Path target = file.toPath();
        final Path temporary = target.resolveSibling(file.getName() + ".tmp");
        final Path backup = target.resolveSibling(file.getName() + ".bak");

        try {
            yaml.save(temporary.toFile());

            if (Files.exists(target)) {
                Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
            }

            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }

            return true;
        } catch (IOException exception) {
            logger.log(Level.SEVERE, "Could not save " + file.getName() + ".", exception);
            return false;
        }
    }

    public PlayerData get(final UUID uuid) {
        return players.computeIfAbsent(uuid, key -> new PlayerData());
    }

    public Map<UUID, PlayerData> getAll() {
        return players;
    }

    private void readEntries(final ConfigurationSection section) {
        for (String key : section.getKeys(false)) {
            final Object value = section.get(key);

            try {
                players.put(parseUuid(key), toPlayerData(value));
            } catch (IllegalArgumentException exception) {
                logger.warning("Could not read the player data of '" + key + "': " + exception.getMessage() + ". It is kept unchanged in " + file.getName() + " and not used.");
                unreadableEntries.put(key, value instanceof ConfigurationSection ? ((ConfigurationSection) value).getValues(false) : value);
            }
        }
    }

    private static PlayerData toPlayerData(final Object value) {
        if (value instanceof PlayerData) {
            return (PlayerData) value;
        }

        if (value instanceof ConfigurationSection) {
            return PlayerData.deserialize(((ConfigurationSection) value).getValues(false));
        }

        throw new IllegalArgumentException("it is not a section");
    }

    private static UUID parseUuid(final String key) {
        if (!isUuid(key)) {
            throw new IllegalArgumentException("the key is not a player UUID");
        }

        return UUID.fromString(key);
    }

    private static boolean isUuid(final String key) {
        try {
            return UUID.fromString(key).toString().equalsIgnoreCase(key);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    /**
     * Moves player data that older versions stored in config.yml into players.yml.
     * config.yml is copied first, because Bukkit drops entries there that it cannot read.
     */
    private void migrateFromConfig() {
        final ConfigurationSection legacy = plugin.getConfig().getConfigurationSection(LEGACY_CONFIG_SECTION);

        if (legacy == null) {
            return;
        }

        readEntries(legacy);

        final Path config = new File(plugin.getDataFolder(), "config.yml").toPath();
        final Path copy = config.resolveSibling("config.yml.before-players-yml");

        try {
            Files.copy(config, copy, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            logger.log(Level.SEVERE, "Could not copy config.yml, so the player data in it is not removed.", exception);
            return;
        }

        if (save()) {
            plugin.getConfig().set(LEGACY_CONFIG_SECTION, null);
            plugin.saveConfig();
            logger.info("Moved the data of " + players.size() + " players from config.yml to " + file.getName() + ". The old config.yml is kept as " + copy.getFileName() + ".");
        }
    }
}
