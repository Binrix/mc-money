package merlin.plugin.money.commands;

import org.bukkit.permissions.Permission;
import org.bukkit.plugin.PluginDescriptionFile;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * All permissions the code checks. Each one must also be declared in plugin.yml,
 * which the plugin verifies on start.
 */
public final class Permissions {
    public static final String BALANCE = "money.commands.coins.balance";
    public static final String SCOREBOARD = "money.commands.coins.scoreboard";
    public static final String JOB = "money.commands.coins.job";
    public static final String BLOCKS = "money.commands.coins.blocks";
    public static final String BLOCKS_ADD = "money.commands.coins.blocks.add";
    public static final String ENTITY_ADD = "money.commands.coins.entity.add";
    public static final String RELOAD = "money.commands.coins.reload";
    public static final String NPC_ADD = "money.commands.npc.add";

    public static final List<String> ALL = List.of(BALANCE, SCOREBOARD, JOB, BLOCKS, BLOCKS_ADD, ENTITY_ADD, RELOAD, NPC_ADD);

    private Permissions() {
    }

    /**
     * @return The permissions of {@link #ALL} that plugin.yml does not declare.
     */
    public static List<String> findUndeclared(final PluginDescriptionFile description) {
        final Set<String> declared = description.getPermissions().stream()
                .map(Permission::getName)
                .collect(Collectors.toSet());

        return ALL.stream()
                .filter(permission -> !declared.contains(permission))
                .collect(Collectors.toList());
    }
}
