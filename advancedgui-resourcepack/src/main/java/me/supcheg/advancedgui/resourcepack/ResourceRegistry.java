package me.supcheg.advancedgui.resourcepack;

import me.supcheg.advancedgui.api.resource.LocalResourceSource;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map;

public interface ResourceRegistry {
    @Unmodifiable
    Map<Key, LocalResourceSource> backgrounds();

    @Unmodifiable
    Map<Key, LocalResourceSource> buttons();
}
