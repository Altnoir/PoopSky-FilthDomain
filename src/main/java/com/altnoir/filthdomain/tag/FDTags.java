package com.altnoir.filthdomain.tag;

import com.altnoir.filthdomain.FilthDomain;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class FDTags {

    private FDTags() {
    }

    public static final class Blocks {
        // 世界的基础粪便方块（远古残骸矿石的生成目标）
        public static final TagKey<Block> BASE_POOP = create("base_poop");
        // 洞穴雕刻器可替换方块
        public static final TagKey<Block> FILTH_CAVE_REPLACEABLES = create("filth_cave_replaceables");
        public static final TagKey<Block> NEEDS_CALCIUM_TOOL = create("needs_calcium_tool");
        public static final TagKey<Block> NEEDS_FILTHBEDROCK_TOOL = create("needs_filthbedrock_tool");

        private static TagKey<Block> create(String path) {
            return TagKey.create(Registries.BLOCK,
                    ResourceLocation.fromNamespaceAndPath(FilthDomain.MOD_ID, path));
        }
    }
}
