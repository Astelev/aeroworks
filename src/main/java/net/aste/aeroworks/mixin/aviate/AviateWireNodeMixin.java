package net.aste.aeroworks.mixin.aviate;

import net.aste.aeroworks.compat.aviate.AviateWires;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.CableSpoolBlock", remap = false)
public abstract class AviateWireNodeMixin {
    @Inject(method = "interactEndpoint", at = @At("HEAD"), cancellable = true)
    private static void aeroworks$cutWiresAtNode(Level level, BlockPos pos, Player player, InteractionHand hand,
            @Coerce BlockEntity endpoint, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (!(player.getItemInHand(hand).getItem() instanceof ShearsItem)) return;
        if (!level.isClientSide && player.mayBuild() && !endpoint.isRemoved() && endpoint.getLevel() == level) {
            boolean cut = player.isShiftKeyDown() ? AviateWires.reset(endpoint, player) : AviateWires.cutNode(endpoint, player);
            if (cut) level.playSound(null, player.blockPosition(), SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 0.75f, 1.0f);
        }
        cir.setReturnValue(ItemInteractionResult.sidedSuccess(level.isClientSide));
    }
}
