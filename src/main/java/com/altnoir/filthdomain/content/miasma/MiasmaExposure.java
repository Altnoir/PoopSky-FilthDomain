package com.altnoir.filthdomain.content.miasma;

import com.altnoir.filthdomain.FilthDomain;
import com.altnoir.filthdomain.init.FDAttachments;
import com.altnoir.filthdomain.init.FDDamageTypes;
import com.altnoir.filthdomain.worldgen.FilthTerrainSettings;
import com.altnoir.poopsky.init.PoEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = FilthDomain.MOD_ID)
public final class MiasmaExposure {
    public static final int BASE_BUBBLES = 10;
    public static final int AIR_PER_BUBBLE = 30;
    public static final int MAX_CAPACITY_LEVEL = 12;
    // Subdivide one air unit so the Omener's 1/20 consumption needs no rounding per tick.
    private static final int UNITS_PER_AIR = 20;
    public static final int FULL_SUPPLY = BASE_BUBBLES * AIR_PER_BUBBLE * UNITS_PER_AIR;
    private static final float UNITS_PER_POINT = AIR_PER_BUBBLE * UNITS_PER_AIR / 2.0F;
    private static final int RECOVERY_PER_TICK = 4 * UNITS_PER_AIR;
    private static final int DAMAGE_INTERVAL = 20;
    private static final int OMENER_DAMAGE_INTERVAL = 80;

    private MiasmaExposure() {
    }

    public static boolean isExposed(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator()
                && player.level().dimension().equals(FilthTerrainSettings.DIMENSION);
    }

    public static int getAirForHud(Player player) {
        int supply = getSupply(player);
        return Mth.positiveCeilDiv(Math.max(0, supply), UNITS_PER_AIR);
    }

    public static int capacityLevel(Player player) {
        Integer level = player.getExistingDataOrNull(FDAttachments.MIASMA_CAPACITY_LEVEL);
        return level == null ? 0 : Mth.clamp(level, 0, MAX_CAPACITY_LEVEL);
    }

    public static int bubblesAtLevel(int level) {
        return BASE_BUBBLES + level;
    }

    public static void increaseCapacity(ServerPlayer player, int currentLevel) {
        // Materialize the old supply before changing what an absent supply defaults to.
        player.setData(FDAttachments.MIASMA, getSupply(player));
        player.setData(FDAttachments.MIASMA_CAPACITY_LEVEL, currentLevel + 1);
    }

    public static float remainingPoints(Player player) {
        return Math.max(0, getSupply(player)) / UNITS_PER_POINT;
    }

    public static float pointsPerSecond(Player player) {
        return isExposed(player) ? 20 * consumption(player) / UNITS_PER_POINT : 0.0F;
    }

    private static int fullSupply(Player player) {
        return bubblesAtLevel(capacityLevel(player)) * AIR_PER_BUBBLE * UNITS_PER_AIR;
    }

    private static int getSupply(Player player) {
        Integer storedSupply = player.getExistingDataOrNull(FDAttachments.MIASMA);
        return storedSupply == null ? fullSupply(player) : Math.min(storedSupply, fullSupply(player));
    }

    @SubscribeEvent
    public static void afterPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }

        int supply = getSupply(player);
        if (!isExposed(player)) {
            int max = fullSupply(player);
            if (supply < max) {
                player.setData(FDAttachments.MIASMA, Math.min(max, Math.max(0, supply) + RECOVERY_PER_TICK));
            }
            return;
        }

        if (supply > 0) {
            player.setData(FDAttachments.MIASMA, Math.max(0, supply - consumption(player)));
            return;
        }

        // A negative supply counts ticks spent at zero, separately from depth-based consumption.
        int emptyTicks = 1 - supply;
        int damageInterval = player.hasEffect(PoEffects.OMENER) ? OMENER_DAMAGE_INTERVAL : DAMAGE_INTERVAL;
        if (emptyTicks >= damageInterval) {
            player.setData(FDAttachments.MIASMA, 0);
            player.hurt(player.damageSources().source(FDDamageTypes.MIASMA), 1.0F);
        } else {
            player.setData(FDAttachments.MIASMA, -emptyTicks);
        }
    }

    private static int consumption(Player player) {
        return consumptionAt(player.getY()) * (player.hasEffect(PoEffects.OMENER) ? 1 : UNITS_PER_AIR);
    }

    private static int consumptionAt(double y) {
        if (y < -192) {
            return 16;
        }
        if (y < -128) {
            return 8;
        }
        if (y < 0) {
            return 4;
        }
        return y < 128 ? 2 : 1;
    }
}
