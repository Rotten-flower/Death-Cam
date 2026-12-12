package dev.flower.deathcam.client;

import dev.flower.deathcam.network.Fatality;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Framing {
    public record View(Vec3 position, float yaw, float pitch) {}

    private static final double CUT = 0.43;
    private static final double ARRIVAL = 0.68;
    private final Minecraft client = Minecraft.getInstance();
    private final Fatality death;
    private final View eyes;
    private Vec3 lastFocus;
    private Vec3 previous;
    private double lastTime;
    private double angle = Double.NaN;
    private double drag;
    private double elevation;
    private boolean cut;
    private boolean planned;
    private boolean following;

    Framing(Fatality death, View eyes) {
        this.death = death;
        this.eyes = eyes;
        if (death.subject() != null && death.subject().focus().distanceToSqr(death.position()) < 24 * 24
                && client.level.hasChunkAt(BlockPos.containing(death.subject().focus()))) {
            lastFocus = death.subject().focus();
        }
    }

    static double ease(double value) {
        double amount = Mth.clamp(value, 0, 1);
        return amount * amount * (3 - 2 * amount);
    }

    void rotate(double horizontal, double vertical) {
        drag -= horizontal * 0.012;
        elevation = Mth.clamp(elevation + vertical * 0.02, -1.3, 4);
    }

    void reset() {
        previous = null;
        angle = Double.NaN;
        drag = elevation = 0;
    }

    double fade(double time) {
        return cut ? 1 - ease(Math.abs(time - CUT) / 0.13) : 0;
    }

    View frame(String mode, Entity actor, float partial, double time) {
        boolean track = actor != null && !mode.equals("victim");
        if (track != following) {
            reset();
            following = track;
        }
        Vec3 focus;
        if (track) {
            focus = actor.getPosition(partial).add(0, actor.getBbHeight() * 0.58, 0);
            lastFocus = focus;
        } else if (actor == null && lastFocus != null && client.level.hasChunkAt(BlockPos.containing(lastFocus))) {
            focus = lastFocus;
        } else {
            focus = sceneFocus();
        }
        if (!planned) {
            cut = track && (eyes.position().distanceToSqr(focus) > 49 || blocked(eyes.position(), focus));
            planned = true;
        }
        if (time <= 0.14) return eyes;
        if (track && mode.equals("eyes")) return new View(actor.getEyePosition(partial), yaw(actor, partial), actor.getViewXRot(partial));
        if (track && mode.equals("shoulder")) {
            Vec3 head = actor.getEyePosition(partial);
            Vec3 forward = Vec3.directionFromRotation(actor.getViewXRot(partial), yaw(actor, partial));
            Vec3 side = forward.cross(new Vec3(0, 1, 0)).normalize();
            return look(clip(head, head.subtract(forward.scale(3.1)).add(side.scale(0.78)).add(0, 0.6, 0)),
                    head.add(forward.scale(4)));
        }
        Vec3 destination = orbit(focus, track ? actor : null, time);
        Vec3 deathPoint = death.position().add(0, 0.55, 0);
        if (cut && time < CUT) {
            Vec3 away = Vec3.directionFromRotation(0, eyes.yaw()).scale(-1.75);
            Vec3 pullback = clip(eyes.position(), deathPoint.add(away).add(0, 1.45, 0));
            float blend = (float) ease((time - 0.14) / (CUT - 0.14));
            return turn(eyes.position().lerp(pullback, blend), focus, blend);
        }
        if (!cut && time < ARRIVAL) {
            float blend = (float) ease((time - 0.14) / (ARRIVAL - 0.14));
            Vec3 position = clip(focus, eyes.position().lerp(destination, blend));
            return turn(position, focus, (float) ease((time - 0.14) / 0.34));
        }
        return look(destination, focus);
    }

    private Vec3 sceneFocus() {
        Vec3 focus = death.position().add(0, 0.55, 0);
        switch (death.kind()) {
            case EXPLOSION -> focus = focus.lerp(death.origin(), 0.45);
            case VOID -> focus = new Vec3(focus.x, Math.max(focus.y, client.level.getMinBuildHeight() + 0.5), focus.z);
            case FLUID -> {
                for (int step = 0; step < 12 && !client.level.getFluidState(BlockPos.containing(focus)).isEmpty(); step++) {
                    focus = focus.add(0, 1, 0);
                }
            }
            default -> { }
        }
        return focus;
    }

    private Vec3 orbit(Vec3 focus, Entity actor, double time) {
        boolean high = actor == null && (death.kind() == Fatality.Kind.FALL || death.kind() == Fatality.Kind.VOID);
        double radius = actor == null ? 3.6 : Mth.clamp(2.25 + actor.getBbHeight() * 0.62, 2.7, 7);
        double height = (high ? 5.2 : actor == null ? 1.65 : 0.85) + elevation;
        double sweep = time * 0.22 + drag;
        if (Double.isNaN(angle) || clip(focus, offset(focus, angle + sweep, radius, height)).distanceToSqr(focus) < 1.4) {
            Vec3 axis = eyes.position().subtract(focus);
            double bearing = Math.atan2(axis.z, axis.x);
            double best = -Double.MAX_VALUE;
            for (int index = 0; index < 12; index++) {
                double direction = bearing + index * Math.PI / 6;
                Vec3 option = clip(focus, offset(focus, direction, radius, height));
                double score = option.distanceTo(focus) + Math.cos(direction - bearing) * 0.45;
                if (actor != null && axis.lengthSqr() < 36) {
                    score -= Math.abs(Math.cos(direction - bearing)) * 1.3;
                    if (blocked(option, death.position().add(0, 0.45, 0))) score -= 1.8;
                }
                if (score > best) {
                    best = score;
                    angle = direction - sweep;
                }
            }
        }
        Vec3 desired = offset(focus, angle + sweep, radius, height);
        if (previous != null && previous.distanceToSqr(desired) < 64) {
            desired = previous.lerp(desired, 1 - Math.exp(-14 * Math.max(0, time - lastTime)));
        }
        lastTime = time;
        previous = clip(focus, desired);
        return previous;
    }

    private View turn(Vec3 position, Vec3 focus, float blend) {
        View shot = look(position, focus);
        return new View(position, Mth.rotLerp(blend, eyes.yaw(), shot.yaw()), Mth.lerp(blend, eyes.pitch(), shot.pitch()));
    }

    private static Vec3 offset(Vec3 focus, double angle, double radius, double height) {
        return focus.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    private static float yaw(Entity actor, float partial) {
        return actor instanceof Mob mob ? Mth.rotLerp(partial, mob.yHeadRotO, mob.yHeadRot) : actor.getViewYRot(partial);
    }

    private static View look(Vec3 point, Vec3 focus) {
        Vec3 delta = focus.subtract(point);
        return new View(point, (float) Math.toDegrees(Math.atan2(-delta.x, delta.z)),
                (float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())));
    }

    private HitResult ray(Vec3 from, Vec3 to) {
        return client.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, client.player));
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        return ray(from, to).getType() != HitResult.Type.MISS;
    }

    private Vec3 clip(Vec3 from, Vec3 to) {
        HitResult hit = ray(from, to);
        if (hit.getType() == HitResult.Type.MISS) return to;
        return from.add(to.subtract(from).normalize().scale(Math.max(0, from.distanceTo(hit.getLocation()) - 0.28)));
    }
}
