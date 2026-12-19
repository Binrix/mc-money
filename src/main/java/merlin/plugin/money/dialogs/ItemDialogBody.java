package merlin.plugin.money.dialogs;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.dialog.body.DialogBody;
import net.md_5.bungee.api.dialog.body.PlainMessageBody;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Locale;

/**
 * A dialog body that shows an item as in an inventory, with its durability bar and tooltip, and a text beside it.
 * Minecraft has it ("minecraft:item"), but the Spigot API doesn't: Spigot writes bodies field by field as JSON,
 * so the fields here carry the names Minecraft expects. Only id, count, damage and the enchantment glint are passed on.
 */
public final class ItemDialogBody extends DialogBody {
    private static final int TEXT_WIDTH = 200;

    private final JsonObject item;
    private final PlainMessageBody description;
    @SerializedName("show_decorations")
    private final boolean showDecorations = true;
    @SerializedName("show_tooltip")
    private final boolean showTooltip = true;
    private final int width = 16;
    private final int height = 16;

    public ItemDialogBody(final ItemStack item, final BaseComponent description) {
        super("minecraft:item");
        this.item = toJson(item);
        this.description = new PlainMessageBody(description, TEXT_WIDTH);
    }

    private static JsonObject toJson(final ItemStack item) {
        final JsonObject json = new JsonObject();
        final JsonObject components = new JsonObject();
        final ItemMeta meta = item.getItemMeta();

        json.addProperty("id", "minecraft:" + item.getType().name().toLowerCase(Locale.ROOT));
        json.addProperty("count", item.getAmount());

        if (meta instanceof Damageable && ((Damageable) meta).getDamage() > 0) {
            components.addProperty("minecraft:damage", ((Damageable) meta).getDamage());
        }

        if (meta != null && (meta.hasEnchants() || meta.hasEnchantmentGlintOverride() && meta.getEnchantmentGlintOverride())) {
            components.addProperty("minecraft:enchantment_glint_override", true);
        }

        if (components.size() > 0) {
            json.add("components", components);
        }

        return json;
    }
}
