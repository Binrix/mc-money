package merlin.plugin.money.commands;

public class CommandWithParameters {
    public final ISubCommand subCommand;
    public final String permission;
    public final String[] parameters;

    public CommandWithParameters(final ISubCommand subCommand, final String permission, final String[] parameters) {
        this.subCommand = subCommand;
        this.permission = permission;
        this.parameters = parameters;
    }
}
