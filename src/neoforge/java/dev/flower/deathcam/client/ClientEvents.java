package dev.flower.deathcam.client;

import dev.flower.deathcam.client.hud.OperationHints.Client;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "deathcam", value = Dist.CLIENT)
public final class ClientEvents {
    public static boolean requestWatchTime(int seconds) {
        dev.flower.deathcam.DeathCam.requestWatchTime(seconds);
        return true;
    }

    @EventBusSubscriber(modid = "deathcam", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            Client.register(event::register);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        Playback.logout();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Client.tick();
        Playback.preference();
    }

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening event) {
        var next = Playback.opening(event.getNewScreen());
        if (next == event.getNewScreen()) return;
        if (next == Minecraft.getInstance().screen) event.setCanceled(true);
        else event.setNewScreen(next);
    }

    @SubscribeEvent
    public static void keyboard(InputEvent.Key event) {
        Client.keyboard(event.getKey(), event.getScanCode(), event.getAction());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (Client.mouse(event.getButton(), event.getAction())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void overlay(RenderGuiLayerEvent.Pre event) {
        if (Playback.current() != null && event.getName().getNamespace().equals("minecraft")) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void effects(RenderBlockScreenEffectEvent event) {
        if (Playback.current() != null) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        event.setFOV(Playback.fov(event.getFOV()));
    }

    @SubscribeEvent
    public static void labels(RenderNameTagEvent event) {
        if (Playback.current() != null) event.setCanRender(TriState.FALSE);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void begin(RenderGuiEvent.Pre event) {
        Client.beginFrame();
    }

    @SubscribeEvent
    public static void hints(RenderGuiEvent.Post event) {
        Playback.hints();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void finish(RenderGuiEvent.Post event) {
        Client.draw(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && Playback.current() != null) {
            Playback.draw(new WorldFrame(event.getPoseStack(), event.getCamera().getPosition()));
        }
    }
}
