package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.SubCommand;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import java.util.Map;

public class BlocksListCommand extends SubCommand {
    private final Money plugin;

    public BlocksListCommand(final Money plugin) {
        super("blocks", Permissions.BLOCKS, "/coins blocks", "Shows which blocks give coins.");
        this.plugin = plugin;
    }

    @Override
    public void execute(final CommandSender sender, final String[] args) {
        final Map<Material, Double> blocks = plugin.getBlocks();

        if (blocks.isEmpty()) {
            sender.sendMessage("No blocks are configured.");
            return;
        }

        for (Map.Entry<Material, Double> block : Helpers.sortListOfBlocksByCoins(blocks)) {
            sender.sendMessage("Block: " + ChatColor.DARK_AQUA + block.getKey().name() + ChatColor.WHITE + ", value: " + ChatColor.GOLD + block.getValue() + " Coins");
        }
    }
}
