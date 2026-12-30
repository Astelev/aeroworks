package net.aste.aeroworks.mixin.simulated;

import net.aste.aeroworks.compat.simulated.TypewriterReach;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Player.class)
public abstract class TypewriterRiderMixin implements TypewriterReach.Rider {
    @Unique private TypewriterReach.MountedEye aeroworks$typewriterEye;

    @Override
    public TypewriterReach.MountedEye aeroworks$typewriterEye() {
        return aeroworks$typewriterEye;
    }

    @Override
    public void aeroworks$setTypewriterEye(TypewriterReach.MountedEye eye) {
        aeroworks$typewriterEye = eye;
    }
}
