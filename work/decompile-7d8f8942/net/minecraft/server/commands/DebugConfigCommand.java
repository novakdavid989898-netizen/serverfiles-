package net.minecraft.server.commands;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandListenerWrapper;
import net.minecraft.commands.ICompletionProvider;
import net.minecraft.commands.arguments.ArgumentEntity;
import net.minecraft.commands.arguments.ArgumentUUID;
import net.minecraft.commands.arguments.ResourceOrIdArgument;
import net.minecraft.core.Holder;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.IChatBaseComponent;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.EntityPlayer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;

public class DebugConfigCommand {

    public DebugConfigCommand() {}

    public static void register(CommandDispatcher<CommandListenerWrapper> commanddispatcher, CommandBuildContext commandbuildcontext) {
        commanddispatcher.register((LiteralArgumentBuilder) ((LiteralArgumentBuilder) ((LiteralArgumentBuilder) ((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("debugconfig").requires(net.minecraft.commands.CommandDispatcher.hasPermission(3))).then(net.minecraft.commands.CommandDispatcher.literal("config").then(net.minecraft.commands.CommandDispatcher.argument("target", ArgumentEntity.player()).executes((commandcontext) -> {
            return config((CommandListenerWrapper) commandcontext.getSource(), ArgumentEntity.getPlayer(commandcontext, "target"));
        })))).then(net.minecraft.commands.CommandDispatcher.literal("unconfig").then(net.minecraft.commands.CommandDispatcher.argument("target", ArgumentUUID.uuid()).suggests((commandcontext, suggestionsbuilder) -> {
            return ICompletionProvider.suggest(getUuidsInConfig(((CommandListenerWrapper) commandcontext.getSource()).getServer()), suggestionsbuilder);
        }).executes((commandcontext) -> {
            return unconfig((CommandListenerWrapper) commandcontext.getSource(), ArgumentUUID.getUuid(commandcontext, "target"));
        })))).then(net.minecraft.commands.CommandDispatcher.literal("dialog").then(net.minecraft.commands.CommandDispatcher.argument("target", ArgumentUUID.uuid()).suggests((commandcontext, suggestionsbuilder) -> {
            return ICompletionProvider.suggest(getUuidsInConfig(((CommandListenerWrapper) commandcontext.getSource()).getServer()), suggestionsbuilder);
        }).then(net.minecraft.commands.CommandDispatcher.argument("dialog", ResourceOrIdArgument.dialog(commandbuildcontext)).executes((commandcontext) -> {
            return showDialog((CommandListenerWrapper) commandcontext.getSource(), ArgumentUUID.getUuid(commandcontext, "target"), ResourceOrIdArgument.getDialog(commandcontext, "dialog"));
        })))));
    }

    private static Iterable<String> getUuidsInConfig(MinecraftServer minecraftserver) {
        Set<String> set = new HashSet();

        for (NetworkManager networkmanager : minecraftserver.getConnection().getConnections()) {
            PacketListener packetlistener = networkmanager.getPacketListener();

            if (packetlistener instanceof ServerConfigurationPacketListenerImpl serverconfigurationpacketlistenerimpl) {
                set.add(serverconfigurationpacketlistenerimpl.getOwner().getId().toString());
            }
        }

        return set;
    }

    private static int config(CommandListenerWrapper commandlistenerwrapper, EntityPlayer entityplayer) {
        GameProfile gameprofile = entityplayer.getGameProfile();

        entityplayer.connection.switchToConfig();
        commandlistenerwrapper.sendSuccess(() -> {
            String s = gameprofile.getName();

            return IChatBaseComponent.literal("Switched player " + s + "(" + String.valueOf(gameprofile.getId()) + ") to config mode");
        }, false);
        return 1;
    }

    @Nullable
    private static ServerConfigurationPacketListenerImpl findConfigPlayer(MinecraftServer minecraftserver, UUID uuid) {
        for (NetworkManager networkmanager : minecraftserver.getConnection().getConnections()) {
            PacketListener packetlistener = networkmanager.getPacketListener();

            if (packetlistener instanceof ServerConfigurationPacketListenerImpl serverconfigurationpacketlistenerimpl) {
                if (serverconfigurationpacketlistenerimpl.getOwner().getId().equals(uuid)) {
                    return serverconfigurationpacketlistenerimpl;
                }
            }
        }

        return null;
    }

    private static int unconfig(CommandListenerWrapper commandlistenerwrapper, UUID uuid) {
        ServerConfigurationPacketListenerImpl serverconfigurationpacketlistenerimpl = findConfigPlayer(commandlistenerwrapper.getServer(), uuid);

        if (serverconfigurationpacketlistenerimpl != null) {
            serverconfigurationpacketlistenerimpl.returnToWorld();
            return 1;
        } else {
            commandlistenerwrapper.sendFailure(IChatBaseComponent.literal("Can't find player to unconfig"));
            return 0;
        }
    }

    private static int showDialog(CommandListenerWrapper commandlistenerwrapper, UUID uuid, Holder<Dialog> holder) {
        ServerConfigurationPacketListenerImpl serverconfigurationpacketlistenerimpl = findConfigPlayer(commandlistenerwrapper.getServer(), uuid);

        if (serverconfigurationpacketlistenerimpl != null) {
            serverconfigurationpacketlistenerimpl.send(new ClientboundShowDialogPacket(holder));
            return 1;
        } else {
            commandlistenerwrapper.sendFailure(IChatBaseComponent.literal("Can't find player to talk to"));
            return 0;
        }
    }
}
