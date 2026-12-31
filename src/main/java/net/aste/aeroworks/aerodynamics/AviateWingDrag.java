package net.aste.aeroworks.aerodynamics;

import net.neoforged.fml.ModList;

/** Lift Patch tunes Sable's default method. Aviate's own force paths need the same drag settings. */
public final class AviateWingDrag {
    private AviateWingDrag() {}

    public static double polar(double totalDrag, double profileDrag) {
        if (!ModList.get().isLoaded("ldfix")) return totalDrag;
        // Aviate adds the zero-lift profile drag to its induced and separated-flow drag.
        return profileDrag * LiftPatchTuning.baseDrag() + (totalDrag - profileDrag) * LiftPatchTuning.normalDrag();
    }

    public static float skin(float drag) {
        return ModList.get().isLoaded("ldfix") ? (float) (drag * LiftPatchTuning.baseDrag()) : drag;
    }
}
