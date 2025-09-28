package net.minecraft.server.dialog.input;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.IRegistry;
import net.minecraft.resources.MinecraftKey;

public class InputControlTypes {

    public InputControlTypes() {}

    public static MapCodec<? extends InputControl> bootstrap(IRegistry<MapCodec<? extends InputControl>> iregistry) {
        IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("boolean"), BooleanInput.MAP_CODEC);
        IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("number_range"), NumberRangeInput.MAP_CODEC);
        IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("single_option"), SingleOptionInput.MAP_CODEC);
        return (MapCodec) IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("text"), TextInput.MAP_CODEC);
    }
}
