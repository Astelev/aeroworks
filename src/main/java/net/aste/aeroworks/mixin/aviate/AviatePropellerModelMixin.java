package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.aste.aeroworks.compat.aviate.AviatePropellerSize;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.cappe.aviate.client.PropellerMountRenderer", remap = false)
public abstract class AviatePropellerModelMixin {
    @Unique private static final ThreadLocal<Boolean> aeroworks$enlargedRotor = new ThreadLocal<>();

    @WrapOperation(method = "render(Lcom/cappe/aviate/content/PropellerMountBlockEntity;"
            + "FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lcom/cappe/aviate/client/PropellerMountRenderer;drawRotor("
                    + "Lcom/cappe/aviate/content/PropellerMountBlockEntity;Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/core/Direction;FFFZ)V"),
            require = 2)
    private void aeroworks$withBladeSize(@Coerce Object renderer, @Coerce BlockEntity mount, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay, Direction facing, float spin, float shift, float pitch,
            boolean front, Operation<Void> original) {
        Boolean previous = aeroworks$enlargedRotor.get();
        aeroworks$enlargedRotor.set(((AviatePropellerSize.Hub) mount).aeroworks$enlargedBlades());
        try {
            original.call(renderer, mount, pose, buffers, light, overlay, facing, spin, shift, pitch, front);
        } finally {
            if (previous == null) aeroworks$enlargedRotor.remove();
            else aeroworks$enlargedRotor.set(previous);
        }
    }

    @Inject(method = "blade(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;"
            + "IILnet/minecraft/world/item/ItemStack;FI)V", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private static void aeroworks$scaleBlade(PoseStack pose, VertexConsumer consumer, int light, int overlay,
            ItemStack stack, float pitch, int alpha, CallbackInfo ci) {
        if (Boolean.TRUE.equals(aeroworks$enlargedRotor.get())) aeroworks$scaleFromBladeRoot(pose);
    }

    @Inject(method = "pitchPose", at = @At("HEAD"))
    private static void aeroworks$scaleBladePaint(PoseStack pose, float pitch, CallbackInfo ci) {
        if (Boolean.TRUE.equals(aeroworks$enlargedRotor.get())) aeroworks$scaleFromBladeRoot(pose);
    }

    @Inject(method = "bladePose", at = @At("TAIL"))
    private static void aeroworks$scalePaintPicking(PoseStack pose, @Coerce BlockEntity mount, int index, int blades,
            CallbackInfo ci) {
        // RotorPaint builds its picking matrices outside the renderer's drawRotor call.
        if (!Boolean.TRUE.equals(aeroworks$enlargedRotor.get())
                && ((AviatePropellerSize.Hub) mount).aeroworks$enlargedBlades()) aeroworks$scaleFromBladeRoot(pose);
    }

    @Unique
    private static void aeroworks$scaleFromBladeRoot(PoseStack pose) {
        double root = 0.5 - AviatePropellerSize.ROOT_REACH;
        double plane = AviatePropellerSize.BLADE_PLANE;
        float scale = AviatePropellerSize.BLADE_SCALE;
        pose.translate(root, 0.5, plane);
        pose.scale(scale, scale, scale);
        pose.translate(-root, -0.5, -plane);
    }
}
