package merlin.plugin.money.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A command that only passes on to its children, such as 'blocks' in /coins blocks add.
 * It may run a default command when no child is named, such as /coins blocks.
 */
public class SubCommandGroup extends SubCommand {
    private final SubCommand defaultCommand;
    private final Map<String, SubCommand> children = new LinkedHashMap<>();

    /**
     * @param defaultCommand The command to run without further arguments, or null to show the help.
     */
    public SubCommandGroup(final String name, final SubCommand defaultCommand, final SubCommand... children) {
        super(name, null, null, null);
        this.defaultCommand = defaultCommand;

        for (SubCommand child : children) {
            this.children.put(child.getName().toLowerCase(Locale.ROOT), child);
        }
    }

    @Override
    public boolean canUse(final CommandSender sender) {
        if (defaultCommand != null && defaultCommand.canUse(sender)) {
            return true;
        }

        return children.values().stream().anyMatch(child -> child.canUse(sender));
    }

    @Override
    public void execute(final CommandSender sender, final String[] args) {
        if (args.length == 0) {
            if (defaultCommand != null && defaultCommand.canUse(sender)) {
                defaultCommand.execute(sender, args);
            } else {
                sendHelp(sender);
            }
            return;
        }

        final SubCommand child = children.get(args[0].toLowerCase(Locale.ROOT));

        if (child == null) {
            sender.sendMessage(ChatColor.DARK_RED + "Command does not exist.");
            sendHelp(sender);
            return;
        }

        if (!child.canUse(sender)) {
            sender.sendMessage(ChatColor.DARK_RED + "You don't have permissions to use this command.");
            return;
        }

        child.execute(sender, Arrays.copyOfRange(args, 1, args.length));
    }

    @Override
    public List<String> tabComplete(final CommandSender sender, final String[] args) {
        if (args.length <= 1) {
            final List<String> names = new ArrayList<>();

            for (SubCommand child : children.values()) {
                if (child.canUse(sender)) {
                    names.add(child.getName());
                }
            }

            return names;
        }

        final SubCommand child = children.get(args[0].toLowerCase(Locale.ROOT));

        if (child == null || !child.canUse(sender)) {
            return Collections.emptyList();
        }

        return child.tabComplete(sender, Arrays.copyOfRange(args, 1, args.length));
    }

    @Override
    public void addHelpLines(final CommandSender sender, final List<String> lines) {
        if (defaultCommand != null) {
            defaultCommand.addHelpLines(sender, lines);
        }

        for (SubCommand child : children.values()) {
            child.addHelpLines(sender, lines);
        }
    }

    public void sendHelp(final CommandSender sender) {
        final List<String> lines = new ArrayList<>();
        addHelpLines(sender, lines);

        if (lines.isEmpty()) {
            sender.sendMessage(ChatColor.DARK_RED + "You don't have permissions to use this command.");
            return;
        }

        sender.sendMessage(ChatColor.GOLD + "--- Coins commands ---");
        lines.forEach(sender::sendMessage);
    }
}
