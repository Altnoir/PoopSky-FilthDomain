package com.altnoir.filthdomain.init;

import com.altnoir.filthdomain.FilthDomain;
import com.altnoir.filthdomain.content.miasma.MiasmaExposure;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class FDAttachments {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, FilthDomain.MOD_ID);

    public static final Supplier<AttachmentType<Integer>> MIASMA = TYPES.register("miasma", () ->
            AttachmentType.builder(() -> MiasmaExposure.FULL_SUPPLY)
                    .serialize(Codec.INT)
                    .sync((holder, recipient) -> holder == recipient, ByteBufCodecs.VAR_INT)
                    .build());

    public static final Supplier<AttachmentType<Integer>> MIASMA_CAPACITY_LEVEL = TYPES.register("miasma_capacity_level", () ->
            AttachmentType.builder(() -> 0)
                    .serialize(Codec.intRange(0, MiasmaExposure.MAX_CAPACITY_LEVEL), rank -> rank != 0)
                    .copyOnDeath()
                    .sync((holder, recipient) -> holder == recipient, ByteBufCodecs.VAR_INT)
                    .build());

    private FDAttachments() {
    }

    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
    }
}
