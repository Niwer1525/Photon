package niwer.photon.discord.modal;

import java.util.ArrayList;
import java.util.List;

import net.dv8tion.jda.api.components.selections.SelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;

public class EnumSelectorField extends Field<SelectMenu>{

    private final Class<? extends Enum<?>> enumClass;

    public EnumSelectorField(String id, String label, boolean required, Class<? extends Enum<?>> enumClass) {
        super(id, label, required);
        this.enumClass = enumClass;
    }

    @Override
    public SelectMenu asInput() {
        final SelectMenu MENU = StringSelectMenu.create(this.id)
            .setRequired(this.required)
            .setPlaceholder("Select an option")
            .addOptions(getEnumOptions())
            .build();
        return MENU;
    }

    private List<SelectOption> getEnumOptions() {
        List<SelectOption> options = new ArrayList<>();
        for (Enum<?> constant : enumClass.getEnumConstants()) options.add(SelectOption.of(constant.name(), constant.name()));
        return options;
    }
}
