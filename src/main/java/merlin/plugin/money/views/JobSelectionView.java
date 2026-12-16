package merlin.plugin.money.views;

import merlin.plugin.money.Helpers;
import merlin.plugin.money.Money;
import merlin.plugin.money.SetMethodReturn;
import merlin.plugin.money.SetResult;
import merlin.plugin.money.configuration.MoneyConfiguration;
import merlin.plugin.money.player.PlayerData;
import merlin.plugin.money.player.Profession;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class JobSelectionView implements Listener {
    private final Inventory inventory;
    private final Money money;

    public JobSelectionView(final Money money) {
        inventory = Bukkit.createInventory(null, 9, "Profession");
        this.money = money;
    }

    public void initializeItems() {
        final MoneyConfiguration configuration = money.getMoneyConfiguration();
        inventory.setItem(0, createItem(Material.OAK_SIGN, "INFO", "If you don't have a profession the fee will be " + Helpers.formatCoins(configuration.costsForApplyingFirstTime) + " Coins.", "Otherwise you have to pay " + Helpers.formatCoins(configuration.costsForChangingJob) + " Coins to change your profession."));
        inventory.setItem(1, createItem(Material.NETHERITE_PICKAXE, Profession.MINER.name(), "§aEarn money by farming ores."));
        inventory.setItem(2, createItem(Material.NETHERITE_HOE, Profession.FARMER.name(), "§aEarn money by harvesting."));
    }

    private ItemStack createItem(final Material material, final String name, final String... lore) {
        final ItemStack item = new ItemStack(material, 1);
        final ItemMeta meta = item.getItemMeta();

        if(meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }

        return item;
    }

    public void openJobSelectionView(final HumanEntity entity) {
        initializeItems();
        entity.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(final InventoryClickEvent clickEvent) {
        if(!clickEvent.getInventory().equals(inventory)) return;

        clickEvent.setCancelled(true);

        final ItemStack clickedItem = clickEvent.getCurrentItem();

        if(clickedItem == null || clickedItem.getType().isAir()) return;

        final Profession profession = getProfessionOfItem(clickedItem);

        if(profession == null) return;

        final Player player = (Player)clickEvent.getWhoClicked();

        changeProfession(player, profession);

        player.closeInventory();
    }

    private Profession getProfessionOfItem(final ItemStack item) {
        final ItemMeta meta = item.getItemMeta();

        if(meta == null) return null;

        for(Profession profession : Profession.values()) {
            if(profession != Profession.NONE && profession.name().equals(meta.getDisplayName())) {
                return profession;
            }
        }

        return null;
    }

    private void changeProfession(final Player player, final Profession profession) {
        final PlayerData playerData = money.getPlayerData(player);

        final SetMethodReturn result = playerData.setProfession(profession, money.getMoneyConfiguration());
        player.sendMessage(result.message);

        if(result.result != SetResult.SUCCESS) return;

        final ItemStack jobLabel = new ItemStack(Material.NAME_TAG, 1);
        final ItemMeta jobLabelMeta = jobLabel.getItemMeta();

        if(jobLabelMeta != null) {
            jobLabelMeta.setDisplayName("Your profession: " + profession);
            jobLabel.setItemMeta(jobLabelMeta);
        }

        player.getInventory().addItem(jobLabel);
    }

    @EventHandler
    public void onInventoryClick(final InventoryDragEvent dragEvent) {
        if(dragEvent.getInventory().equals(inventory)) {
            dragEvent.setCancelled(true);
        }
    }
}
