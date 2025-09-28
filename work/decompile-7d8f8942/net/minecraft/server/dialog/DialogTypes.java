package net.minecraft.server.dialog;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.IRegistry;

public class DialogTypes {

    public DialogTypes() {}

    public static MapCodec<? extends Dialog> bootstrap(IRegistry<MapCodec<? extends Dialog>> iregistry) {
        IRegistry.register(iregistry, "notice", NoticeDialog.MAP_CODEC);
        IRegistry.register(iregistry, "server_links", ServerLinksDialog.MAP_CODEC);
        IRegistry.register(iregistry, "dialog_list", DialogListDialog.MAP_CODEC);
        IRegistry.register(iregistry, "multi_action", MultiActionDialog.MAP_CODEC);
        return (MapCodec) IRegistry.register(iregistry, "confirmation", ConfirmationDialog.MAP_CODEC);
    }
}
