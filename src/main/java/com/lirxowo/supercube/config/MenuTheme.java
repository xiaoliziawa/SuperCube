package com.lirxowo.supercube.config;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;

public enum MenuTheme implements TranslatableEnum {
    AVATAR_WIND("supercube.configuration.menuTheme.avatarWind"),
    ASCENT("supercube.configuration.menuTheme.ascent"),
    PARADISE("supercube.configuration.menuTheme.paradise"),
    AVATAR_RIFT("supercube.configuration.menuTheme.avatarRift"),
    STAR_NEST("supercube.configuration.menuTheme.starNest");

    private static final MenuTheme[] THEMES = values();
    private final Component translatedName;

    MenuTheme(String translationKey) {
        translatedName = Component.translatable(translationKey);
    }

    @Override
    public Component getTranslatedName() {
        return translatedName;
    }

    public MenuTheme next() {
        return THEMES[(ordinal() + 1) % THEMES.length];
    }
}
