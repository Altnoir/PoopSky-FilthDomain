package com.altnoir.filthdomain.init;

import com.altnoir.filthdomain.FilthDomain;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageType;

public final class FDDamageTypes {
    public static final ResourceKey<DamageType> MIASMA =
            ResourceKey.create(Registries.DAMAGE_TYPE, FilthDomain.loc("miasma"));

    private FDDamageTypes() {
    }

    public static void bootstrap(BootstrapContext<DamageType> context) {
        context.register(MIASMA, new DamageType(FilthDomain.MOD_ID + ".miasma", DamageScaling.NEVER, 0.0F));
    }
}
