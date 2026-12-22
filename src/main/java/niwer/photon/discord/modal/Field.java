package niwer.photon.discord.modal;

import net.dv8tion.jda.api.components.label.LabelChildComponent;

public abstract class Field<T extends LabelChildComponent> {

    protected final String id;
    protected final String label;
    protected final boolean required;

    public Field(String id, String label, boolean required) {
        this.id = id;
        this.label = label;
        this.required = required;
    }

    /**
     * Converts the field into a LabelChildComponent that can be used in a Discord modal.
     * 
     * @return A LabelChildComponent representing the field.
     */
    public abstract T asInput();

    public String id() { return this.id; }

    public String label() { return this.label; }

    public boolean required() { return this.required; }
}
