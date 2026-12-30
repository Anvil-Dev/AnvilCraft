package dev.dubhe.anvilcraft.event;

import dev.anvilcraft.lib.v2.recipe.InWorldRecipe;
import dev.anvilcraft.lib.v2.recipe.event.InWorldRecipeEvent;
import dev.anvilcraft.lib.v2.recipe.event.InWorldRecipeManagerEvent;
import dev.anvilcraft.lib.v2.recipe.event.ItemCacheEvent;
import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeContext;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.CrushingTableBlockEntity;
import dev.dubhe.anvilcraft.block.entity.LargeCauldronBlockEntity;
import dev.dubhe.anvilcraft.block.entity.StampingPlatformBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.recipe.anvil.util.RecipeOutputTracker;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.MeshRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.VanillaRecipesWrap;
import dev.dubhe.anvilcraft.recipe.generate.MeshRecipeGeneratingCache;
import dev.dubhe.anvilcraft.util.TriggerUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.List;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID)
public class InWorldRecipeEventListener {
    /**
     * 在世界内配方管理器初始化时注册包装配方与自动生成的过筛配方。
     *
     * @param event 世界内配方管理器初始化事件
     */
    @SubscribeEvent
    public static void inWorldRecipe(InWorldRecipeManagerEvent.Init event) {
        RecipeManager manager = event.getRecipeManager();
        List<RecipeHolder<InWorldRecipe>> init = VanillaRecipesWrap.init(
            manager.anvillib$getRegistries(),
            manager.getRecipes()
        );
        new MeshRecipeGeneratingCache(manager.anvillib$getRegistries())
            .buildRecipes(manager.getRecipes())
            .ifPresent(recipeHolders -> {
                for (RecipeHolder<MeshRecipe> holder : recipeHolders) {
                    init.add(new RecipeHolder<>(holder.id(), holder.value()));
                }
            });
        manager.anvillib$addRecipes(init);
    }

    @SubscribeEvent
    public static void inWorldRecipe(InWorldRecipeEvent event) {
        RecipeType<? extends InWorldRecipe> recipeType = event.getRecipeType();
        ResourceLocation id = event.getId();
        InWorldRecipeContext context = event.getContext();
        ServerLevel level = context.getLevel();
        BlockPos pos = BlockPos.containing(context.getPos());
        if (recipeType == ModRecipeTypes.ITEM_CRUSH_TYPE.get()) {
            if (level.getBlockEntity(pos.below()) instanceof CrushingTableBlockEntity table) {
                table.onRecipeExecuted(20);
            }
        }
        if (recipeType == ModRecipeTypes.STAMPING_TYPE.get()) {
            if (level.getBlockEntity(pos.below()) instanceof StampingPlatformBlockEntity platform) {
                platform.onRecipeExecuted(8);
            }
        }
        TriggerUtil.inWorldRecipe(level, pos, ResourceLocation.parse(recipeType.toString()), id);
    }

    @SubscribeEvent
    public static void selectRecipeOutput(ItemCacheEvent.SelectOutput event) {
        if (!(event.getElement().getSource() instanceof ItemEntity entity) || event.getElement().isGeneratedOutput()) return;
        BlockPos pos = BlockPos.containing(event.getPos());
        if (event.getCache().getLevel().getBlockState(pos).is(BlockTags.CAULDRONS)
            && !RecipeOutputTracker.isOutputOf(entity, pos)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void spawnItemEntity(ItemCacheEvent.SpawnItemEntity event) {
        ItemEntity entity = event.getEntity();
        entity.anvilcraft$setIsAdsorbable(false);
        RecipeOutputTracker.mark(entity);
        BlockPos pos = entity.blockPosition();
        LargeCauldronBlockEntity cauldron = LargeCauldronBlockEntity.getMain(
            entity.level(),
            pos,
            entity.level().getBlockState(pos)
        );
        if (cauldron != null) {
            ItemStack remaining = cauldron.insertRecipeOutput(entity.getItem());
            if (remaining.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(remaining);
                cauldron.ejectOverflow(entity);
            }
            return;
        }
        entity.level().getBlockEntity(entity.blockPosition(), ModBlockEntities.FISH_TANK.get())
            .ifPresent(be -> {
                ItemStack remaining = be.insertRecipeOutputReturningCatalyst(entity.getItem());
                if (remaining.isEmpty()) {
                    entity.discard();
                } else {
                    entity.setItem(remaining);
                }
            });
    }
}
