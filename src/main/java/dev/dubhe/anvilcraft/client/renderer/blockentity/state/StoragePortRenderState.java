package dev.dubhe.anvilcraft.client.renderer.blockentity.state;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.jspecify.annotations.Nullable;

public class StoragePortRenderState extends BlockEntityRenderState {
    public @Nullable ItemStackRenderState markedItem;
    public int visibleFaces;
}
