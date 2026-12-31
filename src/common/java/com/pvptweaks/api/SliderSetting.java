package com.pvptweaks.api;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** A whole-number setting shown as a slider. Values outside {@code min..max} are clamped. */
public interface SliderSetting extends Setting<Integer> {
    int min();

    int max();

    /** Same as {@link #get()}, without boxing. */
    int getInt();

    /** How the value is written on the slider, for example {@code v -> v + "%"}. */
    SliderSetting format(IntFunction<String> formatter);

    @Override
    SliderSetting tooltip(String text);

    @Override
    SliderSetting vanillaValue(Integer value);

    @Override
    SliderSetting enabledWhen(BooleanSupplier condition);

    @Override
    SliderSetting onChange(Consumer<Integer> listener);
}
