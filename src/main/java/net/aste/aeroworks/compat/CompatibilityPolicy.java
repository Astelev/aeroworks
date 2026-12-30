package net.aste.aeroworks.compat;

/** Independent decisions: an absent optional mod never contributes a mixin or wave owner. */
public final class CompatibilityPolicy {
    private CompatibilityPolicy() {}
    public static boolean apply(String name, boolean atmospheric, boolean deepSeas) {
        return apply(name,atmospheric,deepSeas,false);
    }
    public static boolean apply(String name, boolean atmospheric, boolean deepSeas, boolean aviate) {
        return apply(name, atmospheric, deepSeas, aviate, false);
    }
    public static boolean apply(String name, boolean atmospheric, boolean deepSeas, boolean aviate, boolean simulated) {
        if (name.contains(".simulated.")) return simulated;
        if (name.contains(".aviate.")) return aviate;
        if (name.contains(".atmospheric.")) return atmospheric;
        if (name.contains(".deepseas.") && !deepSeas) return false;
        if (atmospheric && (name.contains(".waves.") || name.endsWith(".WaveShaderMixin")
                || name.endsWith(".WaveRendererMixin") || name.endsWith(".DeepSeasWaveBuoyancyMixin")))
            return false;
        return true;
    }
}

