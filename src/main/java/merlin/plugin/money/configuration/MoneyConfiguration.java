package merlin.plugin.money.configuration;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public class MoneyConfiguration implements ConfigurationSerializable {
    public static final String SECTION = "config";

    /** Share of the coins a player gets for work outside of their profession, from 0 to 1. */
    public final double wrongJobPenalty;
    public final double costsForChangingJob;
    public final double costsForApplyingFirstTime;
    public final double baseEfficiency;

    public MoneyConfiguration(final double wrongJobPenalty, final double costsForChangingJob, final double costsForApplyingFirstTime, final double baseEfficiency) {
        this.wrongJobPenalty = wrongJobPenalty;
        this.costsForChangingJob = costsForChangingJob;
        this.costsForApplyingFirstTime = costsForApplyingFirstTime;
        this.baseEfficiency = baseEfficiency;
    }

    public MoneyConfiguration() {
        this(0.6, 10_000, 500, 1);
    }

    /**
     * Reads the section 'config', written as plain values or, as in earlier versions, with Bukkit's type marker.
     * Missing values use the defaults; invalid ones are logged and use the defaults too.
     */
    public static MoneyConfiguration load(final ConfigurationSection root, final Logger logger) {
        final Object value = root.get(SECTION);
        final Map<String, Object> values;

        if (value instanceof MoneyConfiguration) {
            values = ((MoneyConfiguration) value).serialize();
        } else if (value instanceof ConfigurationSection) {
            values = ((ConfigurationSection) value).getValues(false);
        } else {
            if (value != null) {
                logger.warning("The section '" + SECTION + "' in config.yml could not be read, so the default values are used.");
            }
            values = Collections.emptyMap();
        }

        return fromValues(values, logger);
    }

    private static MoneyConfiguration fromValues(final Map<String, ?> values, final Logger logger) {
        final MoneyConfiguration defaults = new MoneyConfiguration();

        return new MoneyConfiguration(
                read(values, "wrongJobPenalty", defaults.wrongJobPenalty, 1, logger),
                read(values, "costsForChangingJob", defaults.costsForChangingJob, Double.MAX_VALUE, logger),
                read(values, "costsForApplyingFirstTime", defaults.costsForApplyingFirstTime, Double.MAX_VALUE, logger),
                read(values, "baseEfficiency", defaults.baseEfficiency, Double.MAX_VALUE, logger));
    }

    private static double read(final Map<String, ?> values, final String key, final double defaultValue, final double max, final Logger logger) {
        final Object value = values.get(key);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Number) {
            final double number = ((Number) value).doubleValue();

            if (Double.isFinite(number) && number >= 0 && number <= max) {
                return number;
            }
        }

        if (logger != null) {
            logger.warning("Invalid value '" + value + "' for " + SECTION + "." + key + " in config.yml, so " + defaultValue + " is used.");
        }

        return defaultValue;
    }

    @Override
    public Map<String, Object> serialize() {
        Map<String, Object> data = new HashMap<>();
        data.put("wrongJobPenalty", wrongJobPenalty);
        data.put("costsForChangingJob", costsForChangingJob);
        data.put("costsForApplyingFirstTime", costsForApplyingFirstTime);
        data.put("baseEfficiency", baseEfficiency);
        return data;
    }

    /**
     * Used by Bukkit for config files of earlier versions; never throws, so that such a file still loads.
     */
    public static MoneyConfiguration deserialize(Map<String, Object> map) {
        return fromValues(map, null);
    }
}
