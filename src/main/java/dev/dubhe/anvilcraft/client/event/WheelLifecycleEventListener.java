package dev.dubhe.anvilcraft.client.event;

import com.mojang.blaze3d.platform.InputConstants;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuBuilder;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuModel;
import dev.anvilcraft.lib.v2.wheel.api.WheelSelectionEffect;
import dev.anvilcraft.lib.v2.wheel.client.input.WheelScreenController;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.multipart.FlexibleMultiPartBlock;
import dev.dubhe.anvilcraft.block.multipart.IMultiPartBlockModelHolder;
import dev.dubhe.anvilcraft.block.multipart.IMultiPartBlockModelHolder.ModelRenderTarget;
import dev.dubhe.anvilcraft.client.init.ModKeyMappings;
import dev.dubhe.anvilcraft.client.support.HammerPreviewState;
import dev.dubhe.anvilcraft.client.support.HammerWheelIconRenderer;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.armor.EquipmentArmorItem;
import dev.dubhe.anvilcraft.item.property.component.Multiphase;
import dev.dubhe.anvilcraft.item.property.component.TerminalBinding;
import dev.dubhe.anvilcraft.item.tool.AnvilHammerItem;
import dev.dubhe.anvilcraft.item.tool.DragonRodItem;
import dev.dubhe.anvilcraft.item.tool.HeavyHalberdItem;
import dev.dubhe.anvilcraft.item.tool.HeavyHalberdMode;
import dev.dubhe.anvilcraft.item.tool.MultitoolItem;
import dev.dubhe.anvilcraft.item.tool.MultitoolMode;
import dev.dubhe.anvilcraft.item.tool.ResonateMode;
import dev.dubhe.anvilcraft.item.tool.ResonatorItem;
import dev.dubhe.anvilcraft.network.HammerChangeBlockPacket;
import dev.dubhe.anvilcraft.network.HammerChangeFlexibleMultiPartBlockPacket;
import dev.dubhe.anvilcraft.network.HammerUsePacket;
import dev.dubhe.anvilcraft.network.SwitchDragonRodProtectContainersPacket;
import dev.dubhe.anvilcraft.network.SwitchEquipmentAbilityPacket;
import dev.dubhe.anvilcraft.network.SwitchHeavyHalberdModePacket;
import dev.dubhe.anvilcraft.network.SwitchMultitoolModePacket;
import dev.dubhe.anvilcraft.network.SwitchResonateModePacket;
import dev.dubhe.anvilcraft.network.TerminalBalanceModePacket;
import dev.dubhe.anvilcraft.network.multiple.MultiphasePackets;
import dev.dubhe.anvilcraft.saved.setting.mode.BalanceMode;
import dev.dubhe.anvilcraft.util.StateUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

@SuppressWarnings({"OptionalUsedAsFieldOrParameterType", "OptionalAssignedToNull"})
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public class WheelLifecycleEventListener {
    private static final WheelScreenController CONTROLLER = new WheelScreenController();

    private static long dragonRodKeyTime = -1L;
    private static boolean dragonRodKeyWasDown;
    private static @Nullable Optional<WheelMenuModel> dragonRodWheelCache;

    private static long equipmentKeyTime = -1L;
    private static boolean equipmentKeyWasDown;
    private static @Nullable WheelMenuModel equipmentWheelCache;

    private static long balanceKeyTime = -1L;
    private static boolean balanceKeyWasDown;
    private static @Nullable Optional<WheelMenuModel> balanceWheelCache;

    private static long hammerKeyTime = -1L;
    private static boolean hammerKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> hammerWheelCache = null;
    private static @Nullable HammerPreviewState hammerPreview;
    
    private static @Nullable Supplier<Boolean> hammerInteraction = null;

    private static long anvilHammerKeyTime = -1L;
    private static boolean anvilHammerKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> anvilHammerWheelCache = null;

    private static long resonatorKeyTime = -1L;
    private static boolean resonatorKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> resonatorWheelCache = null;

    private static long heavyHalberdKeyTime = -1L;
    private static boolean heavyHalberdKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> heavyHalberdWheelCache = null;

    private static long multitoolKeyTime = -1L;
    private static boolean multitoolKeyWasDown = false;
    private static @Nullable Optional<WheelMenuModel> multitoolWheelCache = null;

    /** 判断当前是否正在通过长按铁砧锤打开方块状态选择轮。 */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean isHammerWheelOpen() {
        return WheelLifecycleEventListener.hammerKeyWasDown && WheelLifecycleEventListener.hammerWheelCache != null
               && WheelLifecycleEventListener.hammerWheelCache.isPresent();
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean isHammerWheelModel(WheelMenuModel model) {
        return WheelLifecycleEventListener.hammerWheelCache != null && WheelLifecycleEventListener.hammerWheelCache.orElse(null) == model;
    }

    public static @Nullable HammerPreviewState hammerPreview(WheelMenuModel model) {
        return WheelLifecycleEventListener.isHammerWheelModel(model) ? WheelLifecycleEventListener.hammerPreview : null;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (level == null) {
            return;
        }
        long gameTime = level.getGameTime();
        WheelLifecycleEventListener.openPendingHammerWheel(client, gameTime);
        WheelLifecycleEventListener.openResonatorWheel(gameTime);
        WheelLifecycleEventListener.openHeavyHalberdWheel(gameTime);
        WheelLifecycleEventListener.openMultitoolWheel(gameTime);
        WheelLifecycleEventListener.openDragonRodWheel(gameTime);
        WheelLifecycleEventListener.openBalanceWheel(gameTime);
        WheelLifecycleEventListener.openEquipmentWheel(gameTime);
        WheelLifecycleEventListener.openAnvilHammerWheel(gameTime);
    }

    public static boolean openHammerWheel(
        long gameTime,
        Level level,
        BlockPos targetPos,
        InteractionHand hand,
        @Nullable Property<?> property,
        Supplier<List<BlockState>> possibleStatesFac,
        BlockHitResult hitVec
    ) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) {
            return false;
        }
        if (property == null) {
            return WheelLifecycleEventListener.interactWithHammer(player, level, targetPos, hand, hitVec);
        }
        if (!player.getAbilities().mayBuild) {
            return false;
        }
        if (!AnvilHammerItem.ableToUseAnvilHammer(level, targetPos, player)) {
            return false;
        }
        if (WheelLifecycleEventListener.hammerWheelCache != null) {
            return true;
        }
        List<BlockState> possibleStates = possibleStatesFac.get();
        if (possibleStates.isEmpty()) {
            return true;
        }
        if (client.getCameraEntity() == null) {
            return false;
        }
        if (WheelLifecycleEventListener.hammerKeyTime < 0) {
            WheelLifecycleEventListener.hammerKeyTime = gameTime;
        }
        WheelLifecycleEventListener.hammerWheelCache = Optional.of(WheelLifecycleEventListener.getHammerWheel(
            targetPos,
            property,
            possibleStates,
            client.getCameraEntity().getRotationVector()
        ));
        WheelLifecycleEventListener.hammerInteraction = () ->
            WheelLifecycleEventListener.interactWithHammer(player, level, targetPos, hand, hitVec);
        return true;
    }

    private static boolean interactWithHammer(
        LocalPlayer player, Level level, BlockPos targetPos, InteractionHand hand, BlockHitResult hitVec
    ) {
        boolean interacted = AnvilHammerItem.interactWithBlock(
            player, targetPos, level, player.getItemInHand(hand), hand, hitVec
        );
        boolean canChange = player.getAbilities().mayBuild
                            && AnvilHammerItem.ableToUseAnvilHammer(level, targetPos, player);
        if (!interacted && !canChange && AnvilHammerItem.shouldPlaceOffhandBlock(player, level, hitVec)) {
            return false;
        }
        ClientPacketDistributor.sendToServer(new HammerUsePacket(targetPos, hand, hitVec));
        return interacted || canChange;
    }

    private static void openPendingHammerWheel(Minecraft client, long gameTime) {
        if (WheelLifecycleEventListener.hammerKeyWasDown || client.gui.screen() != null || !client.options.keyUse.isDown()) {
            return;
        }
        if (WheelLifecycleEventListener.hammerWheelCache == null || WheelLifecycleEventListener.hammerWheelCache.isEmpty()) {
            return;
        }
        if (gameTime - WheelLifecycleEventListener.hammerKeyTime < 3) {
            return;
        }
        WheelLifecycleEventListener.CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.hammerWheelCache.get());
        WheelLifecycleEventListener.hammerKeyWasDown = true;
    }

    private static void openResonatorWheel(long gameTime) {
        if (WheelLifecycleEventListener.resonatorKeyTime <= 0) {
            return;
        }
        if (WheelLifecycleEventListener.resonatorKeyWasDown || Minecraft.getInstance().gui.screen() != null) {
            return;
        }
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
        if (gameTime - WheelLifecycleEventListener.resonatorKeyTime > 4) {
            if (WheelLifecycleEventListener.resonatorWheelCache.isEmpty()) return;
            WheelLifecycleEventListener.CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.resonatorWheelCache.get());
            WheelLifecycleEventListener.resonatorKeyWasDown = true;
        }
    }

    private static void openMultitoolWheel(long gameTime) {
        if (WheelLifecycleEventListener.multitoolKeyTime <= 0) {
            return;
        }
        if (WheelLifecycleEventListener.multitoolKeyWasDown || Minecraft.getInstance().gui.screen() != null) {
            return;
        }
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
        if (gameTime - WheelLifecycleEventListener.multitoolKeyTime > 4) {
            if (WheelLifecycleEventListener.multitoolWheelCache.isEmpty()) return;
            WheelLifecycleEventListener.CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.multitoolWheelCache.get());
            WheelLifecycleEventListener.multitoolKeyWasDown = true;
        }
    }

    private static WheelMenuModel getHammerWheel(
        BlockPos targetPos,
        Property<?> property,
        List<BlockState> possibleStates,
        Vec2 camera
    ) {
        var level = Objects.requireNonNull(Minecraft.getInstance().level);
        BlockState initialState = level.getBlockState(targetPos);
        WheelLifecycleEventListener.hammerPreview = new HammerPreviewState(targetPos, initialState, possibleStates);
        int slotsPerPage = StateUtil.hasHammerPages(initialState, property) ? 4 : possibleStates.size();
        WheelMenuBuilder builder = WheelMenuBuilder.create().slotsPerPage(slotsPerPage).focusTarget(targetPos);
        var selection = HammerWheelDirection.selection(possibleStates, property, initialState);
        if (selection != null) {
            builder.focusSelection(selection);
        }
        for (int index = 0; index < possibleStates.size(); index++) {
            BlockState state = possibleStates.get(index);
            ModelRenderTarget modelTarget = state.getBlock() instanceof IMultiPartBlockModelHolder holder
                ? holder.getModelRenderTarget(level, targetPos, initialState, state) : new ModelRenderTarget(targetPos, state);
            HammerWheelIconRenderer icon = new HammerWheelIconRenderer(level, modelTarget);
            builder.action(
                Integer.toString(index),
                HammerWheelLabel.describe(state, property),
                (graphics, _, width, height) -> icon.render(graphics, camera, Math.min(width, height)),
                _ -> WheelLifecycleEventListener.sendHammerChangeBlockPacketToServer(state, targetPos)
            );
        }
        return builder.build();
    }

    private static void openHeavyHalberdWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.heavyHalberdKeyTime > 0
            && gameTime - WheelLifecycleEventListener.heavyHalberdKeyTime > 4
        ) {
            if (WheelLifecycleEventListener.heavyHalberdKeyWasDown || Minecraft.getInstance().gui.screen() != null) {
                return;
            }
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
            WheelLifecycleEventListener.CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.heavyHalberdWheelCache.get());
            WheelLifecycleEventListener.heavyHalberdKeyWasDown = true;
        }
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

    private static void openAnvilHammerWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.anvilHammerKeyTime > 0
            && gameTime - WheelLifecycleEventListener.anvilHammerKeyTime > 4
        ) {
            if (WheelLifecycleEventListener.anvilHammerKeyWasDown || Minecraft.getInstance().gui.screen() != null) {
                return;
            }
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
            WheelLifecycleEventListener.CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.anvilHammerWheelCache.get());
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
        WheelMenuBuilder builder = WheelMenuBuilder.create().slotsPerPage(slots);
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    private static void processAnvilHammerPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == InputConstants.RELEASE) {
            if (WheelLifecycleEventListener.anvilHammerKeyWasDown) {
                WheelLifecycleEventListener.CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.anvilHammerKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.anvilHammerKeyTime <= 4
                && client.gui.screen() == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    if (WheelLifecycleEventListener.isPhaseAnvilHammer(client.player.getItemInHand(hand))) {
                        ClientPacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                        break;
                    }
                }
            }
            WheelLifecycleEventListener.anvilHammerKeyWasDown = false;
            WheelLifecycleEventListener.anvilHammerKeyTime = -1L;
            WheelLifecycleEventListener.anvilHammerWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().gui.screen() != null) return;
        if (action == InputConstants.PRESS) {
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
            (graphics, _, _, _) -> {
                ItemStack copied = holding.copy();
                multiphase.applySelectionPreview(copied, phaseIndex);
                graphics.item(copied, -8, -8, 9910597);
            },
            _ -> ClientPacketDistributor.sendToServer(
                new MultiphasePackets.ChangePhase(hand, phaseIndex)
            )
        );
    }

    private static WheelMenuModel getResonatorWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create()
            .slotsPerPage(5)
            .action(
                "auto",
                Component.translatable("screen.anvilcraft.resonator.auto"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.RESONATE_MODE, ResonateMode.AUTO);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "axe",
                Component.translatable("screen.anvilcraft.resonator.axe"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.RESONATE_MODE, ResonateMode.AXE);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "shovel",
                Component.translatable("screen.anvilcraft.resonator.shovel"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.RESONATE_MODE, ResonateMode.SHOVEL);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "hoe",
                Component.translatable("screen.anvilcraft.resonator.hoe"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.RESONATE_MODE, ResonateMode.HOE);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            .action(
                "pickaxe",
                Component.translatable("screen.anvilcraft.resonator.pickaxe"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.RESONATE_MODE, ResonateMode.PICKAXE);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchResonateModePacket(hand, ctx.slotIndex())
                )
            )
            ;
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    private static WheelMenuModel getHeavyHalberdWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create()
            .slotsPerPage(4)
            .action(
                "trident",
                Component.translatable("screen.anvilcraft.heavy_halberd.trident"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.HEAVY_HALBERD_MODE, HeavyHalberdMode.TRIDENT);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, HeavyHalberdMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "spear",
                Component.translatable("screen.anvilcraft.heavy_halberd.spear"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.HEAVY_HALBERD_MODE, HeavyHalberdMode.SPEAR);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, HeavyHalberdMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "sword",
                Component.translatable("screen.anvilcraft.heavy_halberd.sword"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.HEAVY_HALBERD_MODE, HeavyHalberdMode.SWORD);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, HeavyHalberdMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "mace",
                Component.translatable("screen.anvilcraft.heavy_halberd.mace"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.HEAVY_HALBERD_MODE, HeavyHalberdMode.MACE);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchHeavyHalberdModePacket(hand, HeavyHalberdMode.values()[ctx.slotIndex()])
                )
            )
            ;
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    private static WheelMenuModel getMultitoolWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create()
            .slotsPerPage(9)
            .action(
                "all",
                Component.translatable("screen.anvilcraft.multitool.all"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.ALL);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "shears",
                Component.translatable("item.minecraft.shears"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.SHEARS);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "flint_and_steel",
                Component.translatable("item.minecraft.flint_and_steel"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.FLINT_AND_STEEL);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "brush",
                Component.translatable("item.minecraft.brush"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.BRUSH);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "spyglass",
                Component.translatable("item.minecraft.spyglass"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.SPYGLASS);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "magnet",
                Component.translatable("item.anvilcraft.magnet"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.MAGNET);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "fishing_rod",
                Component.translatable("item.minecraft.fishing_rod"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.FISHING_ROD);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "carrot_on_a_stick",
                Component.translatable("item.minecraft.carrot_on_a_stick"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.CARROT_ON_A_STICK);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            .action(
                "warped_fungus_on_a_stick",
                Component.translatable("item.minecraft.warped_fungus_on_a_stick"),
                (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    copied.set(ModComponents.MULTITOOL_MODE, MultitoolMode.WARPED_FUNGUS_ON_A_STICK);
                    graphics.item(copied, -8, -8, 9910597);
                },
                ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchMultitoolModePacket(hand, MultitoolMode.values()[ctx.slotIndex()])
                )
            )
            ;
        return WheelLifecycleEventListener.withPhasePage(builder, hand, holding).build();
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        if (ModKeyMappings.shouldIgnoreForDebugChord(event.getAction())) {
            return;
        }
        if (client.options.keyUse.matches(event.getKeyEvent())) {
            WheelLifecycleEventListener.processHammerPress(client, event.getAction());
        }

        if (ModKeyMappings.SWITCH_TOOL_MODE.get().matches(event.getKeyEvent())) {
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
        if (client.player == null) {
            return;
        }
        if (client.options.keyUse.matchesMouse(new MouseButtonEvent(0, 0, event.getMouseButtonInfo()))) {
            WheelLifecycleEventListener.processHammerPress(client, event.getAction());
        }

        if (ModKeyMappings.SWITCH_TOOL_MODE.get().matchesMouse(new MouseButtonEvent(0, 0, event.getMouseButtonInfo()))) {
            WheelLifecycleEventListener.processResonatorPress(client, event.getAction());
            WheelLifecycleEventListener.processHeavyHalberdPress(client, event.getAction());
            WheelLifecycleEventListener.processMultitoolPress(client, event.getAction());
            WheelLifecycleEventListener.processDragonRodPress(client, event.getAction());
            WheelLifecycleEventListener.processBalancePress(client, event.getAction());
            WheelLifecycleEventListener.processEquipmentPress(client, event.getAction());
            WheelLifecycleEventListener.processAnvilHammerPress(client, event.getAction());
        }
    }

    private static void processHammerPress(Minecraft client, int action) {
        if (client.level == null) {
            return;
        }
        if (action == InputConstants.RELEASE) {
            if (WheelLifecycleEventListener.hammerKeyWasDown) {
                WheelLifecycleEventListener.CONTROLLER.onHoldKeyReleased();
            }

            Supplier<Boolean> hammerInteraction = WheelLifecycleEventListener.hammerInteraction;
            if (
                !WheelLifecycleEventListener.hammerKeyWasDown
                && hammerInteraction != null
            ) {
                hammerInteraction.get();
            }

            WheelLifecycleEventListener.hammerKeyWasDown = false;
            WheelLifecycleEventListener.hammerKeyTime = -1L;
            WheelLifecycleEventListener.hammerWheelCache = null;
            WheelLifecycleEventListener.hammerPreview = null;

            WheelLifecycleEventListener.hammerInteraction = null;
            return;
        }
        if (Minecraft.getInstance().gui.screen() != null) {
            return;
        }
        if (action == InputConstants.PRESS) {
            if (!WheelLifecycleEventListener.hammerKeyWasDown) {
                WheelLifecycleEventListener.hammerKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void sendHammerChangeBlockPacketToServer(BlockState state, BlockPos targetPos) {
        if (state.getBlock() instanceof FlexibleMultiPartBlock<?, ?, ?>) {
            if (state.hasProperty(BlockStateProperties.FACING)) {
                ClientPacketDistributor.sendToServer(new HammerChangeFlexibleMultiPartBlockPacket(
                    targetPos,
                    state,
                    state.getValue(BlockStateProperties.FACING)
                ));
            } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                ClientPacketDistributor.sendToServer(new HammerChangeFlexibleMultiPartBlockPacket(
                    targetPos,
                    state,
                    state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                ));
            }
        } else {
            ClientPacketDistributor.sendToServer(new HammerChangeBlockPacket(
                targetPos,
                state
            ));
        }
    }

    private static void processResonatorPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == InputConstants.RELEASE) {
            if (WheelLifecycleEventListener.resonatorKeyWasDown) {
                WheelLifecycleEventListener.CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.resonatorKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.resonatorKeyTime <= 4
                && client.gui.screen() == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof ResonatorItem)) continue;
                    // 带多相时轻按优先切相位，没有多相才切状态
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        ClientPacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                        break;
                    }
                    ResonateMode[] modes = ResonateMode.values();
                    int next = ((ResonatorItem.getMode(stack).ordinal() + modes.length - 1) % modes.length);
                    ClientPacketDistributor.sendToServer(new SwitchResonateModePacket(hand, modes[next].ordinal()));
                    break;
                }
            }
            WheelLifecycleEventListener.resonatorKeyWasDown = false;
            WheelLifecycleEventListener.resonatorKeyTime = -1L;
            WheelLifecycleEventListener.resonatorWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().gui.screen() != null) return;
        if (action == InputConstants.PRESS) {
            if (!WheelLifecycleEventListener.resonatorKeyWasDown) {
                WheelLifecycleEventListener.resonatorKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void processMultitoolPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == InputConstants.RELEASE) {
            if (WheelLifecycleEventListener.multitoolKeyWasDown) {
                WheelLifecycleEventListener.CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.multitoolKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.multitoolKeyTime <= 4
                && client.gui.screen() == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof MultitoolItem)) continue;
                    // 带多相时轻按优先切相位，没有多相才切状态
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        ClientPacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                        break;
                    }
                    MultitoolMode[] modes = MultitoolMode.values();
                    int next = ((MultitoolItem.getMode(stack).ordinal() + modes.length - 1) % modes.length);
                    ClientPacketDistributor.sendToServer(new SwitchMultitoolModePacket(hand, modes[next]));
                    break;
                }
            }
            WheelLifecycleEventListener.multitoolKeyWasDown = false;
            WheelLifecycleEventListener.multitoolKeyTime = -1L;
            WheelLifecycleEventListener.multitoolWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().gui.screen() != null) return;
        if (action == InputConstants.PRESS) {
            if (!WheelLifecycleEventListener.multitoolKeyWasDown) {
                WheelLifecycleEventListener.multitoolKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void processHeavyHalberdPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == InputConstants.RELEASE) {
            if (WheelLifecycleEventListener.heavyHalberdKeyWasDown) {
                WheelLifecycleEventListener.CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.heavyHalberdKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.heavyHalberdKeyTime <= 4
                && client.gui.screen() == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof HeavyHalberdItem)) continue;
                    // 带多相时轻按优先切相位，没有多相才切状态
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        ClientPacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                        break;
                    }
                    HeavyHalberdMode[] modes = HeavyHalberdMode.values();
                    int next = ((HeavyHalberdItem.getMode(stack).ordinal() + modes.length - 1) % modes.length);
                    ClientPacketDistributor.sendToServer(new SwitchHeavyHalberdModePacket(hand, modes[next]));
                    break;
                }
            }
            WheelLifecycleEventListener.heavyHalberdKeyWasDown = false;
            WheelLifecycleEventListener.heavyHalberdKeyTime = -1L;
            WheelLifecycleEventListener.heavyHalberdWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().gui.screen() != null) return;
        if (action == InputConstants.PRESS) {
            if (!WheelLifecycleEventListener.heavyHalberdKeyWasDown) {
                WheelLifecycleEventListener.heavyHalberdKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void openBalanceWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.balanceKeyTime > 0
            && gameTime - WheelLifecycleEventListener.balanceKeyTime > 4
        ) {
            if (WheelLifecycleEventListener.balanceKeyWasDown || Minecraft.getInstance().gui.screen() != null) {
                return;
            }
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

    private static boolean holdsBoundTerminal(LocalPlayer player) {
        return WheelLifecycleEventListener.isBoundTerminal(player.getMainHandItem())
               || WheelLifecycleEventListener.isBoundTerminal(player.getOffhandItem());
    }

    private static boolean isBoundTerminal(ItemStack stack) {
        if (stack.is(ModItems.LOCAL_TERMINAL) || stack.is(ModItems.SHULKER_TERMINAL)) return true;
        if (!stack.is(ModItems.HYPERDIMENSION_TERMINAL)) return false;
        TerminalBinding binding = stack.get(ModComponents.TERMINAL_BINDING);
        return binding != null && binding.id().isPresent();
    }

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
        return WheelMenuBuilder.create()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(4)
            .action(
                "smart",
                Component.translatable("screen.anvilcraft.balance_mode.smart"),
                (graphics, pose, width, height) -> graphics.fakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> ClientPacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.SMART))
            )
            .action(
                "restock",
                Component.translatable("screen.anvilcraft.balance_mode.restock"),
                (graphics, pose, width, height) -> graphics.fakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> ClientPacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.RESTOCK))
            )
            .action(
                "off",
                Component.translatable("screen.anvilcraft.balance_mode.off"),
                (graphics, pose, width, height) -> graphics.fakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> ClientPacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.OFF))
            )
            .action(
                "deposit",
                Component.translatable("screen.anvilcraft.balance_mode.deposit"),
                (graphics, pose, width, height) -> graphics.fakeItem(
                    WheelLifecycleEventListener.heldBalanceTerminal(),
                    -8,
                    -8
                ),
                ctx -> ClientPacketDistributor.sendToServer(new TerminalBalanceModePacket(BalanceMode.DEPOSIT))
            )
            .build();
    }

    private static void processBalancePress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == InputConstants.RELEASE) {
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
        if (Minecraft.getInstance().gui.screen() != null) return;
        if (action == InputConstants.PRESS) {
            if (!WheelLifecycleEventListener.balanceKeyWasDown) {
                WheelLifecycleEventListener.balanceKeyTime = client.level.getGameTime();
            }
        }
    }

    private static void openEquipmentWheel(long gameTime) {
        Minecraft client = Minecraft.getInstance();
        if (equipmentKeyTime < 0 || gameTime - equipmentKeyTime <= 4 || client.player == null
            || client.gui.screen() != null && !equipmentKeyWasDown) return;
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

    private static WheelMenuModel getEquipmentWheel(InteractionHand hand, ItemStack holding) {
        EquipmentSlot slot = ((EquipmentArmorItem) holding.getItem()).getEquipmentSlot();
        String ability = slot == EquipmentSlot.HEAD ? "night_vision" : "charged_jump";
        return WheelMenuBuilder.create()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(2)
            .action("enable", Component.translatable("screen.anvilcraft.equipment." + ability + ".on"),
                (graphics, pose, width, height) -> graphics.fakeItem(holding, -8, -8),
                ctx -> ClientPacketDistributor.sendToServer(new SwitchEquipmentAbilityPacket(hand, slot, true)))
            .action("disable", Component.translatable("screen.anvilcraft.equipment." + ability + ".off"),
                (graphics, pose, width, height) -> graphics.fakeItem(new ItemStack(Items.BARRIER), -8, -8),
                ctx -> ClientPacketDistributor.sendToServer(new SwitchEquipmentAbilityPacket(hand, slot, false)))
            .build();
    }

    private static void processEquipmentPress(Minecraft client, int action) {
        if (action == InputConstants.RELEASE) {
            if (equipmentKeyWasDown) CONTROLLER.onHoldKeyReleased();
            equipmentKeyWasDown = false;
            equipmentKeyTime = -1L;
            equipmentWheelCache = null;
        } else if (action == InputConstants.PRESS && client.level != null && client.gui.screen() == null && !equipmentKeyWasDown) {
            equipmentKeyTime = client.level.getGameTime();
        }
    }

    private static void openDragonRodWheel(long gameTime) {
        if (
            WheelLifecycleEventListener.dragonRodKeyTime > 0
            && gameTime - WheelLifecycleEventListener.dragonRodKeyTime > 4
        ) {
            if (WheelLifecycleEventListener.dragonRodKeyWasDown || Minecraft.getInstance().gui.screen() != null) {
                return;
            }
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
            WheelLifecycleEventListener.CONTROLLER.onHoldKeyPressed(WheelLifecycleEventListener.dragonRodWheelCache.get());
            WheelLifecycleEventListener.dragonRodKeyWasDown = true;
        }
    }

    private static WheelMenuModel getDragonRodWheel(InteractionHand hand, ItemStack holding) {
        WheelMenuBuilder builder = WheelMenuBuilder.create()
            .selectionEffect(WheelSelectionEffect.ANNULAR_SECTOR)
            .slotsPerPage(2);
        // 龙杖默认停在相位页，滚轮才切到「保护 / 吞噬容器」
        WheelLifecycleEventListener.withPhasePage(builder, hand, holding);
        builder.action(
            "protect",
            Component.translatable("screen.anvilcraft.dragon_rod.protect_containers"),
            (graphics, _, _, _) -> graphics.fakeItem(new ItemStack(Blocks.CHEST), -8, -8),
            ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchDragonRodProtectContainersPacket(hand, true)
            )
            )
            .action(
            "devour",
            Component.translatable("screen.anvilcraft.dragon_rod.devour_containers"),
            (graphics, _, _, _) -> {
                    ItemStack copied = holding.copy();
                    graphics.fakeItem(copied, -8, -8);
            },
            ctx -> ClientPacketDistributor.sendToServer(
                    new SwitchDragonRodProtectContainersPacket(hand, false)
            )
        );
        return builder.build();
    }

    private static void processDragonRodPress(Minecraft client, int action) {
        if (client.level == null) return;
        if (action == InputConstants.RELEASE) {
            if (WheelLifecycleEventListener.dragonRodKeyWasDown) {
                WheelLifecycleEventListener.CONTROLLER.onHoldKeyReleased();
            } else if (
                WheelLifecycleEventListener.dragonRodKeyTime >= 0
                && client.level.getGameTime() - WheelLifecycleEventListener.dragonRodKeyTime <= 4
                && client.gui.screen() == null
                && client.player != null
                && AnvilCraft.CLIENT_CONFIG.controls.quickToolSwitch
            ) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = client.player.getItemInHand(hand);
                    if (!(stack.getItem() instanceof DragonRodItem)) continue;
                    // 带多相时轻按优先切相位
                    if (stack.has(ModComponents.MULTIPHASE)) {
                        ClientPacketDistributor.sendToServer(new MultiphasePackets.SwitchPhase());
                        break;
                    }
                    boolean protect = stack.getOrDefault(ModComponents.DEVOUR_PROTECT_CONTAINERS, false);
                    ClientPacketDistributor.sendToServer(new SwitchDragonRodProtectContainersPacket(hand, !protect));
                    break;
                }
            }
            WheelLifecycleEventListener.dragonRodKeyWasDown = false;
            WheelLifecycleEventListener.dragonRodKeyTime = -1L;
            WheelLifecycleEventListener.dragonRodWheelCache = null;
            return;
        }
        if (Minecraft.getInstance().gui.screen() != null) return;
        if (action == InputConstants.PRESS) {
            if (!WheelLifecycleEventListener.dragonRodKeyWasDown) {
                WheelLifecycleEventListener.dragonRodKeyTime = client.level.getGameTime();
            }
        }
    }
}
