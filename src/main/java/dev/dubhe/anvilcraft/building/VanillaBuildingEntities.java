package dev.dubhe.anvilcraft.building;

import dev.dubhe.anvilcraft.api.fluid.IFluidResourceHandlerHolder;
import dev.dubhe.anvilcraft.entity.FluidTankMinecartEntity;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 施工实体适配注册:船/矿车/盔甲架/画/展示框、刷怪蛋。 */
public final class VanillaBuildingEntities {
    private VanillaBuildingEntities() {
    }

    public static void register() {
        EntityBuildAdapters.register(new VehicleAdapter());
        EntityBuildAdapters.register(new ArmorStandAdapter());
        EntityBuildAdapters.register(new HangingAdapter());

    }

    private static CompoundTag saveSanitized(Entity entity) {
        CompoundTag tag = new CompoundTag();
        BlueprintLeashes.save(entity, tag);
        tag.remove("UUID");
        return tag;
    }

    private static void extractContainer(Container container, List<EntityBuildAdapter.SlotStack> contents) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            contents.add(new EntityBuildAdapter.SlotStack(slot, stack.copy()));
            container.setItem(slot, ItemStack.EMPTY);
        }
    }

    private static final class VehicleAdapter implements EntityBuildAdapter {
        @Override
        public boolean matches(Entity entity, CompoundTag nbt) {
            return entity instanceof AbstractBoat || entity instanceof AbstractMinecart;
        }

        @Override
        public boolean matches(EntityType<?> type, CompoundTag nbt) {
            if (type == EntityTypes.MINECART
                || type == EntityTypes.CHEST_MINECART
                || type == EntityTypes.HOPPER_MINECART
                || type == EntityTypes.FURNACE_MINECART
                || type == EntityTypes.TNT_MINECART
                || type == EntityTypes.COMMAND_BLOCK_MINECART) {
                return true;
            }
            Class<? extends Entity> base = type.getBaseClass();
            return AbstractBoat.class.isAssignableFrom(base) || AbstractMinecart.class.isAssignableFrom(base);
        }

        @Override
        public Planned plan(ServerLevel level, StructureSnapshot.EntityEntry entry, CompoundTag transformedNbt) {
            EntityType<?> type = EntityBuildAdapters.typeOf(transformedNbt).orElse(null);
            Entity entity = EntityBuildAdapters.create(transformedNbt, level).orElse(null);
            List<SlotStack> contents = new ArrayList<>();
            ItemStack material = ItemStack.EMPTY;
            if (entity instanceof Container container) {
                extractContainer(container, contents);
            }
            if (entity instanceof AbstractBoat boat) {
                material = boat.getPickResult();
            } else if (entity instanceof AbstractMinecart cart) {
                material = cart.getPickResult();
            }
            if (material == null || material.isEmpty()) {
                material = vehicleItem(type);
            }
            if (material.isEmpty()) {
                return Planned.skip();
            }
            CompoundTag sanitized = entity == null ? transformedNbt.copy() : saveSanitized(entity);
            sanitized.putString("id", entity == null
                ? transformedNbt.getStringOr("id", "") : EntityType.getKey(entity.getType()).toString());
            List<FluidBuildAdapter.TankFluid> fluids = new ArrayList<>();
            if (entity != null) {
                ResourceHandler<FluidResource> handler = fluidHandlerOf(entity);
                if (handler != null) {
                    for (int tank = 0; tank < handler.size(); tank++) {
                        if (!handler.getResource(tank).toStack(handler.getAmountAsInt(tank)).isEmpty()) {
                            fluids.add(new FluidBuildAdapter.TankFluid(tank,
                                handler.getResource(tank).toStack(handler.getAmountAsInt(tank))));
                        }
                    }
                }
                if (entity instanceof FluidTankMinecartEntity) {
                    material = ModItems.FLUID_TANK_MINECART.asStack();
                }
            }
            return new Planned(material, ItemStack.EMPTY, sanitized, List.copyOf(contents), fluids, false);
        }
    }

    private static final class ArmorStandAdapter implements EntityBuildAdapter {
        @Override
        public boolean matches(EntityType<?> type, CompoundTag nbt) {
            return type == EntityTypes.ARMOR_STAND;
        }

        @Override
        public Planned plan(ServerLevel level, StructureSnapshot.EntityEntry entry, CompoundTag transformedNbt) {
            Entity entity = EntityBuildAdapters.create(transformedNbt, level).orElse(null);
            if (!(entity instanceof ArmorStand stand)) {
                return Planned.skip();
            }
            List<SlotStack> contents = new ArrayList<>();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = stand.getItemBySlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                contents.add(new SlotStack(slot.ordinal(), stack.copy()));
                stand.setItemSlot(slot, ItemStack.EMPTY);
            }
            return new Planned(
                new ItemStack(Items.ARMOR_STAND),
                ItemStack.EMPTY,
                saveSanitized(stand),
                List.copyOf(contents),
                List.of(),
                false
            );
        }

        @Override
        public void insertContents(Entity entity, List<SlotStack> contents, HolderLookup.Provider registries) {
            if (!(entity instanceof ArmorStand stand)) {
                return;
            }
            EquipmentSlot[] slots = EquipmentSlot.values();
            for (SlotStack content : contents) {
                if (content.slot() >= 0 && content.slot() < slots.length) {
                    stand.setItemSlot(slots[content.slot()], content.stack().copy());
                }
            }
        }
    }

    private static final class HangingAdapter implements EntityBuildAdapter {
        @Override
        public boolean matches(EntityType<?> type, CompoundTag nbt) {
            return type == EntityTypes.ITEM_FRAME
                || type == EntityTypes.GLOW_ITEM_FRAME
                || type == EntityTypes.PAINTING || type == EntityTypes.LEASH_KNOT;
        }

        @Override
        public Planned plan(ServerLevel level, StructureSnapshot.EntityEntry entry, CompoundTag transformedNbt) {
            Entity entity = EntityBuildAdapters.create(transformedNbt, level).orElse(null);
            if (entity == null) {
                return Planned.skip();
            }
            List<SlotStack> contents = new ArrayList<>();
            ItemStack material;
            switch (entity) {
                case ItemFrame frame -> {
                    material = new ItemStack(frame.getType() == EntityTypes.GLOW_ITEM_FRAME
                                             ? Items.GLOW_ITEM_FRAME
                                             : Items.ITEM_FRAME);
                    ItemStack displayed = frame.getItem();
                    if (!displayed.isEmpty()) {
                        contents.add(new SlotStack(0, displayed.copy()));
                        frame.setItem(ItemStack.EMPTY);
                    }
                }
                case Painting painting -> material = new ItemStack(Items.PAINTING);
                case LeashFenceKnotEntity leashFenceKnotEntity -> material = ItemStack.EMPTY;
                default -> {
                    return Planned.skip();
                }
            }
            return new Planned(material, ItemStack.EMPTY, saveSanitized(entity), List.copyOf(contents), List.of(), false);
        }

        @Override
        public void insertContents(Entity entity, List<SlotStack> contents, HolderLookup.Provider registries) {
            if (!(entity instanceof ItemFrame frame) || contents.isEmpty()) {
                return;
            }
            frame.setItem(contents.getFirst().stack().copy(), false);
        }
    }

    private static ItemStack vehicleItem(@Nullable EntityType<?> type) {
        if (type == EntityTypes.HOPPER_MINECART) {
            return new ItemStack(Items.HOPPER_MINECART);
        }
        if (type == EntityTypes.CHEST_MINECART) {
            return new ItemStack(Items.CHEST_MINECART);
        }
        if (type == EntityTypes.FURNACE_MINECART) {
            return new ItemStack(Items.FURNACE_MINECART);
        }
        if (type == EntityTypes.TNT_MINECART) {
            return new ItemStack(Items.TNT_MINECART);
        }
        if (type == EntityTypes.COMMAND_BLOCK_MINECART) {
            return new ItemStack(Items.COMMAND_BLOCK_MINECART);
        }
        if (type == EntityTypes.MINECART) {
            return new ItemStack(Items.MINECART);
        }
        if (type == EntityTypes.OAK_BOAT) {
            return new ItemStack(Items.OAK_BOAT);
        }
        if (type == EntityTypes.OAK_CHEST_BOAT) {
            return new ItemStack(Items.OAK_CHEST_BOAT);
        }
        return ItemStack.EMPTY;
    }

    @Nullable
    private static ResourceHandler<FluidResource> fluidHandlerOf(Entity entity) {
        if (entity instanceof IFluidResourceHandlerHolder holder) {
            return holder.getFluidHandler();
        }
        return entity.getCapability(Capabilities.Fluid.ENTITY, null);
    }
}
