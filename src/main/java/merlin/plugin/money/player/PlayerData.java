package merlin.plugin.money.player;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.SetMethodReturn;
import merlin.plugin.money.SetResult;
import merlin.plugin.money.configuration.MoneyConfiguration;
import org.bukkit.ChatColor;
import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.util.HashMap;
import java.util.Map;

public class PlayerData implements ConfigurationSerializable, IPlayerData {
    private Float coinsInWallet;
    private Float coinsInAccount;
    private Profession profession;

    public PlayerData(final Float coinsInWallet, final Float coinsInAccount, final Profession profession) {
        this.coinsInWallet = coinsInWallet;
        this.coinsInAccount = coinsInAccount;
        this.profession = profession;
    }

    public PlayerData() {
        this(0f, 0f, Profession.NONE);
    }

    public Profession getProfession() {
        return profession;
    }

    public boolean removeCoins(final Float coinsToRemove) {
        if(coinsInWallet < coinsToRemove) {
            return false;
        }

        coinsInWallet -= coinsToRemove;
        return true;
    }

    public void addCoins(final Float coinsToAdd) {
        coinsInWallet += coinsToAdd;
    }

    public void loseCoinsInWallet() {
        coinsInWallet = 0f;
    }

    public float getProfessionChangeCost(final MoneyConfiguration configuration) {
        return profession == Profession.NONE ? configuration.costsForApplyingFirstTime : configuration.costsForChangingJob;
    }

    public SetMethodReturn setProfession(final Profession newProfession, final MoneyConfiguration configuration) {
        if(newProfession == null || newProfession == Profession.NONE) {
            return new SetMethodReturn(ChatColor.DARK_RED + "This profession cannot be chosen.", SetResult.FAILURE);
        }

        if(profession == newProfession) {
            return new SetMethodReturn(ChatColor.GRAY + "You already have the profession " + ChatColor.DARK_AQUA + newProfession + ChatColor.GRAY + ".", SetResult.FAILURE);
        }

        final float cost = getProfessionChangeCost(configuration);

        if(!removeCoins(cost)) {
            return new SetMethodReturn(ChatColor.DARK_RED + "You need " + Helpers.formatCoins(cost) + " Coins in your wallet to change your profession to " + newProfession + ".", SetResult.FAILURE);
        }

        final Profession oldProfession = profession;
        profession = newProfession;

        return new SetMethodReturn("You updated your profession from " + ChatColor.DARK_AQUA + oldProfession + ChatColor.WHITE + " to " + ChatColor.DARK_AQUA + newProfession + ChatColor.WHITE + " for " + ChatColor.GOLD + Helpers.formatCoins(cost) + " Coins" + ChatColor.WHITE + ".", SetResult.SUCCESS);
    }

    public boolean depositCoins(final Float coinsToDeposit) {
        if(coinsToDeposit > coinsInWallet) {
            coinsInAccount += coinsInWallet;
            coinsInWallet = 0f;
        } else {
            coinsInAccount += coinsToDeposit;
            coinsInWallet -= coinsToDeposit;
        }

        return true;
    }

    public boolean withdraw(final Float coinsToWithdraw) {
        if(coinsToWithdraw > coinsInAccount) {
            coinsInWallet += coinsInAccount;
            coinsInAccount = 0f;
        } else {
            coinsInWallet += coinsToWithdraw;
            coinsInAccount -= coinsToWithdraw;
        }

        return true;
    }

    public Float getCoinsInWallet() {
        return coinsInWallet;
    }

    public Float getCoinsInAccount() {
        return coinsInAccount;
    }

    public boolean hasProfession(final Profession profession) {
        return this.profession == profession;
    }

    @Override
    public Map<String, Object> serialize() {
        Map<String, Object> data = new HashMap<>();
        data.put("wallet", coinsInWallet);
        data.put("account", coinsInAccount);
        data.put("profession", profession.name());
        return data;
    }

    /**
     * Also reads the keys coinsWallet and coinsAccount, which versions before players.yml used.
     * @throws IllegalArgumentException If a value is missing or invalid.
     */
    public static PlayerData deserialize(Map<String, Object> map) {
        final float coinsInWallet = readCoins(map, "wallet", "coinsWallet");
        final float coinsInAccount = readCoins(map, "account", "coinsAccount");
        final Object profession = map.get("profession");

        if (!(profession instanceof String)) {
            throw new IllegalArgumentException("'profession' is missing");
        }

        try {
            return new PlayerData(coinsInWallet, coinsInAccount, Profession.valueOf((String) profession));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("'profession' has the unknown value '" + profession + "'");
        }
    }

    private static float readCoins(final Map<String, Object> map, final String key, final String oldKey) {
        final Object value = map.containsKey(key) ? map.get(key) : map.get(oldKey);

        if (!(value instanceof Number) || !Float.isFinite(((Number) value).floatValue())) {
            throw new IllegalArgumentException("'" + key + "' is missing or not a number");
        }

        return ((Number) value).floatValue();
    }
}
