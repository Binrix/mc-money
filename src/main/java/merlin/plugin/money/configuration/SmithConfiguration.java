package merlin.plugin.money.configuration;

import merlin.plugin.money.Money;
import merlin.plugin.money.views.SmithLayout;
import merlin.plugin.money.views.SmithPricing;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * What the smith sells, read from the section 'smith.offers' of config.yml: item name and price in coins.
 */
public class SmithConfiguration {
    public static final String OFFERS_SECTION = "smith.offers";

    private final Map<Material, Double> offers;

    private SmithConfiguration(final Map<Material, Double> offers) {
        this.offers = Collections.unmodifiableMap(offers);
    }

    public Map<Material, Double> getOffers() {
        return offers;
    }

    /**
     * Iron, gold and diamond gear at its default price. Netherite gear is sold only if config.yml lists it.
     */
    public static SmithConfiguration defaults() {
        final Map<Material, Double> offers = new EnumMap<>(Material.class);

        for (Material material : SmithLayout.shopGrid()) {
            if (!material.name().startsWith("NETHERITE_")) {
                offers.put(material, SmithPricing.defaultPrice(material));
            }
        }

        return new SmithConfiguration(offers);
    }

    /**
     * Missing section: the defaults are used. Unknown items and invalid prices are logged and skipped.
     */
    public static SmithConfiguration load(final ConfigurationSection root, final Logger logger) {
        final ConfigurationSection section = root.getConfigurationSection(OFFERS_SECTION);

        if (section == null) {
            logger.info("config.yml has no section '" + OFFERS_SECTION + "', so the smith sells iron, gold and diamond gear at default prices.");
            return defaults();
        }

        final Map<Material, Double> offers = new EnumMap<>(Material.class);

        for (String name : section.getKeys(false)) {
            final Material material = Material.matchMaterial(name);
            final Object value = section.get(name);

            if (material == null || SmithLayout.offerSlot(material) < 0) {
                logger.warning("Skipped '" + name + "' in " + OFFERS_SECTION + ": the smith sells only swords, pickaxes, axes, shovels and armor of iron, gold, diamond or netherite.");
                continue;
            }

            if (!(value instanceof Number) || !Money.isValidCoinValue(((Number) value).doubleValue())) {
                logger.warning("Skipped '" + name + "' in " + OFFERS_SECTION + ": the price '" + value + "' is not a number of 0 or more.");
                continue;
            }

            offers.put(material, ((Number) value).doubleValue());
        }

        logger.info("Loaded " + offers.size() + " smith offers.");
        return new SmithConfiguration(offers);
    }
}
