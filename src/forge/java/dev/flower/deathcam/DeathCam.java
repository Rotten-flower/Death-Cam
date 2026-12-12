package dev.flower.deathcam;

import dev.flower.deathcam.client.Playback;
import dev.flower.deathcam.network.Fatality;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod(DeathCam.ID)
public final class DeathCam {
    public static final String ID = "deathcam";
    private final Map<ServerPlayer, Integer> trackingUntil = new IdentityHashMap<>();
    private final Map<UUID, Integer> preferences = new HashMap<>();
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ID, "scene"), () -> "3", "3"::equals, "3"::equals);

    public DeathCam(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, Settings.SPEC);
        CHANNEL.messageBuilder(Fatality.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Fatality::write).decoder(Fatality::read)
                .consumerMainThread((message, network) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> Playback.receive(message))).add();
        CHANNEL.messageBuilder(WatchTime.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((message, buffer) -> buffer.writeByte(message.seconds()))
                .decoder(buffer -> new WatchTime(buffer.readUnsignedByte()))
                .consumerMainThread((message, network) -> {
                    ServerPlayer sender = network.get().getSender();
                    if (sender != null && message.seconds() <= Settings.MAX_SECONDS) {
                        preferences.put(sender.getUUID(), message.seconds());
                    }
                }).add();
        if (ModList.get().isLoaded("killreplay")) {
            context.getModEventBus().addListener(this::offerFollow);
            context.getModEventBus().addListener(this::acceptReplay);
        } else {
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDeath);
        }
        MinecraftForge.EVENT_BUS.addListener(this::maintainTracking);
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) preferences.remove(player.getUUID());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            trackingUntil.clear();
            preferences.clear();
        });
    }

    private record WatchTime(int seconds) {}

    public static void requestWatchTime(int seconds) {
        CHANNEL.sendToServer(new WatchTime(seconds));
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
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), death);
        return true;
    }

    private void maintainTracking(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || trackingUntil.isEmpty()) return;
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
