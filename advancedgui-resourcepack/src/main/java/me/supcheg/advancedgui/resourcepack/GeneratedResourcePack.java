package me.supcheg.advancedgui.resourcepack;

import net.kyori.adventure.key.Key;

import java.util.Map;
import java.util.UUID;

public record GeneratedResourcePack(
        UUID id,
        byte[] zipBytes,
        String sha1Hex,
        Map<Key, Integer> backgroundCharAssignments
) {
}
