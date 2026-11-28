package com.altnoir.filthdomain.network;

import com.altnoir.filthdomain.FilthDomain;
import com.altnoir.filthdomain.content.miasma.MiasmaExposure;
import com.altnoir.filthdomain.init.FDBlocks;
import com.altnoir.filthdomain.init.FDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

public final class SkillWorkbenchPayloads {
    private static volatile Consumer<State> clientReceiver = state -> {};

    private SkillWorkbenchPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(State.TYPE, State.CODEC, (payload, context) -> clientReceiver.accept(payload));
        registrar.playToServer(Upgrade.TYPE, Upgrade.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                upgrade(player, payload);
            }
        });
    }

    public static void setClientReceiver(Consumer<State> receiver) {
        clientReceiver = receiver;
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        var dimension = player.level().dimension().location();
        if (canUse(player, dimension, pos)) {
            sendState(player, dimension, pos, Status.OPEN);
        }
    }

    private static boolean canUse(ServerPlayer player, ResourceLocation dimension, BlockPos pos) {
        var level = player.serverLevel();
        return player.isAlive() && !player.isSpectator() && level.dimension().location().equals(dimension)
                && level.isInWorldBounds(pos) && player.canInteractWithBlock(pos, 0.0D) && level.hasChunkAt(pos)
                && level.getBlockState(pos).is(FDBlocks.SKILL_WORKBENCH.get());
    }

    private static void upgrade(ServerPlayer player, Upgrade request) {
        int rank = MiasmaExposure.capacityLevel(player);
        var inventory = player.getInventory();
        var shard = FDItems.FILTH_DOMAIN_SHARD.get();
        Status status;
        if (!canUse(player, request.dimension(), request.pos())) {
            status = Status.UNAVAILABLE;
        } else if (rank >= MiasmaExposure.MAX_CAPACITY_LEVEL) {
            status = Status.MAX_RANK;
        } else if (rank != request.expectedRank()) {
            status = Status.STALE;
        } else if (inventory.countItem(shard) < costForRank(rank)) {
            status = Status.MISSING_SHARDS;
        } else {
            int remaining = costForRank(rank);
            for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
                var stack = inventory.getItem(slot);
                if (stack.is(shard)) {
                    int payment = Math.min(remaining, stack.getCount());
                    stack.shrink(payment);
                    remaining -= payment;
                }
            }
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
            MiasmaExposure.increaseCapacity(player, rank);
            status = Status.UPGRADED;
        }
        sendState(player, request.dimension(), request.pos(), status);
    }

    public static int costForRank(int rank) {
        return rank + 1;
    }

    private static void sendState(ServerPlayer player, ResourceLocation dimension, BlockPos pos, Status status) {
        PacketDistributor.sendToPlayer(player, new State(dimension, pos, MiasmaExposure.capacityLevel(player),
                player.getInventory().countItem(FDItems.FILTH_DOMAIN_SHARD.get()), status));
    }

    public enum Status {
        OPEN, UPGRADED, MISSING_SHARDS, MAX_RANK, STALE, UNAVAILABLE
    }

    public record Upgrade(ResourceLocation dimension, BlockPos pos, int expectedRank) implements CustomPacketPayload {
        private static final Type<Upgrade> TYPE = new Type<>(FilthDomain.loc("upgrade_miasma_capacity"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Upgrade> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Upgrade::dimension, BlockPos.STREAM_CODEC, Upgrade::pos,
                ByteBufCodecs.VAR_INT, Upgrade::expectedRank, Upgrade::new);

        @Override
        public Type<Upgrade> type() {
            return TYPE;
        }
    }

    public record State(ResourceLocation dimension, BlockPos pos, int rank, int shards, Status status)
            implements CustomPacketPayload {
        private static final Type<State> TYPE = new Type<>(FilthDomain.loc("skill_workbench_state"));
        private static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, State::dimension, BlockPos.STREAM_CODEC, State::pos,
                ByteBufCodecs.VAR_INT, State::rank, ByteBufCodecs.VAR_INT, State::shards,
                ByteBufCodecs.VAR_INT.map(id -> Status.values()[id], Status::ordinal), State::status, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }
}
