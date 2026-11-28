package com.altnoir.filthdomain.datagen;

import com.altnoir.filthdomain.FilthDomain;
import com.altnoir.filthdomain.datagen.worldgen.FDWorldgen;
import com.altnoir.filthdomain.init.FDDamageTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.tags.DamageTypeTagsProvider;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;

public class FDDataGenerators {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        var output = event.getGenerator().getPackOutput();
        var worldgen = new FDWorldgen(output, event.getLookupProvider());
        event.getGenerator().addProvider(event.includeServer(), new FDTagsProvider(event));
        event.getGenerator().addProvider(event.includeServer(), worldgen);
        event.getGenerator().addProvider(event.includeServer(), new DamageTypeTagsProvider(output,
                worldgen.getRegistryProvider(), FilthDomain.MOD_ID, event.getExistingFileHelper()) {
            @Override
            protected void addTags(HolderLookup.Provider registries) {
                tag(DamageTypeTags.BYPASSES_ARMOR).add(FDDamageTypes.MIASMA);
            }
        });
        event.getGenerator().addProvider(event.includeServer(),
                new LootTableProvider(event.getGenerator().getPackOutput(), Set.of(),
                        List.of(new LootTableProvider.SubProviderEntry(FDEntityLootGen::new, LootContextParamSets.ENTITY)),
                        event.getLookupProvider()));
        event.getGenerator().addProvider(event.includeServer(),
                new FDRecipeProvider(event.getGenerator().getPackOutput(), event.getLookupProvider()));
        event.getGenerator().addProvider(event.includeClient(),
                new FDSoundProvider(event.getGenerator().getPackOutput(), event.getExistingFileHelper()));
        event.getGenerator().addProvider(event.includeClient(),
                new FDParticleProvider(event.getGenerator().getPackOutput()));
    }
}
