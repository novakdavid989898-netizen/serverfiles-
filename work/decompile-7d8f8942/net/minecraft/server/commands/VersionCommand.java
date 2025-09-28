package net.minecraft.server.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.WorldVersion;
import net.minecraft.commands.CommandListenerWrapper;
import net.minecraft.network.chat.IChatBaseComponent;
import net.minecraft.server.packs.EnumResourcePackType;

public class VersionCommand {

    private static final IChatBaseComponent HEADER = IChatBaseComponent.translatable("commands.version.header");
    private static final IChatBaseComponent STABLE = IChatBaseComponent.translatable("commands.version.stable.yes");
    private static final IChatBaseComponent UNSTABLE = IChatBaseComponent.translatable("commands.version.stable.no");

    public VersionCommand() {}

    public static void register(CommandDispatcher<CommandListenerWrapper> commanddispatcher, boolean flag) {
        commanddispatcher.register((LiteralArgumentBuilder) ((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("version").requires(net.minecraft.commands.CommandDispatcher.hasPermission(flag ? 2 : 0))).executes((commandcontext) -> {
            CommandListenerWrapper commandlistenerwrapper = (CommandListenerWrapper) commandcontext.getSource();

            commandlistenerwrapper.sendSystemMessage(VersionCommand.HEADER);
            Objects.requireNonNull(commandlistenerwrapper);
            dumpVersion(commandlistenerwrapper::sendSystemMessage);
            return 1;
        }));
    }

    public static void dumpVersion(Consumer<IChatBaseComponent> consumer) {
        WorldVersion worldversion = SharedConstants.getCurrentVersion();

        consumer.accept(IChatBaseComponent.translatable("commands.version.id", worldversion.id()));
        consumer.accept(IChatBaseComponent.translatable("commands.version.name", worldversion.name()));
        consumer.accept(IChatBaseComponent.translatable("commands.version.data", worldversion.dataVersion().version()));
        consumer.accept(IChatBaseComponent.translatable("commands.version.series", worldversion.dataVersion().series()));
        Object[] aobject = new Object[]{worldversion.protocolVersion(), null};
        String s = Integer.toHexString(worldversion.protocolVersion());

        aobject[1] = "0x" + s;
        consumer.accept(IChatBaseComponent.translatable("commands.version.protocol", aobject));
        consumer.accept(IChatBaseComponent.translatable("commands.version.build_time", IChatBaseComponent.translationArg(worldversion.buildTime())));
        consumer.accept(IChatBaseComponent.translatable("commands.version.pack.resource", worldversion.packVersion(EnumResourcePackType.CLIENT_RESOURCES)));
        consumer.accept(IChatBaseComponent.translatable("commands.version.pack.data", worldversion.packVersion(EnumResourcePackType.SERVER_DATA)));
        consumer.accept(worldversion.stable() ? VersionCommand.STABLE : VersionCommand.UNSTABLE);
    }
}
