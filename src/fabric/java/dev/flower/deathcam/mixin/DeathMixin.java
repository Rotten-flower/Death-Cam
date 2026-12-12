package dev.flower.deathcam.mixin;

import net.minecraft.server.level.ServerPlayer;
import dev.flower.deathcam.DeathCam;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class DeathMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void deathcam$death(DamageSource damage, CallbackInfo info) {
        DeathCam.onDeath((ServerPlayer) (Object) this, damage);
    }
}
