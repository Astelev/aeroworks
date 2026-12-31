package net.aste.aeroworks.compat;

import net.aste.aeroworks.aerodynamics.AerodynamicStep;

/** A provider whose specialised air model must receive the shared relative wind intact. */
public interface NativeAirSurface {
    interface Body {
        AerodynamicStep aeroworks$aerodynamicStep();
    }
}
