package net.aste.aeroworks.compat.aviate;

import net.aste.aeroworks.Aeroworks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = Aeroworks.MODID)
public final class AviatePropellerControls {
    private static final ResourceLocation RATCHET = ResourceLocation.fromNamespaceAndPath("create_aviate", "ratchet_wrench");

    private AviatePropellerControls() {}

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
                || !RATCHET.equals(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()))) return;

        var level = event.getLevel();
        var pos = event.getPos();
        if (player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, pos)) return;
        var blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof AviatePropellerSize.Hub hub) || blockEntity.isRemoved()) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        int limit = AviatePropellerSize.enlargedLimit(hub.large());
        if (!hub.aeroworks$toggleBladeSize()) {
            player.displayClientMessage(Component.translatable("aste_aeroworks.aviate.blades.too_many", limit), true);
            return;
        }
        Component status = hub.aeroworks$enlargedBlades()
                ? Component.translatable("aste_aeroworks.aviate.blades.enlarged", limit)
                : Component.translatable("aste_aeroworks.aviate.blades.standard");
        player.displayClientMessage(status, true);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, 1.2f);
    }
}
