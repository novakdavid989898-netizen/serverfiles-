package net.minecraft.server.dialog;

import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.INamable;

public enum DialogAction implements INamable {

    CLOSE(0, "close"), NONE(1, "none"), WAIT_FOR_RESPONSE(2, "wait_for_response");

    public static final IntFunction<DialogAction> BY_ID = ByIdMap.<DialogAction>continuous((dialogaction) -> {
        return dialogaction.id;
    }, values(), ByIdMap.a.ZERO);
    public static final INamable.a<DialogAction> CODEC = INamable.<DialogAction>fromEnum(DialogAction::values);
    public static final StreamCodec<ByteBuf, DialogAction> STREAM_CODEC = ByteBufCodecs.idMapper(DialogAction.BY_ID, (dialogaction) -> {
        return dialogaction.id;
    });
    private final int id;
    private final String name;

    private DialogAction(final int i, final String s) {
        this.id = i;
        this.name = s;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    public boolean willUnpause() {
        return this == DialogAction.CLOSE || this == DialogAction.WAIT_FOR_RESPONSE;
    }
}
