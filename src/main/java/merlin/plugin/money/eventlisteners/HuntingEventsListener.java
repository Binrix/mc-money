package merlin.plugin.money.eventlisteners;

import merlin.plugin.money.Money;
import merlin.plugin.money.configuration.MoneyConfiguration;
import merlin.plugin.money.player.PlayerData;
import merlin.plugin.money.player.Profession;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.Map;

public class HuntingEventsListener implements Listener {
    private final Money plugin;
    private final Map<EntityType, Double> entities;

    public HuntingEventsListener(Money plugin, Map<EntityType, Double> entities) {
        this.plugin = plugin;
        this.entities = entities;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        final LivingEntity entity = event.getEntity();
        final Double value = entities.get(entity.getType());

        // getKiller() also counts kills with a bow, a trident or other projectiles.
        final Player killer = entity.getKiller();

        if(value == null || killer == null) return;

        final PlayerData player = plugin.getPlayerData(killer);
        final MoneyConfiguration configuration = plugin.getMoneyConfiguration();

        player.addCoins(value * (player.hasProfession(Profession.HUNTER) ? configuration.baseEfficiency : configuration.wrongJobPenalty));
    }
}
