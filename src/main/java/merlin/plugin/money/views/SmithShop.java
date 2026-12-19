package merlin.plugin.money.views;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.SetMethodReturn;
import merlin.plugin.money.SetResult;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What the smith does, apart from how it is shown: repairing and selling.
 * Each action returns its result with a message; telling the player is up to the caller.
 */
final class SmithShop {
    private final Money plugin;

    SmithShop(final Money plugin) {
        this.plugin = plugin;
    }

    double getWallet(final Player player) {
        return plugin.getPlayerData(player).getCoinsInWallet();
    }

    /**
     * Repairs the item in a slot of the player's inventory.
     *
     * @param slot slot in the player's inventory: 0–35 for the inventory, 36–39 for the armor, 40 for the off hand
     * @param share share of the maximum durability to restore; 1 repairs everything
     */
    SetMethodReturn repair(final Player player, final int slot, final double share) {
        // Read the item again: the dialog only shows a copy of it.
        final PlayerInventory inventory = player.getInventory();
        final ItemStack item = inventory.getItem(slot);

        if (!isRepairable(item)) {
            return failure("This item can't be repaired.");
        }

        final int damage = getDamage(item);

        if (damage == 0) {
            return failure(itemName(item) + " isn't damaged.");
        }

        final int points = SmithPricing.pointsToRepair(damage, item.getType().getMaxDurability(), share);
        final double costs = SmithPricing.repairCost(item.getType(), points);

        if (!pay(player, costs)) return notEnoughCoins(player, costs);

        setDamage(inventory, slot, damage - points);
        return success(itemName(item) + " was repaired (+" + points + " durability) for " + coins(costs) + ".");
    }

    /**
     * Repairs every damaged item of the player completely, or nothing if the coins don't suffice.
     */
    SetMethodReturn repairAll(final Player player) {
        final PlayerInventory inventory = player.getInventory();
        final List<Integer> slots = getDamagedSlots(inventory);

        if (slots.isEmpty()) {
            return failure("None of your items is damaged.");
        }

        final double costs = getFullRepairCosts(inventory, slots);

        if (!pay(player, costs)) return notEnoughCoins(player, costs);

        for (int slot : slots) {
            setDamage(inventory, slot, 0);
        }

        return success(slots.size() + " items were repaired for " + coins(costs) + ".");
    }

    SetMethodReturn buy(final Player player, final Material material) {
        final Double price = plugin.getSmithConfiguration().getOffers().get(material);

        if (price == null) {
            return failure("The smith doesn't sell this item.");
        }

        final PlayerInventory inventory = player.getInventory();
        final ItemStack item = new ItemStack(material);

        if (inventory.firstEmpty() < 0) {
            return failure("Your inventory is full.");
        }

        if (!pay(player, price)) return notEnoughCoins(player, price);

        inventory.addItem(item);
        return success("You bought " + itemName(item) + " for " + coins(price) + ".");
    }

    /**
     * Takes the coins from the player's wallet.
     *
     * @return false if the wallet holds too few coins; then nothing is taken
     */
    private boolean pay(final Player player, final double costs) {
        return plugin.getPlayerData(player).removeCoins(costs);
    }

    private SetMethodReturn notEnoughCoins(final Player player, final double costs) {
        return failure("You need " + Helpers.formatCoins(costs - getWallet(player)) + " more Coins in your wallet.");
    }

    private static String coins(final double amount) {
        return ChatColor.GOLD + Helpers.formatCoins(amount) + " Coins" + ChatColor.RESET;
    }

    private static SetMethodReturn success(final String message) {
        return new SetMethodReturn(message, SetResult.SUCCESS);
    }

    private static SetMethodReturn failure(final String message) {
        return new SetMethodReturn(ChatColor.RED + message, SetResult.FAILURE);
    }

    static boolean isRepairable(final ItemStack item) {
        if (item == null || item.getType().getMaxDurability() <= 0) return false;

        final ItemMeta meta = item.getItemMeta();
        return meta instanceof Damageable && !meta.isUnbreakable();
    }

    static int getDamage(final ItemStack item) {
        return ((Damageable) item.getItemMeta()).getDamage();
    }

    private static void setDamage(final PlayerInventory inventory, final int slot, final int damage) {
        final ItemStack item = inventory.getItem(slot);
        final Damageable meta = (Damageable) item.getItemMeta();
        meta.setDamage(damage);
        item.setItemMeta(meta);
        inventory.setItem(slot, item);
    }

    /**
     * @return the slots of all repairable items with damage: inventory, armor and off hand
     */
    static List<Integer> getDamagedSlots(final PlayerInventory inventory) {
        final List<Integer> slots = new ArrayList<>();

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            final ItemStack item = inventory.getItem(slot);

            if (isRepairable(item) && getDamage(item) > 0) {
                slots.add(slot);
            }
        }

        return slots;
    }

    static double getFullRepairCosts(final PlayerInventory inventory, final List<Integer> slots) {
        double costs = 0;

        for (int slot : slots) {
            final ItemStack item = inventory.getItem(slot);
            costs += SmithPricing.repairCost(item.getType(), getDamage(item));
        }

        return costs;
    }

    static String itemName(final ItemStack item) {
        final ItemMeta meta = item.getItemMeta();

        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }

        final StringBuilder name = new StringBuilder();

        for (String word : item.getType().name().toLowerCase(Locale.ROOT).split("_")) {
            if (name.length() > 0) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }

        return name.toString();
    }
}
