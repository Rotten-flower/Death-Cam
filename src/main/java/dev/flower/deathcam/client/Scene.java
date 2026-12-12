package dev.flower.deathcam.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.flower.deathcam.DeathCam;
import dev.flower.deathcam.Settings;
import dev.flower.deathcam.client.compat.YsmAppearance;
import dev.flower.deathcam.network.Fatality;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class Scene extends DeathScreen {
    private static final ResourceLocation VIGNETTE = ResourceLocation.tryParse("textures/misc/vignette.png");
    final LocalPlayer player;
    private final Fatality death;
    private final Framing framing;
    private final RemotePlayer body;
    private final int deathAge;
    private final long start = Util.getMillis();
    private final double duration = Settings.SECONDS.get();
    private String mode = Settings.VIEW.get().name().toLowerCase(java.util.Locale.ROOT);
    boolean sent;
    private long requested;

    Scene(LocalPlayer player, Fatality death) {
        super(null, false);
        this.player = player;
        this.death = death;
        framing = new Framing(death, new Framing.View(player.getEyePosition(), player.getYRot(), player.getXRot()));
        body = new RemotePlayer(Minecraft.getInstance().level, player.getGameProfile());
        deathAge = player.tickCount;
        YsmAppearance.copy(player, body);
        body.setHealth(0);
        body.setPos(death.position());
        body.setYRot(player.getYRot());
        body.yBodyRot = body.yBodyRotO = player.yBodyRot;
        body.yHeadRot = body.yHeadRotO = player.yHeadRot;
        body.setOldPosAndRot();
        body.setPose(Pose.STANDING);
        for (EquipmentSlot slot : EquipmentSlot.values()) body.setItemSlot(slot, player.getItemBySlot(slot).copy());
    }

    @Override protected void init() {}
    @Override public boolean isPauseScreen() { return false; }

    private double elapsed() {
        return (Util.getMillis() - start) / 1000.0;
    }

    @Override
    public void tick() {
        if (minecraft.player != player) {
            minecraft.setScreen(null);
        } else if (!sent && elapsed() >= duration) {
            respawn();
        } else if (sent && Util.getMillis() - requested > 5000) {
            minecraft.setScreen(new DeathScreen(death.cause(), false));
        }
    }

    private void respawn() {
        if (sent || player != minecraft.player) return;
        sent = true;
        requested = Util.getMillis();
        player.respawn();
    }

    private Entity target() {
        Fatality.Subject subject = death.subject();
        if (subject == null) return null;
        Entity entity = player.level().getEntity(subject.id());
        if (entity == null || entity == player || !entity.getUUID().equals(subject.uuid())
                || !entity.isAlive() || entity.isInvisibleTo(player) || entity.isSpectator()) return null;
        return player.level().hasChunkAt(entity.blockPosition()) ? entity : null;
    }

    private List<String> modes() {
        Entity target = target();
        if (target == null) return List.of("victim");
        return target instanceof LivingEntity ? List.of("orbit", "eyes", "shoulder", "victim") : List.of("orbit", "victim");
    }

    private String selected() {
        List<String> available = modes();
        return available.contains(mode) ? mode : available.get(0);
    }

    boolean switchable() { return elapsed() >= 0.74 && modes().size() > 1; }

    double fov(double base) { return Settings.IMPACT.get() ? base - 5 * (1 - Framing.ease(elapsed() / 0.36)) : base; }

    public float ambientVolume() {
        if (!Settings.IMPACT.get()) return 1;
        double time = elapsed();
        double fade = Framing.ease((time - 0.13) / 0.13) * (1 - Framing.ease((time - 0.40) / 0.34));
        return (float) (1 - 0.55 * fade);
    }

    Component label() { return Component.translatable(DeathCam.ID + ".switch"); }

    private void cycle() {
        if (!switchable()) return;
        List<String> available = modes();
        mode = available.get((available.indexOf(selected()) + 1) % available.size());
        framing.reset();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE && elapsed() > 0.18) respawn();
        else if (minecraft.options.keyTogglePerspective.matches(key, scan)) cycle();
        return true;
    }

    @Override
    public boolean mouseClicked(double left, double top, int button) {
        if (minecraft.options.keyTogglePerspective.matchesMouse(button)) cycle();
        return true;
    }

    @Override
    public boolean mouseDragged(double left, double top, int button, double horizontal, double vertical) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) framing.rotate(horizontal, vertical);
        return true;
    }

    private float partialTick;

    public float partialTick() { return partialTick; }

    public Framing.View camera(float partial) {
        partialTick = partial;
        return framing.frame(selected(), target(), partial, elapsed());
    }

    public AbstractClientPlayer hands() {
        return elapsed() >= 0.74 && selected().equals("eyes") && target() instanceof AbstractClientPlayer attacker ? attacker : null;
    }

    public float animation(float partial) { return partial; }

    boolean hidden(Entity entity) {
        return entity == player || (mode.equals("eyes") && entity == target());
    }

    void draw(WorldFrame frame) {
        if (!Settings.BODY.get()) return;
        double age = elapsed() * 20;
        body.deathTime = Mth.clamp((int) age + 1, 1, 20);
        body.tickCount = deathAge + (int) age;
        if (age >= 4) drawEntity(frame, body, (float) (age % 1));
        minecraft.renderBuffers().bufferSource().endBatch();
    }

    private void drawEntity(WorldFrame frame, Entity entity, float partial) {
        EntityRenderDispatcher renderer = minecraft.getEntityRenderDispatcher();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 delta = entity.position().subtract(frame.camera());
        renderer.render(entity, delta.x, delta.y, delta.z, entity.getYRot(), partial,
                frame.pose(), buffers, renderer.getPackedLightCoords(entity, partial));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        double time = elapsed();
        double remaining = Math.max(0, duration - time);
        double impact = 1 - Framing.ease(time / 0.53);
        if (impact > 0 && Settings.IMPACT.get()) {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                    GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
            graphics.setColor((float) (0.40 * impact), (float) (0.58 * impact), (float) (0.63 * impact), 1);
            graphics.blit(VIGNETTE, 0, 0, width, height, 0, 0, 256, 256, 256, 256);
            graphics.setColor(1, 1, 1, 1);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
        double opacity = Math.max(framing.fade(time), Framing.ease(1 - remaining / 0.22));
        if (sent) opacity = 0.78;
        if (opacity > 0) graphics.fill(0, 0, width, height, ((int) (opacity * 228)) << 24);
        if (minecraft.options.hideGui || !Settings.HUD.get()) return;
        int center = width / 2;
        int bottom = height - 28;
        boolean tracking = time >= 0.5 && target() != null && !mode.equals("victim");
        Component title = tracking ? Component.translatable(DeathCam.ID + ".following", death.subject().name())
                : Component.translatable(DeathCam.ID + (time < 0.5 ? ".eliminated" : ".live"));
        graphics.drawCenteredString(font, font.substrByWidth(title, width - 32).getString(), center, 18,
                time < 0.5 ? 0xFFFFC7AA : 0xFFE2E7E9);
        Component text = sent ? Component.translatable(DeathCam.ID + ".wait")
                : Component.translatable(DeathCam.ID + ".respawn", (int) Math.ceil(remaining));
        graphics.drawCenteredString(font, text, center, bottom, 0xFFE4E7EB);
        graphics.drawCenteredString(font, font.substrByWidth(death.cause(), width - 32).getString(),
                center, bottom - 15, 0xFFFFFFFF);
        graphics.fill(center - 52, bottom + 13, center + 52, bottom + 14, 0x55555555);
        graphics.fill(center - 52, bottom + 13, center - 52 + (int) (104 * remaining / duration), bottom + 14, 0xFFF4F4F4);
    }
}
