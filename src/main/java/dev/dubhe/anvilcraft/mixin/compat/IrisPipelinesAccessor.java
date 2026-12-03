package dev.dubhe.anvilcraft.mixin.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import it.unimi.dsi.fastutil.Function;
import net.irisshaders.iris.pipeline.IrisPipelines;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = IrisPipelines.class, remap = false)
public interface IrisPipelinesAccessor {
    @Accessor("coreShaderMap")
    static Map<RenderPipeline, Function<IrisRenderingPipeline, ShaderKey>> anvilcraft$getCoreShaderMap() {
        throw new AssertionError();
    }

    @Accessor("coreShaderMapShadow")
    static Map<RenderPipeline, Function<IrisRenderingPipeline, ShaderKey>> anvilcraft$getCoreShaderMapShadow() {
        throw new AssertionError();
    }
}
