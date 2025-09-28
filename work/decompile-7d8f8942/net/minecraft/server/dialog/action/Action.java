package net.minecraft.server.dialog.action;

import com.google.common.collect.Maps;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.chat.ChatClickable;

public interface Action {

    Codec<Action> CODEC = BuiltInRegistries.DIALOG_ACTION_TYPE.byNameCodec().dispatch(Action::codec, (mapcodec) -> {
        return mapcodec;
    });

    MapCodec<? extends Action> codec();

    Optional<ChatClickable> createAction(Map<String, Action.a> map);

    public interface a {

        String asTemplateSubstitution();

        NBTBase asTag();

        static Map<String, String> getAsTemplateSubstitutions(Map<String, Action.a> map) {
            return Maps.transformValues(map, Action.a::asTemplateSubstitution);
        }

        static Action.a of(final String s) {
            return new Action.a() {
                @Override
                public String asTemplateSubstitution() {
                    return s;
                }

                @Override
                public NBTBase asTag() {
                    return NBTTagString.valueOf(s);
                }
            };
        }

        static Action.a of(final Supplier<String> supplier) {
            return new Action.a() {
                @Override
                public String asTemplateSubstitution() {
                    return (String) supplier.get();
                }

                @Override
                public NBTBase asTag() {
                    return NBTTagString.valueOf((String) supplier.get());
                }
            };
        }
    }
}
