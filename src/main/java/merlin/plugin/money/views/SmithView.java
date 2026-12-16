package merlin.plugin.money.views;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.player.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The smith's window: a tab to repair tools, weapons and armor, and a tab to buy new ones.
 * The player picks the item to repair in their own inventory below the window; nothing in either inventory moves.
 * After each action the window is drawn again instead of closing.
 */
public class SmithView implements Listener {
    private static final String TITLE = "Smith";
    private static final Material[] STEP_ICONS = {Material.IRON_NUGGET, Material.IRON_INGOT, Material.IRON_BLOCK};
    private static final String[] STEP_NAMES = {"+25% durability", "+50% durability", "Full repair"};

    private final Money plugin;

    public SmithView(final Money plugin) {
        this.plugin = plugin;
    }

    public void openSmithView(final HumanEntity entity) {
        if (!(entity instanceof Player)) return;

        final SmithSession session = new SmithSession((Player) entity, TITLE);
        render(session);
        entity.openInventory(session.getInventory());
    }

    @EventHandler
    public void onInventoryClick(final InventoryClickEvent clickEvent) {
        final InventoryHolder holder = clickEvent.getInventory().getHolder();
        if (!(holder instanceof SmithSession)) return;

        // Nothing in this window may move, not even in the player's own inventory below it.
        clickEvent.setCancelled(true);

        final SmithSession session = (SmithSession) holder;
        final Inventory clickedInventory = clickEvent.getClickedInventory();
        if (clickedInventory == null) return;

        if (clickedInventory instanceof PlayerInventory) {
            selectItem(session, clickEvent.getSlot(), clickEvent.isShiftClick());
        } else if (!clickButton(session, clickEvent.getSlot())) {
            return;
        }

        render(session);
    }

    @EventHandler
    public void onInventoryDrag(final InventoryDragEvent dragEvent) {
        if (dragEvent.getInventory().getHolder() instanceof SmithSession) {
            dragEvent.setCancelled(true);
        }
    }

    /**
     * @param slot slot in the player's inventory
     * @param repairNow true to repair the item completely right away
     */
    private void selectItem(final SmithSession session, final int slot, final boolean repairNow) {
        final Player player = session.getPlayer();
        final ItemStack item = player.getInventory().getItem(slot);

        if (item == null || item.getType().isAir()) return;

        if (!isRepairable(item)) {
            player.sendMessage(ChatColor.RED + itemName(item) + " can't be repaired.");
            return;
        }

        session.setTab(SmithSession.Tab.REPAIR);
        session.select(slot);

        if (repairNow) {
            repair(session, 1);
        }
    }

    /**
     * @return false if the window closes
     */
    private boolean clickButton(final SmithSession session, final int slot) {
        switch (slot) {
            case SmithLayout.TAB_REPAIR:
                session.setTab(SmithSession.Tab.REPAIR);
                return true;
            case SmithLayout.TAB_BUY:
                session.setTab(SmithSession.Tab.BUY);
                return true;
            case SmithLayout.CLOSE: {
                // Closing the window during its click event isn't safe, so it closes one tick later.
                final Player player = session.getPlayer();
                Bukkit.getScheduler().runTask(plugin, () -> player.closeInventory());
                return false;
            }
            default:
                break;
        }

        if (session.getTab() == SmithSession.Tab.BUY) {
            final Material offer = SmithLayout.offerAt(slot);

            if (offer != null) {
                buy(session, offer);
            }

            return true;
        }

        final int equipmentSlot = SmithLayout.equipmentInventorySlot(slot);
        final double share = SmithLayout.stepShare(slot);

        if (equipmentSlot >= 0) {
            selectItem(session, equipmentSlot, false);
        } else if (share > 0) {
            repair(session, share);
        } else if (slot == SmithLayout.REPAIR_ALL) {
            repairAll(session);
        }

        return true;
    }

    /**
     * @param share share of the maximum durability to restore; 1 repairs everything
     */
    private void repair(final SmithSession session, final double share) {
        final Player player = session.getPlayer();
        final int slot = session.getSelectedSlot();

        if (slot == SmithSession.NO_SELECTION) {
            player.sendMessage(ChatColor.GRAY + "Select an item in your inventory first.");
            return;
        }

        // Read the item again: the window only shows a copy of it.
        final PlayerInventory inventory = player.getInventory();
        final ItemStack item = inventory.getItem(slot);

        if (!isRepairable(item)) {
            session.clearSelection();
            return;
        }

        final int damage = getDamage(item);

        if (damage == 0) {
            player.sendMessage(ChatColor.GRAY + itemName(item) + " isn't damaged.");
            return;
        }

        final int points = SmithPricing.pointsToRepair(damage, item.getType().getMaxDurability(), share);
        final double costs = SmithPricing.repairCost(item.getType(), points);

        if (!pay(player, costs)) return;

        setDamage(inventory, slot, damage - points);
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1f);
        player.sendMessage(itemName(item) + " was repaired (+" + points + " durability) for " + ChatColor.GOLD + Helpers.formatCoins(costs) + " Coins" + ChatColor.RESET + ".");
    }

    /**
     * Repairs every damaged item of the player completely, or nothing if the coins don't suffice.
     */
    private void repairAll(final SmithSession session) {
        final Player player = session.getPlayer();
        final PlayerInventory inventory = player.getInventory();
        final List<Integer> slots = getDamagedSlots(inventory);

        if (slots.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "None of your items is damaged.");
            return;
        }

        final double costs = getFullRepairCosts(inventory, slots);

        if (!pay(player, costs)) return;

        for (int slot : slots) {
            setDamage(inventory, slot, 0);
        }

        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1f);
        player.sendMessage(slots.size() + " items were repaired for " + ChatColor.GOLD + Helpers.formatCoins(costs) + " Coins" + ChatColor.RESET + ".");
    }

    private void buy(final SmithSession session, final Material material) {
        final Double price = plugin.getSmithConfiguration().getOffers().get(material);
        if (price == null) return;

        final Player player = session.getPlayer();
        final PlayerInventory inventory = player.getInventory();
        final ItemStack item = new ItemStack(material);

        if (inventory.firstEmpty() < 0) {
            player.sendMessage(ChatColor.RED + "Your inventory is full.");
            return;
        }

        if (!pay(player, price)) return;

        inventory.addItem(item);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
        player.sendMessage("You bought " + itemName(item) + " for " + ChatColor.GOLD + Helpers.formatCoins(price) + " Coins" + ChatColor.RESET + ".");
    }

    /**
     * Takes the coins from the player's wallet.
     *
     * @return false if the wallet holds too few coins; then nothing is taken
     */
    private boolean pay(final Player player, final double costs) {
        final PlayerData playerData = plugin.getPlayerData(player);

        if (playerData.removeCoins(costs)) {
            return true;
        }

        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
        player.sendMessage(ChatColor.RED + "You need " + Helpers.formatCoins(costs - playerData.getCoinsInWallet()) + " more Coins in your wallet.");
        return false;
    }

    private void render(final SmithSession session) {
        final Inventory window = session.getInventory();
        final double wallet = plugin.getPlayerData(session.getPlayer()).getCoinsInWallet();
        final boolean repairTab = session.getTab() == SmithSession.Tab.REPAIR;
        final ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, " ");

        for (int slot = 0; slot < SmithLayout.SIZE; slot++) {
            window.setItem(slot, filler);
        }

        window.setItem(SmithLayout.TAB_REPAIR, withGlint(createButton(Material.ANVIL, ChatColor.WHITE + "Repair",
                ChatColor.GRAY + "Repair tools, weapons and armor"), repairTab));
        window.setItem(SmithLayout.TAB_BUY, withGlint(createButton(Material.EMERALD, ChatColor.WHITE + "Buy",
                ChatColor.GRAY + "New tools and armor"), !repairTab));
        window.setItem(SmithLayout.WALLET, createButton(Material.GOLD_NUGGET, ChatColor.GOLD + "Wallet",
                ChatColor.WHITE + Helpers.formatCoins(wallet) + " Coins",
                ChatColor.GRAY + "The smith is paid from your wallet."));
        window.setItem(SmithLayout.CLOSE, createButton(Material.BARRIER, ChatColor.RED + "Close"));

        if (repairTab) {
            renderRepairTab(session, window, wallet);
        } else {
            renderBuyTab(window, wallet);
        }
    }

    private void renderRepairTab(final SmithSession session, final Inventory window, final double wallet) {
        final PlayerInventory inventory = session.getPlayer().getInventory();

        for (int i = 0; i < SmithLayout.EQUIPMENT_SLOTS.length; i++) {
            final int inventorySlot = SmithLayout.EQUIPMENT_INVENTORY_SLOTS[i];
            final ItemStack item = inventory.getItem(inventorySlot);
            final ItemStack shown;

            if (item == null || item.getType().isAir()) {
                shown = createButton(Material.LIGHT_GRAY_STAINED_GLASS_PANE, ChatColor.GRAY + SmithLayout.EQUIPMENT_NAMES[i] + ": empty");
            } else if (isRepairable(item)) {
                shown = withGlint(describe(item, ChatColor.YELLOW + "Click: select"), session.getSelectedSlot() == inventorySlot);
            } else {
                shown = describe(item);
            }

            window.setItem(SmithLayout.EQUIPMENT_SLOTS[i], shown);
        }

        final int selectedSlot = session.getSelectedSlot();
        final ItemStack selected = selectedSlot == SmithSession.NO_SELECTION ? null : inventory.getItem(selectedSlot);

        if (!isRepairable(selected)) {
            session.clearSelection();
            window.setItem(SmithLayout.SELECTED, createButton(Material.LIGHT_GRAY_STAINED_GLASS_PANE, ChatColor.GRAY + "Nothing selected",
                    ChatColor.GRAY + "Click a tool, weapon or armor piece",
                    ChatColor.GRAY + "in your inventory below."));
        } else {
            window.setItem(SmithLayout.SELECTED, withGlint(describe(selected), true));
            window.setItem(SmithLayout.ARROW, createButton(Material.ARROW, ChatColor.GRAY + "After full repair"));
            window.setItem(SmithLayout.PREVIEW, createPreview(selected));
        }

        final int damage = isRepairable(selected) ? getDamage(selected) : 0;

        for (int i = 0; i < SmithLayout.STEP_SLOTS.length; i++) {
            final List<String> lore = new ArrayList<>();

            if (damage > 0) {
                final int points = SmithPricing.pointsToRepair(damage, selected.getType().getMaxDurability(), SmithLayout.STEP_SHARES[i]);
                final double costs = SmithPricing.repairCost(selected.getType(), points);
                lore.add(ChatColor.GRAY + "+" + points + " durability");
                lore.add(ChatColor.GRAY + "Costs: " + ChatColor.GOLD + Helpers.formatCoins(costs) + " Coins");
                lore.add(costs > wallet ? ChatColor.RED + "Not enough Coins" : ChatColor.YELLOW + "Click: pay and repair");
            } else {
                lore.add(ChatColor.GRAY + "Select a damaged item first.");
            }

            window.setItem(SmithLayout.STEP_SLOTS[i], createButton(STEP_ICONS[i], ChatColor.GREEN + STEP_NAMES[i], lore.toArray(new String[0])));
        }

        final List<Integer> damagedSlots = getDamagedSlots(inventory);
        final double fullCosts = getFullRepairCosts(inventory, damagedSlots);
        final ItemStack repairAll;

        if (damagedSlots.isEmpty()) {
            repairAll = createButton(Material.ANVIL, ChatColor.GREEN + "Repair all", ChatColor.GRAY + "None of your items is damaged.");
        } else {
            repairAll = createButton(Material.ANVIL, ChatColor.GREEN + "Repair all",
                    ChatColor.GRAY + "" + damagedSlots.size() + " damaged items",
                    ChatColor.GRAY + "Costs: " + ChatColor.GOLD + Helpers.formatCoins(fullCosts) + " Coins",
                    fullCosts > wallet
                            ? ChatColor.RED + "You need " + Helpers.formatCoins(fullCosts - wallet) + " more Coins"
                            : ChatColor.YELLOW + "Click: repair everything");
            repairAll.setAmount(Math.min(damagedSlots.size(), 64));
        }

        window.setItem(SmithLayout.REPAIR_ALL, repairAll);
        window.setItem(SmithLayout.INFO, createButton(Material.BOOK, ChatColor.YELLOW + "How it works",
                ChatColor.GRAY + "Click an item in your inventory",
                ChatColor.GRAY + "or an armor piece on the left.",
                ChatColor.GRAY + "Then choose how much to repair.",
                ChatColor.GRAY + "Shift-click: repair completely right away"));
    }

    private void renderBuyTab(final Inventory window, final double wallet) {
        for (int tier = 0; tier < SmithLayout.TIER_NAMES.length; tier++) {
            window.setItem(SmithLayout.tierLabelSlot(tier), createButton(SmithLayout.TIER_ICONS[tier],
                    ChatColor.WHITE + SmithLayout.TIER_NAMES[tier], ChatColor.GRAY + "Material of this row"));
        }

        for (Map.Entry<Material, Double> offer : plugin.getSmithConfiguration().getOffers().entrySet()) {
            final int slot = SmithLayout.offerSlot(offer.getKey());
            if (slot < 0) continue;

            final double price = offer.getValue();
            window.setItem(slot, createButton(offer.getKey(), null,
                    ChatColor.GRAY + "Price: " + ChatColor.GOLD + Helpers.formatCoins(price) + " Coins",
                    price > wallet ? ChatColor.RED + "Not enough Coins" : ChatColor.YELLOW + "Click: buy"));
        }

        window.setItem(SmithLayout.INFO, createButton(Material.BOOK, ChatColor.YELLOW + "How it works",
                ChatColor.GRAY + "A click buys one piece.",
                ChatColor.GRAY + "It goes to the first free slot",
                ChatColor.GRAY + "of your inventory."));
    }

    /**
     * @return a copy of the item, with its damage, enchantments and name, and lore about its durability and repair costs
     */
    private static ItemStack describe(final ItemStack item, final String... extraLore) {
        final ItemStack copy = item.clone();
        final ItemMeta meta = copy.getItemMeta();
        if (meta == null) return copy;

        final List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

        if (isRepairable(item)) {
            final int maxDurability = item.getType().getMaxDurability();
            final int damage = getDamage(item);
            lore.add(ChatColor.GRAY + "Durability: " + (maxDurability - damage) + " / " + maxDurability);
            lore.add(damage > 0
                    ? ChatColor.GRAY + "Full repair: " + ChatColor.GOLD + Helpers.formatCoins(SmithPricing.repairCost(item.getType(), damage)) + " Coins"
                    : ChatColor.GREEN + "Not damaged");
        } else {
            lore.add(ChatColor.GRAY + "Can't be repaired");
        }

        lore.addAll(Arrays.asList(extraLore));
        meta.setLore(lore);
        copy.setItemMeta(meta);
        return copy;
    }

    private static ItemStack createPreview(final ItemStack item) {
        final ItemStack preview = item.clone();
        final ItemMeta meta = preview.getItemMeta();

        if (meta instanceof Damageable) {
            ((Damageable) meta).setDamage(0);
            preview.setItemMeta(meta);
        }

        final ItemStack described = describe(preview);
        final ItemMeta describedMeta = described.getItemMeta();

        if (describedMeta != null) {
            final List<String> lore = new ArrayList<>(describedMeta.getLore());
            lore.add(0, ChatColor.GRAY + "After full repair");
            describedMeta.setLore(lore);
            described.setItemMeta(describedMeta);
        }

        return described;
    }

    /**
     * @param name display name, or null to keep the item's own name
     */
    private static ItemStack createButton(final Material material, final String name, final String... lore) {
        final ItemStack item = new ItemStack(material);
        final ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            if (name != null) {
                meta.setDisplayName(name);
            }

            meta.setLore(Arrays.asList(lore));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }

        return item;
    }

    /**
     * Marks the item with the enchantment glint. Without a mark an enchanted item keeps its own glint.
     */
    private static ItemStack withGlint(final ItemStack item, final boolean glint) {
        if (!glint) return item;

        final ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
        }

        return item;
    }

    private static boolean isRepairable(final ItemStack item) {
        if (item == null || item.getType().getMaxDurability() <= 0) return false;

        final ItemMeta meta = item.getItemMeta();
        return meta instanceof Damageable && !meta.isUnbreakable();
    }

    private static int getDamage(final ItemStack item) {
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
    private static List<Integer> getDamagedSlots(final PlayerInventory inventory) {
        final List<Integer> slots = new ArrayList<>();

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            final ItemStack item = inventory.getItem(slot);

            if (isRepairable(item) && getDamage(item) > 0) {
                slots.add(slot);
            }
        }

        return slots;
    }

    private static double getFullRepairCosts(final PlayerInventory inventory, final List<Integer> slots) {
        double costs = 0;

        for (int slot : slots) {
            final ItemStack item = inventory.getItem(slot);
            costs += SmithPricing.repairCost(item.getType(), getDamage(item));
        }

        return costs;
    }

    private static String itemName(final ItemStack item) {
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
