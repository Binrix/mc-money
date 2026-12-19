package merlin.plugin.money.dialogs;

import com.google.gson.JsonElement;
import merlin.plugin.money.Money;
import merlin.plugin.money.SetMethodReturn;
import merlin.plugin.money.SetResult;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.dialog.Dialog;
import net.md_5.bungee.api.dialog.DialogBase;
import net.md_5.bungee.api.dialog.MultiActionDialog;
import net.md_5.bungee.api.dialog.NoticeDialog;
import net.md_5.bungee.api.dialog.action.ActionButton;
import net.md_5.bungee.api.dialog.action.CustomClickAction;
import net.md_5.bungee.api.dialog.body.DialogBody;
import net.md_5.bungee.api.dialog.body.PlainMessageBody;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCustomClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static merlin.plugin.money.dialogs.DialogText.join;
import static merlin.plugin.money.dialogs.DialogText.text;

/**
 * An NPC's window as a dialog (Minecraft 1.21.6 and later), with optional tabs. A subclass draws the content into a
 * {@link DialogPage}, with the code each button runs; this class does the rest:
 * one session per player, the tabs, the close button, and checking each click.
 * <p>
 * Each click goes to the server, which answers with the dialog drawn again. The click ids are
 * "money:&lt;dialog id&gt;/&lt;drawing&gt;/&lt;number&gt;": the dialog id keeps dialogs from receiving each other's
 * clicks, and the drawing makes a late click from an older drawing run nothing instead of another button.
 * Register the subclass as a listener and open it with {@link #open}.
 *
 * @param <S> what the dialog remembers per player, such as the selected item
 */
public abstract class NpcDialog<S extends NpcDialog.Session> implements Listener {
    /** A modified client can send clicks at any time, so they count only this close to the NPC. */
    private static final double MAX_DISTANCE = 8;
    private static final String CLOSE = "close";
    private static final int TAB_LINE_SPACES = 40;

    protected final Money plugin;
    private final String id;
    private final String title;
    private final List<DialogTab> tabs;
    private final Map<UUID, S> sessions = new HashMap<>();

    /**
     * @param id    tells this dialog's clicks apart from other dialogs', such as "smith": lowercase letters, digits and . _ -
     * @param title shown above the dialog
     * @param tabs  the tabs, the first one open at the start, or none
     */
    protected NpcDialog(final Money plugin, final String id, final String title, final List<DialogTab> tabs) {
        this.plugin = plugin;
        this.id = id;
        this.title = title;
        this.tabs = List.copyOf(tabs);
    }

    /**
     * What the dialog remembers for one player while it is open.
     */
    public static class Session {
        private final Player player;
        private final Location npc;
        private DialogTab tab;
        /** Counts the drawings, so that clicks from an older one are recognized. */
        private int drawing;
        /** What the buttons of the current drawing run, by the path of their click id. */
        private Map<String, Consumer<JsonElement>> actions = Map.of();

        protected Session(final Player player, final Location npc) {
            this.player = player;
            this.npc = npc.clone();
        }

        public Player getPlayer() {
            return player;
        }

        /**
         * @return the open tab, or null if the dialog has no tabs
         */
        public DialogTab getTab() {
            return tab;
        }

        public boolean isTab(final DialogTab tab) {
            return tab.equals(this.tab);
        }
    }

    protected abstract S createSession(Player player, Location npc);

    /**
     * Fills the page with what the dialog shows now, and with what its buttons do.
     * Called after opening and after each click.
     */
    protected abstract void render(S session, DialogPage page);

    /**
     * @param npc where the NPC stands; clicks count only near it
     */
    public void open(final Player player, final Location npc) {
        final S session = createSession(player, npc);
        // Private fields of Session can't be reached through the type variable S, but through Session itself.
        final Session base = session;
        base.tab = tabs.isEmpty() ? null : tabs.get(0);
        sessions.put(player.getUniqueId(), session);
        show(session);
    }

    @EventHandler
    public void onCustomClick(final PlayerCustomClickEvent clickEvent) {
        final NamespacedKey key = clickEvent.getId();
        final String prefix = id + "/";

        if (!key.getNamespace().equals(namespace()) || !key.getKey().startsWith(prefix)) return;

        final Player player = clickEvent.getPlayer();
        final String path = key.getKey();
        final JsonElement data = clickEvent.getData();

        if (clickEvent.isAsynchronous()) {
            Bukkit.getScheduler().runTask(plugin, () -> handle(player, path, data));
        } else {
            handle(player, path, data);
        }
    }

    @EventHandler
    public void onQuit(final PlayerQuitEvent quitEvent) {
        sessions.remove(quitEvent.getPlayer().getUniqueId());
    }

    private void handle(final Player player, final String path, final JsonElement data) {
        if (!player.isOnline()) return;

        final S session = sessions.get(player.getUniqueId());

        // Clicks in a dialog that is no longer known close it, so that it doesn't stay without reacting.
        if (session == null || path.equals(id + "/" + CLOSE)) {
            close(player);
            return;
        }

        final Session base = session;

        if (!isNear(player, base.npc)) {
            close(player);
            player.sendMessage(ChatColor.RED + "You are too far away from the " + title.toLowerCase(Locale.ROOT) + ".");
            return;
        }

        // Unknown ids, such as from an older drawing, run nothing; the dialog is just drawn again.
        final Consumer<JsonElement> action = base.actions.get(path);

        if (action != null) {
            action.accept(data);
        }

        if (sessions.get(player.getUniqueId()) == session) {
            show(session);
        }
    }

    /**
     * @return the coin icon, or a gold nugget if the player hasn't loaded the plugin's resource pack
     */
    protected BaseComponent coinIcon(final Session session) {
        return DialogText.coinIcon(plugin.getResourcePack().hasPack(session.getPlayer()));
    }

    /**
     * @return the amount followed by the coin icon
     */
    protected BaseComponent coins(final Session session, final double amount, final ChatColor color) {
        return DialogText.coins(amount, color, coinIcon(session));
    }

    /**
     * @return the price followed by the coin icon: in gold, or in red if the wallet doesn't cover it
     */
    protected BaseComponent price(final Session session, final double price, final double wallet) {
        return coins(session, price, price > wallet ? ChatColor.RED : ChatColor.GOLD);
    }

    /**
     * @return a line with the coins in the player's wallet
     */
    protected BaseComponent walletLine(final Session session) {
        final double wallet = plugin.getPlayerData(session.getPlayer()).getCoinsInWallet();
        return join(text("Wallet: ", ChatColor.GOLD), coins(session, wallet, ChatColor.GOLD));
    }

    /**
     * Tells the player the result of an action: its message, and a sound.
     *
     * @param successSound played on success; on failure the player hears a villager's "no"
     */
    protected void report(final Session session, final SetMethodReturn result, final Sound successSound) {
        final Player player = session.getPlayer();
        final boolean success = result.result == SetResult.SUCCESS;

        player.sendMessage(result.message);
        player.playSound(player.getLocation(), success ? successSound : Sound.ENTITY_VILLAGER_NO, 1f, 1f);
    }

    /**
     * Closes the dialog of a player, for example after an action that ends the conversation.
     */
    protected void close(final Player player) {
        sessions.remove(player.getUniqueId());
        player.clearDialog();
    }

    private void show(final S session) {
        final Session base = session;
        base.drawing++;

        final DialogPage page = new DialogPage(namespace(), id + "/" + base.drawing + "/");
        render(session, page);

        final Player player = session.getPlayer();
        final List<DialogBody> body = new ArrayList<>();
        body.add(new PlainMessageBody(header(session, page)));
        body.addAll(page.getItems());
        base.actions = page.getActions();

        try {
            player.showDialog(createDialog(page, body));
        } catch (RuntimeException exception) {
            // Items are shown with a body the Spigot API doesn't have; if the server rejects it, the dialog opens without.
            plugin.getLogger().warning("The " + id + " dialog couldn't show items, so it shows them only as text: " + exception.getMessage());
            player.showDialog(createDialog(page, body.subList(0, 1)));
        }
    }

    private Dialog createDialog(final DialogPage page, final List<DialogBody> body) {
        final DialogBase base = new DialogBase(new TextComponent(title))
                .body(body)
                .inputs(page.getInputs().isEmpty() ? null : page.getInputs())
                .canCloseWithEscape(true)
                .pause(false)
                // The dialog stays after a click until the server replaces it; WAIT_FOR_RESPONSE would show a
                // "Waiting for Server" screen instead, which clearing the dialog on "Close" doesn't remove.
                .afterAction(DialogBase.AfterAction.NONE);
        final ActionButton closeButton = new ActionButton(text("Close", ChatColor.WHITE),
                new CustomClickAction(new NamespacedKey(plugin, id + "/" + CLOSE).toString()));

        // A dialog with a grid of buttons needs at least one of them.
        if (page.getButtons().isEmpty()) {
            return new NoticeDialog(base, closeButton);
        }

        return new MultiActionDialog(base, page.getButtons(), page.getColumns(), closeButton);
    }

    /**
     * @return the tabs, if any, and the lines of the page
     */
    private BaseComponent header(final S session, final DialogPage page) {
        final List<BaseComponent> parts = new ArrayList<>();

        if (!tabs.isEmpty()) {
            parts.add(tabBar(session, page));
        }

        parts.addAll(page.getLines());

        final List<BaseComponent> separated = new ArrayList<>();

        for (BaseComponent part : parts) {
            if (!separated.isEmpty()) {
                separated.add(text("\n", ChatColor.WHITE));
            }

            separated.add(part);
        }

        return join(separated.toArray(new BaseComponent[0]));
    }

    /**
     * The tabs are clickable text above everything else, so that they don't take the first row of buttons:
     * a row has as many buttons as the dialog has columns. Struck-through spaces draw a line below them.
     */
    private BaseComponent tabBar(final S session, final DialogPage page) {
        final List<BaseComponent> parts = new ArrayList<>();

        for (DialogTab tab : tabs) {
            if (!parts.isEmpty()) {
                parts.add(text("      ", ChatColor.WHITE));
            }

            final Session base = session;
            parts.add(page.clickable(tabLabel(tab, session.isTab(tab)), () -> base.tab = tab));
        }

        final BaseComponent line = text(" ".repeat(TAB_LINE_SPACES), ChatColor.DARK_GRAY);
        line.setStrikethrough(true);
        parts.add(text("\n", ChatColor.WHITE));
        parts.add(line);

        return join(parts.toArray(new BaseComponent[0]));
    }

    /**
     * Both kinds of tab have the arrows, the inactive one in dark gray, so that tabs keep their width and place.
     */
    private static BaseComponent tabLabel(final DialogTab tab, final boolean active) {
        final ChatColor arrowColor = active ? ChatColor.YELLOW : ChatColor.DARK_GRAY;
        final BaseComponent label = join(text("▶ ", arrowColor), text(tab.name(), active ? ChatColor.YELLOW : ChatColor.GRAY),
                text(" ◀", arrowColor));

        label.setBold(true);
        return label;
    }

    private String namespace() {
        return new NamespacedKey(plugin, id).getNamespace();
    }

    private static boolean isNear(final Player player, final Location npc) {
        final Location location = player.getLocation();
        return location.getWorld() != null && location.getWorld().equals(npc.getWorld()) && location.distanceSquared(npc) <= MAX_DISTANCE * MAX_DISTANCE;
    }
}
