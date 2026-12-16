package merlin.plugin.money.views;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Slot numbers of the smith window, a chest with six rows.
 * The player's own inventory below the window serves as the selection, so only the armor and the off hand,
 * which it doesn't show, are mirrored in the first column.
 */
public final class SmithLayout {
    public static final int SIZE = 54;

    static final int TAB_REPAIR = 0;
    static final int TAB_BUY = 1;
    static final int WALLET = 8;
    static final int SELECTED = 21;
    static final int ARROW = 23;
    static final int PREVIEW = 25;
    static final int INFO = 48;
    static final int REPAIR_ALL = 50;
    static final int CLOSE = 52;

    /** Repair tab, first column: helmet, chestplate, leggings, boots, off hand. */
    static final int[] EQUIPMENT_SLOTS = {9, 18, 27, 36, 45};
    /** The slots of the player's inventory that the first column mirrors, in the same order. */
    static final int[] EQUIPMENT_INVENTORY_SLOTS = {39, 38, 37, 36, 40};
    static final String[] EQUIPMENT_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots", "Off hand"};

    /** Repair tab: buttons that repair a share of the maximum durability, at most up to full. */
    static final int[] STEP_SLOTS = {39, 41, 43};
    static final double[] STEP_SHARES = {0.25, 0.5, 1};

    /** Buy tab: one row per material (rows 1–4) with its icon in column 0, one column per type (columns 1–8). */
    private static final String[] TIERS = {"IRON", "GOLDEN", "DIAMOND", "NETHERITE"};
    static final String[] TIER_NAMES = {"Iron", "Gold", "Diamond", "Netherite"};
    static final Material[] TIER_ICONS = {Material.IRON_INGOT, Material.GOLD_INGOT, Material.DIAMOND, Material.NETHERITE_INGOT};
    private static final String[] TYPES = {"SWORD", "PICKAXE", "AXE", "SHOVEL", "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};

    private SmithLayout() {
    }

    static int tierLabelSlot(final int tier) {
        return (tier + 1) * 9;
    }

    /**
     * @return the slot of the player's inventory that a slot of the first column mirrors, or -1
     */
    static int equipmentInventorySlot(final int slot) {
        for (int i = 0; i < EQUIPMENT_SLOTS.length; i++) {
            if (EQUIPMENT_SLOTS[i] == slot) {
                return EQUIPMENT_INVENTORY_SLOTS[i];
            }
        }

        return -1;
    }

    /**
     * @return the share of the maximum durability that a button repairs, or 0 if the slot holds no such button
     */
    static double stepShare(final int slot) {
        for (int i = 0; i < STEP_SLOTS.length; i++) {
            if (STEP_SLOTS[i] == slot) {
                return STEP_SHARES[i];
            }
        }

        return 0;
    }

    /**
     * @return the item of the buy tab's grid at that slot, or null
     */
    static Material offerAt(final int slot) {
        final int tier = slot / 9 - 1;
        final int type = slot % 9 - 1;

        if (tier < 0 || tier >= TIERS.length || type < 0 || type >= TYPES.length) {
            return null;
        }

        return Material.getMaterial(TIERS[tier] + "_" + TYPES[type]);
    }

    /**
     * @return the slot of an item in the buy tab's grid, or -1 if the grid has no place for it
     */
    public static int offerSlot(final Material material) {
        for (int slot = 0; slot < SIZE; slot++) {
            if (offerAt(slot) == material) {
                return slot;
            }
        }

        return -1;
    }

    /**
     * @return all items that have a place in the buy tab, row by row
     */
    public static List<Material> shopGrid() {
        final List<Material> materials = new ArrayList<>();

        for (int slot = 0; slot < SIZE; slot++) {
            final Material material = offerAt(slot);

            if (material != null) {
                materials.add(material);
            }
        }

        return materials;
    }
}
