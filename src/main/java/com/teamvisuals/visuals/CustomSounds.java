package com.teamvisuals.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Свои звуки вместо ванильных. Это часть игры, переключателя в меню нет:
 * тотем, крит, смерть игроков и мобов, выпивание, взрывное зелье, бросок эндер-перла.
 */
public class CustomSounds {

    private static final SoundEvent TOTEM = sound("totem");
    private static final SoundEvent CRIT = sound("crit");
    private static final SoundEvent DEATH = sound("death");
    private static final SoundEvent GULP = sound("gulp");
    private static final SoundEvent DRINK_DONE = sound("drinkdone");
    private static final SoundEvent SPLASH = sound("splash");
    private static final SoundEvent PEARL = sound("pearl");

    private final Random random = new Random();
    private int drinkLeft = -1;

    private static SoundEvent sound(String name) {
        return new SoundEvent(new ResourceLocation("visuals", name));
    }

    private static boolean is(String name, SoundEvent vanilla) {
        return name.equals(vanilla.getSoundName().getResourcePath());
    }

    @SubscribeEvent
    public void onSound(PlaySoundEvent event) {
        ISound old = event.getSound();
        if (old == null || !old.getSoundLocation().getResourceDomain().equals("minecraft")) return;
        String name = event.getName();

        SoundEvent own = null;
        float volume = 1.0f, pitch = 1.0f;
        if (is(name, SoundEvents.ITEM_TOTEM_USE)) {
            own = TOTEM;
        } else if (is(name, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT)) {
            own = CRIT;
            volume = 0.8f;
        } else if (name.startsWith("entity.") && name.endsWith(".death")) {
            own = DEATH; // игроки, мобы и животные
        } else if (is(name, SoundEvents.ENTITY_GENERIC_DRINK)) {
            own = GULP;
            volume = 0.6f;
            pitch = 0.93f + random.nextFloat() * 0.14f; // глотки чуть разные
        } else if (is(name, SoundEvents.ENTITY_SPLASH_POTION_BREAK)) {
            own = SPLASH;
        } else if (is(name, SoundEvents.ENTITY_ENDERPEARL_THROW)) {
            own = PEARL;
            volume = 0.8f;
        }
        if (own == null) return;

        event.setResultSound(new PositionedSoundRecord(own, old.getCategory(), volume, pitch,
                old.getXPosF(), old.getYPosF(), old.getZPosF()));
    }

    // Мягкий звон, когда сам допил зелье или молоко
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) {
            drinkLeft = -1;
            return;
        }
        if (player.isHandActive() && player.getActiveItemStack().getItemUseAction() == EnumAction.DRINK) {
            drinkLeft = player.getItemInUseCount();
        } else {
            // дошли почти до конца - значит допил, а не бросил на середине
            if (drinkLeft >= 0 && drinkLeft <= 4) player.playSound(DRINK_DONE, 0.5f, 1.0f);
            drinkLeft = -1;
        }
    }
}
