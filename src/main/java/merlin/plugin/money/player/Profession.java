package merlin.plugin.money.player;

import org.bukkit.Material;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum Profession {
    MINER(Material.NETHERITE_PICKAXE, "Earn money by mining ores."),
    FARMER(Material.NETHERITE_HOE, "Earn money by harvesting."),
    HUNTER(Material.NETHERITE_SWORD, "Earn money by hunting mobs."),
    /** No profession yet; it can't be chosen. */
    NONE(Material.BARRIER, "");

    private final Material icon;
    private final String description;

    Profession(final Material icon, final String description) {
        this.icon = icon;
        this.description = description;
    }

    /**
     * @return the professions players can choose, in the order of this enum
     */
    public static List<Profession> choosable() {
        return Arrays.stream(values()).filter(profession -> profession != NONE).toList();
    }

    /**
     * @return the tool that stands for the profession
     */
    public Material getIcon() {
        return icon;
    }

    /**
     * @return what players earn money with in this profession
     */
    public String getDescription() {
        return description;
    }

    /**
     * @return the name as players read it, such as Miner
     */
    public String getDisplayName() {
        final String lower = name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
