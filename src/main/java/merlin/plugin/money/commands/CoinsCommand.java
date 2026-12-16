package merlin.plugin.money.commands;

import merlin.plugin.money.Money;
import merlin.plugin.money.commands.coins.BalanceCommand;
import merlin.plugin.money.commands.coins.BlocksAddCommand;
import merlin.plugin.money.commands.coins.BlocksListCommand;
import merlin.plugin.money.commands.coins.EntityAddCommand;
import merlin.plugin.money.commands.coins.JobCommand;
import merlin.plugin.money.commands.coins.NpcAddCommand;
import merlin.plugin.money.commands.coins.ReloadCommand;
import merlin.plugin.money.commands.coins.ScoreboardCommand;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public class CoinsCommand implements CommandExecutor, TabCompleter {
    private final Money plugin;
    private final SubCommandGroup root;

    public CoinsCommand(Money plugin) {
        this.plugin = plugin;
        this.root = new SubCommandGroup("coins", null,
                new BalanceCommand(plugin),
                new ScoreboardCommand(plugin),
                new JobCommand(plugin),
                new SubCommandGroup("blocks", new BlocksListCommand(plugin), new BlocksAddCommand(plugin)),
                new SubCommandGroup("entity", null, new EntityAddCommand(plugin)),
                new SubCommandGroup("npc", null, new NpcAddCommand(plugin)),
                new ReloadCommand(plugin));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        try {
            root.execute(sender, args);
        } catch (Exception exception) {
            sender.sendMessage(ChatColor.DARK_RED + "Something went wrong executing the command.");
            plugin.getLogger().log(Level.WARNING, "Error executing /" + label + " " + String.join(" ", args), exception);
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        final List<String> suggestions = root.tabComplete(sender, args);
        return StringUtil.copyPartialMatches(args[args.length - 1], suggestions, new ArrayList<>());
    }
}
