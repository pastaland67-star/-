package com.teamvisuals.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

import java.util.Random;

/**
 * Свои звуки вместо ванильных. Это часть игры, переключателя в меню нет:
 * тотем, крит, смерть игроков и мобов, выпивание, взрывное зелье, бросок эндер-перла,
 * нажатие кнопок, подбор опыта, выбор предмета в инвентаре и сундуке.
 */
public class CustomSounds {

    private static final SoundEvent TOTEM = sound("totem");
    private static final SoundEvent CRIT = sound("crit");
    private static final SoundEvent DEATH = sound("death");
    private static final SoundEvent GULP = sound("gulp");
    private static final SoundEvent DRINK_DONE = sound("drinkdone");
    private static final SoundEvent SPLASH = sound("splash");
    private static final SoundEvent PEARL = sound("pearl");

    private static final SoundEvent PICK = sound("pick");
    private static final SoundEvent CLICK = sound("click");
    private static final SoundEvent XP = sound("xp");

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

        // кнопки играют "в интерфейсе", без положения в мире
        if (is(name, SoundEvents.UI_BUTTON_CLICK)) {
            event.setResultSound(PositionedSoundRecord.getMasterRecord(CLICK, 1.0f));
            return;
        }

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
        } else if (is(name, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP)) {
            own = XP;
            volume = 0.5f;
            pitch = 0.9f + random.nextFloat() * 0.3f; // опыта много, поэтому тон чуть разный
        }
        if (own == null) return;

        event.setResultSound(new PositionedSoundRecord(own, old.getCategory(), volume, pitch,
                old.getXPosF(), old.getYPosF(), old.getZPosF()));
    }

    // Клик по слоту инвентаря или сундука и по меню клиента
    @SubscribeEvent
    public void onMouse(GuiScreenEvent.MouseInputEvent.Post event) {
        int button = Mouse.getEventButton();
        if (!Mouse.getEventButtonState() || (button != 0 && button != 1)) return;
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen gui = event.getGui();
        if (gui instanceof VisualsMenu) {
            mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(CLICK, 1.0f));
        } else if (gui instanceof GuiContainer) {
            // слот ищем по координатам нажатия: на телефоне курсор "прыгает" в момент касания
            GuiContainer container = (GuiContainer) gui;
            int x = Mouse.getEventX() * gui.width / mc.displayWidth - container.getGuiLeft();
            int y = gui.height - Mouse.getEventY() * gui.height / mc.displayHeight - 1 - container.getGuiTop();
            for (Slot slot : container.inventorySlots.inventorySlots) {
                if (slot.isEnabled() && x >= slot.xPos - 1 && x < slot.xPos + 17 && y >= slot.yPos - 1 && y < slot.yPos + 17) {
                    mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(PICK, 1.0f));
                    return;
                }
            }
        }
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
