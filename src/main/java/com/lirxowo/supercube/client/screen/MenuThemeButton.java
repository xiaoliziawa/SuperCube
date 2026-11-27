package com.lirxowo.supercube.client.screen;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.config.MenuTheme;
import com.lirxowo.supercube.config.StarNestConfig;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = SuperCube.MODID, value = Dist.CLIENT)
public final class MenuThemeButton {
    @SubscribeEvent
    public static void addButton(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen) || !StarNestConfig.SPEC.isLoaded()) {
            return;
        }
        List<GuiEventListener> listeners = event.getListenersList();
        for (GuiEventListener listener : listeners) {
            if (!(listener instanceof Button anchor)
                    || !(anchor.getMessage().getContents() instanceof TranslatableContents contents)) {
                continue;
            }
            if (!contents.getKey().equals("menu.singleplayer") && !contents.getKey().equals("menu.playdemo")) {
                continue;
            }
            int width = 50;
            int gap = 4;
            int buttonX = anchor.getX() + anchor.getWidth() + gap;
            for (GuiEventListener neighbor : listeners) {
                if (neighbor instanceof AbstractWidget widget && widget.getY() < anchor.getY() + anchor.getHeight()
                        && widget.getY() + widget.getHeight() > anchor.getY()
                        && widget.getX() < buttonX + width && widget.getX() + widget.getWidth() > buttonX) {
                    buttonX = widget.getX() + widget.getWidth() + gap;
                }
            }
            if (buttonX + width > screen.width) {
                buttonX = Math.max(gap, anchor.getX() - width - gap);
            }
            Button button = Button.builder(Component.translatable("supercube.menu.theme.button"), MenuThemeButton::switchTheme)
                    .bounds(buttonX, anchor.getY(), width, anchor.getHeight())
                    .tooltip(themeTooltip(StarNestConfig.THEME.get())).build();
            event.addListener(button);
            return;
        }
    }

    private static void switchTheme(Button button) {
        MenuTheme selected = StarNestConfig.THEME.get().next();
        StarNestConfig.THEME.set(selected);
        StarNestConfig.ENABLED.set(true);
        StarNestConfig.THEME.save();
        button.setTooltip(themeTooltip(selected));
    }

    private static Tooltip themeTooltip(MenuTheme theme) {
        return Tooltip.create(Component.translatable("supercube.menu.theme.tooltip", theme.getTranslatedName()));
    }
}
