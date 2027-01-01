/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play;

import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.clientbound.StoreCookie;
import ac.rook.protocol.packet.common.clientbound.UpdateEnabledFeatures;
import ac.rook.protocol.packet.common.clientbound.UpdateTags;
import ac.rook.protocol.packet.common.clientbound.connection.ClientboundKeepAlive;
import ac.rook.protocol.packet.common.clientbound.connection.Disconnect;
import ac.rook.protocol.packet.common.clientbound.connection.Ping;
import ac.rook.protocol.packet.common.clientbound.connection.PongResponse;
import ac.rook.protocol.packet.common.clientbound.pack.ResourcePackPop;
import ac.rook.protocol.packet.common.clientbound.pack.ResourcePackPush;
import ac.rook.protocol.packet.common.serverbound.ClientInformation;
import ac.rook.protocol.packet.common.serverbound.CookieResponse;
import ac.rook.protocol.packet.common.serverbound.PingRequest;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.common.serverbound.ServerboundResourcePack;
import ac.rook.protocol.packet.play.clientbound.BundleDelimiter;
import ac.rook.protocol.packet.play.clientbound.chat.CustomChatCompletions;
import ac.rook.protocol.packet.play.clientbound.chat.DeleteChat;
import ac.rook.protocol.packet.play.clientbound.chat.DisguisedChat;
import ac.rook.protocol.packet.play.clientbound.chat.PlayerChat;
import ac.rook.protocol.packet.play.clientbound.chat.SystemChat;
import ac.rook.protocol.packet.play.clientbound.entity.data.RemoveMobEffect;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateMobEffect;
import ac.rook.protocol.packet.play.clientbound.entity.event.Animate;
import ac.rook.protocol.packet.play.clientbound.entity.event.DamageEvent;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.clientbound.entity.event.HurtAnimation;
import ac.rook.protocol.packet.play.clientbound.entity.event.SwingAnimation;
import ac.rook.protocol.packet.play.clientbound.entity.link.SetEntityLink;
import ac.rook.protocol.packet.play.clientbound.entity.link.SetPassengers;
import ac.rook.protocol.packet.play.clientbound.entity.link.TakeItemEntity;
import ac.rook.protocol.packet.play.clientbound.entity.move.AddEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.move.ClientboundMoveVehicle;
import ac.rook.protocol.packet.play.clientbound.entity.move.EntityPositionSync;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityPosition;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityPositionRotation;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityRotation;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveMinecartAlongTrack;
import ac.rook.protocol.packet.play.clientbound.entity.move.ProjectilePower;
import ac.rook.protocol.packet.play.clientbound.entity.move.RotateHead;
import ac.rook.protocol.packet.play.clientbound.entity.move.SetEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.move.TeleportEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddExperienceOrb;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;
import ac.rook.protocol.packet.play.clientbound.hud.BossEvent;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.ResetScore;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetDisplayObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetObjective;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetScore;
import ac.rook.protocol.packet.play.clientbound.hud.title.ClearTitles;
import ac.rook.protocol.packet.play.clientbound.hud.title.SetActionBarText;
import ac.rook.protocol.packet.play.clientbound.hud.title.SetSubtitleText;
import ac.rook.protocol.packet.play.clientbound.hud.title.SetTitleText;
import ac.rook.protocol.packet.play.clientbound.hud.title.SetTitlesAnimation;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetContent;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.Cooldown;
import ac.rook.protocol.packet.play.clientbound.inventory.SetCursorItem;
import ac.rook.protocol.packet.play.clientbound.inventory.SetHeldSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetPlayerInventory;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.ClientboundContainerClose;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.MerchantOffers;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.MountScreenOpen;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenBook;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenScreen;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenSignEditor;
import ac.rook.protocol.packet.play.clientbound.player.ClientboundPlayerAbilities;
import ac.rook.protocol.packet.play.clientbound.player.PlayerCombatKill;
import ac.rook.protocol.packet.play.clientbound.player.SetCamera;
import ac.rook.protocol.packet.play.clientbound.player.SetHealth;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoRemove;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.packet.play.clientbound.player.list.TabList;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.clientbound.player.login.StartConfiguration;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerLookAt;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerRotation;
import ac.rook.protocol.packet.play.clientbound.world.block.AddTransientBlock;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockChangedAck;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockDestruction;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEntityData;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEvent;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockUpdate;
import ac.rook.protocol.packet.play.clientbound.world.block.SectionBlocksUpdate;
import ac.rook.protocol.packet.play.clientbound.world.border.InitializeBorder;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderCenter;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderLerpSize;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderSize;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderWarningDelay;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderWarningDistance;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ChunkBatchFinished;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ChunkBatchStart;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ChunksBiomes;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ForgetLevelChunk;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LightUpdate;
import ac.rook.protocol.packet.play.clientbound.world.chunk.SetChunkCacheCenter;
import ac.rook.protocol.packet.play.clientbound.world.chunk.SetChunkCacheRadius;
import ac.rook.protocol.packet.play.clientbound.world.effect.Explode;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelEvent;
import ac.rook.protocol.packet.play.clientbound.world.effect.LevelParticles;
import ac.rook.protocol.packet.play.clientbound.world.effect.Sound;
import ac.rook.protocol.packet.play.clientbound.world.effect.SoundEntity;
import ac.rook.protocol.packet.play.clientbound.world.effect.StopSound;
import ac.rook.protocol.packet.play.clientbound.world.state.ClientboundChangeDifficulty;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.packet.play.clientbound.world.state.SetTime;
import ac.rook.protocol.packet.play.clientbound.world.state.TickingState;
import ac.rook.protocol.packet.play.clientbound.world.state.TickingStep;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.entity.SpectateEntity;
import ac.rook.protocol.packet.play.serverbound.action.entity.SpectatorAction;
import ac.rook.protocol.packet.play.serverbound.action.entity.TeleportToEntity;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.chat.ChatAck;
import ac.rook.protocol.packet.play.serverbound.chat.ChatCommand;
import ac.rook.protocol.packet.play.serverbound.chat.ChatCommandSigned;
import ac.rook.protocol.packet.play.serverbound.chat.ChatSessionUpdate;
import ac.rook.protocol.packet.play.serverbound.chat.CommandSuggestion;
import ac.rook.protocol.packet.play.serverbound.inventory.BundleItemSelected;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromBlock;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromEntity;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerButtonClick;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerSlotStateChanged;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.EditBook;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.PlaceRecipe;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.RenameItem;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.SelectTrade;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.SetBeacon;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPositionRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerStatusOnly;
import ac.rook.protocol.packet.play.serverbound.player.ClientCommand;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.packet.play.serverbound.player.state.ChunkBatchReceived;
import ac.rook.protocol.packet.play.serverbound.player.state.ClientTickEnd;
import ac.rook.protocol.packet.play.serverbound.player.state.ConfigurationAcknowledged;
import ac.rook.protocol.packet.play.serverbound.player.state.PlayerLoaded;
import ac.rook.protocol.packet.play.serverbound.vehicle.PaddleBoat;
import ac.rook.protocol.packet.play.serverbound.world.ChangeGameMode;
import ac.rook.protocol.packet.play.serverbound.world.LockDifficulty;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

public final class Play {

    private Play() {}

    public static final class Clientbound {
        public static final PacketType<AddEntity> ADD_ENTITY = of("add_entity");
        public static final PacketType<AddEntityMotion> ADD_ENTITY_MOTION = of("add_entity_motion");
        public static final PacketType<AddExperienceOrb> ADD_EXPERIENCE_ORB = of("add_experience_orb");
        public static final PacketType<AddTransientBlock> ADD_TRANSIENT_BLOCK = of("add_transient_block");
        public static final PacketType<Animate> ANIMATE = of("animate");
        public static final PacketType<ClientboundPacket> AWARD_STATS = of("award_stats");
        public static final PacketType<BlockChangedAck> BLOCK_CHANGED_ACK = of("block_changed_ack");
        public static final PacketType<BlockDestruction> BLOCK_DESTRUCTION = of("block_destruction");
        public static final PacketType<BlockEntityData> BLOCK_ENTITY_DATA = of("block_entity_data");
        public static final PacketType<BlockEvent> BLOCK_EVENT = of("block_event");
        public static final PacketType<BlockUpdate> BLOCK_UPDATE = of("block_update");
        public static final PacketType<BossEvent> BOSS_EVENT = of("boss_event");
        public static final PacketType<BundleDelimiter> BUNDLE_DELIMITER = of("bundle_delimiter");
        public static final PacketType<ClientboundChangeDifficulty> CHANGE_DIFFICULTY = of("change_difficulty");
        public static final PacketType<ChunksBiomes> CHUNKS_BIOMES = of("chunks_biomes");
        public static final PacketType<ChunkBatchFinished> CHUNK_BATCH_FINISHED = of("chunk_batch_finished");
        public static final PacketType<ChunkBatchStart> CHUNK_BATCH_START = of("chunk_batch_start");
        public static final PacketType<ClientboundPacket> CLEAR_DIALOG = of("clear_dialog");
        public static final PacketType<ClearTitles> CLEAR_TITLES = of("clear_titles");
        public static final PacketType<ClientboundPacket> COMMANDS = of("commands");
        public static final PacketType<ClientboundPacket> COMMAND_SUGGESTIONS = of("command_suggestions");
        public static final PacketType<ClientboundContainerClose> CONTAINER_CLOSE = of("container_close");
        public static final PacketType<ContainerSetContent> CONTAINER_SET_CONTENT = of("container_set_content");
        public static final PacketType<ContainerSetSlot> CONTAINER_SET_SLOT = of("container_set_slot");
        public static final PacketType<ClientboundPacket> COOKIE_REQUEST = of("cookie_request");
        public static final PacketType<Cooldown> COOLDOWN = of("cooldown");
        public static final PacketType<CustomChatCompletions> CUSTOM_CHAT_COMPLETIONS = of("custom_chat_completions");
        public static final PacketType<ac.rook.protocol.packet.common.clientbound.ClientboundCustomPayload>
                CUSTOM_PAYLOAD = of("custom_payload");
        public static final PacketType<ClientboundPacket> CUSTOM_REPORT_DETAILS = of("custom_report_details");
        public static final PacketType<DamageEvent> DAMAGE_EVENT = of("damage_event");
        public static final PacketType<DeleteChat> DELETE_CHAT = of("delete_chat");
        public static final PacketType<Disconnect> DISCONNECT = of("disconnect");
        public static final PacketType<DisguisedChat> DISGUISED_CHAT = of("disguised_chat");
        public static final PacketType<EntityEvent> ENTITY_EVENT = of("entity_event");
        public static final PacketType<EntityPositionSync> ENTITY_POSITION_SYNC = of("entity_position_sync");
        public static final PacketType<Explode> EXPLODE = of("explode");
        public static final PacketType<ForgetLevelChunk> FORGET_LEVEL_CHUNK = of("forget_level_chunk");
        public static final PacketType<GameEvent> GAME_EVENT = of("game_event");
        public static final PacketType<HurtAnimation> HURT_ANIMATION = of("hurt_animation");
        public static final PacketType<InitializeBorder> INITIALIZE_BORDER = of("initialize_border");
        public static final PacketType<ClientboundKeepAlive> KEEP_ALIVE = of("keep_alive");
        public static final PacketType<LevelChunkWithLight> LEVEL_CHUNK_WITH_LIGHT = of("level_chunk_with_light");
        public static final PacketType<LevelEvent> LEVEL_EVENT = of("level_event");
        public static final PacketType<LevelParticles> LEVEL_PARTICLES = of("level_particles");
        public static final PacketType<LightUpdate> LIGHT_UPDATE = of("light_update");
        public static final PacketType<Login> LOGIN = of("login");
        public static final PacketType<ClientboundPacket> LOW_DISK_SPACE_WARNING = of("low_disk_space_warning");
        public static final PacketType<ClientboundPacket> MAP_ITEM_DATA = of("map_item_data");
        public static final PacketType<MerchantOffers> MERCHANT_OFFERS = of("merchant_offers");
        public static final PacketType<MountScreenOpen> MOUNT_SCREEN_OPEN = of("mount_screen_open");
        public static final PacketType<MoveEntityPosition> MOVE_ENTITY_POS = of("move_entity_pos");
        public static final PacketType<MoveEntityPositionRotation> MOVE_ENTITY_POS_ROT = of("move_entity_pos_rot");
        public static final PacketType<MoveEntityRotation> MOVE_ENTITY_ROT = of("move_entity_rot");
        public static final PacketType<MoveMinecartAlongTrack> MOVE_MINECART_ALONG_TRACK =
                of("move_minecart_along_track");
        public static final PacketType<ClientboundMoveVehicle> MOVE_VEHICLE = of("move_vehicle");
        public static final PacketType<OpenBook> OPEN_BOOK = of("open_book");
        public static final PacketType<OpenScreen> OPEN_SCREEN = of("open_screen");
        public static final PacketType<OpenSignEditor> OPEN_SIGN_EDITOR = of("open_sign_editor");
        public static final PacketType<Ping> PING = of("ping");
        public static final PacketType<ClientboundPlayerAbilities> PLAYER_ABILITIES = of("player_abilities");
        public static final PacketType<PlayerChat> PLAYER_CHAT = of("player_chat");
        public static final PacketType<PlayerCombatKill> PLAYER_COMBAT_KILL = of("player_combat_kill");
        public static final PacketType<PlayerInfoRemove> PLAYER_INFO_REMOVE = of("player_info_remove");
        public static final PacketType<PlayerInfoUpdate> PLAYER_INFO_UPDATE = of("player_info_update");
        public static final PacketType<PlayerLookAt> PLAYER_LOOK_AT = of("player_look_at");
        public static final PacketType<PlayerPosition> PLAYER_POSITION = of("player_position");
        public static final PacketType<PlayerRotation> PLAYER_ROTATION = of("player_rotation");
        public static final PacketType<PongResponse> PONG_RESPONSE = of("pong_response");
        public static final PacketType<ProjectilePower> PROJECTILE_POWER = of("projectile_power");
        public static final PacketType<ClientboundPacket> RECIPE_BOOK_ADD = of("recipe_book_add");
        public static final PacketType<ClientboundPacket> RECIPE_BOOK_REMOVE = of("recipe_book_remove");
        public static final PacketType<ClientboundPacket> RECIPE_BOOK_SETTINGS = of("recipe_book_settings");
        public static final PacketType<RemoveEntities> REMOVE_ENTITIES = of("remove_entities");
        public static final PacketType<RemoveMobEffect> REMOVE_MOB_EFFECT = of("remove_mob_effect");
        public static final PacketType<ResetScore> RESET_SCORE = of("reset_score");
        public static final PacketType<ResourcePackPop> RESOURCE_PACK_POP = of("resource_pack_pop");
        public static final PacketType<ResourcePackPush> RESOURCE_PACK_PUSH = of("resource_pack_push");
        public static final PacketType<Respawn> RESPAWN = of("respawn");
        public static final PacketType<RotateHead> ROTATE_HEAD = of("rotate_head");
        public static final PacketType<SectionBlocksUpdate> SECTION_BLOCKS_UPDATE = of("section_blocks_update");
        public static final PacketType<ClientboundPacket> SELECT_ADVANCEMENTS_TAB = of("select_advancements_tab");
        public static final PacketType<ClientboundPacket> SERVER_DATA = of("server_data");
        public static final PacketType<ClientboundPacket> SERVER_LINKS = of("server_links");
        public static final PacketType<SetActionBarText> SET_ACTION_BAR_TEXT = of("set_action_bar_text");
        public static final PacketType<SetBorderCenter> SET_BORDER_CENTER = of("set_border_center");
        public static final PacketType<SetBorderLerpSize> SET_BORDER_LERP_SIZE = of("set_border_lerp_size");
        public static final PacketType<SetBorderSize> SET_BORDER_SIZE = of("set_border_size");
        public static final PacketType<SetBorderWarningDelay> SET_BORDER_WARNING_DELAY = of("set_border_warning_delay");
        public static final PacketType<SetBorderWarningDistance> SET_BORDER_WARNING_DISTANCE =
                of("set_border_warning_distance");
        public static final PacketType<SetCamera> SET_CAMERA = of("set_camera");
        public static final PacketType<SetChunkCacheCenter> SET_CHUNK_CACHE_CENTER = of("set_chunk_cache_center");
        public static final PacketType<SetChunkCacheRadius> SET_CHUNK_CACHE_RADIUS = of("set_chunk_cache_radius");
        public static final PacketType<SetCursorItem> SET_CURSOR_ITEM = of("set_cursor_item");
        public static final PacketType<SetDisplayObjective> SET_DISPLAY_OBJECTIVE = of("set_display_objective");
        public static final PacketType<SetEntityData> SET_ENTITY_DATA = of("set_entity_data");
        public static final PacketType<SetEntityLink> SET_ENTITY_LINK = of("set_entity_link");
        public static final PacketType<SetEntityMotion> SET_ENTITY_MOTION = of("set_entity_motion");
        public static final PacketType<SetEquipment> SET_EQUIPMENT = of("set_equipment");
        public static final PacketType<SetHealth> SET_HEALTH = of("set_health");
        public static final PacketType<SetHeldSlot> SET_HELD_SLOT = of("set_held_slot");
        public static final PacketType<SetObjective> SET_OBJECTIVE = of("set_objective");
        public static final PacketType<SetPassengers> SET_PASSENGERS = of("set_passengers");
        public static final PacketType<SetPlayerInventory> SET_PLAYER_INVENTORY = of("set_player_inventory");
        public static final PacketType<SetPlayerTeam> SET_PLAYER_TEAM = of("set_player_team");
        public static final PacketType<SetScore> SET_SCORE = of("set_score");
        public static final PacketType<SetSubtitleText> SET_SUBTITLE_TEXT = of("set_subtitle_text");
        public static final PacketType<SetTime> SET_TIME = of("set_time");
        public static final PacketType<SetTitlesAnimation> SET_TITLES_ANIMATION = of("set_titles_animation");
        public static final PacketType<SetTitleText> SET_TITLE_TEXT = of("set_title_text");
        public static final PacketType<ClientboundPacket> SHOW_DIALOG = of("show_dialog");
        public static final PacketType<Sound> SOUND = of("sound");
        public static final PacketType<SoundEntity> SOUND_ENTITY = of("sound_entity");
        public static final PacketType<StartConfiguration> START_CONFIGURATION = of("start_configuration");
        public static final PacketType<StopSound> STOP_SOUND = of("stop_sound");
        public static final PacketType<StoreCookie> STORE_COOKIE = of("store_cookie");
        public static final PacketType<SwingAnimation> SWING_ANIMATION = of("swing_animation");
        public static final PacketType<SystemChat> SYSTEM_CHAT = of("system_chat");
        public static final PacketType<TabList> TAB_LIST = of("tab_list");
        public static final PacketType<TakeItemEntity> TAKE_ITEM_ENTITY = of("take_item_entity");
        public static final PacketType<TeleportEntity> TELEPORT_ENTITY = of("teleport_entity");
        public static final PacketType<TickingState> TICKING_STATE = of("ticking_state");
        public static final PacketType<TickingStep> TICKING_STEP = of("ticking_step");
        public static final PacketType<ClientboundPacket> TRANSFER = of("transfer");
        public static final PacketType<ClientboundPacket> UPDATE_ADVANCEMENTS = of("update_advancements");
        public static final PacketType<UpdateAttributes> UPDATE_ATTRIBUTES = of("update_attributes");
        public static final PacketType<UpdateEnabledFeatures> UPDATE_ENABLED_FEATURES = of("update_enabled_features");
        public static final PacketType<UpdateMobEffect> UPDATE_MOB_EFFECT = of("update_mob_effect");
        public static final PacketType<ClientboundPacket> UPDATE_RECIPES = of("update_recipes");
        public static final PacketType<UpdateTags> UPDATE_TAGS = of("update_tags");
        public static final PacketType<ClientboundPacket> WAYPOINT = of("waypoint");

        private static final List<PacketType<? extends ClientboundPacket>> TYPES = List.of(
                ADD_ENTITY,
                ADD_ENTITY_MOTION,
                ADD_EXPERIENCE_ORB,
                ADD_TRANSIENT_BLOCK,
                ANIMATE,
                AWARD_STATS,
                BLOCK_CHANGED_ACK,
                BLOCK_DESTRUCTION,
                BLOCK_ENTITY_DATA,
                BLOCK_EVENT,
                BLOCK_UPDATE,
                BOSS_EVENT,
                BUNDLE_DELIMITER,
                CHANGE_DIFFICULTY,
                CHUNKS_BIOMES,
                CHUNK_BATCH_FINISHED,
                CHUNK_BATCH_START,
                CLEAR_DIALOG,
                CLEAR_TITLES,
                COMMANDS,
                COMMAND_SUGGESTIONS,
                CONTAINER_CLOSE,
                CONTAINER_SET_CONTENT,
                CONTAINER_SET_SLOT,
                COOKIE_REQUEST,
                COOLDOWN,
                CUSTOM_CHAT_COMPLETIONS,
                CUSTOM_PAYLOAD,
                CUSTOM_REPORT_DETAILS,
                DAMAGE_EVENT,
                DELETE_CHAT,
                DISCONNECT,
                DISGUISED_CHAT,
                ENTITY_EVENT,
                ENTITY_POSITION_SYNC,
                EXPLODE,
                FORGET_LEVEL_CHUNK,
                GAME_EVENT,
                HURT_ANIMATION,
                INITIALIZE_BORDER,
                KEEP_ALIVE,
                LEVEL_CHUNK_WITH_LIGHT,
                LEVEL_EVENT,
                LEVEL_PARTICLES,
                LIGHT_UPDATE,
                LOGIN,
                LOW_DISK_SPACE_WARNING,
                MAP_ITEM_DATA,
                MERCHANT_OFFERS,
                MOUNT_SCREEN_OPEN,
                MOVE_ENTITY_POS,
                MOVE_ENTITY_POS_ROT,
                MOVE_ENTITY_ROT,
                MOVE_MINECART_ALONG_TRACK,
                MOVE_VEHICLE,
                OPEN_BOOK,
                OPEN_SCREEN,
                OPEN_SIGN_EDITOR,
                PING,
                PLAYER_ABILITIES,
                PLAYER_CHAT,
                PLAYER_COMBAT_KILL,
                PLAYER_INFO_REMOVE,
                PLAYER_INFO_UPDATE,
                PLAYER_LOOK_AT,
                PLAYER_POSITION,
                PLAYER_ROTATION,
                PONG_RESPONSE,
                PROJECTILE_POWER,
                RECIPE_BOOK_ADD,
                RECIPE_BOOK_REMOVE,
                RECIPE_BOOK_SETTINGS,
                REMOVE_ENTITIES,
                REMOVE_MOB_EFFECT,
                RESET_SCORE,
                RESOURCE_PACK_POP,
                RESOURCE_PACK_PUSH,
                RESPAWN,
                ROTATE_HEAD,
                SECTION_BLOCKS_UPDATE,
                SELECT_ADVANCEMENTS_TAB,
                SERVER_DATA,
                SERVER_LINKS,
                SET_ACTION_BAR_TEXT,
                SET_BORDER_CENTER,
                SET_BORDER_LERP_SIZE,
                SET_BORDER_SIZE,
                SET_BORDER_WARNING_DELAY,
                SET_BORDER_WARNING_DISTANCE,
                SET_CAMERA,
                SET_CHUNK_CACHE_CENTER,
                SET_CHUNK_CACHE_RADIUS,
                SET_CURSOR_ITEM,
                SET_DISPLAY_OBJECTIVE,
                SET_ENTITY_DATA,
                SET_ENTITY_LINK,
                SET_ENTITY_MOTION,
                SET_EQUIPMENT,
                SET_HEALTH,
                SET_HELD_SLOT,
                SET_OBJECTIVE,
                SET_PASSENGERS,
                SET_PLAYER_INVENTORY,
                SET_PLAYER_TEAM,
                SET_SCORE,
                SET_SUBTITLE_TEXT,
                SET_TIME,
                SET_TITLES_ANIMATION,
                SET_TITLE_TEXT,
                SHOW_DIALOG,
                SOUND,
                SOUND_ENTITY,
                START_CONFIGURATION,
                STOP_SOUND,
                STORE_COOKIE,
                SWING_ANIMATION,
                SYSTEM_CHAT,
                TAB_LIST,
                TAKE_ITEM_ENTITY,
                TELEPORT_ENTITY,
                TICKING_STATE,
                TICKING_STEP,
                TRANSFER,
                UPDATE_ADVANCEMENTS,
                UPDATE_ATTRIBUTES,
                UPDATE_ENABLED_FEATURES,
                UPDATE_MOB_EFFECT,
                UPDATE_RECIPES,
                UPDATE_TAGS,
                WAYPOINT);

        private Clientbound() {}

        public static List<PacketType<? extends ClientboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ClientboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.PLAY, PacketFlow.CLIENTBOUND);
        }
    }

    public static final class Serverbound {
        public static final PacketType<AcceptTeleportation> ACCEPT_TELEPORTATION = of("accept_teleportation");
        public static final PacketType<Attack> ATTACK = of("attack");
        public static final PacketType<BundleItemSelected> BUNDLE_ITEM_SELECTED = of("bundle_item_selected");
        public static final PacketType<ac.rook.protocol.packet.play.serverbound.world.ServerboundChangeDifficulty>
                CHANGE_DIFFICULTY = of("change_difficulty");
        public static final PacketType<ChangeGameMode> CHANGE_GAME_MODE = of("change_game_mode");
        public static final PacketType<ac.rook.protocol.packet.play.serverbound.chat.ServerboundChat> CHAT = of("chat");
        public static final PacketType<ChatAck> CHAT_ACK = of("chat_ack");
        public static final PacketType<ChatCommand> CHAT_COMMAND = of("chat_command");
        public static final PacketType<ChatCommandSigned> CHAT_COMMAND_SIGNED = of("chat_command_signed");
        public static final PacketType<ChatSessionUpdate> CHAT_SESSION_UPDATE = of("chat_session_update");
        public static final PacketType<ChunkBatchReceived> CHUNK_BATCH_RECEIVED = of("chunk_batch_received");
        public static final PacketType<ClientCommand> CLIENT_COMMAND = of("client_command");
        public static final PacketType<ClientInformation> CLIENT_INFORMATION = of("client_information");
        public static final PacketType<ClientTickEnd> CLIENT_TICK_END = of("client_tick_end");
        public static final PacketType<CommandSuggestion> COMMAND_SUGGESTION = of("command_suggestion");
        public static final PacketType<ConfigurationAcknowledged> CONFIGURATION_ACKNOWLEDGED =
                of("configuration_acknowledged");
        public static final PacketType<ContainerButtonClick> CONTAINER_BUTTON_CLICK = of("container_button_click");
        public static final PacketType<ContainerClick> CONTAINER_CLICK = of("container_click");
        public static final PacketType<ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose>
                CONTAINER_CLOSE = of("container_close");
        public static final PacketType<ContainerSlotStateChanged> CONTAINER_SLOT_STATE_CHANGED =
                of("container_slot_state_changed");
        public static final PacketType<CookieResponse> COOKIE_RESPONSE = of("cookie_response");
        public static final PacketType<ServerboundPacket> CUSTOM_CLICK_ACTION = of("custom_click_action");
        public static final PacketType<ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload>
                CUSTOM_PAYLOAD = of("custom_payload");
        public static final PacketType<EditBook> EDIT_BOOK = of("edit_book");
        public static final PacketType<Interact> INTERACT = of("interact");
        public static final PacketType<ServerboundPacket> JIGSAW_GENERATE = of("jigsaw_generate");
        public static final PacketType<ac.rook.protocol.packet.common.serverbound.ServerboundKeepAlive> KEEP_ALIVE =
                of("keep_alive");
        public static final PacketType<LockDifficulty> LOCK_DIFFICULTY = of("lock_difficulty");
        public static final PacketType<MovePlayerPosition> MOVE_PLAYER_POS = of("move_player_pos");
        public static final PacketType<MovePlayerPositionRotation> MOVE_PLAYER_POS_ROT = of("move_player_pos_rot");
        public static final PacketType<MovePlayerRotation> MOVE_PLAYER_ROT = of("move_player_rot");
        public static final PacketType<MovePlayerStatusOnly> MOVE_PLAYER_STATUS_ONLY = of("move_player_status_only");
        public static final PacketTypes<MovePlayer> MOVE_PLAYER =
                PacketTypes.of(MOVE_PLAYER_POS, MOVE_PLAYER_POS_ROT, MOVE_PLAYER_ROT, MOVE_PLAYER_STATUS_ONLY);
        public static final PacketType<ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle>
                MOVE_VEHICLE = of("move_vehicle");
        public static final PacketType<PaddleBoat> PADDLE_BOAT = of("paddle_boat");
        public static final PacketType<PickItemFromBlock> PICK_ITEM_FROM_BLOCK = of("pick_item_from_block");
        public static final PacketType<PickItemFromEntity> PICK_ITEM_FROM_ENTITY = of("pick_item_from_entity");
        public static final PacketType<PingRequest> PING_REQUEST = of("ping_request");
        public static final PacketType<PlaceRecipe> PLACE_RECIPE = of("place_recipe");
        public static final PacketType<ac.rook.protocol.packet.play.serverbound.player.ServerboundPlayerAbilities>
                PLAYER_ABILITIES = of("player_abilities");
        public static final PacketType<PlayerAction> PLAYER_ACTION = of("player_action");
        public static final PacketType<PlayerCommand> PLAYER_COMMAND = of("player_command");
        public static final PacketType<PlayerInput> PLAYER_INPUT = of("player_input");
        public static final PacketType<PlayerLoaded> PLAYER_LOADED = of("player_loaded");
        public static final PacketType<Pong> PONG = of("pong");
        public static final PacketType<Punch> PUNCH = of("punch");
        public static final PacketType<ServerboundPacket> RECIPE_BOOK_CHANGE_SETTINGS =
                of("recipe_book_change_settings");
        public static final PacketType<ServerboundPacket> RECIPE_BOOK_SEEN_RECIPE = of("recipe_book_seen_recipe");
        public static final PacketType<RenameItem> RENAME_ITEM = of("rename_item");
        public static final PacketType<ServerboundResourcePack> RESOURCE_PACK = of("resource_pack");
        public static final PacketType<ServerboundPacket> SEEN_ADVANCEMENTS = of("seen_advancements");
        public static final PacketType<SelectTrade> SELECT_TRADE = of("select_trade");
        public static final PacketType<SetBeacon> SET_BEACON = of("set_beacon");
        public static final PacketType<SetCarriedItem> SET_CARRIED_ITEM = of("set_carried_item");
        public static final PacketType<ServerboundPacket> SET_COMMAND_BLOCK = of("set_command_block");
        public static final PacketType<ServerboundPacket> SET_COMMAND_MINECART = of("set_command_minecart");
        public static final PacketType<SetCreativeModeSlot> SET_CREATIVE_MODE_SLOT = of("set_creative_mode_slot");
        public static final PacketType<ServerboundPacket> SET_GAME_RULE = of("set_game_rule");
        public static final PacketType<ServerboundPacket> SET_JIGSAW_BLOCK = of("set_jigsaw_block");
        public static final PacketType<ServerboundPacket> SET_STRUCTURE_BLOCK = of("set_structure_block");
        public static final PacketType<ServerboundPacket> SET_TEST_BLOCK = of("set_test_block");
        public static final PacketType<ac.rook.protocol.packet.play.serverbound.inventory.screen.ServerboundSignUpdate>
                SIGN_UPDATE = of("sign_update");
        public static final PacketType<SpectateEntity> SPECTATE_ENTITY = of("spectate_entity");
        public static final PacketType<SpectatorAction> SPECTATOR_ACTION = of("spectator_action");
        public static final PacketType<Swing> SWING = of("swing");
        public static final PacketType<TeleportToEntity> TELEPORT_TO_ENTITY = of("teleport_to_entity");
        public static final PacketType<ServerboundPacket> TEST_INSTANCE_BLOCK_ACTION = of("test_instance_block_action");
        public static final PacketType<UseItem> USE_ITEM = of("use_item");
        public static final PacketType<UseItemOn> USE_ITEM_ON = of("use_item_on");

        private static final List<PacketType<? extends ServerboundPacket>> TYPES = List.of(
                ACCEPT_TELEPORTATION,
                ATTACK,
                BUNDLE_ITEM_SELECTED,
                CHANGE_DIFFICULTY,
                CHANGE_GAME_MODE,
                CHAT,
                CHAT_ACK,
                CHAT_COMMAND,
                CHAT_COMMAND_SIGNED,
                CHAT_SESSION_UPDATE,
                CHUNK_BATCH_RECEIVED,
                CLIENT_COMMAND,
                CLIENT_INFORMATION,
                CLIENT_TICK_END,
                COMMAND_SUGGESTION,
                CONFIGURATION_ACKNOWLEDGED,
                CONTAINER_BUTTON_CLICK,
                CONTAINER_CLICK,
                CONTAINER_CLOSE,
                CONTAINER_SLOT_STATE_CHANGED,
                COOKIE_RESPONSE,
                CUSTOM_CLICK_ACTION,
                CUSTOM_PAYLOAD,
                EDIT_BOOK,
                INTERACT,
                JIGSAW_GENERATE,
                KEEP_ALIVE,
                LOCK_DIFFICULTY,
                MOVE_PLAYER_POS,
                MOVE_PLAYER_POS_ROT,
                MOVE_PLAYER_ROT,
                MOVE_PLAYER_STATUS_ONLY,
                MOVE_VEHICLE,
                PADDLE_BOAT,
                PICK_ITEM_FROM_BLOCK,
                PICK_ITEM_FROM_ENTITY,
                PING_REQUEST,
                PLACE_RECIPE,
                PLAYER_ABILITIES,
                PLAYER_ACTION,
                PLAYER_COMMAND,
                PLAYER_INPUT,
                PLAYER_LOADED,
                PONG,
                PUNCH,
                RECIPE_BOOK_CHANGE_SETTINGS,
                RECIPE_BOOK_SEEN_RECIPE,
                RENAME_ITEM,
                RESOURCE_PACK,
                SEEN_ADVANCEMENTS,
                SELECT_TRADE,
                SET_BEACON,
                SET_CARRIED_ITEM,
                SET_COMMAND_BLOCK,
                SET_COMMAND_MINECART,
                SET_CREATIVE_MODE_SLOT,
                SET_GAME_RULE,
                SET_JIGSAW_BLOCK,
                SET_STRUCTURE_BLOCK,
                SET_TEST_BLOCK,
                SIGN_UPDATE,
                SPECTATE_ENTITY,
                SPECTATOR_ACTION,
                SWING,
                TELEPORT_TO_ENTITY,
                TEST_INSTANCE_BLOCK_ACTION,
                USE_ITEM,
                USE_ITEM_ON);

        private Serverbound() {}

        public static List<PacketType<? extends ServerboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ServerboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.PLAY, PacketFlow.SERVERBOUND);
        }
    }
}
