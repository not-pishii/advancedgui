package me.supcheg.advancedgui.testplugin;

import com.google.common.cache.CacheBuilder;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.supcheg.advancedgui.api.gui.template.GuiTemplate;
import me.supcheg.advancedgui.api.loader.GuiLoader;
import me.supcheg.advancedgui.platform.paper.PaperGuiController;
import me.supcheg.advancedgui.platform.paper.util.AdvancedguiCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.io.IOException;
import java.nio.file.Path;

import static me.supcheg.advancedgui.api.component.guava.GuavaComponentRendererCacheProviders.guava;
import static me.supcheg.advancedgui.api.loader.yaml.YamlGuiLoader.yamlGuiLoader;
import static me.supcheg.advancedgui.platform.paper.PaperGuiController.paperGuiController;

@SuppressWarnings("UnstableApiUsage")
public class TestPlugin extends JavaPlugin {
    @MonotonicNonNull
    private PaperGuiController controller;

    @Override
    public void onEnable() {
        saveDefaultResources();

        controller = paperGuiController(paperGuiController -> paperGuiController
                .plugin(this)
                .componentRenderer(componentRenderer -> componentRenderer
                        .noItalicByDefault()
                        .enableCache(guava(CacheBuilder::weakKeys))
                )
                .resourcePack(resourcePack -> resourcePack
                        .serverAddress("localhost")
                        .serverPort(59045)
                        .required(true)
                )
        );

        GuiLoader loader = yamlGuiLoader();
        Path dataPath = getDataFolder().toPath();

        controller.register(loadGuiTemplate(loader, dataPath.resolve("testplugin/chest.yaml")));
        controller.register(loadGuiTemplate(loader, dataPath.resolve("testplugin/question.yaml")));

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> event
                .registrar()
                .register(
                        new AdvancedguiCommand(controller)
                                .build()
                )
        );
    }

    private void saveDefaultResources() {
        saveResource("testplugin/chest.yaml", true);
        saveResource("testplugin/question.yaml", true);
        saveResource("testplugin/textures/background.png", true);
        saveResource("testplugin/textures/close_btn.png", true);
    }

    private GuiTemplate loadGuiTemplate(GuiLoader loader, Path path) {
        try {
            GuiTemplate template = loader.read(path);
            getSLF4JLogger().info("Successfully loaded template '{}' from '{}'", template.key(), path);
            return template;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load GUI template from " + path, e);
        }
    }

    @Override
    public void onDisable() {
        try {
            controller.close();
        } catch (IOException e) {
            getSLF4JLogger().error("Failed to close paper gui controller", e);
        }
    }
}
