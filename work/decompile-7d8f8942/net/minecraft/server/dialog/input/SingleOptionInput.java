package net.minecraft.server.dialog.input;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.IChatBaseComponent;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.util.ExtraCodecs;

public record SingleOptionInput(int width, List<SingleOptionInput.a> entries, IChatBaseComponent label, boolean labelVisible) implements InputControl {

    public static final MapCodec<SingleOptionInput> MAP_CODEC = RecordCodecBuilder.mapCodec((instance) -> {
        return instance.group(Dialog.WIDTH_CODEC.optionalFieldOf("width", 200).forGetter(SingleOptionInput::width), ExtraCodecs.nonEmptyList(SingleOptionInput.a.CODEC.listOf()).fieldOf("options").forGetter(SingleOptionInput::entries), ComponentSerialization.CODEC.fieldOf("label").forGetter(SingleOptionInput::label), Codec.BOOL.optionalFieldOf("label_visible", true).forGetter(SingleOptionInput::labelVisible)).apply(instance, SingleOptionInput::new);
    }).validate((singleoptioninput) -> {
        long i = singleoptioninput.entries.stream().filter(SingleOptionInput.a::initial).count();

        return i > 1L ? DataResult.error(() -> {
            return "Multiple initial values";
        }) : DataResult.success(singleoptioninput);
    });

    @Override
    public MapCodec<SingleOptionInput> mapCodec() {
        return SingleOptionInput.MAP_CODEC;
    }

    public Optional<SingleOptionInput.a> initial() {
        return this.entries.stream().filter(SingleOptionInput.a::initial).findFirst();
    }

    public static record a(String id, Optional<IChatBaseComponent> display, boolean initial) {

        public static final Codec<SingleOptionInput.a> FULL_CODEC = RecordCodecBuilder.create((instance) -> {
            return instance.group(Codec.STRING.fieldOf("id").forGetter(SingleOptionInput.a::id), ComponentSerialization.CODEC.optionalFieldOf("display").forGetter(SingleOptionInput.a::display), Codec.BOOL.optionalFieldOf("initial", false).forGetter(SingleOptionInput.a::initial)).apply(instance, SingleOptionInput.a::new);
        });
        public static final Codec<SingleOptionInput.a> CODEC = Codec.withAlternative(SingleOptionInput.a.FULL_CODEC, Codec.STRING, (s) -> {
            return new SingleOptionInput.a(s, Optional.empty(), false);
        });

        public IChatBaseComponent displayOrDefault() {
            return (IChatBaseComponent) this.display.orElseGet(() -> {
                return IChatBaseComponent.literal(this.id);
            });
        }
    }
}
