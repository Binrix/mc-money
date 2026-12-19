package merlin.plugin.money.player;

import merlin.plugin.money.Money;
import merlin.plugin.money.SetMethodReturn;
import merlin.plugin.money.SetResult;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Changes a player's profession for the fee, and hands them a name tag that names it.
 */
public class ProfessionService {
    private final Money plugin;

    public ProfessionService(final Money plugin) {
        this.plugin = plugin;
    }

    /**
     * @return the result with a message for the player
     */
    public SetMethodReturn choose(final Player player, final Profession profession) {
        final SetMethodReturn result = plugin.getPlayerData(player).setProfession(profession, plugin.getMoneyConfiguration());

        if (result.result == SetResult.SUCCESS) {
            player.getInventory().addItem(createLabel(profession));
        }

        return result;
    }

    private static ItemStack createLabel(final Profession profession) {
        final ItemStack label = new ItemStack(Material.NAME_TAG, 1);
        final ItemMeta meta = label.getItemMeta();

        if (meta != null) {
            meta.setDisplayName("Your profession: " + profession);
            label.setItemMeta(meta);
        }

        return label;
    }
}
