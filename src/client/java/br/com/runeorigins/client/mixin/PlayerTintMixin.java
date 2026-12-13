package br.com.runeorigins.client.mixin;

import br.com.runeorigins.client.*;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LivingEntityRenderer.class)
abstract class PlayerTintMixin {
    @ModifyArgs(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void runeOrigins$tint(Args args, LivingEntity entity, float yaw, float partial, com.mojang.blaze3d.vertex.PoseStack stack,
                                  net.minecraft.client.renderer.MultiBufferSource buffer, int light) {
        if (!(entity instanceof Player)) return;
        int tint = RuneClient.tint(entity.getId());
        if (tint != -1) args.set(4, ((int) args.get(4) & 0xff000000) | (tint & 0x00ffffff));
    }
}
