package net.minecraft.server.dialog.action;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.IRegistry;
import net.minecraft.resources.MinecraftKey;

public class ActionTypes {

    public ActionTypes() {}

    public static MapCodec<? extends Action> bootstrap(IRegistry<MapCodec<? extends Action>> iregistry) {
        StaticAction.WRAPPED_CODECS.forEach((chatclickable_enumclickaction, mapcodec) -> {
            IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace(chatclickable_enumclickaction.getSerializedName()), mapcodec);
        });
        IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("dynamic/run_command"), CommandTemplate.MAP_CODEC);
        return (MapCodec) IRegistry.register(iregistry, MinecraftKey.withDefaultNamespace("dynamic/custom"), CustomAll.MAP_CODEC);
    }
}
