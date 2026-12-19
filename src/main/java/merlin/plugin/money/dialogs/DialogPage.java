package merlin.plugin.money.dialogs;

import com.google.gson.JsonElement;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEventCustom;
import net.md_5.bungee.api.dialog.action.ActionButton;
import net.md_5.bungee.api.dialog.action.CustomClickAction;
import net.md_5.bungee.api.dialog.body.DialogBody;
import net.md_5.bungee.api.dialog.input.DialogInput;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What an NPC dialog shows at the moment, filled anew for each drawing: lines of text, large items, input fields
 * and a grid of buttons.
 * <p>
 * A button or clickable text gets the code to run when it is clicked. Its click id only names it within this drawing,
 * so a click can only run what the player was shown, and needs no checks of what the client sent.
 */
public final class DialogPage {
    private static final int DEFAULT_COLUMNS = 2;

    private final String namespace;
    private final String pathPrefix;
    private final Map<String, Consumer<JsonElement>> actions = new HashMap<>();
    private final List<BaseComponent> lines = new ArrayList<>();
    private final List<DialogBody> items = new ArrayList<>();
    private final List<DialogInput> inputs = new ArrayList<>();
    private final List<ActionButton> buttons = new ArrayList<>();
    private int columns = DEFAULT_COLUMNS;
    private Integer buttonWidth;

    /**
     * @param namespace  the plugin's namespace of the click ids
     * @param pathPrefix starts the path of each click id of this drawing, such as "smith/7/"
     */
    DialogPage(final String namespace, final String pathPrefix) {
        this.namespace = namespace;
        this.pathPrefix = pathPrefix;
    }

    public DialogPage line(final BaseComponent line) {
        lines.add(line);
        return this;
    }

    /**
     * @param line text with legacy color codes, such as ChatColor.GOLD + "Wallet"
     */
    public DialogPage line(final String line) {
        return line(DialogText.legacy(line));
    }

    /**
     * Shows an item as in an inventory, with its durability bar and tooltip, and a text beside it, below the lines.
     */
    public DialogPage item(final ItemStack item, final BaseComponent description) {
        items.add(new ItemDialogBody(item, description));
        return this;
    }

    /**
     * Adds an input field below the text. Its value comes with every click, under the field's key,
     * to actions that take the input values.
     */
    public DialogPage input(final DialogInput input) {
        inputs.add(input);
        return this;
    }

    /**
     * @param columns how many buttons share a row; the default is {@value #DEFAULT_COLUMNS}
     */
    public DialogPage columns(final int columns) {
        this.columns = columns;
        return this;
    }

    /**
     * @param width width of the buttons added from now on, or null for Minecraft's default width
     */
    public DialogPage buttonWidth(final Integer width) {
        this.buttonWidth = width;
        return this;
    }

    /**
     * @param tooltip or null for none
     * @param action  runs on the server's main thread when the button is clicked; the dialog is drawn again afterwards
     */
    public DialogPage button(final BaseComponent label, final BaseComponent tooltip, final Runnable action) {
        return button(label, tooltip, inputValues -> action.run());
    }

    /**
     * @param tooltip or null for none
     * @param action  gets the values of the input fields, an object with one entry per field key, or null
     */
    public DialogPage button(final BaseComponent label, final BaseComponent tooltip, final Consumer<JsonElement> action) {
        buttons.add(new ActionButton(label, tooltip, buttonWidth, new CustomClickAction(register(action))));
        return this;
    }

    /**
     * Makes text clickable, for example to use it in a {@link #line}.
     *
     * @return the same text
     */
    public BaseComponent clickable(final BaseComponent text, final Runnable action) {
        text.setClickEvent(new ClickEventCustom(register(inputValues -> action.run()), ""));
        return text;
    }

    /**
     * @return the click id of the new action
     */
    private String register(final Consumer<JsonElement> action) {
        final String path = pathPrefix + actions.size();
        actions.put(path, action);
        return namespace + ":" + path;
    }

    /**
     * @return the actions of this drawing by the path of their click id
     */
    Map<String, Consumer<JsonElement>> getActions() {
        return actions;
    }

    List<BaseComponent> getLines() {
        return lines;
    }

    List<DialogBody> getItems() {
        return items;
    }

    List<DialogInput> getInputs() {
        return inputs;
    }

    List<ActionButton> getButtons() {
        return buttons;
    }

    int getColumns() {
        return columns;
    }
}
