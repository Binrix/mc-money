package merlin.plugin.money.views;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * State of one open smith window. Each player gets an own window, because it shows the items of that player.
 * It also marks the window, so that the listener recognizes clicks in it.
 */
final class SmithSession implements InventoryHolder {
    enum Tab { REPAIR, BUY }

    static final int NO_SELECTION = -1;

    private final Player player;
    private final Inventory inventory;
    private Tab tab = Tab.REPAIR;
    /** Slot in the player's inventory: 0–35 for the inventory, 36–39 for the armor, 40 for the off hand. */
    private int selectedSlot = NO_SELECTION;

    SmithSession(final Player player, final String title) {
        this.player = player;
        this.inventory = Bukkit.createInventory(this, SmithLayout.SIZE, title);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    Player getPlayer() {
        return player;
    }

    Tab getTab() {
        return tab;
    }

    void setTab(final Tab tab) {
        this.tab = tab;
    }

    int getSelectedSlot() {
        return selectedSlot;
    }

    void select(final int slot) {
        selectedSlot = slot;
    }

    void clearSelection() {
        selectedSlot = NO_SELECTION;
    }
}
