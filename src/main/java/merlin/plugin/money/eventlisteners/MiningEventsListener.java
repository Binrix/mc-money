package merlin.plugin.money.eventlisteners;

import merlin.plugin.money.Money;
import merlin.plugin.money.configuration.MoneyConfiguration;
import merlin.plugin.money.handlers.PlacedBlockTracker;
import merlin.plugin.money.player.PlayerData;
import merlin.plugin.money.player.Profession;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MiningEventsListener implements Listener {
    private final Money plugin;
    private final Map<Material, Double> blocks;
    private final PlacedBlockTracker placedBlockTracker;

    public MiningEventsListener(Money plugin, Map<Material, Double> blocks) {
        this.plugin = plugin;
        this.blocks = blocks;
        this.placedBlockTracker = new PlacedBlockTracker(plugin);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onBlockPlace(BlockPlaceEvent event) {
        final Block block = event.getBlockPlaced();

        if(givesCoins(block)) {
            placedBlockTracker.markPlaced(block);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onBlockBreak(BlockBreakEvent event) {
        Player breakEventPlayer = event.getPlayer();
        Block block = event.getBlock();

        if(!givesCoins(block)) return;
        if(placedBlockTracker.unmarkPlaced(block)) return;
        if(breakEventPlayer.getGameMode() == GameMode.CREATIVE) return;

        PlayerData player = plugin.getPlayerData(breakEventPlayer);
        MoneyConfiguration configuration = plugin.getMoneyConfiguration();

        double coins = blocks.get(block.getType()) * (player.hasProfession(Profession.MINER) ? configuration.baseEfficiency : configuration.wrongJobPenalty);
        player.addCoins(coins);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        moveMarkedBlocks(event.getBlock(), event.getBlocks(), true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        moveMarkedBlocks(event.getBlock(), event.getBlocks(), false);
    }

    private void moveMarkedBlocks(final Block piston, final List<Block> movedBlocks, final boolean extending) {
        if(!(piston.getBlockData() instanceof Directional)) return;

        final BlockFace facing = ((Directional) piston.getBlockData()).getFacing();
        final BlockFace movement = extending ? facing : facing.getOppositeFace();

        // Unmark all blocks first, so that a block moving onto the position of another one keeps its mark.
        final List<Block> markedBlocks = new ArrayList<>();
        for(Block movedBlock : movedBlocks) {
            if(givesCoins(movedBlock) && placedBlockTracker.unmarkPlaced(movedBlock)) {
                markedBlocks.add(movedBlock);
            }
        }

        for(Block markedBlock : markedBlocks) {
            placedBlockTracker.markPlaced(markedBlock.getRelative(movement));
        }
    }

    private boolean givesCoins(final Block block) {
        return blocks.containsKey(block.getType());
    }
}
