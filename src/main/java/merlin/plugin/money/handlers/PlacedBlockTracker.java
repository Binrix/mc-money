package merlin.plugin.money.handlers;

import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;

/**
 * Remembers which blocks were placed by players, so that breaking them gives no coins.
 * The positions are stored in the chunk's persistent data and survive restarts.
 */
public class PlacedBlockTracker {
    private final NamespacedKey key;

    public PlacedBlockTracker(final Plugin plugin) {
        this.key = new NamespacedKey(plugin, "placed_blocks");
    }

    public void markPlaced(final Block block) {
        final int[] positions = getPositions(block);
        final int position = toPosition(block);

        if (indexOf(positions, position) >= 0) {
            return;
        }

        final int[] updated = Arrays.copyOf(positions, positions.length + 1);
        updated[positions.length] = position;
        getContainer(block).set(key, PersistentDataType.INTEGER_ARRAY, updated);
    }

    /**
     * Removes the mark from the block, if it had one.
     * @param block The broken block.
     * @return True if the block had been placed by a player, otherwise false.
     */
    public boolean unmarkPlaced(final Block block) {
        final int[] positions = getPositions(block);
        final int index = indexOf(positions, toPosition(block));

        if (index < 0) {
            return false;
        }

        final PersistentDataContainer container = getContainer(block);

        if (positions.length == 1) {
            container.remove(key);
            return true;
        }

        final int[] updated = new int[positions.length - 1];
        System.arraycopy(positions, 0, updated, 0, index);
        System.arraycopy(positions, index + 1, updated, index, positions.length - index - 1);
        container.set(key, PersistentDataType.INTEGER_ARRAY, updated);

        return true;
    }

    private PersistentDataContainer getContainer(final Block block) {
        return block.getChunk().getPersistentDataContainer();
    }

    private int[] getPositions(final Block block) {
        final int[] positions = getContainer(block).get(key, PersistentDataType.INTEGER_ARRAY);
        return positions != null ? positions : new int[0];
    }

    /**
     * Packs the position of the block inside its chunk into one number:
     * x and z take 4 bits each, y takes the rest (also negative heights).
     */
    private static int toPosition(final Block block) {
        return (block.getY() << 8) | ((block.getX() & 15) << 4) | (block.getZ() & 15);
    }

    private static int indexOf(final int[] positions, final int position) {
        for (int i = 0; i < positions.length; i++) {
            if (positions[i] == position) {
                return i;
            }
        }

        return -1;
    }
}
