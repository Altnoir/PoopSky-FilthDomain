package com.altnoir.filthdomain.content.block;

import com.altnoir.filthdomain.FilthDomain;
import com.altnoir.filthdomain.tag.FDTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = FilthDomain.MOD_ID)
public final class FilthHarvestEvents {
    private FilthHarvestEvents() {
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (requiresFilthbedrockTool(event.getEntity(), event.getState())) {
            event.setNewSpeed(0.0F);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (requiresFilthbedrockTool(event.getPlayer(), event.getState())) {
            event.setCanceled(true);
        }
    }

    private static boolean requiresFilthbedrockTool(Player player, BlockState state) {
        // The shared Tool rules also allow a future laser to opt in without changing this guard.
        return !player.isCreative() && state.is(FDTags.Blocks.NEEDS_FILTHBEDROCK_TOOL)
                && !player.getMainHandItem().isCorrectToolForDrops(state);
    }
}
