package niwer.photon.discord.commands;

import java.util.ArrayList;
import java.util.List;

import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import niwer.photon.discord.modal.Field;

public abstract class AbstractModalCommand extends AbstractSlashCommand {

    private final Modal MODAL;

    protected AbstractModalCommand(String cmdName, String cmdDescription, String modalTitle, Field<?>... fields) {
        super(cmdName, cmdDescription);
        this.MODAL = Modal.create(cmdName + "_modal", modalTitle).addComponents(buildModalComponents(fields)).build();
    }
    
    private List<Label> buildModalComponents(Field<?>... fields) {
        if (fields == null || fields.length == 0) throw new IllegalArgumentException("At least one Field must be provided.");

        final List<Label> COMPONENTS = new ArrayList<>();
        for (final Field<?> FIELD : fields) {
            final var LABEL = Label.of(FIELD.label(), FIELD.asInput());
            COMPONENTS.add(LABEL);
        }
        return COMPONENTS;
    }

    public final Modal modal() { return this.MODAL; }

    public final String modalId() { return this.MODAL.getId(); }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        event.replyModal(this.MODAL).queue(); // By default, when the slash command is invoked, we reply with the modal.
    }

    public abstract void handleForm(ModalInteractionEvent event);
}
