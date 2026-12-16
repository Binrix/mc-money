package merlin.plugin.money.handlers;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.npcs.NPCType;
import merlin.plugin.money.player.PlayerData;
import merlin.plugin.money.player.Profession;
import org.bukkit.*;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class CommandHandler {
    private final static String errorMessage = "Something went wrong executing the command.";

    public static boolean showScoreboard(final Player player, final Money plugin, final String[] args) {
        try {
            Map<UUID, PlayerData> players = plugin.getPlayersCoins();

            if (players.isEmpty()) {
                player.sendMessage(ChatColor.GRAY + "No coins have been collected yet.");
                return true;
            }

            printListOfPlayersToChat(player, Helpers.sortListOfPlayersByCoins(players));

            return true;
        } catch (Exception exception) {
            player.sendMessage(ChatColor.DARK_RED + errorMessage);
            plugin.getLogger().log(Level.WARNING, "Something went wrong: " + exception.getMessage());
            return false;
        }
    }

    public static boolean createNPC(final Player player, final Money plugin, final String[] args) {
        try {
            final Location location = player.getLocation();
            final NPCType typeOfNPC = NPCType.valueOf(args[0].toUpperCase());
            final String nameOfNPC = args[1];

            World world = location.getWorld();
            if(world == null) return true;

            createNPC(world, nameOfNPC, typeOfNPC, location, plugin);
        } catch(Exception exception) {
            player.sendMessage(ChatColor.DARK_RED + "Something went wrong creating the NPC. Check console for details");
            plugin.getLogger().log(Level.WARNING, "Error for creating a NPC: " + exception.getMessage());
            return false;
        }

        return true;
    }

    public static boolean showPlayerBalance(final Player player, final Money money, final String[] args) {
        try {
            final Float coinsInWallet = money.getPlayerData(player).getCoinsInWallet();
            final Float coinsInAccount = money.getPlayerData(player).getCoinsInAccount();
            player.sendMessage("In your wallet: " + ChatColor.GOLD + Helpers.formatCoins(coinsInWallet) + " Coins." + ChatColor.WHITE + "\nIn your account: " + ChatColor.GOLD + Helpers.formatCoins(coinsInAccount) + " Coins.");

            return true;
        } catch (Exception exception) {
            player.sendMessage(ChatColor.DARK_RED + errorMessage);
            return false;
        }
    }

    public static boolean addEntity(final Player player, final Money plugin, final String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /coins entity add <mob> <coins>");
            return true;
        }

        try {
            final EntityType entityType = Money.parseMob(args[0]);
            final float value = parseFloatOrNaN(args[1]);

            if (entityType == null) {
                player.sendMessage(ChatColor.RED + "The mob doesn't exist.");
                return true;
            }

            if (!Money.isValidCoinValue(value)) {
                player.sendMessage(ChatColor.RED + "The value must be a number of 0 or more.");
                return true;
            }

            plugin.addNewEntity(entityType, value);
            player.sendMessage("Mob " + ChatColor.DARK_AQUA + entityType + ChatColor.WHITE + " with " + ChatColor.GOLD + Helpers.formatCoins(value) + " Coins" + ChatColor.WHITE + " was added.");
        } catch (Exception exception) {
            player.sendMessage(ChatColor.DARK_RED + "An error occurred adding the entity.");
            plugin.getLogger().log(Level.WARNING, "Could not add a mob.", exception);
        }

        return true;
    }

    public static boolean addBlockToValue(final Player player, final Money plugin, final String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /coins blocks add <block> <coins>");
            return true;
        }

        try {
            final Material material = Money.parseBlock(args[0]);
            final float value = parseFloatOrNaN(args[1]);

            if (material == null) {
                player.sendMessage(ChatColor.RED + "The block doesn't exist.");
                return true;
            }

            if (!Money.isValidCoinValue(value)) {
                player.sendMessage(ChatColor.RED + "The value must be a number of 0 or more.");
                return true;
            }

            plugin.addNewBlockToCoins(material, value);
            player.sendMessage("Block " + ChatColor.DARK_AQUA + material.name() + ChatColor.WHITE + " with " + ChatColor.GOLD + Helpers.formatCoins(value) + " Coins" + ChatColor.WHITE + " was added.");
        } catch (Exception exception) {
            player.sendMessage(ChatColor.RED + "An error occurred adding the block.");
            plugin.getLogger().log(Level.WARNING, "Could not add a block.", exception);
        }

        return true;
    }

    private static float parseFloatOrNaN(final String text) {
        try {
            return Float.parseFloat(text);
        } catch (NumberFormatException exception) {
            return Float.NaN;
        }
    }

    public static boolean reloadSettings(final Player player, final Money plugin, final String[] args) {
        plugin.reloadSettings();
        player.sendMessage(ChatColor.GREEN + "Reloaded config.yml with " + plugin.getBlocks().size() + " block and " + plugin.getEntities().size() + " mob values. Details are in the server log.");

        return true;
    }

    public static boolean showBlockValues(final Player player, final Money plugin, final String[] args) {
        try {
            final Map<Material, Float> blocksToCoins = plugin.getBlocks();

            if(blocksToCoins.isEmpty()) {
                player.sendMessage("No blocks are configured.");
                return true;
            }

            final List<Map.Entry<Material, Float>> sortedBlocks = Helpers.sortListOfBlocksByCoins(blocksToCoins);
            for(Map.Entry<Material, Float> block : sortedBlocks) {
                player.sendMessage("Block: " + ChatColor.DARK_AQUA + block.getKey().name() + ChatColor.WHITE + ", value: " + ChatColor.GOLD + block.getValue() + " Coins");
            }

            return true;
        } catch (Exception exception) {
            player.sendMessage(ChatColor.DARK_RED + errorMessage);
            return false;
        }
    }

    public static boolean showPlayerProfession(final Player player, final Money plugin, final String[] args) {
        Profession profession = plugin.getPlayerData(player).getProfession();
        player.sendMessage("Your profession is " + ChatColor.DARK_AQUA + profession.name());

        return true;
    }

    public static List<String> getAutoCompletion(String[] args) {
        List<String> completions = new ArrayList<>();

        if(args.length == 1) {
            completions.add("balance");
            completions.add("scoreboard");
            completions.add("job");
            completions.add("blocks");
            completions.add("npc");
            completions.add("entity");
            completions.add("reload");
        } else if(args.length == 2 && (args[0].equalsIgnoreCase("blocks") || args[0].equalsIgnoreCase("npc") || args[0].equalsIgnoreCase("entity"))) {
            completions.add("add");
        } else if(args.length == 3 && args[0].equalsIgnoreCase("npc") && args[1].equalsIgnoreCase("add")) {
            for(NPCType type : NPCType.values()) {
                completions.add(type.name().toLowerCase());
            }
        }

        return completions;
    }

    private static void printListOfPlayersToChat(final Player player, final List<Map.Entry<UUID, PlayerData>> topPlayers) {
        player.sendMessage(ChatColor.GOLD + "--- Coins Scoreboard ---");
        int index = 1;
        for (Map.Entry<UUID, PlayerData> entry : topPlayers) {
            UUID playerUuid = entry.getKey();
            PlayerData playerData = entry.getValue();
            float totalCoins = playerData.getCoinsInWallet() + playerData.getCoinsInAccount();

            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerUuid);
            String playerName = (offlinePlayer.getName() != null) ? offlinePlayer.getName() : "Unknown (" + playerUuid.toString().substring(0, 4) + "...)";

            player.sendMessage(ChatColor.GREEN + String.valueOf(index) + ". " + playerName + ": " + ChatColor.GOLD + Helpers.formatCoins(totalCoins) + " Coins");
            index++;
        }
        player.sendMessage(ChatColor.GOLD + "---------------------");
    }

    private static void createNPC(final World world, final String name, NPCType type, Location location, final Money plugin) {
        Villager npc = (Villager) world.spawnEntity(location, EntityType.VILLAGER);
        npc.setVillagerType(Villager.Type.JUNGLE);
        npc.setCustomName(name);
        npc.setProfession(Villager.Profession.NONE);
        npc.setCustomNameVisible(true);
        npc.setAI(false);
        npc.setSilent(true);
        npc.setInvulnerable(true);
        npc.setCollidable(false);
        npc.setGravity(false);
        npc.setVillagerLevel(1);

        NamespacedKey key = new NamespacedKey(plugin, "is_npc");
        npc.getPersistentDataContainer().set(key, PersistentDataType.STRING, type.name());
    }
}
