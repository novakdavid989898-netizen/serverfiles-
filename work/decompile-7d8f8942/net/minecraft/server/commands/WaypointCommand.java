package net.minecraft.server.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.EnumChatFormat;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandListenerWrapper;
import net.minecraft.commands.arguments.ArgumentChatFormat;
import net.minecraft.commands.arguments.ArgumentEntity;
import net.minecraft.commands.arguments.ArgumentMinecraftKeyRegistered;
import net.minecraft.commands.arguments.HexColorArgument;
import net.minecraft.commands.arguments.WaypointArgument;
import net.minecraft.core.BlockPosition;
import net.minecraft.network.chat.ChatClickable;
import net.minecraft.network.chat.ChatComponentUtils;
import net.minecraft.network.chat.ChatHoverable;
import net.minecraft.network.chat.IChatBaseComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldServer;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityLiving;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAsset;
import net.minecraft.world.waypoints.WaypointStyleAssets;
import net.minecraft.world.waypoints.WaypointTransmitter;

public class WaypointCommand {

    public WaypointCommand() {}

    public static void register(CommandDispatcher<CommandListenerWrapper> commanddispatcher, CommandBuildContext commandbuildcontext) {
        commanddispatcher.register((LiteralArgumentBuilder) ((LiteralArgumentBuilder) ((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("waypoint").requires(net.minecraft.commands.CommandDispatcher.hasPermission(2))).then(net.minecraft.commands.CommandDispatcher.literal("list").executes((commandcontext) -> {
            return listWaypoints((CommandListenerWrapper) commandcontext.getSource());
        }))).then(net.minecraft.commands.CommandDispatcher.literal("modify").then(((RequiredArgumentBuilder) net.minecraft.commands.CommandDispatcher.argument("waypoint", ArgumentEntity.entity()).then(((LiteralArgumentBuilder) ((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("color").then(net.minecraft.commands.CommandDispatcher.argument("color", ArgumentChatFormat.color()).executes((commandcontext) -> {
            return setWaypointColor((CommandListenerWrapper) commandcontext.getSource(), WaypointArgument.getWaypoint(commandcontext, "waypoint"), ArgumentChatFormat.getColor(commandcontext, "color"));
        }))).then(net.minecraft.commands.CommandDispatcher.literal("hex").then(net.minecraft.commands.CommandDispatcher.argument("color", HexColorArgument.hexColor()).executes((commandcontext) -> {
            return setWaypointColor((CommandListenerWrapper) commandcontext.getSource(), WaypointArgument.getWaypoint(commandcontext, "waypoint"), HexColorArgument.getHexColor(commandcontext, "color"));
        })))).then(net.minecraft.commands.CommandDispatcher.literal("reset").executes((commandcontext) -> {
            return resetWaypointColor((CommandListenerWrapper) commandcontext.getSource(), WaypointArgument.getWaypoint(commandcontext, "waypoint"));
        })))).then(((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("style").then(net.minecraft.commands.CommandDispatcher.literal("reset").executes((commandcontext) -> {
            return setWaypointStyle((CommandListenerWrapper) commandcontext.getSource(), WaypointArgument.getWaypoint(commandcontext, "waypoint"), WaypointStyleAssets.DEFAULT);
        }))).then(net.minecraft.commands.CommandDispatcher.literal("set").then(net.minecraft.commands.CommandDispatcher.argument("style", ArgumentMinecraftKeyRegistered.id()).executes((commandcontext) -> {
            return setWaypointStyle((CommandListenerWrapper) commandcontext.getSource(), WaypointArgument.getWaypoint(commandcontext, "waypoint"), ResourceKey.create(WaypointStyleAssets.ROOT_ID, ArgumentMinecraftKeyRegistered.getId(commandcontext, "style")));
        })))))));
    }

    private static int setWaypointStyle(CommandListenerWrapper commandlistenerwrapper, WaypointTransmitter waypointtransmitter, ResourceKey<WaypointStyleAsset> resourcekey) {
        mutateIcon(commandlistenerwrapper, waypointtransmitter, (waypoint_a) -> {
            waypoint_a.style = resourcekey;
        });
        commandlistenerwrapper.sendSuccess(() -> {
            return IChatBaseComponent.translatable("commands.waypoint.modify.style");
        }, false);
        return 0;
    }

    private static int setWaypointColor(CommandListenerWrapper commandlistenerwrapper, WaypointTransmitter waypointtransmitter, EnumChatFormat enumchatformat) {
        mutateIcon(commandlistenerwrapper, waypointtransmitter, (waypoint_a) -> {
            waypoint_a.color = Optional.of(enumchatformat.getColor());
        });
        commandlistenerwrapper.sendSuccess(() -> {
            return IChatBaseComponent.translatable("commands.waypoint.modify.color", IChatBaseComponent.literal(enumchatformat.getName()).withStyle(enumchatformat));
        }, false);
        return 0;
    }

    private static int setWaypointColor(CommandListenerWrapper commandlistenerwrapper, WaypointTransmitter waypointtransmitter, Integer integer) {
        mutateIcon(commandlistenerwrapper, waypointtransmitter, (waypoint_a) -> {
            waypoint_a.color = Optional.of(integer);
        });
        commandlistenerwrapper.sendSuccess(() -> {
            return IChatBaseComponent.translatable("commands.waypoint.modify.color", IChatBaseComponent.literal(String.format("%06X", ARGB.color(0, integer))).withColor(integer));
        }, false);
        return 0;
    }

    private static int resetWaypointColor(CommandListenerWrapper commandlistenerwrapper, WaypointTransmitter waypointtransmitter) {
        mutateIcon(commandlistenerwrapper, waypointtransmitter, (waypoint_a) -> {
            waypoint_a.color = Optional.empty();
        });
        commandlistenerwrapper.sendSuccess(() -> {
            return IChatBaseComponent.translatable("commands.waypoint.modify.color.reset");
        }, false);
        return 0;
    }

    private static int listWaypoints(CommandListenerWrapper commandlistenerwrapper) {
        WorldServer worldserver = commandlistenerwrapper.getLevel();
        Set<WaypointTransmitter> set = worldserver.getWaypointManager().transmitters();
        String s = worldserver.dimension().location().toString();

        if (set.isEmpty()) {
            commandlistenerwrapper.sendSuccess(() -> {
                return IChatBaseComponent.translatable("commands.waypoint.list.empty", s);
            }, false);
            return 0;
        } else {
            IChatBaseComponent ichatbasecomponent = ChatComponentUtils.formatList(set.stream().map((waypointtransmitter) -> {
                if (waypointtransmitter instanceof EntityLiving entityliving) {
                    BlockPosition blockposition = entityliving.blockPosition();

                    return entityliving.getFeedbackDisplayName().copy().withStyle((chatmodifier) -> {
                        return chatmodifier.withClickEvent(new ChatClickable.SuggestCommand("/execute in " + s + " run tp @s " + blockposition.getX() + " " + blockposition.getY() + " " + blockposition.getZ())).withHoverEvent(new ChatHoverable.e(IChatBaseComponent.translatable("chat.coordinates.tooltip"))).withColor((Integer) waypointtransmitter.waypointIcon().color.orElse(-1));
                    });
                } else {
                    return IChatBaseComponent.literal(waypointtransmitter.toString());
                }
            }).toList(), Function.identity());

            commandlistenerwrapper.sendSuccess(() -> {
                return IChatBaseComponent.translatable("commands.waypoint.list.success", set.size(), s, ichatbasecomponent);
            }, false);
            return set.size();
        }
    }

    private static void mutateIcon(CommandListenerWrapper commandlistenerwrapper, WaypointTransmitter waypointtransmitter, Consumer<Waypoint.a> consumer) {
        WorldServer worldserver = commandlistenerwrapper.getLevel();

        worldserver.getWaypointManager().untrackWaypoint(waypointtransmitter);
        consumer.accept(waypointtransmitter.waypointIcon());
        worldserver.getWaypointManager().trackWaypoint(waypointtransmitter);
    }
}
