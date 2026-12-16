package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.SubCommand;
import merlin.plugin.money.player.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.Map;
import java.util.UUID;

public class ScoreboardCommand extends SubCommand {
    private final Money plugin;

    public ScoreboardCommand(final Money plugin) {
        super("scoreboard", Permissions.SCOREBOARD, "/coins scoreboard", "Shows the 5 richest players.");
        this.plugin = plugin;
    }

    @Override
    public void execute(final CommandSender sender, final String[] args) {
        final Map<UUID, PlayerData> players = plugin.getPlayersCoins();

        if (players.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "No coins have been collected yet.");
            return;
        }

        sender.sendMessage(ChatColor.GOLD + "--- Coins Scoreboard ---");
        int index = 1;
        for (Map.Entry<UUID, PlayerData> entry : Helpers.sortListOfPlayersByCoins(players)) {
            final UUID playerUuid = entry.getKey();
            final PlayerData playerData = entry.getValue();
            final double totalCoins = playerData.getCoinsInWallet() + playerData.getCoinsInAccount();

            final OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerUuid);
            final String playerName = (offlinePlayer.getName() != null) ? offlinePlayer.getName() : "Unknown (" + playerUuid.toString().substring(0, 4) + "...)";

            sender.sendMessage(ChatColor.GREEN + String.valueOf(index) + ". " + playerName + ": " + ChatColor.GOLD + Helpers.formatCoins(totalCoins) + " Coins");
            index++;
        }
        sender.sendMessage(ChatColor.GOLD + "---------------------");
    }
}
