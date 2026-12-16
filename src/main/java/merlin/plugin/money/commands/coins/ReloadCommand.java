package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.SubCommand;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

public class ReloadCommand extends SubCommand {
    private final Money plugin;

    public ReloadCommand(final Money plugin) {
        super("reload", Permissions.RELOAD, "/coins reload", "Reloads config.yml.");
        this.plugin = plugin;
    }

    @Override
    public void execute(final CommandSender sender, final String[] args) {
        plugin.reloadSettings();
        sender.sendMessage(ChatColor.GREEN + "Reloaded config.yml with " + plugin.getBlocks().size() + " block and " + plugin.getEntities().size() + " mob values. Details are in the server log.");
    }
}
