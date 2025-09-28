package net.minecraft.server.commands;

import com.google.common.collect.Lists;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DataResult.Error;
import com.mojang.serialization.JsonOps;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.FileUtils;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandListenerWrapper;
import net.minecraft.commands.ICompletionProvider;
import net.minecraft.commands.arguments.ArgumentChatComponent;
import net.minecraft.network.chat.ChatComponentUtils;
import net.minecraft.network.chat.IChatBaseComponent;
import net.minecraft.server.packs.EnumResourcePackType;
import net.minecraft.server.packs.metadata.pack.ResourcePackInfo;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ResourcePackLoader;
import net.minecraft.server.packs.repository.ResourcePackRepository;
import net.minecraft.util.ChatDeserializer;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.storage.SavedFile;
import org.slf4j.Logger;

public class CommandDatapack {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final DynamicCommandExceptionType ERROR_UNKNOWN_PACK = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.unknown", object);
    });
    private static final DynamicCommandExceptionType ERROR_PACK_ALREADY_ENABLED = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.enable.failed", object);
    });
    private static final DynamicCommandExceptionType ERROR_PACK_ALREADY_DISABLED = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.disable.failed", object);
    });
    private static final DynamicCommandExceptionType ERROR_CANNOT_DISABLE_FEATURE = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.disable.failed.feature", object);
    });
    private static final Dynamic2CommandExceptionType ERROR_PACK_FEATURES_NOT_ENABLED = new Dynamic2CommandExceptionType((object, object1) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.enable.failed.no_flags", object, object1);
    });
    private static final DynamicCommandExceptionType ERROR_PACK_INVALID_NAME = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.create.invalid_name", object);
    });
    private static final DynamicCommandExceptionType ERROR_PACK_INVALID_FULL_NAME = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.create.invalid_full_name", object);
    });
    private static final DynamicCommandExceptionType ERROR_PACK_ALREADY_EXISTS = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.create.already_exists", object);
    });
    private static final Dynamic2CommandExceptionType ERROR_PACK_METADATA_ENCODE_FAILURE = new Dynamic2CommandExceptionType((object, object1) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.create.metadata_encode_failure", object, object1);
    });
    private static final DynamicCommandExceptionType ERROR_PACK_IO_FAILURE = new DynamicCommandExceptionType((object) -> {
        return IChatBaseComponent.translatableEscape("commands.datapack.create.io_failure", object);
    });
    private static final SuggestionProvider<CommandListenerWrapper> SELECTED_PACKS = (commandcontext, suggestionsbuilder) -> {
        return ICompletionProvider.suggest(((CommandListenerWrapper) commandcontext.getSource()).getServer().getPackRepository().getSelectedIds().stream().map(StringArgumentType::escapeIfRequired), suggestionsbuilder);
    };
    private static final SuggestionProvider<CommandListenerWrapper> UNSELECTED_PACKS = (commandcontext, suggestionsbuilder) -> {
        ResourcePackRepository resourcepackrepository = ((CommandListenerWrapper) commandcontext.getSource()).getServer().getPackRepository();
        Collection<String> collection = resourcepackrepository.getSelectedIds();
        FeatureFlagSet featureflagset = ((CommandListenerWrapper) commandcontext.getSource()).enabledFeatures();

        return ICompletionProvider.suggest(resourcepackrepository.getAvailablePacks().stream().filter((resourcepackloader) -> {
            return resourcepackloader.getRequestedFeatures().isSubsetOf(featureflagset);
        }).map(ResourcePackLoader::getId).filter((s) -> {
            return !collection.contains(s);
        }).map(StringArgumentType::escapeIfRequired), suggestionsbuilder);
    };

    public CommandDatapack() {}

    public static void register(CommandDispatcher<CommandListenerWrapper> commanddispatcher, CommandBuildContext commandbuildcontext) {
        commanddispatcher.register((LiteralArgumentBuilder) ((LiteralArgumentBuilder) ((LiteralArgumentBuilder) ((LiteralArgumentBuilder) ((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("datapack").requires(net.minecraft.commands.CommandDispatcher.hasPermission(2))).then(net.minecraft.commands.CommandDispatcher.literal("enable").then(((RequiredArgumentBuilder) ((RequiredArgumentBuilder) ((RequiredArgumentBuilder) ((RequiredArgumentBuilder) net.minecraft.commands.CommandDispatcher.argument("name", StringArgumentType.string()).suggests(CommandDatapack.UNSELECTED_PACKS).executes((commandcontext) -> {
            return enablePack((CommandListenerWrapper) commandcontext.getSource(), getPack(commandcontext, "name", true), (list, resourcepackloader) -> {
                resourcepackloader.getDefaultPosition().insert(list, resourcepackloader, ResourcePackLoader::selectionConfig, false);
            });
        })).then(net.minecraft.commands.CommandDispatcher.literal("after").then(net.minecraft.commands.CommandDispatcher.argument("existing", StringArgumentType.string()).suggests(CommandDatapack.SELECTED_PACKS).executes((commandcontext) -> {
            return enablePack((CommandListenerWrapper) commandcontext.getSource(), getPack(commandcontext, "name", true), (list, resourcepackloader) -> {
                list.add(list.indexOf(getPack(commandcontext, "existing", false)) + 1, resourcepackloader);
            });
        })))).then(net.minecraft.commands.CommandDispatcher.literal("before").then(net.minecraft.commands.CommandDispatcher.argument("existing", StringArgumentType.string()).suggests(CommandDatapack.SELECTED_PACKS).executes((commandcontext) -> {
            return enablePack((CommandListenerWrapper) commandcontext.getSource(), getPack(commandcontext, "name", true), (list, resourcepackloader) -> {
                list.add(list.indexOf(getPack(commandcontext, "existing", false)), resourcepackloader);
            });
        })))).then(net.minecraft.commands.CommandDispatcher.literal("last").executes((commandcontext) -> {
            return enablePack((CommandListenerWrapper) commandcontext.getSource(), getPack(commandcontext, "name", true), List::add);
        }))).then(net.minecraft.commands.CommandDispatcher.literal("first").executes((commandcontext) -> {
            return enablePack((CommandListenerWrapper) commandcontext.getSource(), getPack(commandcontext, "name", true), (list, resourcepackloader) -> {
                list.add(0, resourcepackloader);
            });
        }))))).then(net.minecraft.commands.CommandDispatcher.literal("disable").then(net.minecraft.commands.CommandDispatcher.argument("name", StringArgumentType.string()).suggests(CommandDatapack.SELECTED_PACKS).executes((commandcontext) -> {
            return disablePack((CommandListenerWrapper) commandcontext.getSource(), getPack(commandcontext, "name", false));
        })))).then(((LiteralArgumentBuilder) ((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("list").executes((commandcontext) -> {
            return listPacks((CommandListenerWrapper) commandcontext.getSource());
        })).then(net.minecraft.commands.CommandDispatcher.literal("available").executes((commandcontext) -> {
            return listAvailablePacks((CommandListenerWrapper) commandcontext.getSource());
        }))).then(net.minecraft.commands.CommandDispatcher.literal("enabled").executes((commandcontext) -> {
            return listEnabledPacks((CommandListenerWrapper) commandcontext.getSource());
        })))).then(((LiteralArgumentBuilder) net.minecraft.commands.CommandDispatcher.literal("create").requires(net.minecraft.commands.CommandDispatcher.hasPermission(4))).then(net.minecraft.commands.CommandDispatcher.argument("id", StringArgumentType.string()).then(net.minecraft.commands.CommandDispatcher.argument("description", ArgumentChatComponent.textComponent(commandbuildcontext)).executes((commandcontext) -> {
            return createPack((CommandListenerWrapper) commandcontext.getSource(), StringArgumentType.getString(commandcontext, "id"), ArgumentChatComponent.getResolvedComponent(commandcontext, "description"));
        })))));
    }

    private static int createPack(CommandListenerWrapper commandlistenerwrapper, String s, IChatBaseComponent ichatbasecomponent) throws CommandSyntaxException {
        Path path = commandlistenerwrapper.getServer().getWorldPath(SavedFile.DATAPACK_DIR);

        if (!FileUtils.isValidStrictPathSegment(s)) {
            throw CommandDatapack.ERROR_PACK_INVALID_NAME.create(s);
        } else if (!FileUtils.isPathPartPortable(s)) {
            throw CommandDatapack.ERROR_PACK_INVALID_FULL_NAME.create(s);
        } else {
            Path path1 = path.resolve(s);

            if (Files.exists(path1, new LinkOption[0])) {
                throw CommandDatapack.ERROR_PACK_ALREADY_EXISTS.create(s);
            } else {
                ResourcePackInfo resourcepackinfo = new ResourcePackInfo(ichatbasecomponent, SharedConstants.getCurrentVersion().packVersion(EnumResourcePackType.SERVER_DATA), Optional.empty());
                DataResult<JsonElement> dataresult = ResourcePackInfo.CODEC.encodeStart(JsonOps.INSTANCE, resourcepackinfo);
                Optional<DataResult.Error<JsonElement>> optional = dataresult.error();

                if (optional.isPresent()) {
                    throw CommandDatapack.ERROR_PACK_METADATA_ENCODE_FAILURE.create(s, ((Error) optional.get()).message());
                } else {
                    JsonObject jsonobject = new JsonObject();

                    jsonobject.add(ResourcePackInfo.TYPE.name(), (JsonElement) dataresult.getOrThrow());

                    try {
                        Files.createDirectory(path1);
                        Files.createDirectory(path1.resolve(EnumResourcePackType.SERVER_DATA.getDirectory()));

                        try (BufferedWriter bufferedwriter = Files.newBufferedWriter(path1.resolve("pack.mcmeta"), StandardCharsets.UTF_8); JsonWriter jsonwriter = new JsonWriter(bufferedwriter);) {
                            jsonwriter.setSerializeNulls(false);
                            jsonwriter.setIndent("  ");
                            ChatDeserializer.writeValue(jsonwriter, jsonobject, (Comparator) null);
                        }
                    } catch (IOException ioexception) {
                        CommandDatapack.LOGGER.warn("Failed to create pack at {}", path.toAbsolutePath(), ioexception);
                        throw CommandDatapack.ERROR_PACK_IO_FAILURE.create(s);
                    }

                    commandlistenerwrapper.sendSuccess(() -> {
                        return IChatBaseComponent.translatable("commands.datapack.create.success", s);
                    }, true);
                    return 1;
                }
            }
        }
    }

    private static int enablePack(CommandListenerWrapper commandlistenerwrapper, ResourcePackLoader resourcepackloader, CommandDatapack.a commanddatapack_a) throws CommandSyntaxException {
        ResourcePackRepository resourcepackrepository = commandlistenerwrapper.getServer().getPackRepository();
        List<ResourcePackLoader> list = Lists.newArrayList(resourcepackrepository.getSelectedPacks());

        commanddatapack_a.apply(list, resourcepackloader);
        commandlistenerwrapper.sendSuccess(() -> {
            return IChatBaseComponent.translatable("commands.datapack.modify.enable", resourcepackloader.getChatLink(true));
        }, true);
        CommandReload.reloadPacks((Collection) list.stream().map(ResourcePackLoader::getId).collect(Collectors.toList()), commandlistenerwrapper);
        return list.size();
    }

    private static int disablePack(CommandListenerWrapper commandlistenerwrapper, ResourcePackLoader resourcepackloader) {
        ResourcePackRepository resourcepackrepository = commandlistenerwrapper.getServer().getPackRepository();
        List<ResourcePackLoader> list = Lists.newArrayList(resourcepackrepository.getSelectedPacks());

        list.remove(resourcepackloader);
        commandlistenerwrapper.sendSuccess(() -> {
            return IChatBaseComponent.translatable("commands.datapack.modify.disable", resourcepackloader.getChatLink(true));
        }, true);
        CommandReload.reloadPacks((Collection) list.stream().map(ResourcePackLoader::getId).collect(Collectors.toList()), commandlistenerwrapper);
        return list.size();
    }

    private static int listPacks(CommandListenerWrapper commandlistenerwrapper) {
        return listEnabledPacks(commandlistenerwrapper) + listAvailablePacks(commandlistenerwrapper);
    }

    private static int listAvailablePacks(CommandListenerWrapper commandlistenerwrapper) {
        ResourcePackRepository resourcepackrepository = commandlistenerwrapper.getServer().getPackRepository();

        resourcepackrepository.reload();
        Collection<ResourcePackLoader> collection = resourcepackrepository.getSelectedPacks();
        Collection<ResourcePackLoader> collection1 = resourcepackrepository.getAvailablePacks();
        FeatureFlagSet featureflagset = commandlistenerwrapper.enabledFeatures();
        List<ResourcePackLoader> list = collection1.stream().filter((resourcepackloader) -> {
            return !collection.contains(resourcepackloader) && resourcepackloader.getRequestedFeatures().isSubsetOf(featureflagset);
        }).toList();

        if (list.isEmpty()) {
            commandlistenerwrapper.sendSuccess(() -> {
                return IChatBaseComponent.translatable("commands.datapack.list.available.none");
            }, false);
        } else {
            commandlistenerwrapper.sendSuccess(() -> {
                return IChatBaseComponent.translatable("commands.datapack.list.available.success", list.size(), ChatComponentUtils.formatList(list, (resourcepackloader) -> {
                    return resourcepackloader.getChatLink(false);
                }));
            }, false);
        }

        return list.size();
    }

    private static int listEnabledPacks(CommandListenerWrapper commandlistenerwrapper) {
        ResourcePackRepository resourcepackrepository = commandlistenerwrapper.getServer().getPackRepository();

        resourcepackrepository.reload();
        Collection<? extends ResourcePackLoader> collection = resourcepackrepository.getSelectedPacks();

        if (collection.isEmpty()) {
            commandlistenerwrapper.sendSuccess(() -> {
                return IChatBaseComponent.translatable("commands.datapack.list.enabled.none");
            }, false);
        } else {
            commandlistenerwrapper.sendSuccess(() -> {
                return IChatBaseComponent.translatable("commands.datapack.list.enabled.success", collection.size(), ChatComponentUtils.formatList(collection, (resourcepackloader) -> {
                    return resourcepackloader.getChatLink(true);
                }));
            }, false);
        }

        return collection.size();
    }

    private static ResourcePackLoader getPack(CommandContext<CommandListenerWrapper> commandcontext, String s, boolean flag) throws CommandSyntaxException {
        String s1 = StringArgumentType.getString(commandcontext, s);
        ResourcePackRepository resourcepackrepository = ((CommandListenerWrapper) commandcontext.getSource()).getServer().getPackRepository();
        ResourcePackLoader resourcepackloader = resourcepackrepository.getPack(s1);

        if (resourcepackloader == null) {
            throw CommandDatapack.ERROR_UNKNOWN_PACK.create(s1);
        } else {
            boolean flag1 = resourcepackrepository.getSelectedPacks().contains(resourcepackloader);

            if (flag && flag1) {
                throw CommandDatapack.ERROR_PACK_ALREADY_ENABLED.create(s1);
            } else if (!flag && !flag1) {
                throw CommandDatapack.ERROR_PACK_ALREADY_DISABLED.create(s1);
            } else {
                FeatureFlagSet featureflagset = ((CommandListenerWrapper) commandcontext.getSource()).enabledFeatures();
                FeatureFlagSet featureflagset1 = resourcepackloader.getRequestedFeatures();

                if (!flag && !featureflagset1.isEmpty() && resourcepackloader.getPackSource() == PackSource.FEATURE) {
                    throw CommandDatapack.ERROR_CANNOT_DISABLE_FEATURE.create(s1);
                } else if (!featureflagset1.isSubsetOf(featureflagset)) {
                    throw CommandDatapack.ERROR_PACK_FEATURES_NOT_ENABLED.create(s1, FeatureFlags.printMissingFlags(featureflagset, featureflagset1));
                } else {
                    return resourcepackloader;
                }
            }
        }
    }

    private interface a {

        void apply(List<ResourcePackLoader> list, ResourcePackLoader resourcepackloader) throws CommandSyntaxException;
    }
}
