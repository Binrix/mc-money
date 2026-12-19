package merlin.plugin.money.dialogs;

import merlin.plugin.money.Helpers;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ObjectComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.md_5.bungee.api.chat.objects.SpriteObject;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.awt.Color;
import java.util.Locale;

/**
 * Pieces of text for dialogs: colored text, item pictures and names, durability bars and coin amounts.
 */
public final class DialogText {
    /** Atlas with the item textures for sprites in text; it exists since Minecraft 1.21.11. */
    private static final String ITEM_ATLAS = "minecraft:items";
    private static final int BAR_SEGMENTS = 10;
    /** The coin texture of the plugin's resource pack, src/main/resourcepack/assets/minecraft/textures/item/money_coin.png. */
    private static final String COIN_SPRITE = "item/money_coin";

    private DialogText() {
    }

    public static BaseComponent text(final String content, final ChatColor color) {
        final TextComponent component = new TextComponent(content);
        component.setColor(color);
        return component;
    }

    /**
     * @param text text with legacy color codes, such as ChatColor.GOLD + "Wallet"
     */
    public static BaseComponent legacy(final String text) {
        return TextComponent.fromLegacy(text);
    }

    public static BaseComponent join(final BaseComponent... parts) {
        final TextComponent joined = new TextComponent("");

        for (BaseComponent part : parts) {
            joined.addExtra(part);
        }

        return joined;
    }

    /**
     * @param icon the coin icon, which stands for the word "Coins"
     * @return the amount followed by the coin icon
     */
    public static BaseComponent coins(final double amount, final ChatColor color, final BaseComponent icon) {
        return join(text(Helpers.formatCoins(amount) + " ", color), icon);
    }

    /**
     * @return the item's texture as a small picture in the text, as large as a letter
     */
    public static BaseComponent sprite(final Material material) {
        return new ObjectComponent(new SpriteObject(ITEM_ATLAS, "item/" + material.name().toLowerCase(Locale.ROOT)));
    }

    /**
     * @param hasPack whether the player loaded the plugin's resource pack, which has the coin texture
     * @return the coin from the resource pack as a small picture in the text, or a gold nugget without the pack
     */
    public static BaseComponent coinIcon(final boolean hasPack) {
        return hasPack ? new ObjectComponent(new SpriteObject(ITEM_ATLAS, COIN_SPRITE)) : sprite(Material.GOLD_NUGGET);
    }

    /**
     * @return the name the item was given, or its name in the player's language
     */
    public static BaseComponent itemName(final ItemStack item, final ChatColor color) {
        final ItemMeta meta = item.getItemMeta();
        final BaseComponent name = meta != null && meta.hasDisplayName()
                ? TextComponent.fromLegacy(meta.getDisplayName())
                : new TranslatableComponent(item.getType().getItemTranslationKey());

        name.setColor(color);
        return name;
    }

    /**
     * @return a bar of {@value #BAR_SEGMENTS} segments, colored like the durability bar of items: from green to red
     */
    public static BaseComponent durabilityBar(final int durability, final int maxDurability) {
        final float share = Math.max(0, Math.min(1, durability / (float) maxDurability));
        final int filled = durability > 0 ? Math.max(1, Math.round(share * BAR_SEGMENTS)) : 0;
        final BaseComponent full = text("|".repeat(filled), ChatColor.of(Color.getHSBColor(share / 3f, 1f, 1f)));
        final BaseComponent empty = text("|".repeat(BAR_SEGMENTS - filled), ChatColor.DARK_GRAY);

        return join(full, empty);
    }
}
