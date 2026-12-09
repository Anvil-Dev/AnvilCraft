package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.api.heat.HeaterManager;
import dev.dubhe.anvilcraft.api.itemhandler.IItemResourceHandlerHolder;
import dev.dubhe.anvilcraft.block.workstation.BurningHeaterBlock;
import dev.dubhe.anvilcraft.init.ModHeaterInfos;
import dev.dubhe.anvilcraft.init.ModSoundEvents;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.NeoForgeLootContextParams;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

@SuppressWarnings("deprecation")
public class BurningHeaterBlockEntity extends BlockEntity implements IItemResourceHandlerHolder {
    public static final int MAX_BURN_TIME = 1200 * 20;
    public static final int LIT_THRESHOLD = 240 * 20;
    public static final int REFUEL_THRESHOLD = 500 * 20;
    private static final long DOUBLE_CLICK_INTERVAL = 5;

    @Getter
    private int burnTime = 0;

    /** 客户端上次同步到 burnTime 时的游戏时间 */
    private long lastSyncGameTime = 0;

    private final Object2LongMap<UUID> lastRightClickTicks = new Object2LongOpenHashMap<>();

    @Getter
    private final ItemStacksResourceHandler itemHandler = new ItemStacksResourceHandler(1) {
        @Override
        public void onContentsChanged(int index, ItemStack previousContents) {
            BurningHeaterBlockEntity.this.setChanged();
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return resource.toStack().has(DataComponents.COOKING_FUEL) || resource.toStack().is(Items.BUCKET);
        }
    };

    public BurningHeaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public static BurningHeaterBlockEntity createBlockEntity(
        BlockEntityType<?> type, BlockPos pos, BlockState blockState
    ) {
        return new BurningHeaterBlockEntity(type, pos, blockState);
    }

    public boolean isDoubleClick(Player player) {
        if (this.level == null) return false;
        long now = this.level.getGameTime();
        UUID uuid = player.getUUID();
        long last = this.lastRightClickTicks.getLong(uuid);
        this.lastRightClickTicks.put(uuid, now);
        return last != 0 && now - last <= BurningHeaterBlockEntity.DOUBLE_CLICK_INTERVAL;
    }

    /**
     * 获取用于显示的燃烧时间。
     * 客户端上根据上次同步时间进行本地倒计时估算，避免频繁网络同步。
     */
    public int getDisplayBurnTime() {
        if (this.level == null || !this.level.isClientSide()) return this.burnTime;
        if (this.lastSyncGameTime <= 0) return this.burnTime;
        long elapsed = this.level.getGameTime() - this.lastSyncGameTime;
        return Math.max(0, this.burnTime - (int) elapsed);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide()) {
            boolean needsUpdate = false;
            int oldBurnTime = this.burnTime;
            int oldLevel = state.getValue(BurningHeaterBlock.LEVEL);

            if (this.burnTime > 0) {
                this.burnTime--;
                needsUpdate = this.burnTime % 20 == 0;
            }

            this.tryConsumeFuel();
            int newLevel = state.getValue(BurningHeaterBlock.LEVEL);

            // 仅在燃烧时间大幅变化或燃烧等级改变时同步到客户端
            boolean bigChange = Math.abs(this.burnTime - oldBurnTime) > 20
                || oldLevel != newLevel;

            if (bigChange) {
                level.sendBlockUpdated(pos, state, state, 3);
                needsUpdate = true;
            }

            if (needsUpdate) {
                this.setChanged();
                level.updateNeighbourForOutputSignal(pos, state.getBlock());
            }

            this.updateBurningState(level, pos, state);
            HeaterManager.addProducer(pos, level, ModHeaterInfos.BURNING_HEATER);
            return;
        }

        // 客户端逻辑：音效和粒子
        int burningLevel = state.getValue(BurningHeaterBlock.LEVEL);
        if (burningLevel >= 1) {
            RandomSource random = level.getRandom();
            if (burningLevel == 2 && random.nextInt(40) == 0) {
                level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                    ModSoundEvents.BURNING_HEATER.get(), SoundSource.BLOCKS, 1.0f, 1.0f, false);
            }
            if (burningLevel == 2 && random.nextInt(3) == 0) {
                double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
                double y = pos.getY() + 1.0;
                double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
                level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.05, 0.0);
            }
            if (burningLevel == 2) {
                if (random.nextInt(5) == 0) {
                    double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
                    double y = pos.getY() + 1.0;
                    double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
                    level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.1, 0.0);
                }
            } else {
                if (random.nextInt(10) == 0) {
                    double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4;
                    double y = pos.getY() + 0.8 + random.nextDouble() * 0.4;
                    double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4;
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0.0, 0.05, 0.0);
                }
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Level level = this.level;
        if (level != null) {
            Containers.dropContents(level, pos, this.itemHandler.copyToList());
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null) {
            this.lastSyncGameTime = this.level.getGameTime();
        }
    }

    @Override
    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider provider) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, provider);
        this.saveAdditional(output);
        return output.buildResult();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.burnTime = input.getIntOr("BurnTime", 0);
        // 从磁盘加载燃料物品
        ItemStack stack = input.read("FuelItem", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.itemHandler.set(0, ItemResource.of(stack), stack.getCount());
        if (this.level != null) {
            this.lastSyncGameTime = this.level.getGameTime();
        }
    }

    /**
     * 消耗燃烧时间（用于铁砧合成）
     *
     * <p>从当前缓存中精确扣除燃烧时间，并立即更新燃烧状态和客户端显示。</p>
     *
     * @param ticks 消耗的tick数
     */
    public void consumeBurnTime(int ticks) {
        if (ticks <= 0) return;
        this.burnTime = Math.max(0, this.burnTime - ticks);
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.updateBurningState(this.level, this.worldPosition, this.getBlockState());
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
        }
    }

    private void updateBurningState(Level level, BlockPos pos, BlockState state) {
        int targetLevel;
        if (this.burnTime >= BurningHeaterBlockEntity.LIT_THRESHOLD) {
            targetLevel = 2;
        } else if (this.burnTime > 0) {
            targetLevel = 1;
        } else {
            targetLevel = 0;
        }
        if (state.getValue(BurningHeaterBlock.LEVEL) != targetLevel) {
            level.setBlock(pos, state.setValue(BurningHeaterBlock.LEVEL, targetLevel), 3);
        }
    }

    private void tryConsumeFuel() {
        if (this.burnTime >= BurningHeaterBlockEntity.REFUEL_THRESHOLD) return;

        ItemResource fuelResource = this.itemHandler.getResource(0);
        if (fuelResource.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) return;
        ItemStack fuelStack = fuelResource.toStack();
        int burnTimePerItem = this.getItemBurnTime(serverLevel, fuelStack);
        if (burnTimePerItem <= 0) return;

        try (Transaction tx = Transaction.openRoot()) {
            if (this.itemHandler.extract(0, fuelResource, 1, tx) != 1) return;
            tx.commit();
        }
        this.burnTime += burnTimePerItem;
        var remainder = fuelStack.getCraftingRemainder();
        if (remainder != null && this.itemHandler.getResource(0).isEmpty()) {
            ItemStack remainderStack = remainder.create();
            this.itemHandler.set(0,
                ItemResource.of(remainderStack.getItem(), remainderStack.getComponentsPatch()),
                remainderStack.getCount()
            );
        }
    }

    public int getItemBurnTime(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        LootContext context = new LootContext.Builder(
            new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, this.getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(this.getBlockPos()))
                .withParameter(LootContextParams.CONTAINER, new SimpleContainer(stack))
                .withOptionalParameter(NeoForgeLootContextParams.QUERIED_STACK, stack)
                .create(LootContextParamSets.CONTAINER_PROCESS)
        ).create(Optional.empty());
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("BurnTime", this.burnTime);
        // 持久化燃料物品
        int count = this.itemHandler.getAmountAsInt(0);
        ItemStack fuelStack = this.itemHandler.getResource(0).toStack();
        if (!fuelStack.isEmpty()) {
            fuelStack = fuelStack.copyWithCount(count);
            output.store("FuelItem", ItemStack.CODEC, fuelStack);
        }
    }
}

