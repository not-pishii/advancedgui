package me.supcheg.advancedgui.api.resource;

import net.kyori.adventure.key.Key;

public sealed interface ResourceSource permits KeyResourceSource, LocalResourceSource {
    Key key();
}
