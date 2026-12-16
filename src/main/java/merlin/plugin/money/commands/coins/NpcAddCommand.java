package merlin.plugin.money.commands.coins;

import merlin.plugin.money.Money;
import merlin.plugin.money.commands.Permissions;
import merlin.plugin.money.commands.PlayerSubCommand;
import merlin.plugin.money.npcs.NPCType;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class NpcAddCommand extends PlayerSubCommand {
    private final Money plugin;

    public NpcAddCommand(final Money plugin) {
        super("add", Permissions.NPC_ADD, "/coins npc add <type> <name>", "Creates an NPC where you stand.");
        this.plugin = plugin;
    }

    @Override
    protected void execute(final Player player, final String[] args) {
        if (args.length < 2) {
            sendUsage(player);
            return;
        }

        final NPCType type = parseType(args[0]);

        if (type == null) {
            player.sendMessage(ChatColor.RED + "The NPC type doesn't exist.");
            return;
        }

        final Location location = player.getLocation();
        final World world = location.getWorld();

        if (world == null) return;

        createNPC(world, args[1], type, location);
    }

    @Override
    public List<String> tabComplete(final CommandSender sender, final String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }

        final List<String> types = new ArrayList<>();

        for (NPCType type : NPCType.values()) {
            types.add(type.name().toLowerCase(Locale.ROOT));
        }

        return types;
    }

    private static NPCType parseType(final String name) {
        try {
            return NPCType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private void createNPC(final World world, final String name, final NPCType type, final Location location) {
        Villager npc = (Villager) world.spawnEntity(location, EntityType.VILLAGER);
        npc.setVillagerType(Villager.Type.JUNGLE);
        npc.setCustomName(name);
        npc.setProfession(Villager.Profession.NONE);
        npc.setCustomNameVisible(true);
        npc.setAI(false);
        npc.setSilent(true);
        npc.setInvulnerable(true);
        npc.setCollidable(false);
        npc.setGravity(false);
        npc.setVillagerLevel(1);

        NamespacedKey key = new NamespacedKey(plugin, "is_npc");
        npc.getPersistentDataContainer().set(key, PersistentDataType.STRING, type.name());
    }
}
