package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.PlayerSubCommand;
import merlin.plugin.money.player.PlayerData;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class BalanceCommand extends PlayerSubCommand {
    private final Money plugin;

    public BalanceCommand(final Money plugin) {
        super("balance", Permissions.BALANCE, "/coins balance", "Shows your coins.");
        this.plugin = plugin;
    }

    @Override
    protected void execute(final Player player, final String[] args) {
        final PlayerData playerData = plugin.getPlayerData(player);
        player.sendMessage("In your wallet: " + ChatColor.GOLD + Helpers.formatCoins(playerData.getCoinsInWallet()) + " Coins." + ChatColor.WHITE + "\nIn your account: " + ChatColor.GOLD + Helpers.formatCoins(playerData.getCoinsInAccount()) + " Coins.");
    }
}
