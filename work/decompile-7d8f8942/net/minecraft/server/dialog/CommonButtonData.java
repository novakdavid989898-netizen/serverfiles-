package net.minecraft.server.dialog;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.IChatBaseComponent;

public record CommonButtonData(IChatBaseComponent label, Optional<IChatBaseComponent> tooltip, int width) {

    public static final int DEFAULT_WIDTH = 150;
    public static final MapCodec<CommonButtonData> MAP_CODEC = RecordCodecBuilder.mapCodec((instance) -> {
        return instance.group(ComponentSerialization.CODEC.fieldOf("label").forGetter(CommonButtonData::label), ComponentSerialization.CODEC.optionalFieldOf("tooltip").forGetter(CommonButtonData::tooltip), Dialog.WIDTH_CODEC.optionalFieldOf("width", 150).forGetter(CommonButtonData::width)).apply(instance, CommonButtonData::new);
    });

    public CommonButtonData(IChatBaseComponent ichatbasecomponent, int i) {
        this(ichatbasecomponent, Optional.empty(), i);
    }
}
