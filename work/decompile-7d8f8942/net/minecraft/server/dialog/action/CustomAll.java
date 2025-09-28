package net.minecraft.server.dialog.action;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.chat.ChatClickable;
import net.minecraft.resources.MinecraftKey;

public record CustomAll(MinecraftKey id, Optional<NBTTagCompound> additions) implements Action {

    public static final MapCodec<CustomAll> MAP_CODEC = RecordCodecBuilder.mapCodec((instance) -> {
        return instance.group(MinecraftKey.CODEC.fieldOf("id").forGetter(CustomAll::id), NBTTagCompound.CODEC.optionalFieldOf("additions").forGetter(CustomAll::additions)).apply(instance, CustomAll::new);
    });

    @Override
    public MapCodec<CustomAll> codec() {
        return CustomAll.MAP_CODEC;
    }

    @Override
    public Optional<ChatClickable> createAction(Map<String, Action.a> map) {
        NBTTagCompound nbttagcompound = (NBTTagCompound) this.additions.map(NBTTagCompound::copy).orElseGet(NBTTagCompound::new);

        map.forEach((s, action_a) -> {
            nbttagcompound.put(s, action_a.asTag());
        });
        return Optional.of(new ChatClickable.d(this.id, Optional.of(nbttagcompound)));
    }
}
