package merlin.plugin.money.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * A command that only works for players, for example because it needs their location or data.
 */
public abstract class PlayerSubCommand extends SubCommand {
    protected PlayerSubCommand(final String name, final String permission, final String usage, final String description) {
        super(name, permission, usage, description);
    }

    @Override
    public final void execute(final CommandSender sender, final String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return;
        }

        execute((Player) sender, args);
    }

    protected abstract void execute(Player player, String[] args);
}
