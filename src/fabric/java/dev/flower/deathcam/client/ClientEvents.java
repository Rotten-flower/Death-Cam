package dev.flower.deathcam.client;

import dev.flower.deathcam.DeathCam;
import dev.flower.deathcam.client.hud.OperationHints.Client;
import dev.flower.deathcam.network.Fatality;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

public final class ClientEvents implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Client.register(KeyBindingHelper::registerKeyBinding);
        ClientPlayNetworking.registerGlobalReceiver(DeathCam.SCENE, (client, listener, buffer, sender) -> {
            Fatality message = Fatality.read(buffer);
            client.execute(() -> {
                if (client.getConnection() == listener) Playback.receive(message);
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(Playback::logout));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Client.tick();
            Playback.preference();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (Playback.current() != null) Playback.draw(new WorldFrame(context.matrixStack(), context.camera().getPosition()));
        });
    }

    public static boolean requestWatchTime(int seconds) {
        if (!ClientPlayNetworking.canSend(DeathCam.WATCH)) return false;
        var buffer = PacketByteBufs.create();
        buffer.writeByte(seconds);
        ClientPlayNetworking.send(DeathCam.WATCH, buffer);
        return true;
    }
}
