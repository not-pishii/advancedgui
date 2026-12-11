package me.supcheg.advancedgui.resourcepack;

import net.kyori.adventure.key.Key;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ResourcePackCharAssigner {
    private static final int PUA_START = 0xE000;

    public static Map<Key, Integer> assign(Collection<Key> keys) {
        Map<Key, Integer> result = new LinkedHashMap<>();
        int codepoint = PUA_START;
        for (Key key : keys) {
            result.put(key, codepoint++);
        }
        return Collections.unmodifiableMap(result);
    }
}
