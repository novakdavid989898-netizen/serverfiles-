package net.minecraft.server.dialog.action;

import com.mojang.serialization.MapCodec;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SystemUtils;
import net.minecraft.network.chat.ChatClickable;

public record StaticAction(ChatClickable value) implements Action {

    public static final Map<ChatClickable.EnumClickAction, MapCodec<StaticAction>> WRAPPED_CODECS = (Map) SystemUtils.make(() -> {
        Map<ChatClickable.EnumClickAction, MapCodec<StaticAction>> map = new EnumMap(ChatClickable.EnumClickAction.class);

        for (ChatClickable.EnumClickAction chatclickable_enumclickaction : (ChatClickable.EnumClickAction[]) ChatClickable.EnumClickAction.class.getEnumConstants()) {
            if (chatclickable_enumclickaction.isAllowedFromServer()) {
                MapCodec<ChatClickable> mapcodec = chatclickable_enumclickaction.valueCodec();

                map.put(chatclickable_enumclickaction, mapcodec.xmap(StaticAction::new, StaticAction::value));
            }
        }

        return Collections.unmodifiableMap(map);
    });

    @Override
    public MapCodec<StaticAction> codec() {
        return (MapCodec) StaticAction.WRAPPED_CODECS.get(this.value.action());
    }

    @Override
    public Optional<ChatClickable> createAction(Map<String, Action.a> map) {
        return Optional.of(this.value);
    }
}
