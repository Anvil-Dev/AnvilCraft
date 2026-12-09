package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.dubhe.anvilcraft.block.entity.RuinsBlockEntity;
import dev.dubhe.anvilcraft.block.multipart.AbstractMultiPartBlock;
import dev.dubhe.anvilcraft.client.renderer.blockentity.RuinsBlockEntityRenderer;
import dev.dubhe.anvilcraft.client.renderer.mun.MunClientSky;
import dev.dubhe.anvilcraft.client.support.OverworldLikeClientState;
import dev.dubhe.anvilcraft.client.support.PowerGridSupport;
import dev.dubhe.anvilcraft.util.EnchantedGoldBlockPositions;
import dev.dubhe.anvilcraft.util.MonolithBlockPositions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin implements LevelReader {

    @Inject(method = "<init>", at = @At("RETURN"))
    void onLevelLoad(
        ClientPacketListener connection,
        ClientLevel.ClientLevelData levelData,
        ResourceKey<Level> dimension,
        Holder<DimensionType> dimensionType,
        int serverChunkRadius,
        int serverSimulationDistance,
        LevelExtractor levelExtractor,
        int seaLevel,
        CallbackInfo ci
    ) {
        PowerGridSupport.clearAllGrid();
        EnchantedGoldBlockPositions.clear();
        MonolithBlockPositions.clear();
        OverworldLikeClientState.clear();
        MunClientSky.clear();
    }

    @WrapOperation(
        method = "onBlockEntityAdded",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRenderOffScreen()Z"
        )
    )
    private boolean anvilcraft$ruinsVisibility(
        BlockEntityRenderer<?, ?> renderer,
        Operation<Boolean> original,
        @Local(argsOnly = true) BlockEntity blockEntity
    ) {
        return renderer instanceof RuinsBlockEntityRenderer display && blockEntity instanceof RuinsBlockEntity ruins
            ? display.shouldRenderOffScreen(ruins) : original.call(renderer);
    }

    @Inject(method = "addBreakingParticles", at = @At("HEAD"), cancellable = true)
    private void cancelHitEffectForEmptyBlock(BlockPos pos, Direction direction, BlockState blockState, CallbackInfo ci) {
        VoxelShape partShape = ClientLevelMixin.anvilcraft$partShape(blockState);
        if ((partShape == null ? blockState.getShape(this, pos) : partShape).isEmpty()) {
            ci.cancel();
        }
    }

    @WrapOperation(
        method = {
            "addDestroyBlockEffect",
            "addBreakingParticles"
        },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;"
                + "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)"
                + "Lnet/minecraft/world/phys/shapes/VoxelShape;"
        )
    )
    private VoxelShape useSinglePartShapeForParticles(
        BlockState state, BlockGetter level, BlockPos pos, Operation<VoxelShape> original
    ) {
        VoxelShape partShape = ClientLevelMixin.anvilcraft$partShape(state);
        return partShape == null ? original.call(state, level, pos) : partShape;
    }

    @Unique
    private static @Nullable VoxelShape anvilcraft$partShape(BlockState state) {
        return state.getBlock() instanceof AbstractMultiPartBlock<?> block ? block.getPartShape(state) : null;
    }

    @Inject(method = "onChunkLoaded", at = @At("TAIL"))
    private void anvilcraft$scanEnchantedGold(ChunkPos pos, CallbackInfo ci) {
        EnchantedGoldBlockPositions.scanChunk(((ClientLevel) (Object) this).getChunk(pos.x(), pos.z()));
        MonolithBlockPositions.scanChunk(((ClientLevel) (Object) this).getChunk(pos.x(), pos.z()));
    }

    @Inject(method = "unload", at = @At("TAIL"))
    private void anvilcraft$unloadEnchantedGold(LevelChunk chunk, CallbackInfo ci) {
        EnchantedGoldBlockPositions.unload(chunk.getPos());
        MonolithBlockPositions.unload(chunk.getPos());
    }

}
