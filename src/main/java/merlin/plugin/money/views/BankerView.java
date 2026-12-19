package merlin.plugin.money.views;

import com.google.gson.JsonElement;
import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.dialogs.DialogPage;
import merlin.plugin.money.dialogs.NpcDialog;
import merlin.plugin.money.player.PlayerData;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.dialog.input.TextInput;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static merlin.plugin.money.dialogs.DialogText.join;
import static merlin.plugin.money.dialogs.DialogText.sprite;
import static merlin.plugin.money.dialogs.DialogText.text;

/**
 * The banker: moves coins between the wallet, which is lost on death, and the account, which is safe.
 * The player enters an amount, or moves all coins at once.
 */
public class BankerView extends NpcDialog<BankerView.Session> {
    private static final String AMOUNT = "amount";
    private static final int AMOUNT_MAX_LENGTH = 12;

    static final class Session extends NpcDialog.Session {
        private Session(final Player player, final Location npc) {
            super(player, npc);
        }
    }

    public BankerView(final Money plugin) {
        super(plugin, "banker", "Banker", List.of());
    }

    @Override
    protected Session createSession(final Player player, final Location npc) {
        return new Session(player, npc);
    }

    @Override
    protected void render(final Session session, final DialogPage page) {
        final Player player = session.getPlayer();
        final PlayerData playerData = plugin.getPlayerData(player);
        final double wallet = playerData.getCoinsInWallet();
        final double account = playerData.getCoinsInAccount();

        page.line(walletLine(session));
        page.line(join(text("Account: ", ChatColor.AQUA), coins(session, account, ChatColor.AQUA)));
        page.line(ChatColor.GRAY + "Coins in your wallet are lost when you die.");
        page.input(new TextInput(AMOUNT, text("Amount", ChatColor.WHITE)).maxLength(AMOUNT_MAX_LENGTH));

        page.button(join(coinIcon(session), text(" Deposit", ChatColor.GREEN)),
                text("Move the amount from your wallet to your account", ChatColor.GRAY),
                inputValues -> move(player, readAmount(player, inputValues), playerData::depositCoins, "deposited", "Your wallet is empty."));
        page.button(join(sprite(Material.EMERALD), text(" Withdraw", ChatColor.GREEN)),
                text("Move the amount from your account to your wallet", ChatColor.GRAY),
                inputValues -> move(player, readAmount(player, inputValues), playerData::withdraw, "withdrew", "Your account is empty."));
        page.button(join(text("Deposit all · ", ChatColor.GOLD), coins(session, wallet, ChatColor.GOLD)),
                text("Move all coins of your wallet to your account", ChatColor.GRAY),
                () -> move(player, playerData.getCoinsInWallet(), playerData::depositCoins, "deposited", "Your wallet is empty."));
        page.button(join(text("Withdraw all · ", ChatColor.AQUA), coins(session, account, ChatColor.AQUA)),
                text("Move all coins of your account to your wallet", ChatColor.GRAY),
                () -> move(player, playerData.getCoinsInAccount(), playerData::withdraw, "withdrew", "Your account is empty."));
    }

    /**
     * @param amount   0 to move nothing, for example when no amount was entered
     * @param transfer moves at most what there is and returns what it moved
     */
    private static void move(final Player player, final double amount, final DoubleUnaryOperator transfer,
                             final String verb, final String nothingToMove) {
        if (amount <= 0) return;

        final double moved = transfer.applyAsDouble(amount);

        if (moved <= 0) {
            player.sendMessage(ChatColor.GRAY + nothingToMove);
            return;
        }

        player.sendMessage("You " + verb + " " + ChatColor.GOLD + Helpers.formatCoins(moved) + " Coins" + ChatColor.RESET + ".");
    }

    /**
     * @param inputValues the values of the dialog's input fields
     * @return the amount in the input field, or 0 if it holds none; then the player is told so
     */
    private static double readAmount(final Player player, final JsonElement inputValues) {
        final JsonElement value = inputValues != null && inputValues.isJsonObject() ? inputValues.getAsJsonObject().get(AMOUNT) : null;
        final double amount = value != null && value.isJsonPrimitive()
                ? Helpers.parseDoubleOrNaN(value.getAsString().trim().replace(',', '.'))
                : Double.NaN;

        if (!Double.isFinite(amount) || amount <= 0) {
            player.sendMessage(ChatColor.RED + "Enter an amount of more than 0 Coins.");
            return 0;
        }

        return amount;
    }
}
