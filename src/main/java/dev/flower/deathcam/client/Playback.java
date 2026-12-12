package dev.flower.deathcam.client;

import dev.flower.deathcam.DeathCam;
import dev.flower.deathcam.Settings;
import dev.flower.deathcam.client.hud.OperationHints;
import dev.flower.deathcam.network.Fatality;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public final class Playback {
    private static Fatality pending;
    private static LocalPlayer recipient;
    private static int requested = -1;

    public static void preference() {
        if (Minecraft.getInstance().player == null) return;
        int duration = Settings.active() ? Settings.SECONDS.get() : 0;
        if (duration == requested) return;
        if (ClientEvents.requestWatchTime(duration)) requested = duration;
    }

    public static void receive(Fatality message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && message.victim() == player.getId() && Settings.active()) {
            pending = message;
            recipient = player;
        }
    }

    public static void logout() {
        requested = -1;
        pending = null;
        recipient = null;
    }

    public static Screen opening(Screen screen) {
        if (!(screen instanceof DeathScreen) || screen instanceof Scene) return screen;
        if (pending != null && recipient == Minecraft.getInstance().player) {
            Scene next = new Scene(recipient, pending);
            pending = null;
            recipient = null;
            return next;
        }
        Scene active = current();
        return active != null && !active.sent ? active : screen;
    }

    public static Scene current() {
        Minecraft client = Minecraft.getInstance();
        return client.screen instanceof Scene scene && client.player == scene.player ? scene : null;
    }

    public static boolean hide(Entity entity) {
        Scene scene = current();
        return scene != null && scene.hidden(entity);
    }

    public static double fov(double original) {
        Scene scene = current();
        return scene == null ? original : scene.fov(Minecraft.getInstance().options.fov().get());
    }

    public static void hints() {
        Scene scene = current();
        if (scene == null || scene.sent || !Settings.HINTS.get()) return;
        OperationHints.submit(DeathCam.ID + ":skip", 10, 0, List.of("key.keyboard.space"),
                Component.translatable(DeathCam.ID + ".skip"), true, 0xFFFFFFFF);
        if (scene.switchable()) {
            OperationHints.submit(DeathCam.ID + ":mode", 10, 1, scene.label(), true, 0xFFFFFFFF,
                    Minecraft.getInstance().options.keyTogglePerspective);
        }
    }

    public static void draw(WorldFrame frame) {
        Scene scene = current();
        if (scene != null) scene.draw(frame);
    }
}
