package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuModel;
import dev.anvilcraft.lib.v2.wheel.client.gui.component.WheelWidget;
import dev.anvilcraft.lib.v2.wheel.client.gui.screen.WheelScreen;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.hammer.IHasHammerEffect;
import dev.dubhe.anvilcraft.api.injection.wheel.IWheelScreenExtension;
import dev.dubhe.anvilcraft.api.injection.wheel.IWheelWidgetExtension;
import dev.dubhe.anvilcraft.client.event.WheelLifecycleEventListener;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.support.HammerPreviewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** 轮盘根据模型启用聚焦，锤子轮盘按当前选项同步方块预览。 */
@SuppressWarnings("UnresolvedMixinReference")
@Mixin(value = WheelScreen.class, remap = false)
public abstract class WheelScreenMixin implements IHasHammerEffect, IWheelScreenExtension {
    @Unique
    private @Nullable HammerPreviewState anvilcraft$hammerPreview;
    @Unique
    private float anvilcraft$wheelScale;
    @Shadow
    @Final
    private WheelMenuModel model;

    @Shadow
    private int currentPageIndex;

    @Shadow
    private @Nullable WheelWidget wheelWidget;

    @Override
    public boolean anvilcraft$supportsFocus() {
        return this.model.focusTarget() != null || this.model.focusSelection() != null;
    }

    @ModifyExpressionValue(
        method = {"extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", "isChoosingDirection()Z"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;hasControlDown()Z")
    )
    private boolean anvilcraft$focusKeyDown(boolean controlDown) {
        return controlDown && this.anvilcraft$supportsFocus();
    }

    @Inject(
        method = "hideFocusCrosshair(Lnet/neoforged/neoforge/client/event/RenderHudLayerEvent$Pre;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void anvilcraft$keepCrosshair(CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() instanceof IWheelScreenExtension wheel && !wheel.anvilcraft$supportsFocus()) {
            ci.cancel();
        }
    }

    @ModifyArgs(
        method = "rebuildWheelWidget",
        at = @At(
            value = "INVOKE",
            target = "Ldev/anvilcraft/lib/v2/wheel/client/gui/component/WheelWidget;"
                     + "<init>(IIIIFFLjava/util/List;I)V"
        )
    )
    private void scaleHammerWheel(Args args) {
        if (!WheelLifecycleEventListener.isHammerWheelModel(this.model)) {
            return;
        }
        int width = args.get(2);
        int height = args.get(3);
        float availableRadius = Math.min(width * 0.38f, height * 0.405f);
        this.anvilcraft$wheelScale = Math.min(AnvilCraft.CLIENT_CONFIG.ui.anvilHammerWheelScale, availableRadius / 122);
        args.set(4, 43 * this.anvilcraft$wheelScale);
        args.set(5, 122 * this.anvilcraft$wheelScale);
        args.set(7, Math.round(15 * this.anvilcraft$wheelScale));
    }

    @Inject(method = "rebuildWheelWidget", at = @At("TAIL"))
    private void scaleHammerWheelText(CallbackInfo ci) {
        if (this.wheelWidget != null && WheelLifecycleEventListener.isHammerWheelModel(this.model)) {
            ((IWheelWidgetExtension) this.wheelWidget).anvilcraft$setTextScale(this.anvilcraft$wheelScale);
        }
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void anvilcraft$openCurrentPage(CallbackInfo ci) {
        if (this.anvilcraft$hammerPreview == null) {
            this.anvilcraft$hammerPreview = WheelLifecycleEventListener.hammerPreview(this.model);
        }
        if (this.anvilcraft$hammerPreview != null) {
            this.currentPageIndex = this.anvilcraft$hammerPreview.currentIndex() / this.model.slotsPerPage();
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void anvilcraft$beginHammerPreview(CallbackInfo ci) {
        if (this.anvilcraft$hammerPreview == null) {
            return;
        }
        this.anvilcraft$hammerPreview.begin();
        if (this.wheelWidget != null) {
            this.wheelWidget.setCurrentIndex(this.anvilcraft$hammerPreview.currentIndex() % this.model.slotsPerPage());
            var client = Minecraft.getInstance();
            var window = client.getWindow();
            ((WheelScreen) (Object) this).holdSelectionAt(
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void anvilcraft$updateHammerPreview(CallbackInfo ci) {
        if (this.anvilcraft$hammerPreview == null || this.wheelWidget == null) {
            return;
        }
        if (!this.wheelWidget.isClosingAnimationStarted()) {
            if (!this.anvilcraft$hammerPreview.isValid()) {
                ((Screen) (Object) this).onClose();
                return;
            }
            int slot = this.wheelWidget.getCurrentSectionIndex();
            this.anvilcraft$hammerPreview.select(slot < 0 ? -1 : this.currentPageIndex * this.model.slotsPerPage() + slot);
        }
    }

    @Inject(method = "triggerSelectedOrClose", at = @At("HEAD"), cancellable = true)
    private void anvilcraft$blockHammerActionDuringClose(CallbackInfo ci) {
        if (this.anvilcraft$hammerPreview != null && this.wheelWidget != null && this.wheelWidget.isClosingAnimationStarted()) {
            ci.cancel();
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void anvilcraft$endHammerPreview(CallbackInfo ci) {
        if (this.anvilcraft$hammerPreview != null) {
            this.anvilcraft$hammerPreview.end();
            if (this.wheelWidget != null) {
                // 关闭动画的最后一帧仍会访问控件，此时屏幕即将释放背景缓冲。
                this.wheelWidget.setFrostedBackground(null);
            }
        }
    }

    @Override
    public boolean shouldRender() {
        return this.anvilcraft$hammerPreview != null && this.anvilcraft$hammerPreview.shouldRender();
    }

    @Override
    public boolean shouldSkipRebuildBlock() {
        return this.anvilcraft$hammerPreview != null && this.anvilcraft$hammerPreview.shouldSkipRebuildBlock();
    }

    @Override
    public BlockPos renderingBlockPos() {
        return this.anvilcraft$hammerPreview == null ? BlockPos.ZERO : this.anvilcraft$hammerPreview.renderingBlockPos();
    }

    @Override
    public BlockPos hiddenBlockPos() {
        return this.anvilcraft$hammerPreview == null ? BlockPos.ZERO : this.anvilcraft$hammerPreview.hiddenBlockPos();
    }

    @Override
    public BlockPos axisBlockPos() {
        BlockPos target = this.model.focusTarget();
        return target == null ? this.renderingBlockPos() : target;
    }

    @Override
    public BlockState renderingBlockState() {
        return this.anvilcraft$hammerPreview == null ? Blocks.AIR.defaultBlockState() : this.anvilcraft$hammerPreview.renderingBlockState();
    }

    @Override
    public RenderType renderType() {
        return this.anvilcraft$hammerPreview == null
            ? ModRenderTypes.TRANSLUCENT_COLORED_OVERLAY : this.anvilcraft$hammerPreview.renderType();
    }
}
