package net.aste.aeroworks.atmosphere;

import dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller;
import net.aste.aeroworks.Aeroworks;
import net.aste.aeroworks.Config;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.event.config.ModConfigEvent;

/** Cached settings and an explicit block tag: sharing Sable's propulsion API does not classify a jet as a propeller. */
public final class PropellerSettings {
    public static final TagKey<Block> AFFECTED=TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(Aeroworks.MODID,"altitude_sensitive_propellers"));
    private static final TagKey<Block> AVIATE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(Aeroworks.MODID, "aviate_altitude_propellers"));
    private record Settings(boolean enabled, PropellerProfile standard, PropellerProfile aviate) {}
    private static volatile Settings current = new Settings(false, PropellerProfile.DEFAULT, PropellerProfile.AVIATE_DEFAULT);
    private PropellerSettings() {}
    public static void loading(ModConfigEvent.Loading event) { reload(event); }
    public static void reloading(ModConfigEvent.Reloading event) { reload(event); }
    private static void reload(ModConfigEvent event) {
        if (event.getConfig().getSpec() != Config.SPEC) return;
        var standard = readProfile(Config.PROPELLER_FADE_START.get(), Config.PROPELLER_SCALE_HEIGHT.get(),
                current.standard());
        var aviate = readProfile(Config.AVIATE_PROPELLER_FADE_START.get(), Config.AVIATE_PROPELLER_SCALE_HEIGHT.get(),
                current.aviate());
        current = new Settings(Config.PROPELLER_ALTITUDE_ENABLED.get(), standard, aviate);
    }
    private static PropellerProfile readProfile(double start, double scale, PropellerProfile fallback) {
        try {
            return new PropellerProfile(start, scale);
        } catch(IllegalArgumentException error) {
            Aeroworks.LOGGER.warn("Invalid propeller altitude settings; retaining previous profile: {}",error.getMessage());
            return fallback;
        }
    }
    public static double pressure(BlockEntityPropeller propeller,Level level,double worldY,double original) {
        var settings=current;
        if(!settings.enabled() || original==0 || !AtmosphereSettings.applies(level)
                || !(propeller instanceof BlockEntity entity)) return original;
        var state = entity.getBlockState();
        if (!state.is(AFFECTED)) return original;
        var profile = state.is(AVIATE) ? settings.aviate() : settings.standard();
        return original * profile.efficiency(worldY);
    }
}
