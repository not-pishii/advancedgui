package me.supcheg.advancedgui.resourcepack;

import net.kyori.adventure.key.Key;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ResourcePackCharAssigner {
    private static final int PUA_START = 0xE000;
    private static final int BACKGROUND_LIMIT = 0x1000;

    public static Map<Key, Integer> assign(Collection<Key> keys) {
        if (keys.size() > BACKGROUND_LIMIT) {
            throw new IllegalArgumentException(
                    "Cannot assign " + keys.size() + " background codepoints, the limit is " + BACKGROUND_LIMIT +
                    " (0xE000..0xEFFF)"
            );
        }
        Map<Key, Integer> result = new LinkedHashMap<>();
        int codepoint = PUA_START;
        for (Key key : keys) {
            result.put(key, codepoint++);
        }
        return Collections.unmodifiableMap(result);
    }
}
