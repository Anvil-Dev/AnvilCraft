package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.StoredItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 过筛台方块实体，用于存储原料，并在铁砧砸落时执行过筛配方。
 */
public class SiftingTableBlockEntity extends ProcessingTableBlockEntity {
    private ItemStack sieve = new ItemStack(Items.SCAFFOLDING);

    public SiftingTableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static boolean isSieve(ItemStack stack) {
        return stack.is(Items.SCAFFOLDING) || stack.is(ModBlocks.CRAB_TRAP.asItem());
    }

    private static ItemStack singleSieve(ItemStack stack) {
        return isSieve(stack) ? stack.copyWithCount(1) : new ItemStack(Items.SCAFFOLDING);
    }

    public ItemStack copySieve() {
        return this.sieve.copy();
    }

    public void setSieve(ItemStack stack) {
        this.sieve = singleSieve(stack);
        this.setChanged();
        this.sendUpdate();
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        StoredItem stored = components.get(ModComponents.SIEVE);
        this.setSieve(stored == null ? ItemStack.EMPTY : stored.stored());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModComponents.SIEVE, new StoredItem(this.copySieve()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Sieve", ItemStack.CODEC, this.sieve);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ItemStack stack = input.read("Sieve", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.sieve = singleSieve(stack);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("Sieve");
    }
}
