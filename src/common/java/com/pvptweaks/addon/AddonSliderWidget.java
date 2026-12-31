package com.pvptweaks.addon;

import com.pvptweaks.gui.CustomSliderWidget;
import com.pvptweaks.gui.UiStyle;
import net.minecraft.network.chat.Component;

/** The mod's slider, labelled with the addon's own formatter. */
public final class AddonSliderWidget extends CustomSliderWidget {
    private final SettingImpl.Slider setting;

    public AddonSliderWidget(int x, int y, int width, SettingImpl.Slider setting, Runnable afterChange) {
        super(x, y, width, 20, setting.label(), setting.stored(), setting.min(), setting.max(), true, v -> {
            setting.setWithoutSaving((int) Math.round(v));
            afterChange.run();
        });
        this.setting = setting;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        if (setting == null) return; // called by the parent constructor, before the field is set
        int v = (int) Math.round(setting.min() + value * (setting.max() - setting.min()));
        setMessage(Component.literal(setting.label() + ": " + setting.formatted(v))
                .withStyle(style -> style.withColor(UiStyle.text() & 0xFFFFFF)));
    }
}
