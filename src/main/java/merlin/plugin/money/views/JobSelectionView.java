package merlin.plugin.money.views;

import merlin.plugin.money.Money;
import merlin.plugin.money.dialogs.DialogPage;
import merlin.plugin.money.dialogs.NpcDialog;
import merlin.plugin.money.player.PlayerData;
import merlin.plugin.money.player.Profession;
import merlin.plugin.money.player.ProfessionService;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

import static merlin.plugin.money.dialogs.DialogText.join;
import static merlin.plugin.money.dialogs.DialogText.sprite;
import static merlin.plugin.money.dialogs.DialogText.text;

/**
 * Where players choose their profession. A click chooses one to look at; its button then applies it for a fee.
 */
public class JobSelectionView extends NpcDialog<JobSelectionView.Session> {
    static final class Session extends NpcDialog.Session {
        private Profession selected;

        private Session(final Player player, final Location npc, final Profession selected) {
            super(player, npc);
            this.selected = selected;
        }
    }

    private final ProfessionService professions;

    public JobSelectionView(final Money plugin) {
        super(plugin, "profession", "Profession", List.of());
        this.professions = new ProfessionService(plugin);
    }

    @Override
    protected Session createSession(final Player player, final Location npc) {
        final Profession current = plugin.getPlayerData(player).getProfession();
        return new Session(player, npc, current != Profession.NONE ? current : Profession.choosable().get(0));
    }

    @Override
    protected void render(final Session session, final DialogPage page) {
        final Player player = session.getPlayer();
        final PlayerData playerData = plugin.getPlayerData(player);
        final Profession current = playerData.getProfession();
        final double wallet = playerData.getCoinsInWallet();
        final double cost = playerData.getProfessionChangeCost(plugin.getMoneyConfiguration());
        final List<Profession> choosable = Profession.choosable();

        page.line(walletLine(session));
        page.line(ChatColor.GRAY + "Your profession: " + ChatColor.DARK_AQUA + (current == Profession.NONE ? "none" : current.getDisplayName()));
        page.columns(choosable.size());

        // Like in the smith's shop, the chosen profession is marked by its color alone.
        for (Profession profession : choosable) {
            final ChatColor color = profession == session.selected ? ChatColor.YELLOW : ChatColor.WHITE;
            page.button(join(sprite(profession.getIcon()), text(" " + profession.getDisplayName(), color)),
                    text(profession.getDescription(), ChatColor.GRAY), () -> session.selected = profession);
        }

        final Profession selected = session.selected;
        page.item(new ItemStack(selected.getIcon()), join(text(selected.getDisplayName(), ChatColor.WHITE),
                text("\n" + selected.getDescription(), ChatColor.GRAY),
                text(selected == current ? "\nThis is your profession." : "", ChatColor.GREEN)));

        if (selected != current) {
            page.button(join(text("Choose " + selected.getDisplayName() + " · ", ChatColor.GREEN), price(session, cost, wallet)),
                    text(current == Profession.NONE ? "Fee for your first profession" : "Fee for changing your profession", ChatColor.GRAY),
                    () -> report(session, professions.choose(player, selected), Sound.ENTITY_PLAYER_LEVELUP));
        }
    }
}
