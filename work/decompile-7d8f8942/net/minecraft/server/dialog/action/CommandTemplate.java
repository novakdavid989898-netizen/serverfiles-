package net.minecraft.server.dialog.action;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.chat.ChatClickable;

public record CommandTemplate(ParsedTemplate template) implements Action {

    public static final MapCodec<CommandTemplate> MAP_CODEC = RecordCodecBuilder.mapCodec((instance) -> {
        return instance.group(ParsedTemplate.CODEC.fieldOf("template").forGetter(CommandTemplate::template)).apply(instance, CommandTemplate::new);
    });

    @Override
    public MapCodec<CommandTemplate> codec() {
        return CommandTemplate.MAP_CODEC;
    }

    @Override
    public Optional<ChatClickable> createAction(Map<String, Action.a> map) {
        String s = this.template.instantiate(Action.a.getAsTemplateSubstitutions(map));

        return Optional.of(new ChatClickable.RunCommand(s));
    }
}
