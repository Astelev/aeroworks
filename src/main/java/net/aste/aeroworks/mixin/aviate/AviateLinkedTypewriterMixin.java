package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity",
        remap = false)
public abstract class AviateLinkedTypewriterMixin {
    @Unique private static final String TYPEWRITER =
            "Ldev/simulated_team/simulated/content/blocks/redstone/linked_typewriter/";

    @WrapOperation(method = "pressKey", at = @At(value = "INVOKE",
            target = TYPEWRITER + "LinkedTypewriterEntries;activateKey(I" + TYPEWRITER + "LinkedTypewriterBlockEntity;)V"))
    private void aeroworks$publishPress(@Coerce Object entries, int key, @Coerce BlockEntity typewriter,
            Operation<Void> original) {
        original.call(entries, key, typewriter);
        aeroworks$publish(entries);
    }

    @WrapOperation(method = "releaseKey", at = @At(value = "INVOKE",
            target = TYPEWRITER + "LinkedTypewriterEntries;deactivateKey(I)V"))
    private void aeroworks$publishRelease(@Coerce Object entries, int key, Operation<Void> original) {
        original.call(entries, key);
        aeroworks$publish(entries);
    }

    @Unique
    private void aeroworks$publish(Object entries) {
        if (((BlockEntity) (Object) this).getLevel() instanceof ServerLevel level && level.getServer().isSameThread()) {
            ((AviateTypewriterEntriesAccess) entries).aeroworks$publishKeyChanges(level);
        }
    }
}
