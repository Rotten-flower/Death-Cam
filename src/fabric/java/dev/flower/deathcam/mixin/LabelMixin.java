package dev.flower.deathcam.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import dev.flower.deathcam.client.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class LabelMixin {
    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void deathcam$name(CallbackInfo info) {
        if (Playback.current() != null) info.cancel();
    }
}
