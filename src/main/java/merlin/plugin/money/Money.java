package merlin.plugin.money;

import merlin.plugin.money.commands.CoinsCommand;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.configuration.MoneyConfiguration;
import merlin.plugin.money.configuration.SmithConfiguration;
import merlin.plugin.money.dialogs.NpcDialog;
import merlin.plugin.money.eventlisteners.HuntingEventsListener;
import merlin.plugin.money.eventlisteners.MiningEventsListener;
import merlin.plugin.money.eventlisteners.PlayerEventsListener;
import merlin.plugin.money.npcs.NPCType;
import merlin.plugin.money.player.PlayerData;
import merlin.plugin.money.player.PlayerDataStore;
import merlin.plugin.money.resourcepack.ResourcePackService;
import merlin.plugin.money.views.BankerView;
import merlin.plugin.money.views.JobSelectionView;
import merlin.plugin.money.views.SmithView;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

public final class Money extends JavaPlugin {
    private static final String BLOCKS_SECTION = "blocks";
    private static final String OLD_BLOCKS_SECTION = "blocks-to-coins";
    private static final String MOBS_SECTION = "mobs";

    private final Map<Material, Double> blocks = new HashMap<>();
    private final Map<EntityType, Double> entities = new HashMap<>();
    private MoneyConfiguration moneyConfiguration = new MoneyConfiguration();
    private SmithConfiguration smithConfiguration = SmithConfiguration.defaults();
    private final PlayerDataStore playerDataStore = new PlayerDataStore(this);
    /** The window of each kind of NPC; a new kind of NPC needs only its dialog here. */
    private final Map<NPCType, NpcDialog<?>> npcDialogs = new EnumMap<>(Map.of(
            NPCType.PROFESSION, new JobSelectionView(this),
            NPCType.BANKER, new BankerView(this),
            NPCType.SMITH, new SmithView(this)));
    private final ResourcePackService resourcePack = new ResourcePackService(this);

    @Override
    public void onEnable() {
        PluginManager pm = Bukkit.getServer().getPluginManager();
        ConfigurationSerialization.registerClass(PlayerData.class, "PlayerData");
        ConfigurationSerialization.registerClass(MoneyConfiguration.class, "Configuration");

        saveDefaultConfig();
        playerDataStore.load();
        moveOldBlocksSection();
        loadSettings();

        pm.registerEvents(new MiningEventsListener(this, blocks), this);
        pm.registerEvents(new HuntingEventsListener(this, entities), this);
        pm.registerEvents(new PlayerEventsListener(this), this);

        for (NpcDialog<?> dialog : npcDialogs.values()) {
            pm.registerEvents(dialog, this);
        }

        pm.registerEvents(resourcePack, this);
        resourcePack.start();

        PluginCommand coinsCommand = this.getCommand("coins");
        if (coinsCommand != null) {
            coinsCommand.setExecutor(new CoinsCommand(this));
        }

        for (String permission : Permissions.findUndeclared(getDescription())) {
            getLogger().warning("The permission " + permission + " is used but not declared in plugin.yml, so only operators have it.");
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                playerDataStore.save();
            }
        }.runTaskTimer(this, 1200L * 5, 1200L * 5);
    }

    /**
     * @return the window of that kind of NPC, or null if it has none
     */
    public NpcDialog<?> getNpcDialog(final NPCType type) {
        return npcDialogs.get(type);
    }
    public ResourcePackService getResourcePack() {
        return resourcePack;
    }

    @Override
    public void onDisable() {
        resourcePack.stop();
        playerDataStore.save();
    }

    /**
     * Reads config.yml again, so that changed values apply without a restart. Player data is not affected.
     */
    public void reloadSettings() {
        reloadConfig();
        loadSettings();
        // Restarted, so that a changed port or host applies; players who loaded the pack keep it.
        resourcePack.stop();
        resourcePack.start();
    }

    /**
     * Fills the existing maps instead of replacing them, because the listeners hold references to them.
     */
    private void loadSettings() {
        moneyConfiguration = MoneyConfiguration.load(getConfig(), getLogger());
        smithConfiguration = SmithConfiguration.load(getConfig(), getLogger());
        loadValues(BLOCKS_SECTION, "block", blocks, Money::parseBlock);
        loadValues(MOBS_SECTION, "mob", entities, Money::parseMob);
    }

    private <T> void loadValues(final String sectionName, final String kind, final Map<T, Double> target, final Function<String, T> parse) {
        target.clear();

        final ConfigurationSection section = getConfig().getConfigurationSection(sectionName);

        if (section == null) {
            getLogger().warning("config.yml has no section '" + sectionName + "', so no " + kind + " gives coins.");
            return;
        }

        for (String name : section.getKeys(false)) {
            final T key = parse.apply(name);
            final Object value = section.get(name);

            if (key == null) {
                getLogger().warning("Skipped '" + name + "' in config.yml: it is not a known " + kind + ".");
                continue;
            }

            if (!(value instanceof Number) || !isValidCoinValue(((Number) value).doubleValue())) {
                getLogger().warning("Skipped '" + name + "' in config.yml: the value '" + value + "' is not a number of 0 or more.");
                continue;
            }

            target.put(key, ((Number) value).doubleValue());
        }

        getLogger().info("Loaded " + target.size() + " " + kind + " values.");
    }

    /**
     * Versions before dev-1.0 stored the block values in 'blocks-to-coins'.
     */
    private void moveOldBlocksSection() {
        final ConfigurationSection oldSection = getConfig().getConfigurationSection(OLD_BLOCKS_SECTION);

        if (oldSection == null || getConfig().contains(BLOCKS_SECTION, true)) {
            return;
        }

        getConfig().set(BLOCKS_SECTION, oldSection.getValues(false));
        getConfig().set(OLD_BLOCKS_SECTION, null);
        saveConfig();
        getLogger().info("Moved the block values in config.yml from '" + OLD_BLOCKS_SECTION + "' to '" + BLOCKS_SECTION + "'.");
    }

    public static Material parseBlock(final String name) {
        final Material material = Material.matchMaterial(name);
        return material != null && material.isBlock() ? material : null;
    }

    public static EntityType parseMob(final String name) {
        try {
            final EntityType type = EntityType.valueOf(name.toUpperCase(Locale.ROOT));
            return type.isAlive() ? type : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public static boolean isValidCoinValue(final double value) {
        return Double.isFinite(value) && value >= 0;
    }

    public MoneyConfiguration getMoneyConfiguration() {
        return moneyConfiguration;
    }

    public SmithConfiguration getSmithConfiguration() {
        return smithConfiguration;
    }

    public Map<Material, Double> getBlocks() {
        return blocks;
    }

    public Map<EntityType, Double> getEntities() {
        return entities;
    }

    public PlayerData getPlayerData(final Player player) {
        return playerDataStore.get(player.getUniqueId());
    }

    public void addNewBlockToCoins(final Material material, final double value) {
        setValueInConfig(BLOCKS_SECTION + "." + material.name(), value);
    }

    public void addNewEntity(final EntityType type, final double value) {
        setValueInConfig(MOBS_SECTION + "." + type.name(), value);
    }

    /**
     * Reads config.yml before changing it, so that edits made to the file meanwhile are kept.
     */
    private void setValueInConfig(final String path, final double value) {
        reloadConfig();
        getConfig().set(path, value);
        saveConfig();
        loadSettings();
    }

    public Map<UUID, PlayerData> getPlayersCoins() {
        return playerDataStore.getAll();
    }
}
