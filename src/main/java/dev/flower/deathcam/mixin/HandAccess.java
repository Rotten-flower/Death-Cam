package dev.flower.deathcam.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemInHandRenderer.class)
public interface HandAccess {
    @Invoker("renderArmWithItem")
    void deathcam$hand(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
                       ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light);
}
