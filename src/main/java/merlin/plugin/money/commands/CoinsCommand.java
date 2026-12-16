package merlin.plugin.money.commands;

import merlin.plugin.money.Money;
import merlin.plugin.money.handlers.CommandHandler;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;

public class CoinsCommand implements CommandExecutor, TabCompleter {
    private final Money plugin;
    private final Map<String, ISubCommand> subCommands = new HashMap<>();
    private final Map<String, String> permissions = new HashMap<>();

    public CoinsCommand(Money plugin) {
        register("balance", "money.commands.coins.balance", CommandHandler::showPlayerBalance);
        register("scoreboard", "money.commands.coins.scoreboard", CommandHandler::showScoreboard);
        register("blocks", "money.commands.coins.blocks", CommandHandler::showBlockValues);
        register("blocks.add", "money.commands.coins.blocks.add", CommandHandler::addBlockToValue);
        register("job", "money.commands.coins.job", CommandHandler::showPlayerProfession);
        register("npc.add", "money.commands.npc.add", CommandHandler::createNPC);
        register("entity.add", "money.commands.coins.entity.add", CommandHandler::addEntity);
        register("reload", "money.commands.coins.reload", CommandHandler::reloadSettings);

        this.plugin = plugin;
    }

    private void register(final String key, final String permission, final ISubCommand subCommand) {
        subCommands.put(key, subCommand);
        permissions.put(key, permission);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        try {
            if(!(sender instanceof Player)) { return true; }
            Player player = (Player)sender;

            if (args.length == 0) {
                sender.sendMessage("An example: " + ChatColor.AQUA + " /coins scoreboard");
                return true;
            }

            final CommandWithParameters cmdWithArgs = getPotentialCommandWithParameters(args);

            if(cmdWithArgs.subCommand == null) {
                player.sendMessage(ChatColor.DARK_RED + "Command does not exist.");
                return true;
            }

            if(!player.hasPermission(cmdWithArgs.permission)) {
                player.sendMessage(ChatColor.DARK_RED + "You don't have permissions to use this command.");
                return true;
            }

            return cmdWithArgs.subCommand.execute(player, plugin, cmdWithArgs.parameters);
        } catch (Exception exception) {
            sender.sendMessage(ChatColor.DARK_RED + "Something went wrong executing the command.");
            return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return CommandHandler.getAutoCompletion(args);
    }

    private CommandWithParameters getPotentialCommandWithParameters(String[] args) {
        String potentialKey;

        for(int i = args.length; i > 0; i--) {
            potentialKey = String.join(".", Arrays.copyOfRange(args, 0, i)).toLowerCase();

            if(subCommands.containsKey(potentialKey)) {
                return new CommandWithParameters(
                        subCommands.get(potentialKey),
                        permissions.get(potentialKey),
                        Arrays.copyOfRange(args, i, args.length));
            }
        }

        return new CommandWithParameters(null, null, new String[0]);
    }

}
