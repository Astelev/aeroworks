package net.aste.aeroworks.mixin.aviate;

import net.aste.aeroworks.compat.NativeAirSurface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Preserve Aviate's airfoil, camber, blade and planform branches instead of replacing their force law. */
@Pseudo
@Mixin(targets="com.cappe.aviate.content.ReinforcedWingBlock",remap=false)
public abstract class AviateWingMixin implements NativeAirSurface {}
