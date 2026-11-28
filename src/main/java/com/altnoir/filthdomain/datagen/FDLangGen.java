package com.altnoir.filthdomain.datagen;

import com.altnoir.filthdomain.FilthDomain;
import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;

public final class FDLangGen {
    private static final Reginth REGISTRATE = FilthDomain.registrate();

    private FDLangGen() {
    }

    public static void register() {
        // 物品/方块等注册表条目的英文名由 Registrate 的 defaultLang 自动生成，
        // 这里补充创造栏与分区的英文键。
        // LANG 不在标签的 parent 链上，无急切调用竞态，可安全使用 addDataGenerator。
        REGISTRATE.addDataGenerator(ProviderType.LANG, prov -> {
            prov.add("itemGroup.poopsky_filthdomain", "Sky Toilet: Filth Domain");
            prov.add("itemGroup.poopsky_filthdomain.section.items", "Items");
            prov.add("itemGroup.poopsky_filthdomain.section.blocks", "Blocks");
            prov.add("death.attack.poopsky_filthdomain.miasma", "%1$s succumbed to the miasma");
            prov.add("death.attack.poopsky_filthdomain.miasma.player", "%1$s succumbed to the miasma while fighting %2$s");
            String skills = "gui.poopsky_filthdomain.skills.";
            prov.add(skills + "title", "Filth Domain");
            prov.add(skills + "tab.progress", "Progress");
            prov.add(skills + "tab.skills", "Skills");
            prov.add(skills + "group.miasma", "Miasma");
            prov.add(skills + "group.cultivation", "Cultivation");
            prov.add(skills + "group.mining", "Mining");
            prov.add(skills + "group.loot", "Bonus Loot");
            prov.add(skills + "capacity", "Miasma Capacity");
            prov.add(skills + "capacity.description", "Adds 1 bubble per rank.");
            prov.add(skills + "resistance", "Slow Miasma Exposure");
            prov.add(skills + "resistance.description", "Slows the drain on your miasma gauge.");
            prov.add(skills + "absorption", "Miasma Absorption Rate");
            prov.add(skills + "food", "Food Experience");
            prov.add(skills + "mining_speed", "Mining Speed");
            prov.add(skills + "hammer_range", "Hammer Radius");
            prov.add(skills + "cannon_duration", "Cannon Duration");
            prov.add(skills + "ore_yield", "Bonus Natural Ore");
            prov.add(skills + "elite_yield", "Bonus Trial Elite Ore");
            prov.add(skills + "dimension", "Filth Domain only");
            prov.add(skills + "planned", "This skill is not available yet.");
            prov.add(skills + "current", "Current");
            prov.add(skills + "next", "Next rank");
            prov.add(skills + "bubbles", "%s bubbles");
            prov.add(skills + "points", "%s points");
            prov.add(skills + "max_rank", "Max rank");
            prov.add(skills + "cost", "Domain Shards: %2$s/%1$s");
            prov.add(skills + "owned", "Domain Shards ×%s");
            prov.add(skills + "upgrade", "Upgrade");
            prov.add(skills + "upgraded", "Capacity increased");
            prov.add(skills + "missing", "Need %s more shards");
            prov.add(skills + "pending", "Upgrading…");
            prov.add(skills + "unavailable", "Workbench is out of reach or missing");
            prov.add(skills + "remaining", "Miasma remaining: %1$s / %2$s points");
            prov.add(skills + "rate", "Current drain: %s points/s");
            prov.add(skills + "empty", "");
        });
    }
}
