package com.altnoir.filthdomain.content.item;

import com.altnoir.filthdomain.FilthDomain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = FilthDomain.MOD_ID)
public final class HammerMining {
    private static final int RADIUS = 1;
    private static final Map<ServerPlayer, Hit> HITS = new WeakHashMap<>();
    private static final Map<ServerPlayer, ArrayDeque<Sweep>> PENDING = new WeakHashMap<>();
    private static final Set<ServerPlayer> SWEEPING = new HashSet<>();

    private HammerMining() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        switch (event.getAction()) {
            case START -> {
                ItemStack stack = player.getMainHandItem();
                Direction face = event.getFace();
                HITS.remove(player);
                if (!event.isCanceled() && face != null && stack.getItem() instanceof HammerItem) {
                    HITS.put(player, new Hit(player.serverLevel(), event.getPos().immutable(), face.getAxis(), stack));
                }
            }
            case ABORT -> {
                Hit hit = HITS.get(player);
                if (hit != null && hit.center().equals(event.getPos())) {
                    HITS.remove(player);
                }
            }
            default -> { }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || SWEEPING.contains(player)) {
            return;
        }

        Hit hit = HITS.get(player);
        if (hit == null || hit.level() != event.getLevel() || !hit.center().equals(event.getPos())) {
            return;
        }
        HITS.remove(player);
        if (event.isCanceled() || !hit.hasSameHammer(player) || !canMine(hit, player, hit.center(), event.getState())) {
            return;
        }
        PENDING.computeIfAbsent(player, unused -> new ArrayDeque<>()).add(new Sweep(hit, event.getState().getBlock()));
    }

    @SubscribeEvent
    public static void afterPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        Hit activeHit = HITS.get(player);
        if (activeHit != null && (activeHit.level() != player.level() || !activeHit.hasSameHammer(player))) {
            HITS.remove(player);
        }

        var sweeps = PENDING.remove(player);
        if (sweeps == null) {
            return;
        }

        SWEEPING.add(player);
        try {
            for (Sweep sweep : sweeps) {
                Hit hit = sweep.hit();
                // BreakEvent fires before removal. A denied or failed center break must leave its neighbors alone.
                if (player.isAlive() && player.level() == hit.level() && hit.hasSameHammer(player)
                        && hit.level().isLoaded(hit.center())
                        && !hit.level().getBlockState(hit.center()).is(sweep.centerBlock())) {
                    mineNeighbors(hit, player);
                }
            }
        } finally {
            SWEEPING.remove(player);
        }
    }

    private static void mineNeighbors(Hit hit, ServerPlayer player) {
        for (int u = -RADIUS; u <= RADIUS; u++) {
            for (int v = -RADIUS; v <= RADIUS; v++) {
                if (!hit.hasSameHammer(player) || player.level() != hit.level()) {
                    return;
                }
                if (u == 0 && v == 0) {
                    continue;
                }

                BlockPos target = switch (hit.axis()) {
                    case X -> hit.center().offset(0, u, v);
                    case Y -> hit.center().offset(u, 0, v);
                    case Z -> hit.center().offset(u, v, 0);
                };
                ServerLevel level = hit.level();
                if (!level.isInWorldBounds(target) || !level.isLoaded(target) || !level.mayInteract(player, target)) {
                    continue;
                }

                BlockState state = level.getBlockState(target);
                if (canMine(hit, player, target, state) && player.gameMode.destroyBlock(target)
                        && !level.getBlockState(target).is(state.getBlock())) {
                    level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, target, Block.getId(state));
                }
            }
        }
    }

    private static boolean canMine(Hit hit, ServerPlayer player, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getDestroySpeed(hit.level(), pos) >= 0.0F
                && hit.stack().isCorrectToolForDrops(state) && state.canHarvestBlock(hit.level(), pos, player);
    }

    private record Hit(ServerLevel level, BlockPos center, Direction.Axis axis, ItemStack stack) {
        private boolean hasSameHammer(ServerPlayer player) {
            return !stack.isEmpty() && stack == player.getMainHandItem();
        }
    }

    private record Sweep(Hit hit, Block centerBlock) {
    }
}
