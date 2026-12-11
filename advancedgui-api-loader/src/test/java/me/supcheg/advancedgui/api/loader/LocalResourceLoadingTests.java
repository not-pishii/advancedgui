package me.supcheg.advancedgui.api.loader;

import me.supcheg.advancedgui.api.resource.LocalResourceSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static me.supcheg.advancedgui.api.loader.yaml.YamlGuiLoader.yamlGuiLoader;
import static net.kyori.adventure.key.Key.key;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalResourceLoadingTests {

    @Test
    void localResourceIsReadRelativeToTemplateFile(@TempDir Path directory) throws IOException {
        Path texture = directory.resolve("textures/background.png");
        Files.createDirectories(texture.getParent());
        Files.write(texture, new byte[]{1, 2, 3});

        Path templateFile = directory.resolve("main.yaml");
        Files.writeString(templateFile, """
                key: 'myplugin:main'
                layout:
                  type: 'chest'
                  rows: 1
                  buttons: []
                background:
                  nodes:
                    - resource: 'textures/background.png'
                      horizontal-alignment: -8
                """);

        var template = yamlGuiLoader().read(templateFile);

        var node = template.background().nodes().getFirst();
        assertThat(node.horizontalAlignment()).isEqualTo(-8);
        assertThat(node.resource()).isInstanceOf(LocalResourceSource.class);

        var local = (LocalResourceSource) node.resource();
        assertThat(local.key()).isEqualTo(key("myplugin:textures/background"));
        assertThat(local.data()).containsExactly(1, 2, 3);
    }

    @Test
    void localResourceOutsideTemplateDirectoryIsRejected(@TempDir Path directory) throws IOException {
        Files.write(directory.resolve("outside.png"), new byte[]{1, 2, 3});

        Path templates = Files.createDirectory(directory.resolve("templates"));
        Path templateFile = templates.resolve("main.yaml");
        Files.writeString(templateFile, """
                key: 'myplugin:main'
                layout:
                  type: 'chest'
                  rows: 1
                  buttons: []
                background:
                  nodes:
                    - resource: '../outside.png'
                      horizontal-alignment: -8
                """);

        assertThatThrownBy(() -> yamlGuiLoader().read(templateFile))
                .hasMessageContaining("outside of the template directory");
    }
}
