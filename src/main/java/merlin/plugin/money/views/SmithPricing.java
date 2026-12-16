package merlin.plugin.money.views;

import org.bukkit.Material;

/**
 * Prices of the smith. Repairing keeps the formula of earlier versions, but charges only the points it restores.
 */
public final class SmithPricing {
    /** A new item costs this much more than repairing it completely, so that repairing pays off. */
    public static final double DEFAULT_PRICE_FACTOR = 1.25;

    private SmithPricing() {
    }

    /**
     * Each point of durability costs 1 coin plus 1 coin per 1000 points of maximum durability.
     */
    public static double repairCost(final Material material, final int points) {
        return (1 + material.getMaxDurability() / 1000.0) * points;
    }

    /**
     * @param share share of the maximum durability to restore; 1 repairs everything
     * @return the points to restore, at most the damage
     */
    static int pointsToRepair(final int damage, final int maxDurability, final double share) {
        if (share >= 1) {
            return damage;
        }

        return Math.min(damage, (int) Math.ceil(maxDurability * share));
    }

    /**
     * Price of a new item when config.yml names none: a full repair times {@link #DEFAULT_PRICE_FACTOR}, rounded to 10 coins.
     */
    public static double defaultPrice(final Material material) {
        return Math.round(repairCost(material, material.getMaxDurability()) * DEFAULT_PRICE_FACTOR / 10) * 10.0;
    }
}
