package com.lirxowo.supercube.client.sound;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.config.StarNestConfig;
import com.lirxowo.supercube.mixin.client.AbstractSoundInstanceAccessor;
import com.lirxowo.supercube.registry.SuperCubeContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = SuperCube.MODID, value = Dist.CLIENT)
public final class MenuMusic {
    private static final Music TRACK = new Music(SuperCubeContent.MENU_MUSIC, 0, 0, true);

    @SubscribeEvent
    public static void selectMusic(SelectMusicEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        Music originalMusic = event.getOriginalMusic();
        boolean menuContext = minecraft.level == null && originalMusic != null
                && originalMusic.sound().value().location().equals(SoundEvents.MUSIC_MENU.value().location());
        if (menuContext && StarNestConfig.MUSIC_ENABLED.get()) {
            event.overrideMusic(minecraft.options.getFinalSoundSourceVolume(SoundSource.MUSIC) > 0.0F ? TRACK : null);
            return;
        }
        if (isMenuTrack(event.getPlayingMusic())) {
            minecraft.getMusicManager().stopPlaying(TRACK);
        }
    }

    @SubscribeEvent
    public static void loopMusic(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound instanceof AbstractSoundInstanceAccessor accessor && isMenuTrack(sound)
                && sound.getSource() == SoundSource.MUSIC && Minecraft.getInstance().level == null) {
            accessor.supercube$setLooping(true);
        }
    }

    private static boolean isMenuTrack(@Nullable SoundInstance sound) {
        return sound != null && sound.getIdentifier().equals(SuperCubeContent.MENU_MUSIC.getId());
    }
}
