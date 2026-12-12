package dev.flower.deathcam.network;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public record Fatality(int victim, Subject subject, Vec3 position, Vec3 origin, Kind kind, Component cause) {
    public enum Kind { SCENE, EXPLOSION, FALL, VOID, FLUID }

    public record Subject(int id, UUID uuid, Vec3 focus, Component name) {}

    public static Fatality capture(ServerPlayer player, DamageSource damage) {
        Entity direct = damage.getDirectEntity();
        Entity target = damage.getEntity();
        if (direct instanceof Projectile projectile && projectile.getOwner() != null) {
            target = projectile.getOwner();
        } else if (direct instanceof PrimedTnt tnt && tnt.getOwner() != null) {
            target = tnt.getOwner();
        } else if (direct instanceof FallingBlockEntity || target == null) {
            target = direct;
        }
        for (int depth = 0; depth < 4 && target instanceof Projectile parent; depth++) target = parent.getOwner();
        if (target instanceof Projectile || target instanceof PrimedTnt) target = null;
        Vec3 origin = damage.getSourcePosition();
        if (origin == null || origin.distanceToSqr(player.position()) > 24 * 24) origin = player.position();
        Kind kind = damage.is(DamageTypes.FELL_OUT_OF_WORLD) ? Kind.VOID
                : damage.is(DamageTypeTags.IS_EXPLOSION) ? Kind.EXPLOSION
                : damage.is(DamageTypeTags.IS_FALL) ? Kind.FALL
                : damage.is(DamageTypes.LAVA) || damage.is(DamageTypes.DROWN) ? Kind.FLUID : Kind.SCENE;
        Subject subject = target == null || target == player || target.level() != player.level()
                || target.isInvisibleTo(player) || target.isSpectator() || !target.isAlive() ? null
                : new Subject(target.getId(), target.getUUID(), target.position().add(0, target.getBbHeight() * 0.58, 0),
                        target.getDisplayName());
        return new Fatality(player.getId(), subject, player.position(), origin, kind, player.getCombatTracker().getDeathMessage());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeInt(victim).writeBoolean(subject != null);
        if (subject != null) {
            buffer.writeInt(subject.id());
            buffer.writeUUID(subject.uuid());
            writePoint(buffer, subject.focus());
            Messages.write(buffer, subject.name());
        }
        writePoint(buffer, position);
        writePoint(buffer, origin);
        buffer.writeEnum(kind);
        Messages.write(buffer, cause);
    }

    public static Fatality read(FriendlyByteBuf buffer) {
        int victim = buffer.readInt();
        Subject subject = buffer.readBoolean()
                ? new Subject(buffer.readInt(), buffer.readUUID(), point(buffer), Messages.read(buffer)) : null;
        return new Fatality(victim, subject, point(buffer), point(buffer), buffer.readEnum(Kind.class), Messages.read(buffer));
    }

    private static void writePoint(FriendlyByteBuf buffer, Vec3 point) {
        buffer.writeDouble(point.x).writeDouble(point.y).writeDouble(point.z);
    }

    private static Vec3 point(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
}
