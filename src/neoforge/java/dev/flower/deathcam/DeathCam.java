package dev.flower.deathcam;

import dev.flower.deathcam.client.Playback;
import dev.flower.deathcam.network.Fatality;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.common.Mod;

@Mod(DeathCam.ID)
public final class DeathCam {
    public static final String ID = "deathcam";
    private final Map<ServerPlayer, Integer> trackingUntil = new IdentityHashMap<>();
    private final Map<UUID, Integer> preferences = new HashMap<>();

    private record ScenePacket(Fatality scene) implements CustomPacketPayload {
        static final Type<ScenePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "scene"));
        @Override public Type<ScenePacket> type() { return TYPE; }
    }

    private void packets(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(ScenePacket.TYPE, StreamCodec.of((buffer, packet) -> packet.scene().write(buffer),
                buffer -> new ScenePacket(Fatality.read(buffer))), (packet, context) -> Playback.receive(packet.scene()));
        registrar.playToServer(WatchTime.TYPE, StreamCodec.of((buffer, packet) -> buffer.writeByte(packet.seconds()),
                buffer -> new WatchTime(buffer.readUnsignedByte())), (packet, context) -> {
            if (packet.seconds() <= Settings.MAX_SECONDS) preferences.put(context.player().getUUID(), packet.seconds());
        });
    }

    public DeathCam(IEventBus bus, ModContainer context) {
        context.registerConfig(ModConfig.Type.CLIENT, Settings.SPEC);
        bus.addListener(this::packets);
        if (ModList.get().isLoaded("killreplay")) {
            bus.addListener(this::offerFollow);
            bus.addListener(this::acceptReplay);
        } else {
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDeath);
        }
        NeoForge.EVENT_BUS.addListener(this::maintainTracking);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) preferences.remove(player.getUUID());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            trackingUntil.clear();
            preferences.clear();
        });
    }

    private record WatchTime(int seconds) implements CustomPacketPayload {
        static final Type<WatchTime> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "watch_time"));
        @Override public Type<WatchTime> type() { return TYPE; }
    }

    public static void requestWatchTime(int seconds) {
        PacketDistributor.sendToServer(new WatchTime(seconds));
    }

    private void offerFollow(InterModEnqueueEvent event) {
        InterModComms.sendTo("killreplay", "follow", () -> (BiPredicate<ServerPlayer, DamageSource>) this::follow);
    }

    private void acceptReplay(InterModProcessEvent event) {
        event.getIMCStream("replayEnabled"::equals).filter(message -> message.getSenderModId().equals("killreplay"))
                .forEach(message -> Settings.replayEnabled = message.<BooleanSupplier>getMessageSupplier().get());
    }

    private void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.connection == null
                || player.level().getLevelData().isHardcore()
                || player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)) return;
        follow(player, event.getSource());
    }

    private boolean follow(ServerPlayer player, DamageSource damage) {
        int seconds = preferences.getOrDefault(player.getUUID(), ModList.get().isLoaded("killreplay") ? 0 : 3);
        if (seconds == 0) return false;
        Fatality death = Fatality.capture(player, damage);
        if (death.subject() != null) trackingUntil.put(player, player.server.getTickCount() + 20 * (seconds + 1));
        PacketDistributor.sendToPlayer(player, new ScenePacket(death));
        return true;
    }

    private void maintainTracking(net.neoforged.neoforge.event.tick.ServerTickEvent.Pre event) {
        if (trackingUntil.isEmpty()) return;
        var server = event.getServer();
        trackingUntil.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            if (player.server != server || server.getTickCount() >= entry.getValue() || !player.isDeadOrDying()
                    || player.isRemoved() || server.getPlayerList().getPlayer(player.getUUID()) != player) return true;
            if (player.deathTime >= 19) player.deathTime = 18;
            return false;
        });
    }
}
