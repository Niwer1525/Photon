package niwer.photon.discord.modal;

import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;

public class TextInputField extends Field<TextInput> {

    private TextInputStyle style = TextInputStyle.SHORT;
    private String placeholder = null;
    private int minLength = -1;
    private int maxLength = -1;

    public TextInputField(String id, String label, boolean required) {
        super(id, label, required);
    }

    public TextInputField setStyle(TextInputStyle style) {
        this.style = style;
        return this;
    }

    public TextInputField setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        return this;
    }

    public TextInputField setMinLength(int minLength) {
        this.minLength = minLength;
        return this;
    }

    public TextInputField setMaxLength(int maxLength) {
        this.maxLength = maxLength;
        return this;
    }

    @Override
    public TextInput asInput() {
        final TextInput INPUT = TextInput.create(this.id, this.style)
            .setRequired(this.required)
            .setPlaceholder(this.placeholder)
            .setMinLength(this.minLength)
            .setMaxLength(this.maxLength)
            .build();
        return INPUT;
    }
}
