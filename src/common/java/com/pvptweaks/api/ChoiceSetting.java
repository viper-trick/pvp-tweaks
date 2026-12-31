package com.pvptweaks.api;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** One of a fixed list of options. A saved value that is no longer an option reads as the default. */
public interface ChoiceSetting extends Setting<String> {
    List<String> options();

    /** Position of the current value in {@link #options()}. */
    int index();

    /** {@code true} when the current value is {@code option}. */
    default boolean is(String option) {
        return get().equals(option);
    }

    @Override
    ChoiceSetting tooltip(String text);

    @Override
    ChoiceSetting vanillaValue(String value);

    @Override
    ChoiceSetting enabledWhen(BooleanSupplier condition);

    @Override
    ChoiceSetting onChange(Consumer<String> listener);
}
