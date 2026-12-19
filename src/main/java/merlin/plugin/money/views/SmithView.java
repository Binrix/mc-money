package merlin.plugin.money.views;

import merlin.plugin.money.Money;
import merlin.plugin.money.dialogs.DialogPage;
import merlin.plugin.money.dialogs.DialogTab;
import merlin.plugin.money.dialogs.NpcDialog;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.List;
import java.util.Map;

import static merlin.plugin.money.dialogs.DialogText.durabilityBar;
import static merlin.plugin.money.dialogs.DialogText.itemName;
import static merlin.plugin.money.dialogs.DialogText.join;
import static merlin.plugin.money.dialogs.DialogText.sprite;
import static merlin.plugin.money.dialogs.DialogText.text;
import static merlin.plugin.money.views.SmithShop.getDamage;
import static merlin.plugin.money.views.SmithShop.getDamagedSlots;
import static merlin.plugin.money.views.SmithShop.getFullRepairCosts;

/**
 * The smith's shop: a tab to repair tools, weapons and armor and a tab to buy new ones.
 * While the dialog is open the player can't reach their inventory, so the items to repair are listed as tiles.
 */
public class SmithView extends NpcDialog<SmithView.Session> {
    private static final DialogTab REPAIR = new DialogTab("repair", "Repair");
    private static final DialogTab BUY = new DialogTab("buy", "Buy");
    private static final int BUY_COLUMNS = 2;
    /** The repair tab shows the items as small tiles: icon and durability bar, four in a row. */
    private static final int REPAIR_COLUMNS = 4;
    private static final int REPAIR_BUTTON_WIDTH = 100;
    private static final int[] STEP_PERCENTS = {25, 50, 100};
    private static final int NO_SELECTION = -1;

    static final class Session extends NpcDialog.Session {
        /** Slot in the player's inventory of the item chosen in the repair tab. */
        private int selectedSlot = NO_SELECTION;
        /** Index in {@link SmithCatalog#TIER_NAMES} of the material chosen in the buy tab. */
        private int tier;
        /** Index in {@link SmithCatalog#TYPE_NAMES} of the item chosen in the buy tab. */
        private int selectedType = NO_SELECTION;

        private Session(final Player player, final Location npc) {
            super(player, npc);
        }
    }

    private final SmithShop shop;

    public SmithView(final Money plugin) {
        super(plugin, "smith", "Smith", List.of(REPAIR, BUY));
        this.shop = new SmithShop(plugin);
    }

    @Override
    protected Session createSession(final Player player, final Location npc) {
        return new Session(player, npc);
    }

    @Override
    protected void render(final Session session, final DialogPage page) {
        page.line(walletLine(session));

        if (session.isTab(REPAIR)) {
            renderRepairTab(session, page);
        } else {
            renderBuyTab(session, page);
        }
    }

    private void renderRepairTab(final Session session, final DialogPage page) {
        final Player player = session.getPlayer();
        final PlayerInventory inventory = player.getInventory();
        final List<Integer> damagedSlots = getDamagedSlots(inventory);
        final double wallet = shop.getWallet(player);

        if (damagedSlots.isEmpty()) {
            session.selectedSlot = NO_SELECTION;
            page.line(ChatColor.GRAY + "None of your items is damaged.");
            return;
        }

        // An item that was repaired completely or moved away gives way to the first damaged one.
        if (!damagedSlots.contains(session.selectedSlot)) {
            session.selectedSlot = damagedSlots.get(0);
        }

        page.line(ChatColor.GRAY + "Choose an item, then how much to repair.");
        page.columns(REPAIR_COLUMNS).buttonWidth(REPAIR_BUTTON_WIDTH);

        final int selectedSlot = session.selectedSlot;
        final ItemStack selected = inventory.getItem(selectedSlot);
        final int selectedDamage = getDamage(selected);
        final int selectedMaxDurability = selected.getType().getMaxDurability();

        page.item(selected, join(itemName(selected, ChatColor.WHITE),
                text("\nDurability: " + (selectedMaxDurability - selectedDamage) + " / " + selectedMaxDurability, ChatColor.GRAY),
                text("\nFull repair: ", ChatColor.GRAY),
                price(session, SmithPricing.repairCost(selected.getType(), selectedDamage), wallet)));

        // First one row with the repair buttons for the chosen item, right below it; four buttons fill the row.
        for (int percent : STEP_PERCENTS) {
            final double share = percent / 100.0;
            final int points = SmithPricing.pointsToRepair(selectedDamage, selectedMaxDurability, share);
            final double costs = SmithPricing.repairCost(selected.getType(), points);
            final String name = percent == 100 ? "Full" : "+" + percent + "%";

            page.button(join(text(name + " · ", ChatColor.GREEN), price(session, costs, wallet)),
                    text("+" + points + " durability", ChatColor.GRAY),
                    () -> report(session, shop.repair(player, selectedSlot, share), Sound.BLOCK_ANVIL_USE));
        }

        page.button(join(text("All · ", ChatColor.GREEN), price(session, getFullRepairCosts(inventory, damagedSlots), wallet)),
                text("Repair all " + damagedSlots.size() + " damaged items completely", ChatColor.GRAY),
                () -> report(session, shop.repairAll(player), Sound.BLOCK_ANVIL_USE));

        // Then one tile per item: its icon and durability bar; the name and numbers are in the tooltip.
        // The chosen item is shown large above, and its tile is framed in yellow.
        for (int slot : damagedSlots) {
            final ItemStack item = inventory.getItem(slot);
            final int maxDurability = item.getType().getMaxDurability();
            final int damage = getDamage(item);
            final boolean isSelected = slot == selectedSlot;
            final BaseComponent label = join(text(isSelected ? "[ " : "", ChatColor.YELLOW), sprite(item.getType()),
                    text(" ", ChatColor.WHITE), durabilityBar(maxDurability - damage, maxDurability),
                    text(isSelected ? " ]" : "", ChatColor.YELLOW));
            final BaseComponent tooltip = join(itemName(item, ChatColor.WHITE),
                    text("\nDurability: " + (maxDurability - damage) + " / " + maxDurability, ChatColor.GRAY),
                    text("\nClick: select", ChatColor.YELLOW));

            page.button(label, tooltip, () -> session.selectedSlot = slot);
        }
    }

    private void renderBuyTab(final Session session, final DialogPage page) {
        final Player player = session.getPlayer();
        final double wallet = shop.getWallet(player);

        page.columns(BUY_COLUMNS);

        // Unlike the tabs, the chosen material is marked by its color alone.
        for (int tier = 0; tier < SmithCatalog.TIER_NAMES.length; tier++) {
            final int chosenTier = tier;
            page.button(join(sprite(SmithCatalog.TIER_ICONS[tier]),
                            text(" " + SmithCatalog.TIER_NAMES[tier], tier == session.tier ? ChatColor.YELLOW : ChatColor.WHITE)),
                    null, () -> session.tier = chosenTier);
        }

        final Map<Material, Double> offers = plugin.getSmithConfiguration().getOffers();

        // After a change of material the same type stays chosen if the smith sells it, else the first item he sells.
        if (selectedOffer(session) == null) {
            session.selectedType = NO_SELECTION;

            for (int type = 0; type < SmithCatalog.TYPE_NAMES.length && session.selectedType == NO_SELECTION; type++) {
                if (offers.containsKey(SmithCatalog.itemAt(session.tier, type))) {
                    session.selectedType = type;
                }
            }
        }

        if (session.selectedType == NO_SELECTION) {
            page.line(ChatColor.GRAY + "The smith sells nothing of this material.");
            return;
        }

        page.line(ChatColor.GRAY + "Choose a material and an item.");

        for (int type = 0; type < SmithCatalog.TYPE_NAMES.length; type++) {
            final Material material = SmithCatalog.itemAt(session.tier, type);
            final Double price = offers.get(material);
            if (price == null) continue;

            final int chosenType = type;

            // The icon and the chosen material already say what the item is made of, so the label names only its type.
            page.button(join(sprite(material),
                            text(" " + SmithCatalog.TYPE_NAMES[type], type == session.selectedType ? ChatColor.YELLOW : ChatColor.WHITE),
                            text(" · ", ChatColor.GRAY), price(session, price, wallet)),
                    join(itemName(new ItemStack(material), ChatColor.WHITE), text("\nClick: select", ChatColor.YELLOW)),
                    () -> session.selectedType = chosenType);
        }

        final Material selected = selectedOffer(session);
        final double price = offers.get(selected);
        final ItemStack item = new ItemStack(selected);

        page.item(item, join(itemName(item, ChatColor.WHITE), text("\nPrice: ", ChatColor.GRAY), price(session, price, wallet)));
        page.button(join(text("Buy · ", ChatColor.GREEN), price(session, price, wallet)), text("Buy one piece", ChatColor.GRAY),
                () -> report(session, shop.buy(player, selected), Sound.ENTITY_EXPERIENCE_ORB_PICKUP));
    }

    /**
     * @return the item chosen in the buy tab, or null if the smith doesn't sell it
     */
    private Material selectedOffer(final Session session) {
        if (session.selectedType == NO_SELECTION) return null;

        final Material material = SmithCatalog.itemAt(session.tier, session.selectedType);
        return plugin.getSmithConfiguration().getOffers().containsKey(material) ? material : null;
    }
}
