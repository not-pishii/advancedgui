package me.supcheg.advancedgui.api.resource;

import net.kyori.adventure.key.Key;

public record LocalResourceSource(Key key, byte[] data) implements ResourceSource {
}
