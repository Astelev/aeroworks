package net.aste.aeroworks.mixin.aviate.pondus;

import net.aste.aeroworks.compat.aviate.PondusWingFuel;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.ReinforcedWingBlockEntity", remap = false)
public interface WingFuelAccess extends PondusWingFuel.Wing {
    @Override
    @Accessor("wingFuel")
    FluidTank aeroworks$localFuelTank();
}
