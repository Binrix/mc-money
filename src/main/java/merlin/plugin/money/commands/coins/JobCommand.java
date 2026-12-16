package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.PlayerSubCommand;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class JobCommand extends PlayerSubCommand {
    private final Money plugin;

    public JobCommand(final Money plugin) {
        super("job", Permissions.JOB, "/coins job", "Shows your profession.");
        this.plugin = plugin;
    }

    @Override
    protected void execute(final Player player, final String[] args) {
        player.sendMessage("Your profession is " + ChatColor.DARK_AQUA + plugin.getPlayerData(player).getProfession().name());
    }
}
