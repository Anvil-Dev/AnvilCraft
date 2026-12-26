package dev.dubhe.anvilcraft.mixin.accessor;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 让锻星砧的托举手臂与手持物品在同一投影下绘制。 */
@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Accessor("handAndScreenSubmitNodeStorage")
    SubmitNodeStorage anvilcraft$getHandAndScreenSubmitNodeStorage();
}
