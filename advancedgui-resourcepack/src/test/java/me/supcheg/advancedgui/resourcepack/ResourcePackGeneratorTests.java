package me.supcheg.advancedgui.resourcepack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.supcheg.advancedgui.api.resource.LocalResourceSource;
import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
    void backgroundCharLimitIsEnforced() {
        List<Key> keys = IntStream.range(0, 4097).mapToObj(i -> Key.key("a", "k" + i)).toList();

        assertThatThrownBy(() -> ResourcePackCharAssigner.assign(keys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("4097")
                .hasMessageContaining("0xE000..0xEFFF");
    }

    @Test
    void spacesFontIsSingleValidJsonObject() throws IOException {
        List<SpaceChar> spaceChars = new ArrayList<>();
        for (int bit = 0; bit < 12; bit++) {
            spaceChars.add(new SpaceChar(1 << bit, (char) (0xF000 + bit)));
            spaceChars.add(new SpaceChar(-(1 << bit), (char) (0xF100 + bit)));
        }

        GeneratedResourcePack pack = new ResourcePackGenerator(spaceChars)
                .resourcePack(new TestRegistry(Map.of(), Map.of()));

        String spacesFont = unzip(pack).get("assets/advancedgui/font/spaces.json");
        JsonObject advances = JsonParser.parseString(spacesFont).getAsJsonObject()
                .getAsJsonArray("providers").get(0).getAsJsonObject()
                .getAsJsonObject("advances");

        assertThat(advances.size()).isEqualTo(24);
        assertThat(advances.get(String.valueOf((char) 0xF000)).getAsInt()).isEqualTo(1);
        assertThat(advances.get(String.valueOf((char) 0xF10B)).getAsInt()).isEqualTo(-2048);
    }

    @Test
    void texturePathsDoNotCollideForUnderscoresAndSlashes() throws IOException {
        Key slash = Key.key("testplugin", "textures/a/b");
        Key underscore = Key.key("testplugin", "textures/a_b");

        GeneratedResourcePack pack = new ResourcePackGenerator(List.of())
                .resourcePack(new TestRegistry(
                        Map.of(
                                slash, new LocalResourceSource(slash, new byte[]{1}),
                                underscore, new LocalResourceSource(underscore, new byte[]{2})
                        ),
                        Map.of()
                ));

        assertThat(unzip(pack).keySet())
                .contains(
                        "assets/advancedgui/textures/font/testplugin/textures_a_b.png",
                        "assets/advancedgui/textures/font/testplugin/textures_a__b.png"
                );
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
        var entries = new LinkedHashMap<String, String>();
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
