package dev.flower.deathcam.mixin;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import dev.flower.deathcam.client.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
abstract class EffectsMixin {
    @Inject(method = "renderScreenEffect", at = @At("HEAD"), cancellable = true)
    private static void deathcam$effects(CallbackInfo info) {
        if (Playback.current() != null) info.cancel();
    }
}
