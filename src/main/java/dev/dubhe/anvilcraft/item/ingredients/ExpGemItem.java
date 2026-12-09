package dev.dubhe.anvilcraft.item.ingredients;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.mixin.accessor.VillagerAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ExpGemItem extends Item {

    public ExpGemItem(Properties properties) {
        super(properties.useCooldown(0.25F));
    }

    @Override
    public InteractionResult use(
        Level level,
        Player player,
        InteractionHand usedHand
    ) {
        ItemStack itemStack = player.getItemInHand(usedHand);
        int count = player.isShiftKeyDown() ? itemStack.getCount() : 1;
        player.giveExperiencePoints(AnvilCraft.CONFIG.world.expFluidXpPerBlock * count);
        itemStack.consume(count, player);
        return dev.dubhe.anvilcraft.util.Util.sidedSuccess(level);
    }

    /// 右键实体
    public static InteractionResult useEntity(Player player, Entity target, ItemStack stack) {
        if (!(target instanceof Villager villager)) return InteractionResult.PASS;
        if (villager.level().isClientSide()) return InteractionResult.PASS;
        if (villager.getAge() >= 0) {
            // 只对有职业且不满级的村民生效
            VillagerData villagerData = villager.getVillagerData();
            int villagerLevel = villagerData.level();
            if (villagerData.profession().is(VillagerProfession.NONE)) return InteractionResult.PASS;
            if (!VillagerData.canLevelUp(villagerLevel)) return InteractionResult.PASS;

            ExpGemItem.updateVillager(villager);
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        } else {
            villager.ageUp(AnvilCraft.CONFIG.equipment.expGemAgeAddition, true);
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }

    public static void updateVillager(Villager villager) {
        int villagerXp = villager.getVillagerXp() + AnvilCraft.CONFIG.equipment.expGemVillagerXp;
        villager.setVillagerXp(villagerXp);

        VillagerAccessor accessor = Util.cast(villager);
        if (accessor.invokeShouldIncreaseLevel() && villager.level() instanceof ServerLevel serverLevel) {
            accessor.invokeIncreaseMerchantCareer(serverLevel);
            villager.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        }
    }
}
