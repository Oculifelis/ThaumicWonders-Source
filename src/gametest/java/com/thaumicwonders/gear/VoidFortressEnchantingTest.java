package com.thaumicwonders.gear;

import com.thaumicwonders.ThaumicWonders;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = ThaumicWonders.MODID)
public class VoidFortressEnchantingTest {
    @SubscribeEvent
    public static void registerTestFunction(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(ThaumicWonders.id("void_fortress_enchanting"), VoidFortressEnchantingTest::voidFortressEnchanting));
    }

    private static void voidFortressEnchanting(GameTestHelper helper) {
        checkPiece(helper, GearContent.VOID_FORTRESS_HELM.get(), ItemTags.HEAD_ARMOR_ENCHANTABLE);
        checkPiece(helper, GearContent.VOID_FORTRESS_CHEST.get(), ItemTags.CHEST_ARMOR_ENCHANTABLE);
        checkPiece(helper, GearContent.VOID_FORTRESS_LEGS.get(), ItemTags.LEG_ARMOR_ENCHANTABLE);
        helper.succeed();
    }

    private static void checkPiece(GameTestHelper helper, Item item, TagKey<Item> slotTag) {
        ItemStack stack = new ItemStack(item);
        helper.assertTrue(stack.isEnchantable(), item + " must accept enchanting table offers");
        helper.assertTrue(stack.is(slotTag), item + " must belong to " + slotTag);
        helper.assertTrue(stack.is(ItemTags.DURABILITY_ENCHANTABLE), item + " must accept durability enchantments");
        helper.assertTrue(stack.is(ItemTags.EQUIPPABLE_ENCHANTABLE), item + " must accept equipment enchantments");

        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var tablePool = enchantments.getOrThrow(EnchantmentTags.IN_ENCHANTING_TABLE);
        helper.assertTrue(rollsProtection(stack, tablePool), item + " never rolled Protection at level 30");

        var protection = enchantments.getOrThrow(Enchantments.PROTECTION);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(protection, 1);
        AnvilMenu anvil = new AnvilMenu(0, helper.makeMockPlayer(GameType.SURVIVAL).getInventory());
        anvil.getSlot(AnvilMenu.INPUT_SLOT).set(stack);
        anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(book);
        ItemStack result = anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        helper.assertTrue(result.is(item) && EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(protection) == 1,
                item + " must accept a Protection I book on an anvil");
    }

    private static boolean rollsProtection(ItemStack stack, HolderSet<Enchantment> tablePool) {
        RandomSource random = RandomSource.create(42L);
        for (int roll = 0; roll < 64; roll++) {
            var offers = EnchantmentHelper.selectEnchantment(random, stack, 30, tablePool.stream());
            if (offers.stream().anyMatch(offer -> offer.enchantment().is(Enchantments.PROTECTION))) {
                return true;
            }
        }
        return false;
    }
}
