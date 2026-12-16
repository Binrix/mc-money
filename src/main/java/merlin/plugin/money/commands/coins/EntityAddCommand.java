package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.SubCommand;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class EntityAddCommand extends SubCommand {
    private final Money plugin;

    public EntityAddCommand(final Money plugin) {
        super("add", Permissions.ENTITY_ADD, "/coins entity add <mob> <coins>", "Sets how many coins a mob gives.");
        this.plugin = plugin;
    }

    @Override
    public void execute(final CommandSender sender, final String[] args) {
        if (args.length < 2) {
            sendUsage(sender);
            return;
        }

        final EntityType entityType = Money.parseMob(args[0]);
        final double value = Helpers.parseDoubleOrNaN(args[1]);

        if (entityType == null) {
            sender.sendMessage(ChatColor.RED + "The mob doesn't exist.");
            return;
        }

        if (!Money.isValidCoinValue(value)) {
            sender.sendMessage(ChatColor.RED + "The value must be a number of 0 or more.");
            return;
        }

        plugin.addNewEntity(entityType, value);
        sender.sendMessage("Mob " + ChatColor.DARK_AQUA + entityType + ChatColor.WHITE + " with " + ChatColor.GOLD + Helpers.formatCoins(value) + " Coins" + ChatColor.WHITE + " was added.");
    }

    @Override
    public List<String> tabComplete(final CommandSender sender, final String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }

        final List<String> mobNames = new ArrayList<>();

        for (EntityType type : EntityType.values()) {
            if (type.isAlive()) {
                mobNames.add(type.name().toLowerCase(Locale.ROOT));
            }
        }

        return mobNames;
    }
}
