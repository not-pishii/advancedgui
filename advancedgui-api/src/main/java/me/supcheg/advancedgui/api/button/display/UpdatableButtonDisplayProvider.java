package me.supcheg.advancedgui.api.button.display;

import org.jetbrains.annotations.Unmodifiable;

import java.time.Duration;
import java.util.List;

public non-sealed interface UpdatableButtonDisplayProvider extends ButtonDisplayProvider {
    @Unmodifiable
    List<ButtonDisplay> displays();

    Duration switchDuration();

    boolean updatable();
}
