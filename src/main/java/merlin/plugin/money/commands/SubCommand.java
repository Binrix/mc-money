package merlin.plugin.money.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

/**
 * A part of a command, such as 'balance' in /coins balance. It knows its own permission,
 * usage and suggestions, so that help and tab completion are built from the registered commands.
 */
public abstract class SubCommand {
    private final String name;
    private final String permission;
    private final String usage;
    private final String description;

    /**
     * @param permission The permission needed, or null if everybody may use the command.
     */
    protected SubCommand(final String name, final String permission, final String usage, final String description) {
        this.name = name;
        this.permission = permission;
        this.usage = usage;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public boolean canUse(final CommandSender sender) {
        return permission == null || sender.hasPermission(permission);
    }

    /**
     * @param args The arguments after the name of this command.
     */
    public abstract void execute(CommandSender sender, String[] args);

    /**
     * @param args The arguments after the name of this command; the last one is the one being typed.
     * @return All suggestions for the last argument; they are filtered by what was typed afterwards.
     */
    public List<String> tabComplete(final CommandSender sender, final String[] args) {
        return Collections.emptyList();
    }

    public void addHelpLines(final CommandSender sender, final List<String> lines) {
        if (canUse(sender)) {
            lines.add(ChatColor.AQUA + usage + ChatColor.GRAY + " - " + description);
        }
    }

    protected void sendUsage(final CommandSender sender) {
        sender.sendMessage(ChatColor.RED + "Usage: " + usage);
    }
}
