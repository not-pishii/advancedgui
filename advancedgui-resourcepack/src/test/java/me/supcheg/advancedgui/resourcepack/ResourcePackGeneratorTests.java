package me.supcheg.advancedgui.resourcepack;

import me.supcheg.advancedgui.api.resource.LocalResourceSource;
import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ResourcePackGeneratorTests {
    private static final Key BACKGROUND = Key.key("testplugin", "textures/background");
    private static final Key BUTTON = Key.key("testplugin", "textures/button");

    private final ResourcePackGenerator generator = new ResourcePackGenerator(List.of(new SpaceChar(1, 's')));

    @Test
    void resourcePackContainsGeneratedAssets() throws IOException {
        GeneratedResourcePack pack = generator.resourcePack(registry());

        assertThat(pack.sha1Hex()).hasSize(40);
        assertThat(pack.id()).isNotNull();
        assertThat(pack.backgroundCharAssignments())
                .containsOnlyKeys(BACKGROUND);

        Map<String, String> entries = unzip(pack);

        assertThat(entries.keySet()).contains(
                "pack.mcmeta",
                "assets/advancedgui/font/spaces.json",
                "assets/advancedgui/font/interface_font.json",
                "assets/advancedgui/textures/font/testplugin/textures_background.png",
                "assets/testplugin/textures/item/textures/button.png",
                "assets/testplugin/models/item/textures/button.json",
                "assets/testplugin/items/textures/button.json"
        );
        assertThat(entries.get("pack.mcmeta")).contains("\"pack_format\"");
        assertThat(entries.get("assets/advancedgui/font/interface_font.json"))
                .contains("\"type\":\"bitmap\"")
                .contains("advancedgui:font/testplugin/textures_background");
        assertThat(entries.get("assets/testplugin/items/textures/button.json"))
                .contains("\"type\":\"minecraft:model\"");
    }

    @Test
    void backgroundCharsAreUniqueAndStable() {
        List<Key> keys = List.of(Key.key("a", "one"), Key.key("a", "two"), Key.key("a", "three"));

        Map<Key, Integer> first = ResourcePackCharAssigner.assign(keys);
        Map<Key, Integer> second = ResourcePackCharAssigner.assign(keys);

        assertThat(first).isEqualTo(second);
        assertThat(first.values()).doesNotHaveDuplicates();
    }

    @Test
    void emptyRegistryProducesEmptyInterfaceFont() throws IOException {
        GeneratedResourcePack pack = generator.resourcePack(new TestRegistry(Map.of(), Map.of()));

        assertThat(pack.backgroundCharAssignments()).isEmpty();
        assertThat(unzip(pack).get("assets/advancedgui/font/interface_font.json"))
                .contains("\"providers\":[]");
    }

    private static ResourceRegistry registry() {
        return new TestRegistry(
                Map.of(BACKGROUND, new LocalResourceSource(BACKGROUND, new byte[]{1, 2, 3})),
                Map.of(BUTTON, new LocalResourceSource(BUTTON, new byte[]{4, 5, 6}))
        );
    }

    private static Map<String, String> unzip(GeneratedResourcePack pack) throws IOException {
        var entries = new java.util.LinkedHashMap<String, String>();
        try (var zip = new ZipInputStream(new ByteArrayInputStream(pack.zipBytes()), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return entries;
    }

    private record TestRegistry(
            Map<Key, LocalResourceSource> backgrounds,
            Map<Key, LocalResourceSource> buttons
    ) implements ResourceRegistry {
    }
}
