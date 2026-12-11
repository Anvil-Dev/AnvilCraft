package dev.dubhe.anvilcraft.event;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.sound.SoundHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID)
public class SoundEventListener {
    @SubscribeEvent
    public static void onPlaySoundAtEntity(PlayLevelSoundEvent.AtEntity event) {
        Entity entity = event.getEntity();
        var sound = event.getSound();
        if (sound != null) {
            ResourceKey<SoundEvent> key = sound.keyOrNull();
            if (key != null && SoundHelper.INSTANCE.shouldMute(
                event.getLevel(),
                key.identifier(),
                new Vec3(entity.getX(), entity.getY(), entity.getZ())
            )) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlaySoundAtPosition(PlayLevelSoundEvent.AtPosition event) {
        var sound = event.getSound();
        if (sound != null) {
            ResourceKey<SoundEvent> key = sound.keyOrNull();
            if (key != null && SoundHelper.INSTANCE.shouldMute(
                event.getLevel(),
                key.identifier(),
                event.getPosition()
            )) {
                event.setCanceled(true);
            }
        }
    }
}
