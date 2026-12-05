package dev.dubhe.anvilcraft.api.entity.fakeplayer;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.UUID;
import java.util.function.IntFunction;
import javax.annotation.Nullable;

public class AnvilCraftFakeDestroyer {
    static final IntFunction<GameProfile> FAKE_PROFILE_FACTORY = num -> new GameProfile(
        UUID.randomUUID(),
        "[AnvilCraft Fake Destroyer No." + num + "]"
    );
    private final FakePlayerPool players = new FakePlayerPool((level, index) -> new Destroyer(level, index).player());
    private @Nullable ItemStack dummyBreakTool;

    public AnvilCraftFakeDestroyer() {
    }

    public ServerPlayer offerPlayer(ServerLevel level) {
        return this.players.acquire(level);
    }

    public void enabledDestroy(ServerPlayer player, ItemStack itemStack) {
        if (this.dummyBreakTool == null) {
            this.dummyBreakTool = itemStack;
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, this.dummyBreakTool.copy());
    }

    public void disable(ServerPlayer player) {
        this.players.release(player);
    }

    public void clear(ServerLevel level) {
        this.players.clear(level);
        this.dummyBreakTool = null;
    }

    public record Destroyer(ServerPlayer player, GameProfile profile) {
        public Destroyer(ServerLevel player, int profile) {
            this(FakePlayerFactory.get(player, Destroyer.create(profile)), Destroyer.create(profile));
        }

        private static GameProfile create(int profile) {
            return AnvilCraftFakeDestroyer.FAKE_PROFILE_FACTORY.apply(profile + 1);
        }

        public UUID getUUID() {
            return this.player.getUUID();
        }
    }
}
