package dev.dubhe.anvilcraft.api.entity.fakeplayer;

import com.mojang.authlib.GameProfile;
import dev.dubhe.anvilcraft.init.enchantment.ModEnchantments;
import lombok.Data;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.UUID;
import java.util.function.IntFunction;
import javax.annotation.Nullable;

public class AnvilCraftFakeKiller {
    static final IntFunction<GameProfile> FAKE_PROFILE_FACTORY = num -> new GameProfile(
        UUID.randomUUID(),
        "[AnvilCraft Fake Killer No." + num + "]"
    );
    private final FakePlayerPool players = new FakePlayerPool((level, index) -> new Killer(level, index).getPlayer());

    private @Nullable ItemStack dummyLooting5Weapon;
    private @Nullable ItemStack dummyDisintegrationWeapon;

    public AnvilCraftFakeKiller() {
    }

    public ServerPlayer offerPlayer(ServerLevel level) {
        return this.players.acquire(level);
    }

    public void enableLooting5(ServerLevel level, ServerPlayer player) {
        if (this.dummyLooting5Weapon == null) {
            ItemStack weapon = Items.POTATO.getDefaultInstance();
            weapon.set(DataComponents.CUSTOM_NAME, Component.literal("Looting 5 Potato!!!"));
            level.holderLookup(Registries.ENCHANTMENT)
                .get(Enchantments.LOOTING)
                .ifPresent(e -> weapon.enchant(e, 5));
            this.dummyLooting5Weapon = weapon;
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, this.dummyLooting5Weapon.copy());
    }

    public void enableDisintegration(ServerLevel level, ServerPlayer player) {
        if (this.dummyDisintegrationWeapon == null) {
            ItemStack weapon = Items.QUARTZ.getDefaultInstance();
            weapon.set(DataComponents.CUSTOM_NAME, Component.literal("Disintegration Quartz!!!"));
            level.holderLookup(Registries.ENCHANTMENT)
                .get(ModEnchantments.DISINTEGRATION_KEY)
                .ifPresent(e -> weapon.enchant(e, 1));
            this.dummyDisintegrationWeapon = weapon;
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, this.dummyDisintegrationWeapon.copy());
    }

    public void disable(ServerPlayer player) {
        this.players.release(player);
    }

    public void clear(ServerLevel level) {
        this.players.clear(level);
        this.dummyLooting5Weapon = null;
        this.dummyDisintegrationWeapon = null;
    }

    @Data
    public static final class Killer {
        private final GameProfile profile;
        private final ServerPlayer player;

        private Killer(ServerLevel level, int index) {
            this.profile = FAKE_PROFILE_FACTORY.apply(index + 1);
            this.player = FakePlayerFactory.get(level, this.profile);
        }

        public UUID getUUID() {
            return this.player.getUUID();
        }
    }
}
