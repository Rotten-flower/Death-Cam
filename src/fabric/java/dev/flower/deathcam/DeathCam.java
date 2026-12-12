package dev.flower.deathcam;

import dev.flower.deathcam.network.Fatality;
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.fml.config.ModConfig;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;

public final class DeathCam implements ModInitializer {
    public static final String ID = "deathcam";
    public static final ResourceLocation SCENE = new ResourceLocation(ID, "scene");
    public static final ResourceLocation WATCH = new ResourceLocation(ID, "watch_time");
    private static final Map<ServerPlayer, Integer> trackingUntil = new IdentityHashMap<>();
    private static final Map<UUID, Integer> preferences = new HashMap<>();
    private static final boolean REPLAY = FabricLoader.getInstance().isModLoaded("killreplay");

    @Override
    public void onInitialize() {
        ForgeConfigRegistry.INSTANCE.register(ID, ModConfig.Type.CLIENT, Settings.SPEC);
        Settings.replayEnabled = FabricLoader.getInstance().getEntrypoints("killreplay:enabled", BooleanSupplier.class)
                .stream().findFirst().orElse(() -> false);
        ServerPlayNetworking.registerGlobalReceiver(WATCH, (server, player, listener, buffer, sender) -> {
            int seconds = buffer.readUnsignedByte();
            if (seconds <= Settings.MAX_SECONDS) server.execute(() -> {
                if (server.getPlayerList().getPlayer(player.getUUID()) == player) preferences.put(player.getUUID(), seconds);
            });
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> preferences.remove(handler.player.getUUID()));
        ServerTickEvents.START_SERVER_TICK.register(DeathCam::track);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            trackingUntil.clear();
            preferences.clear();
        });
    }

    public static void onDeath(ServerPlayer player, DamageSource source) {
        if (player.connection == null || player.level().getLevelData().isHardcore()
                || player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)) return;
        if (!REPLAY) follow(player, source);
    }

    public static boolean follow(ServerPlayer player, DamageSource damage) {
        int seconds = preferences.getOrDefault(player.getUUID(), REPLAY ? 0 : 3);
        if (seconds == 0 || !ServerPlayNetworking.canSend(player, SCENE)) return false;
        Fatality death = Fatality.capture(player, damage);
        if (death.subject() != null) trackingUntil.put(player, player.server.getTickCount() + 20 * (seconds + 1));
        var buffer = PacketByteBufs.create();
        death.write(buffer);
        ServerPlayNetworking.send(player, SCENE, buffer);
        return true;
    }

    private static void track(MinecraftServer server) {
        if (trackingUntil.isEmpty()) return;
        trackingUntil.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            if (player.server != server || server.getTickCount() >= entry.getValue() || !player.isDeadOrDying()
                    || player.isRemoved() || server.getPlayerList().getPlayer(player.getUUID()) != player) return true;
            if (player.deathTime >= 19) player.deathTime = 18;
            return false;
        });
    }
}
