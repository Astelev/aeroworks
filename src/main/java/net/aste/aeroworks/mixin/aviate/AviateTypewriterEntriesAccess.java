package net.aste.aeroworks.mixin.aviate;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterEntries",
        remap = false)
public interface AviateTypewriterEntriesAccess {
    @Invoker("updateNetworks")
    void aeroworks$publishKeyChanges(Level level);
}
