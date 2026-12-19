package merlin.plugin.money.dialogs;

/**
 * A tab of an NPC dialog.
 *
 * @param id   tells tabs apart, such as "repair"
 * @param name what the player reads
 */
public record DialogTab(String id, String name) {
}
