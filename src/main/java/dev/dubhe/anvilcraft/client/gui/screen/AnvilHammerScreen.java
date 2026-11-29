package dev.dubhe.anvilcraft.client.gui.screen;

import com.google.common.base.Suppliers;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuBuilder;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuModel;
import dev.anvilcraft.lib.v2.wheel.api.WheelOpenMode;
import dev.anvilcraft.lib.v2.wheel.client.gui.component.WheelWidget;
import dev.anvilcraft.lib.v2.wheel.client.gui.screen.WheelScreen;
import dev.dubhe.anvilcraft.api.hammer.IHasHammerEffect;
import dev.dubhe.anvilcraft.api.input.IMouseHandlerExtension;
import dev.dubhe.anvilcraft.block.multipart.FlexibleMultiPartBlock;
import dev.dubhe.anvilcraft.block.multipart.IMultiPartBlockModelHolder;
import dev.dubhe.anvilcraft.block.multipart.IMultiPartBlockModelHolder.ModelRenderTarget;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.support.HammerPreviewState;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import dev.dubhe.anvilcraft.mixin.accessor.WheelScreenAccessor;
import dev.dubhe.anvilcraft.network.HammerChangeBlockPacket;
import dev.dubhe.anvilcraft.network.HammerChangeFlexibleMultiPartBlockPacket;
import dev.dubhe.anvilcraft.network.HammerUsePacket;
import dev.dubhe.anvilcraft.util.StateUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class AnvilHammerScreen extends WheelScreen implements IHasHammerEffect {
    public static final int DELAY = 150;

    private final BlockPos targetBlockPos;
    private final BlockState initialBlockState;
    private final ModelRenderTarget initialModelTarget;
    private final List<BlockState> possibleStates;
    private final int pageSize;
    private final InteractionHand hand;
    private final BlockHitResult hitVec;
    private final long displayTime = System.currentTimeMillis();

    private int previewIndex;
    private ModelRenderTarget currentModelTarget;
    private @Nullable WheelWidget wheel;
    private boolean previewActive;

    public AnvilHammerScreen(
        BlockPos targetBlockPos,
        BlockState initialBlockState, Property<?> property, List<BlockState> possibleStates, InteractionHand hand, BlockHitResult hitVec
    ) {
        this(createModel(targetBlockPos, initialBlockState, property, possibleStates), targetBlockPos, initialBlockState,
            possibleStates, hand, hitVec);
    }

    private AnvilHammerScreen(
        WheelMenuModel model, BlockPos pos, BlockState initial, List<BlockState> states, InteractionHand hand, BlockHitResult hitVec
    ) {
        super(model, WheelOpenMode.HOLD);
        this.targetBlockPos = pos;
        this.initialBlockState = initial;
        this.possibleStates = states;
        this.pageSize = model.slotsPerPage();
        this.previewIndex = Math.max(0, states.indexOf(initial));
        this.hand = hand;
        this.hitVec = hitVec;
        this.initialModelTarget = modelTarget(Objects.requireNonNull(Minecraft.getInstance().level), pos, initial, initial);
        this.currentModelTarget = this.initialModelTarget;
    }

    private static WheelMenuModel createModel(BlockPos pos, BlockState initial, Property<?> property, List<BlockState> states) {
        var client = Minecraft.getInstance();
        var level = Objects.requireNonNull(client.level);
        var camera = client.gameRenderer.getMainCamera();
        var sources = modelTarget(level, pos, initial, initial).parts();
        int slots = StateUtil.hasHammerPages(initial, property) ? 4 : states.size();
        var builder = WheelMenuBuilder.create().slotsPerPage(slots).focusTarget(pos);
        var selection = HammerWheelDirection.selection(states, property, initial);
        if (selection != null) {
            builder.focusSelection(selection);
        }
        for (int i = 0; i < states.size(); i++) {
            BlockState state = states.get(i);
            var icon = Suppliers.memoize(() -> new HammerWheelIcon(level, modelTarget(level, pos, initial, state), sources));
            builder.action(Integer.toString(i), HammerWheelLabel.describe(state, property),
                (graphics, pose, width, height) -> icon.get().render(pose, camera, Math.min(width, height)),
                context -> applyState(level, pos, state));
        }
        return builder.build();
    }

    private static ModelRenderTarget modelTarget(Level level, BlockPos pos, BlockState initial, BlockState preview) {
        if (preview.getBlock() instanceof IMultiPartBlockModelHolder holder) {
            return holder.getModelRenderTarget(level, pos, initial, preview);
        }
        return new ModelRenderTarget(pos, preview);
    }

    @Override
    protected void init() {
        int initialIndex = Math.max(0, this.previewIndex);
        var access = (WheelScreenAccessor) this;
        access.anvilcraft$setPageIndex(initialIndex / this.pageSize);
        super.init();
        this.wheel = access.anvilcraft$getWheelWidget();
        this.wheel.setCurrentIndex(initialIndex % this.pageSize);
        var client = Minecraft.getInstance();
        var window = client.getWindow();
        this.holdSelectionAt(client.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth(),
            client.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.wheel == null) {
            return;
        }
        var level = Minecraft.getInstance().level;
        if (level == null) {
            Minecraft.getInstance().setScreen(null);
            return;
        }
        if (!this.wheel.isClosingAnimationStarted() && !this.isValidState(level)) {
            this.onClose();
            return;
        }
        if (!this.shouldRender()) {
            return;
        }
        if (!this.previewActive) {
            this.previewActive = true;
            HammerPreviewState.begin(level, this.targetBlockPos, this.initialModelTarget);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!this.wheel.isClosingAnimationStarted()) {
            this.updatePreview(level);
        }
    }

    private void updatePreview(Level level) {
        int index = ((WheelScreenAccessor) this).anvilcraft$selectedEntryIndex();
        if (index != this.previewIndex) {
            this.previewIndex = index;
            this.currentModelTarget = index < 0 ? this.initialModelTarget
                : modelTarget(level, this.targetBlockPos, this.initialBlockState, this.possibleStates.get(index));
        }
    }

    private boolean isValidState(Level level) {
        BlockState state = level.getBlockState(this.targetBlockPos);
        if (!state.is(this.initialBlockState.getBlock())) {
            return false;
        }
        BlockEntity entity = level.getBlockEntity(this.targetBlockPos);
        BlockState selected = this.previewIndex < 0 ? this.initialBlockState : this.possibleStates.get(this.previewIndex);
        return entity == null || entity.getType().isValid(selected);
    }

    @Override
    public void onClose() {
        if (!this.shouldRender()) {
            Minecraft.getInstance().setScreen(null);
        } else if (this.wheel == null || !this.wheel.isClosingAnimationStarted()) {
            super.onClose();
        }
    }

    @Override
    public void removed() {
        if (this.wheel != null) {
            this.wheel.setFrostedBackground(null);
        }
        if (this.previewActive) {
            this.previewActive = false;
            HammerPreviewState.end();
        }
        super.removed();
    }

    private static void applyState(Level level, BlockPos pos, BlockState selected) {
        BlockState live = level.getBlockState(pos);
        if (!live.is(selected.getBlock())) {
            return;
        }
        BlockState state = StateUtil.hammerTarget(live, selected);
        if (state.getBlock() instanceof FlexibleMultiPartBlock<?, ?, ?>) {
            var facing = state.hasProperty(BlockStateProperties.FACING)
                ? BlockStateProperties.FACING : BlockStateProperties.HORIZONTAL_FACING;
            if (state.hasProperty(facing)) {
                PacketDistributor.sendToServer(new HammerChangeFlexibleMultiPartBlockPacket(pos, state, state.getValue(facing)));
            }
        } else if (StateUtil.verifyPossibleStatesForProperty(live, state)) {
            PacketDistributor.sendToServer(new HammerChangeBlockPacket(pos, state));
        }
    }

    @Override
    public void tick() {
        if (this.wheel != null && this.wheel.isClosingAnimationStarted()) {
            Minecraft.getInstance().handleKeybinds();
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!Minecraft.getInstance().options.keyUse.matchesMouse(button)) {
            return super.mouseReleased(mouseX, mouseY, button);
        }
        this.releaseUse(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        var client = Minecraft.getInstance();
        if (!client.options.keyUse.matches(keyCode, scanCode)) {
            return super.keyReleased(keyCode, scanCode, modifiers);
        }
        var window = client.getWindow();
        this.releaseUse(client.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth(),
            client.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight());
        return true;
    }

    private void releaseUse(double mouseX, double mouseY) {
        if (this.wheel == null || this.wheel.isClosingAnimationStarted()) {
            return;
        }
        var client = Minecraft.getInstance();
        if (client.level == null || !this.isValidState(client.level)) {
            this.onClose();
        } else if (this.shouldRender()) {
            this.wheel.checkMousePos(mouseX, mouseY);
            this.triggerFromHoldRelease();
            this.updatePreview(client.level);
            if (client.screen == this) {
                IMouseHandlerExtension.of(client.mouseHandler).anvilcraft$grabMouseWithScreen();
            }
        } else {
            this.runLocalDefaultInteraction(client);
            PacketDistributor.sendToServer(new HammerUsePacket(this.targetBlockPos, this.hand, this.hitVec));
            client.setScreen(null);
        }
    }

    @Override
    public boolean shouldRender() {
        return this.previewActive || this.displayTime + DELAY <= System.currentTimeMillis();
    }

    @Override
    public boolean shouldSkipRebuildBlock() {
        return this.previewActive;
    }

    private void runLocalDefaultInteraction(Minecraft client) {
        Level level = client.level;
        if (level == null || client.player == null) {
            return;
        }
        BlockState state = level.getBlockState(this.targetBlockPos);
        Block block = state.getBlock();
        if (block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock
            || block instanceof ButtonBlock || block instanceof ComparatorBlock) {
            state.useWithoutItem(level, client.player, this.hitVec);
        }
    }

    @Override
    public BlockPos renderingBlockPos() {
        return this.currentModelTarget.pos();
    }

    @Override
    public BlockPos hiddenBlockPos() {
        return this.initialModelTarget.pos();
    }

    @Override
    public BlockPos axisBlockPos() {
        return this.targetBlockPos;
    }

    @Override
    public BlockState renderingBlockState() {
        return this.currentModelTarget.state();
    }

    @Override
    public RenderType renderType() {
        if (IrisState.isShaderEnabled()) {
            return RenderType.translucent();
        }
        return ModRenderTypes.TRANSLUCENT_COLORED_OVERLAY;
    }
}
