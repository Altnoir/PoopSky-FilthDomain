package com.altnoir.filthdomain.content.item;

import com.altnoir.filthdomain.tag.FDTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.component.Tool;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;

public final class HammerItem extends TieredItem {
    public HammerItem(Tier tier, boolean calciumReinforced, Properties properties) {
        super(tier, properties.attributes(DiggerItem.createAttributes(tier, 1.0F, -2.8F))
                .component(DataComponents.TOOL, hammerTool(tier, calciumReinforced)));
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(ability);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(2, attacker, EquipmentSlot.MAINHAND);
    }

    private static Tool hammerTool(Tier tier, boolean calciumReinforced) {
        float speed = tier.getSpeed() * 0.65F;
        var calciumRule = calciumReinforced
                ? Tool.Rule.minesAndDrops(FDTags.Blocks.NEEDS_CALCIUM_TOOL, speed)
                : Tool.Rule.deniesDrops(FDTags.Blocks.NEEDS_CALCIUM_TOOL);
        return new Tool(List.of(
                Tool.Rule.deniesDrops(FDTags.Blocks.NEEDS_FILTHBEDROCK_TOOL),
                calciumRule,
                Tool.Rule.deniesDrops(tier.getIncorrectBlocksForDrops()),
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, speed)
        ), 1.0F, 1);
    }
}
