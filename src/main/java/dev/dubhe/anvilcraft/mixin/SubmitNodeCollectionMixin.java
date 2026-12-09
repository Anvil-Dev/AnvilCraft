package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dubhe.anvilcraft.client.support.TranslucentVertexConsumer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFeatureRenderer.class)
public class SubmitNodeCollectionMixin {
    @WrapOperation(
        method = "prepareMainSubmit",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer;"
                + "getVertexBuilder(Lnet/minecraft/client/renderer/rendertype/RenderType;)"
                + "Lcom/mojang/blaze3d/vertex/VertexConsumer;"
        )
    )
    private VertexConsumer tryOverrideWithTransparent(
        ItemFeatureRenderer instance,
        RenderType renderType,
        Operation<VertexConsumer> original,
        @Local(argsOnly = true) ItemFeatureRenderer.Submit submit
    ) {
        if (!submit.anvilcraft$isHalfTransparent()) {
            return original.call(instance, renderType);
        }
        RenderType targetType = renderType;
        if (!renderType.hasBlending()) {
            var sampler0 = renderType.state.textures.get("Sampler0");
            targetType = sampler0 != null && sampler0.location().equals(Sheets.BLOCKS_MAPPER.sheet())
                ? Sheets.translucentBlockItemSheet()
                : Sheets.translucentItemSheet();
        }
        return new TranslucentVertexConsumer(original.call(instance, targetType), 128);
    }
}
