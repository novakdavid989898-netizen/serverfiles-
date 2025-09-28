package net.minecraft.server.dialog.body;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.IRegistry;
import net.minecraft.resources.MinecraftKey;

public class DialogBodyTypes {

    public DialogBodyTypes() {}

    public static MapCodec<? extends DialogBody> bootstrap(IRegistry<MapCodec<? extends DialogBody>> iregistry) {
        IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("item"), ItemBody.MAP_CODEC);
        return (MapCodec) IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("plain_message"), PlainMessage.MAP_CODEC);
    }
}
