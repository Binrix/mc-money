package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.SubCommand;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class BlocksAddCommand extends SubCommand {
    private final Money plugin;
    private List<String> blockNames;

    public BlocksAddCommand(final Money plugin) {
        super("add", Permissions.BLOCKS_ADD, "/coins blocks add <block> <coins>", "Sets how many coins a block gives.");
        this.plugin = plugin;
    }

    @Override
    public void execute(final CommandSender sender, final String[] args) {
        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        final Material material = Money.parseBlock(args[0]);
        final double value = Helpers.parseDoubleOrNaN(args[1]);

        if (material == null) {
            sender.sendMessage(ChatColor.RED + "The block doesn't exist.");
            return;
        }

        if (!Money.isValidCoinValue(value)) {
            sender.sendMessage(ChatColor.RED + "The value must be a number of 0 or more.");
            return;
        }

        plugin.addNewBlockToCoins(material, value);
        sender.sendMessage("Block " + ChatColor.DARK_AQUA + material.name() + ChatColor.WHITE + " with " + ChatColor.GOLD + Helpers.formatCoins(value) + " Coins" + ChatColor.WHITE + " was added.");
    }

    @Override
    public List<String> tabComplete(final CommandSender sender, final String[] args) {
        return args.length == 1 ? getBlockNames() : Collections.emptyList();
    }

    private List<String> getBlockNames() {
        if (blockNames == null) {
            blockNames = new ArrayList<>();

            for (Material material : Material.values()) {
                if (!material.name().startsWith("LEGACY_") && material.isBlock()) {
                    blockNames.add(material.name().toLowerCase(Locale.ROOT));
                }
            }
        }

        return blockNames;
    }
}
