package dev.dubhe.anvilcraft.recipe.anvil.procedural;

import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeContext;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.event.AnvilEvent;
import dev.dubhe.anvilcraft.block.entity.WipBlockEntity;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.AbstractProcessRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ProceduralProcessStepManager {
    public static Map<Block, List<ProceduralProcessStep>> PROCEDURAL_PROCESS_FIRST_STEP_INQUIRY = new HashMap<>();
    public static Set<Block> PROCEDURAL_PROCESS_EXIST_STEP_INQUIRY = new HashSet<>();
    public static final int WIP_BLOCK_DETECTION_DEPTH = 2;
    private static @Nullable RecipeMap initializedRecipes;

    public static void initialize(RecipeMap recipes) {
        ProceduralProcessStepManager.initialize(List.copyOf(recipes.values()));
        ProceduralProcessStepManager.initializedRecipes = recipes;
    }

    public static void initialize(List<RecipeHolder<?>> recipeHolders) {
        ProceduralProcessStepManager.PROCEDURAL_PROCESS_FIRST_STEP_INQUIRY = new HashMap<>();
        ProceduralProcessStepManager.PROCEDURAL_PROCESS_EXIST_STEP_INQUIRY = new HashSet<>();
        for (RecipeHolder<?> holder : recipeHolders) {
            if (holder.value() instanceof ProceduralProcessRecipe recipe) {
                Identifier rl = holder.id().identifier();
                List<ProceduralProcessStep> steps = recipe.steps();
                for (int index = 0; index < steps.size(); index++) {
                    ProceduralProcessStep step = steps.get(index);
                    step.setStepIndex(index);
                    step.setPpRecipeId(rl);
                    ProceduralProcessStepManager.addStep(step);
                }
                if (recipe.multiLoopFirstStep().isPresent()) {
                    ProceduralProcessStep step = recipe.multiLoopFirstStep().get();
                    step.setStepIndex(0);
                    step.setPpRecipeId(rl);
                    ProceduralProcessStepManager.addStep(step, false);
                }
            }
        }
    }

    public static void addStep(ProceduralProcessStep step, boolean fillsFirstStepInquiry) {
        if (step.getContent() instanceof AbstractProcessRecipe<?> apr) {
            HolderSet<Block> contactBlocks = apr.getFirstInputBlock().getBlocks();
            if (fillsFirstStepInquiry && step.getStepIndex() == 0) {
                for (Holder<Block> contactBlock : contactBlocks) {
                    Block b = contactBlock.value();
                    ProceduralProcessStepManager.PROCEDURAL_PROCESS_FIRST_STEP_INQUIRY.computeIfAbsent(b, _ -> new ArrayList<>()).add(step);
                }
            }
            for (Holder<Block> contactBlock : contactBlocks) {
                Block b = contactBlock.value();
                ProceduralProcessStepManager.PROCEDURAL_PROCESS_EXIST_STEP_INQUIRY.add(b);
            }
        } else {
            String recipeTypeWarning = "Each step of ProceduralProcessRecipe is expected to be an AbstractProcessRecipe. Received: ";
            recipeTypeWarning += step.getContent().getType().toString();
            AnvilCraft.LOGGER.warn(recipeTypeWarning);
        }
    }

    public static void addStep(ProceduralProcessStep step) {
        ProceduralProcessStepManager.addStep(step, true);
    }

    public static boolean checkAnyMatches(AnvilEvent.OnLand event) {
        ServerLevel level = event.getLevel();
        RecipeMap recipes = level.getServer().getRecipeManager().recipeMap();
        if (initializedRecipes != recipes) {
            initialize(recipes);
        }
        BlockPos contact = event.getPos().below();
        Block block = level.getBlockState(contact).getBlock();
        if (!PROCEDURAL_PROCESS_EXIST_STEP_INQUIRY.contains(block)) {
            return false;
        }

        InWorldRecipeContext context = contextFor(event);
        @Nullable WipBlockEntity active = ProceduralProcessRecipe.getWipBlockFromContext(context);
        @Nullable Identifier recipeId = active == null ? null : active.getRecipeId();
        if (active != null && recipeId != null) {
            return advance(level, recipes, context, active, recipeId);
        }
        return start(event, recipes, block);
    }

    private static InWorldRecipeContext contextFor(AnvilEvent.OnLand event) {
        return new InWorldRecipeContext(event.getLevel(), Vec3.atBottomCenterOf(event.getPos()), event.getEntity());
    }

    private static @Nullable ProceduralProcessRecipe findRecipe(RecipeMap recipes, Identifier id) {
        ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, id);
        @Nullable RecipeHolder<?> holder = recipes.byKey(key);
        return holder != null && holder.value() instanceof ProceduralProcessRecipe recipe ? recipe : null;
    }

    private static boolean advance(
        ServerLevel level, RecipeMap recipes, InWorldRecipeContext context, WipBlockEntity active, Identifier recipeId
    ) {
        @Nullable ProceduralProcessRecipe recipe = findRecipe(recipes, recipeId);
        int completed = active.getStepCount();
        if (recipe == null || completed < 0) {
            return false;
        }
        int stepsPerLoop = recipe.steps().size();
        int loop = completed / stepsPerLoop;
        if (loop >= recipe.loop()) {
            return false;
        }
        int index = completed % stepsPerLoop;
        ProceduralProcessStep step = recipe.steps().get(index);
        if (loop > 0 && index == 0) {
            step = recipe.multiLoopFirstStep().orElse(step);
        }
        if (!(step.getContent() instanceof AbstractProcessRecipe<?> process) || !process.matches(context, level)) {
            return false;
        }
        applyStep(level, context, recipe, process, recipeId, active.getInitialBlock(), completed + 1);
        return true;
    }

    private static boolean start(AnvilEvent.OnLand event, RecipeMap recipes, Block block) {
        ServerLevel level = event.getLevel();
        for (ProceduralProcessStep step : PROCEDURAL_PROCESS_FIRST_STEP_INQUIRY.getOrDefault(block, List.of())) {
            // 匹配时可能预留原料，不同候选配方不能共享模拟结果。
            InWorldRecipeContext context = contextFor(event);
            if (!(step.getContent() instanceof AbstractProcessRecipe<?> process) || !process.matches(context, level)) {
                continue;
            }
            @Nullable ProceduralProcessRecipe recipe = findRecipe(recipes, step.getPpRecipeId());
            if (recipe == null) {
                continue;
            }
            @Nullable BlockState initial = findInitialBlock(level, event.getPos().below(), recipe);
            if (initial == null) {
                continue;
            }
            applyStep(level, context, recipe, process, step.getPpRecipeId(), initial, 1);
            return true;
        }
        return false;
    }

    private static @Nullable BlockState findInitialBlock(ServerLevel level, BlockPos contact, ProceduralProcessRecipe recipe) {
        HolderSet<Block> blocks = recipe.initialBlock().getBlocks();
        if (!(blocks instanceof HolderSet.Direct<?>) && blocks.size() == 0) {
            return null;
        }
        for (int depth = 0; depth < WIP_BLOCK_DETECTION_DEPTH; depth++) {
            BlockPos candidate = contact.below(depth);
            BlockState state = level.getBlockState(candidate);
            if (recipe.initialBlock().test(level, state, level.getBlockEntity(candidate))) {
                return state;
            }
        }
        return blocks.size() == 0 ? level.getBlockState(contact) : blocks.get(0).value().defaultBlockState();
    }

    private static void applyStep(
        ServerLevel level, InWorldRecipeContext context, ProceduralProcessRecipe recipe,
        AbstractProcessRecipe<?> process, Identifier recipeId, BlockState initial, int completed
    ) {
        process.assemble(context);
        context.accept();
        // 加工可以替换半成品所在的方块，进度必须写入提交后的实体。
        @Nullable WipBlockEntity current = ProceduralProcessRecipe.getWipBlockFromContext(context);
        if (current == null) {
            return;
        }
        if (completed == (long) recipe.loop() * recipe.steps().size()) {
            applyRecipeResult(level, current.getBlockPos(), recipe);
            return;
        }
        current.setStepCount(completed);
        current.setInitialBlock(initial);
        current.setRecipeId(recipeId);
        syncBlock(level, current);
    }

    private static void applyRecipeResult(ServerLevel level, BlockPos target, ProceduralProcessRecipe recipe) {
        Map.@Nullable Entry<BlockState, CompoundTag> result = recipe.resultBlock().getResult(level);
        if (result == null) {
            return;
        }
        level.setBlock(target, result.getKey(), Block.UPDATE_ALL);
        @Nullable BlockEntity entity = level.getBlockEntity(target);
        if (entity != null) {
            entity.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), result.getValue()));
            syncBlock(level, entity);
        }
    }

    private static void syncBlock(ServerLevel level, BlockEntity entity) {
        entity.setChanged();
        level.sendBlockUpdated(entity.getBlockPos(), entity.getBlockState(), entity.getBlockState(), Block.UPDATE_ALL);
    }
}
