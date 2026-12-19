package merlin.plugin.money.views;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * What the smith can sell: a grid of materials (tiers) and item types, such as diamond × sword.
 * config.yml chooses which of these items he really sells and their prices.
 */
public final class SmithCatalog {
    private static final String[] TIERS = {"IRON", "GOLDEN", "DIAMOND", "NETHERITE"};
    static final String[] TIER_NAMES = {"Iron", "Gold", "Diamond", "Netherite"};
    static final Material[] TIER_ICONS = {Material.IRON_INGOT, Material.GOLD_INGOT, Material.DIAMOND, Material.NETHERITE_INGOT};
    private static final String[] TYPES = {"SWORD", "PICKAXE", "AXE", "SHOVEL", "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
    static final String[] TYPE_NAMES = {"Sword", "Pickaxe", "Axe", "Shovel", "Helmet", "Chestplate", "Leggings", "Boots"};

    private SmithCatalog() {
    }

    /**
     * @param tier index in {@link #TIER_NAMES}
     * @param type index in {@link #TYPE_NAMES}
     * @return the item of that material and type, or null if the indexes are out of range
     */
    static Material itemAt(final int tier, final int type) {
        if (tier < 0 || tier >= TIERS.length || type < 0 || type >= TYPES.length) {
            return null;
        }

        return Material.getMaterial(TIERS[tier] + "_" + TYPES[type]);
    }

    /**
     * @return whether the catalog has a place for the item
     */
    public static boolean contains(final Material material) {
        return items().contains(material);
    }

    /**
     * @return all items of the catalog, material by material
     */
    public static List<Material> items() {
        final List<Material> materials = new ArrayList<>();

        for (int tier = 0; tier < TIERS.length; tier++) {
            for (int type = 0; type < TYPES.length; type++) {
                materials.add(itemAt(tier, type));
            }
        }

        return materials;
    }
}
