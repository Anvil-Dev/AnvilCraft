package dev.dubhe.anvilcraft.client.event;

import dev.anvilcraft.lib.v2.wheel.api.WheelMenuBuilder;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuModel;
import dev.anvilcraft.lib.v2.wheel.api.WheelSelectionEffect;
import dev.anvilcraft.lib.v2.wheel.client.input.WheelScreenController;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.init.ModKeyMappings;
import dev.dubhe.anvilcraft.client.renderer.item.ItemSlotClipping;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.AnvilHammerItem;
import dev.dubhe.anvilcraft.item.DragonRodItem;
import dev.dubhe.anvilcraft.item.EquipmentArmorItem;
import dev.dubhe.anvilcraft.item.HeavyHalberdItem;
import dev.dubhe.anvilcraft.item.MultitoolItem;
import dev.dubhe.anvilcraft.item.ResonatorItem;
import dev.dubhe.anvilcraft.item.property.component.Multiphase;
import dev.dubhe.anvilcraft.item.property.component.TerminalBinding;
import dev.dubhe.anvilcraft.network.SwitchDragonRodProtectContainersPacket;
import dev.dubhe.anvilcraft.network.SwitchEquipmentAbilityPacket;
import dev.dubhe.anvilcraft.network.SwitchHeavyHalberdModePacket;
import dev.dubhe.anvilcraft.network.SwitchMultitoolModePacket;
import dev.dubhe.anvilcraft.network.SwitchResonateModePacket;
import dev.dubhe.anvilcraft.network.TerminalBalanceModePacket;
import dev.dubhe.anvilcraft.network.multiple.MultiphasePackets;
import dev.dubhe.anvilcraft.saved.setting.mode.BalanceMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.Optional;
import javax.annotation.Nullable;

@SuppressWarnings({"OptionalUsedAsFieldOrParameterType", "OptionalAssignedToNull"})
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public class WheelLifecycleEventListener {
    private static final WheelScreenController CONTROLLER = new WheelScreenController();

    private static long resonatorKeyTime = -1L;
    private static boolean resonatorKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> resonatorWheelCache = null;

    private static long heavyHalberdKeyTime = -1L;
    private static boolean heavyHalberdKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> heavyHalberdWheelCache = null;

    private static long multitoolKeyTime = -1L;
    private static boolean multitoolKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> multitoolWheelCache = null;

    private static long dragonRodKeyTime = -1L;
    private static boolean dragonRodKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> dragonRodWheelCache = null;

    private static long equipmentKeyTime = -1L;
    private static boolean equipmentKeyWasDown = false;
    private static @Nullable WheelMenuModel equipmentWheelCache;

    private static long balanceKeyTime = -1L;
    private static boolean balanceKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> balanceWheelCache = null;

    private static long anvilHammerKeyTime = -1L;
    private static boolean anvilHammerKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> anvilHammerWheelCache = null;

    private static void renderWheelItem(GuiGraphics graphics, ItemStack stack) {
        ItemSlotClipping.runWithoutClip(() -> graphics.renderItem(stack, -8, -8));
    }

    /**
     * 多相物品在状态条目之后追加相位页。
     *
     * <p>每页条目数由 {@code slotsPerPage} 决定，相位条目从下一页开始：按住 Alt 打开时停在第一页，
     * 滚动滚轮切到相位页。</p>
     */
    private static WheelMenuBuilder withPhasePage(WheelMenuBuilder builder, InteractionHand hand, ItemStack holding) {
        Multiphase multiphase = holding.get(ModComponents.MULTIPHASE);
        if (multiphase == null) {
            return builder;
        }
        Multiphase display = multiphase.forDisplay(holding);
        for (int index = 0; index < display.phases().size(); index++) {
            WheelLifecycleEventListener.addMultiphaseWheelEntry(builder, hand, holding, display, index);
        }
        return builder;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (level == null) return;
        long gameTime = level.getGameTime();
        WheelLifecycleEventListener.openResonatorWheel(gameTime);
        WheelLifecycleEventListener.openHeavyHalberdWheel(gameTime);
        WheelLifecycleEventListener.openMultitoolWheel(gameTime);
        WheelLifecycleEventListener.openDragonRodWheel(gameTime);
        WheelLifecycleEventListener.openBalanceWheel(gameTime);
        WheelLifecycleEventListener.openEquipmentWheel(gameTime);
        WheelLifecycleEventListener.openAnvilHammerWheel(gameTime);
    }

    private static void openResonatorWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.resonatorKeyTime >= 0
            && gameTime - WheelLifecycleEventListener.resonatorKeyTime > 4
            && !WheelLifecycleEventListener.resonatorKeyWasDown
            && Minecraft.getInstance().screen == null
        ) {
            if (WheelLifecycleEventListener.resonatorWheelCache == null) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) return;
                InteractionHand hand = InteractionHand.MAIN_HAND;
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof ResonatorItem)) {
                    hand = InteractionHand.OFF_HAND;
                    stack = player.getOffhandItem();
                }
                if (!(stack.getItem() instanceof ResonatorItem)) return;
                WheelLifecycleEventListener.resonatorWheelCache = Optional.of(
                    WheelLifecycleEventListener.getResonatorWheel(hand, stack)
                );
            }
            if (WheelLifecycleEventListener.resonatorWheelCache.isEmpty()) return;
            CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.resonatorWheelCache.get());
            WheelLifecycleEventListener.resonatorKeyWasDown = true;
        }
    }

    private static void openMultitoolWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.multitoolKeyTime >= 0
            && gameTime - WheelLifecycleEventListener.multitoolKeyTime > 4
            && !WheelLifecycleEventListener.multitoolKeyWasDown
            && Minecraft.getInstance().screen == null
        ) {
            if (WheelLifecycleEventListener.multitoolWheelCache == null) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) return;
                InteractionHand hand = InteractionHand.MAIN_HAND;
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof MultitoolItem)) {
                    hand = InteractionHand.OFF_HAND;
                    stack = player.getOffhandItem();
                }
                if (!(stack.getItem() instanceof MultitoolItem)) return;
                WheelLifecycleEventListener.multitoolWheelCache = Optional.of(
                    WheelLifecycleEventListener.getMultitoolWheel(hand, stack)
                );
            }
            if (WheelLifecycleEventListener.multitoolWheelCache.isEmpty()) return;
            CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.multitoolWheelCache.get());
            WheelLifecycleEventListener.multitoolKeyWasDown = true;
        }
    }

    private static void openHeavyHalberdWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.heavyHalberdKeyTime >= 0
            && gameTime - WheelLifecycleEventListener.heavyHalberdKeyTime > 4
            && !WheelLifecycleEventListener.heavyHalberdKeyWasDown
            && Minecraft.getInstance().screen == null
        ) {
            if (WheelLifecycleEventListener.heavyHalberdWheelCache == null) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) return;
                InteractionHand hand = InteractionHand.MAIN_HAND;
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof HeavyHalberdItem)) {
                    hand = InteractionHand.OFF_HAND;
                    stack = player.getOffhandItem();
                }
                if (!(stack.getItem() instanceof HeavyHalberdItem)) return;
                WheelLifecycleEventListener.heavyHalberdWheelCache = Optional.of(
                    WheelLifecycleEventListener.getHeavyHalberdWheel(hand, stack)
                );
            }
            if (WheelLifecycleEventListener.heavyHalberdWheelCache.isEmpty()) return;
            CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.heavyHalberdWheelCache.get());
            WheelLifecycleEventListener.heavyHalberdKeyWasDown = true;
        }
    }

    private static void openDragonRodWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.dragonRodKeyTime > 0
            && gameTime - WheelLifecycleEventListener.dragonRodKeyTime > 4
            && !WheelLifecycleEventListener.dragonRodKeyWasDown
            && Minecraft.getInstance().screen == null
        ) {
            if (WheelLifecycleEventListener.dragonRodWheelCache == null) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) return;
                InteractionHand hand = InteractionHand.MAIN_HAND;
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof DragonRodItem)) {
                    hand = InteractionHand.OFF_HAND;
                    stack = player.getOffhandItem();
                }
                if (!(stack.getItem() instanceof DragonRodItem)) return;
                WheelLifecycleEventListener.dragonRodWheelCache = Optional.of(
                    WheelLifecycleEventListener.getDragonRodWheel(hand, stack)
                );
            }
            if (WheelLifecycleEventListener.dragonRodWheelCache.isEmpty()) return;
            CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.dragonRodWheelCache.get());
            WheelLifecycleEventListener.dragonRodKeyWasDown = true;
        }
    }

    private static void openEquipmentWheel(long gameTime) {
        Minecraft client = Minecraft.getInstance();
        if (equipmentKeyTime < 0 || gameTime - equipmentKeyTime <= 4 || client.player == null
            || client.screen != null || equipmentKeyWasDown) {
            return;
        }
        if (equipmentWheelCache == null) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = client.player.getItemInHand(hand);
                if (EquipmentArmorItem.abilityComponent(stack) == null) continue;
                equipmentWheelCache = getEquipmentWheel(hand, stack);
                break;
            }
        }
        if (equipmentWheelCache == null) return;
        CONTROLLER.onHoldKeyPressed(equipmentWheelCache);
        equipmentKeyWasDown = true;
    }

    private static void openBalanceWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.balanceKeyTime > 0
            && gameTime - WheelLifecycleEventListener.balanceKeyTime > 4
            && !WheelLifecycleEventListener.balanceKeyWasDown
            && Minecraft.getInstance().screen == null
        ) {
            if (WheelLifecycleEventListener.balanceWheelCache == null) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) return;
                if (!WheelLifecycleEventListener.holdsBoundTerminal(player)) return;
                WheelLifecycleEventListener.balanceWheelCache = Optional.of(
                    WheelLifecycleEventListener.getBalanceWheel()
                );
            }
            if (WheelLifecycleEventListener.balanceWheelCache.isEmpty()) return;
            CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.balanceWheelCache.get());
            WheelLifecycleEventListener.balanceKeyWasDown = true;
        }
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean holdsBoundTerminal(LocalPlayer player) {
        return WheelLifecycleEventListener.isBoundTerminal(player.getMainHandItem())
               || WheelLifecycleEventListener.isBoundTerminal(player.getOffhandItem());
    }

    private static boolean isBoundTerminal(ItemStack stack) {
        // 本地终端与潜影终端无需绑定，只要手持即可进入物品均衡模式
        if (stack.is(ModItems.LOCAL_TERMINAL) || stack.is(ModItems.SHULKER_TERMINAL)) {
            return true;
        }
        if (!stack.is(ModItems.HYPERDIMENSION_TERMINAL)) {
            return false;
        }
        TerminalBinding binding = stack.get(ModComponents.TERMINAL_BINDING);
        return binding != null && binding.id().isPresent();
    }

    private static void openAnvilHammerWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.anvilHammerKeyTime > 0
            && gameTime - WheelLifecycleEventListener.anvilHammerKeyTime > 4
            && !WheelLifecycleEventListener.anvilHammerKeyWasDown
            && Minecraft.getInstance().screen == null
        ) {
            if (WheelLifecycleEventListener.anvilHammerWheelCache == null) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) return;
                InteractionHand hand = InteractionHand.MAIN_HAND;
                ItemStack stack = player.getMainHandItem();
                if (!WheelLifecycleEventListener.isPhaseAnvilHammer(stack)) {
                    hand = InteractionHand.OFF_HAND;
                    stack = player.getOffhandItem();
                }
                if (!WheelLifecycleEventListener.isPhaseAnvilHammer(stack)) return;
                WheelLifecycleEventListener.anvilHammerWheelCache = Optional.of(
                    WheelLifecycleEventListener.getAnvilHammerWheel(hand, stack)
                );
            }
            if (WheelLifecycleEventListener.anvilHammerWheelCache.isEmpty()) return;
            CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.anvilHammerWheelCache.get());
            WheelLifecycleEventListener.anvilHammerKeyWasDown = true;
        }
    }

    /// 铁砧锤本身没有状态切换，只有相位可切
    private static boolean isPhaseAnvilHammer(ItemStack stack) {
        return stack.getItem() instanceof AnvilHammerItem && stack.has(ModComponents.MULTIPHASE);
    }

    private static WheelMenuModel getAnvilHammerWheel(InteractionHand hand, ItemStack holding) {
        Multiphase multiphase = holding.get(ModComponents.MULTIPHASE);
        int slots = multiphase == null ? 1 : multiphase.forDisplay(holding).phases().size();
        WheelMenuBuilder builder = WheelMenuBuilder.create().withoutFocus()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(slots);
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    private static void processAnvilHammerPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == GLFW.GLFW_RELEASE) {
            if (WheelLifecycleEventListener.anvilHammerKeyWasDown) {
                CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.anvilHammerKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.anvilHammerKeyTime <= 4
                && client.screen == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    if (WheelLifecycleEventListener.isPhaseAnvilHammer(client.player.getItemInHand(hand))) {
                        PacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                        break;
                    }
                }
            }
            WheelLifecycleEventListener.anvilHammerKeyWasDown = false;
            WheelLifecycleEventListener.anvilHammerKeyTime = -1L;
            WheelLifecycleEventListener.anvilHammerWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().screen != null) return;
        if (action == GLFW.GLFW_PRESS) {
            if (!WheelLifecycleEventListener.anvilHammerKeyWasDown) {
                WheelLifecycleEventListener.anvilHammerKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void addMultiphaseWheelEntry(
        WheelMenuBuilder builder,
        InteractionHand hand,
        ItemStack holding,
        Multiphase multiphase,
        int phaseIndex
    ) {
        builder.action(
            "phase_" + phaseIndex,
            multiphase.phaseDisplayName(phaseIndex),
            (graphics, pose, width, height) -> {
                ItemStack copied = holding.copy();
                multiphase.applySelectionPreview(copied, phaseIndex);
                renderWheelItem(graphics, copied);
            },
            ctx -> PacketDistributor.sendToServer(
                new MultiphasePackets.ChangePhase(hand, phaseIndex)
            )
        );
    }

    private static WheelMenuModel getResonatorWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create().withoutFocus()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(5)
            .action(
                "auto",
                Component.translatable("screen.anvilcraft.resonator.auto"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(ResonatorItem.AUTO_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "axe",
                Component.translatable("screen.anvilcraft.resonator.axe"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(ResonatorItem.AXE_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "shovel",
                Component.translatable("screen.anvilcraft.resonator.shovel"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(ResonatorItem.SHOVEL_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "hoe",
                Component.translatable("screen.anvilcraft.resonator.hoe"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(ResonatorItem.HOE_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "pickaxe",
                Component.translatable("screen.anvilcraft.resonator.pickaxe"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(ResonatorItem.PICKAXE_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            );
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    private static WheelMenuModel getHeavyHalberdWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create().withoutFocus()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(4)
            .action(
                "trident",
                Component.translatable("screen.anvilcraft.heavy_halberd.trident"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(HeavyHalberdItem.TRIDENT_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "spear",
                Component.translatable("screen.anvilcraft.heavy_halberd.spear"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(HeavyHalberdItem.SPEAR_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "sword",
                Component.translatable("screen.anvilcraft.heavy_halberd.sword"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(HeavyHalberdItem.SWORD_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "mace",
                Component.translatable("screen.anvilcraft.heavy_halberd.mace"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(HeavyHalberdItem.MACE_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, ctx.slotIndex())
                )
            );
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    private static WheelMenuModel getMultitoolWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create().withoutFocus()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(9)
            .action(
                "all",
                Component.translatable("screen.anvilcraft.multitool.all"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.ALL_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "shears",
                Component.translatable("item.minecraft.shears"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.SHEARS_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "flint_and_steel",
                Component.translatable("item.minecraft.flint_and_steel"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.FLINT_AND_STEEL_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "brush",
                Component.translatable("item.minecraft.brush"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.BRUSH_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "spyglass",
                Component.translatable("item.minecraft.spyglass"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.SPYGLASS_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "magnet",
                Component.translatable("item.anvilcraft.magnet"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.MAGNET_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "fishing_rod",
                Component.translatable("item.minecraft.fishing_rod"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.FISHING_ROD_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "carrot_on_a_stick",
                Component.translatable("item.minecraft.carrot_on_a_stick"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.CARROT_ON_A_STICK_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "warped_fungus_on_a_stick",
                Component.translatable("item.minecraft.warped_fungus_on_a_stick"),
                (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    copied.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(MultitoolItem.WARPED_FUNGUS_ON_A_STICK_MODE));
                    renderWheelItem(graphics, copied);
                },
                ctx -> PacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, ctx.slotIndex())
                )
            );
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    private static WheelMenuModel getEquipmentWheel(InteractionHand hand, ItemStack holding) {
        EquipmentSlot slot = ((EquipmentArmorItem) holding.getItem()).getEquipmentSlot();
        String ability = slot == EquipmentSlot.HEAD ? "night_vision" : "charged_jump";
        return WheelMenuBuilder.create().withoutFocus()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(2)
            .action("enable", Component.translatable("screen.anvilcraft.equipment." + ability + ".on"),
                (graphics, pose, width, height) -> renderWheelItem(graphics, holding),
                ctx -> PacketDistributor.sendToServer(new SwitchEquipmentAbilityPacket(hand, slot, true)))
            .action("disable", Component.translatable("screen.anvilcraft.equipment." + ability + ".off"),
                (graphics, pose, width, height) -> renderWheelItem(graphics, new ItemStack(Items.BARRIER)),
                ctx -> PacketDistributor.sendToServer(new SwitchEquipmentAbilityPacket(hand, slot, false)))
            .build();
    }

    private static WheelMenuModel getDragonRodWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create().withoutFocus()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(2);
        // 龙杖默认停在相位页，滚轮才切到「保护 / 吞噬容器」
        WheelLifecycleEventListener.withPhasePage(builder, hand, holding);
        builder.action(
            "protect",
            Component.translatable("screen.anvilcraft.dragon_rod.protect_containers"),
            (graphics, pose, width, height) -> renderWheelItem(graphics, new ItemStack(Blocks.CHEST)),
            ctx -> PacketDistributor.sendToServer(
                    new SwitchDragonRodProtectContainersPacket(hand, true)
            )
            )
            .action(
            "devour",
            Component.translatable("screen.anvilcraft.dragon_rod.devour_containers"),
            (graphics, pose, width, height) -> {
                    ItemStack copied = holding.copy();
                    renderWheelItem(graphics, copied);
            },
            ctx -> PacketDistributor.sendToServer(
                    new SwitchDragonRodProtectContainersPacket(hand, false)
            )
        );
        return builder.build();
    }

    /** 轮盘中渲染的终端图标：跟随玩家当前手持 / 副手的终端（本地 / 潜影 / 超维），
     *  而非固定渲染超维终端。 */
    private static ItemStack heldBalanceTerminal() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            ItemStack hand = minecraft.player.getMainHandItem();
            if (WheelLifecycleEventListener.isTerminal(hand)) {
                return hand;
            }
            hand = minecraft.player.getOffhandItem();
            if (WheelLifecycleEventListener.isTerminal(hand)) {
                return hand;
            }
        }
        return ModItems.HYPERDIMENSION_TERMINAL.asStack();
    }

    private static boolean isTerminal(ItemStack stack) {
        return stack.is(ModItems.LOCAL_TERMINAL)
               || stack.is(ModItems.SHULKER_TERMINAL)
               || stack.is(ModItems.HYPERDIMENSION_TERMINAL);
    }

    private static WheelMenuModel getBalanceWheel() {
        return WheelMenuBuilder.create().withoutFocus()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(4)
            .action(
                "smart",
                Component.translatable("screen.anvilcraft.balance_mode.smart"),
                (graphics, pose, width, height) -> graphics.renderFakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> PacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.SMART))
            )
            .action(
                "restock",
                Component.translatable("screen.anvilcraft.balance_mode.restock"),
                (graphics, pose, width, height) -> graphics.renderFakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> PacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.RESTOCK))
            )
            .action(
                "off",
                Component.translatable("screen.anvilcraft.balance_mode.off"),
                (graphics, pose, width, height) -> graphics.renderFakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> PacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.OFF))
            )
            .action(
                "deposit",
                Component.translatable("screen.anvilcraft.balance_mode.deposit"),
                (graphics, pose, width, height) -> graphics.renderFakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> PacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.DEPOSIT))
            )
            .build();
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        if (ModKeyMappings.shouldIgnoreForDebugChord(event.getAction())) return;

        if (ModKeyMappings.SWITCH_TOOL_MODE.get().matches(event.getKey(), event.getScanCode())) {
            WheelLifecycleEventListener.processResonatorPress(client, event.getAction());
            WheelLifecycleEventListener.processHeavyHalberdPress(client, event.getAction());
            WheelLifecycleEventListener.processMultitoolPress(client, event.getAction());
            WheelLifecycleEventListener.processDragonRodPress(client, event.getAction());
            WheelLifecycleEventListener.processBalancePress(client, event.getAction());
            WheelLifecycleEventListener.processEquipmentPress(client, event.getAction());
            WheelLifecycleEventListener.processAnvilHammerPress(client, event.getAction());
        }
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.MouseButton.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        if (ModKeyMappings.SWITCH_TOOL_MODE.get().matchesMouse(event.getButton())) {
            WheelLifecycleEventListener.processResonatorPress(client, event.getAction());
            WheelLifecycleEventListener.processHeavyHalberdPress(client, event.getAction());
            WheelLifecycleEventListener.processMultitoolPress(client, event.getAction());
            WheelLifecycleEventListener.processDragonRodPress(client, event.getAction());
            WheelLifecycleEventListener.processBalancePress(client, event.getAction());
            WheelLifecycleEventListener.processEquipmentPress(client, event.getAction());
            WheelLifecycleEventListener.processAnvilHammerPress(client, event.getAction());
        }
    }

    private static void processResonatorPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == GLFW.GLFW_RELEASE) {
            if (WheelLifecycleEventListener.resonatorKeyWasDown) {
                CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.resonatorKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.resonatorKeyTime <= 4
                && client.screen == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof ResonatorItem)) continue;
                    // 带多相时轻按优先切相位，没有多相才切状态
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        PacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                    } else {
                        PacketDistributor.sendToServer(new SwitchResonateModePacket(hand));
                    }
                    break;
                }
            }
            WheelLifecycleEventListener.resonatorKeyWasDown = false;
            WheelLifecycleEventListener.resonatorKeyTime = -1L;
            WheelLifecycleEventListener.resonatorWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().screen != null) return;
        if (action == GLFW.GLFW_PRESS) {
            if (!WheelLifecycleEventListener.resonatorKeyWasDown) {
                WheelLifecycleEventListener.resonatorKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void processMultitoolPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == GLFW.GLFW_RELEASE) {
            if (WheelLifecycleEventListener.multitoolKeyWasDown) {
                CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.multitoolKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.multitoolKeyTime <= 4
                && client.screen == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof MultitoolItem)) continue;
                    // 带多相时轻按优先切相位，没有多相才切状态
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        PacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                    } else {
                        PacketDistributor.sendToServer(new SwitchMultitoolModePacket(hand));
                    }
                    break;
                }
            }
            WheelLifecycleEventListener.multitoolKeyWasDown = false;
            WheelLifecycleEventListener.multitoolKeyTime = -1L;
            WheelLifecycleEventListener.multitoolWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().screen != null) return;
        if (action == GLFW.GLFW_PRESS) {
            if (!WheelLifecycleEventListener.multitoolKeyWasDown) {
                WheelLifecycleEventListener.multitoolKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void processHeavyHalberdPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == GLFW.GLFW_RELEASE) {
            if (WheelLifecycleEventListener.heavyHalberdKeyWasDown) {
                CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.heavyHalberdKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.heavyHalberdKeyTime <= 4
                && client.screen == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof HeavyHalberdItem)) continue;
                    // 带多相时轻按优先切相位，没有多相才切状态
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        PacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                    } else {
                        PacketDistributor.sendToServer(new SwitchHeavyHalberdModePacket(hand));
                    }
                    break;
                }
            }
            WheelLifecycleEventListener.heavyHalberdKeyWasDown = false;
            WheelLifecycleEventListener.heavyHalberdKeyTime = -1L;
            WheelLifecycleEventListener.heavyHalberdWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().screen != null) return;
        if (action == GLFW.GLFW_PRESS) {
            if (!WheelLifecycleEventListener.heavyHalberdKeyWasDown) {
                WheelLifecycleEventListener.heavyHalberdKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void processDragonRodPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == GLFW.GLFW_RELEASE) {
            if (WheelLifecycleEventListener.dragonRodKeyWasDown) {
                CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.dragonRodKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.dragonRodKeyTime <= 4
                && client.screen == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof DragonRodItem)) continue;
                    // 带多相时轻按优先切相位
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        PacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                        break;
                    }
                    boolean protect = stack.getOrDefault(ModComponents.DEVOUR_PROTECT_CONTAINERS, false);
                    PacketDistributor.sendToServer(new SwitchDragonRodProtectContainersPacket(hand, !protect));
                    break;
                }
            }
            WheelLifecycleEventListener.dragonRodKeyWasDown = false;
            WheelLifecycleEventListener.dragonRodKeyTime = -1L;
            WheelLifecycleEventListener.dragonRodWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().screen != null) return;
        if (action == GLFW.GLFW_PRESS) {
            if (!WheelLifecycleEventListener.dragonRodKeyWasDown) {
                WheelLifecycleEventListener.dragonRodKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void processEquipmentPress(Minecraft client, int action) {
        if (action == GLFW.GLFW_RELEASE) {
            if (equipmentKeyWasDown) CONTROLLER.onHoldKeyReleased();
            equipmentKeyWasDown = false;
            equipmentKeyTime = -1L;
            equipmentWheelCache = null;
        } else if (action == GLFW.GLFW_PRESS && client.level != null && client.screen == null && !equipmentKeyWasDown) {
            equipmentKeyTime = client.level.getGameTime();
        }
    }

    private static void processBalancePress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == GLFW.GLFW_RELEASE) {
            if (WheelLifecycleEventListener.balanceKeyWasDown) {
                CONTROLLER.onHoldKeyReleased();
            }
            WheelLifecycleEventListener.balanceKeyWasDown = false;
            WheelLifecycleEventListener.balanceKeyTime = -1L;
            WheelLifecycleEventListener.balanceWheelCache = null;
            return;
        }
        // 只有手持已绑定终端时才呼出物品均衡轮盘，不干扰工具的 Alt 轮盘
        if (client.player == null || !WheelLifecycleEventListener.holdsBoundTerminal(client.player)) {
            return;
        }
        if (Minecraft.getInstance().screen != null) return;
        if (action == GLFW.GLFW_PRESS) {
            if (!WheelLifecycleEventListener.balanceKeyWasDown) {
                WheelLifecycleEventListener.balanceKeyTime = client.level.getGameTime();
            }
        }
    }
}
