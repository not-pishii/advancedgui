package me.supcheg.advancedgui.platform.paper.resourcepack;

import me.supcheg.advancedgui.api.Advancedgui;
import me.supcheg.advancedgui.api.button.display.ButtonDisplay;
import me.supcheg.advancedgui.api.button.display.SingleButtonDisplayProvider;
import me.supcheg.advancedgui.api.button.display.UpdatableButtonDisplayProvider;
import me.supcheg.advancedgui.api.button.template.ButtonTemplate;
import me.supcheg.advancedgui.api.controller.ResourcePackConfiguration;
import me.supcheg.advancedgui.api.gui.template.GuiTemplate;
import me.supcheg.advancedgui.api.resource.LocalResourceSource;
import me.supcheg.advancedgui.resourcepack.GeneratedResourcePack;
import me.supcheg.advancedgui.resourcepack.ResourcePackGenerator;
import me.supcheg.advancedgui.resourcepack.ResourcePackHttpServer;
import me.supcheg.advancedgui.resourcepack.ResourcePackProvider;
import me.supcheg.advancedgui.resourcepack.ResourceRegistry;
import me.supcheg.advancedgui.resourcepack.SpaceChar;
import net.kyori.adventure.key.Key;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.UnmodifiableView;

import java.io.Closeable;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public class ResourcePackController implements Closeable {

    private final ResourcePackSender resourcePackSender;
    private final ResourcePackHttpServer resourcePackServer;

    private final ResourceUpdater resourceUpdater;

    public ResourcePackController(Plugin plugin, ResourcePackConfiguration configuration, Collection<SpaceChar> spaceChars) throws IOException {
        this.resourceUpdater = new ResourceUpdater(new ResourcePackGenerator(spaceChars));
        this.resourcePackSender = new ResourcePackSender(plugin, configuration, resourceUpdater);
        this.resourcePackServer = new ResourcePackHttpServer(configuration, resourceUpdater);
    }

    public BackgroundImageMetaLookup backgroundMetaLookup() {
        Key font = Key.key(Advancedgui.NAMESPACE, "interface_font");
        return key -> Optional.ofNullable(resourceUpdater.resourcePack().backgroundCharAssignments().get(key))
                .map(codepoint -> new BackgroundImageMeta(font, new String(Character.toChars(codepoint))))
                .orElseThrow(() -> new IllegalStateException("No resource pack background registered for key " + key.asString()));
    }

    public void collectResources(GuiTemplate template) {
        var resources = new Resources(new HashMap<>(), new HashMap<>());
        for (var node : template.background().nodes()) {
            if (node.resource() instanceof LocalResourceSource local) {
                resources.backgrounds().put(local.key(), local);
            }
        }
        template.layout().buttons().stream().map(ButtonTemplate::displayProvider)
                .<ButtonDisplay>mapMulti((provider, downstream) -> {
                    switch (provider) {
                        case SingleButtonDisplayProvider single -> downstream.accept(single.display());
                        case UpdatableButtonDisplayProvider updatable -> updatable.displays().forEach(downstream);
                    }
                })
                .map(ButtonDisplay::resource)
                .<LocalResourceSource>mapMulti((resource, downstream) -> {
                    if (resource instanceof LocalResourceSource local) {
                        downstream.accept(local);
                    }
                })
                .forEach(resource -> resources.buttons().put(resource.key(), resource));
        if (resourceUpdater.appendWith(resources)) {
            resourcePackSender.sendToAllOnline();
        }
    }

    public void start() {
        resourcePackServer.start();
        resourcePackSender.start();
    }

    @Override
    public void close() throws IOException {
        try (resourcePackServer; resourcePackSender) {
        }
    }

    private static class ResourceUpdater implements ResourceRegistry, ResourcePackProvider {
        private static final int RETAINED_RESOURCE_PACKS = 8;

        private final ResourcePackGenerator resourcePackGenerator;
        private final AtomicReference<GeneratedResourcePack> resourcePack;
        private final Map<String, GeneratedResourcePack> resourcePacksBySha1 = Collections.synchronizedMap(new LinkedHashMap<>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, GeneratedResourcePack> eldest) {
                return size() > RETAINED_RESOURCE_PACKS;
            }
        });
        private final Resources resources;

        public ResourceUpdater(ResourcePackGenerator resourcePackGenerator) {
            this.resources = new Resources(new ConcurrentHashMap<>(), new ConcurrentHashMap<>());
            this.resourcePackGenerator = resourcePackGenerator;
            this.resourcePack = new AtomicReference<>(publish(createNewResourcePack()));
        }

        private GeneratedResourcePack createNewResourcePack() {
            return resourcePackGenerator.resourcePack(this);
        }

        private GeneratedResourcePack publish(GeneratedResourcePack pack) {
            resourcePacksBySha1.put(pack.sha1Hex(), pack);
            return pack;
        }

        private boolean appendWith(Resources resources) {
            if (putAll(resources.backgrounds(), this.resources.backgrounds()) | putAll(resources.buttons(), this.resources.buttons())) {
                this.resourcePack.set(publish(createNewResourcePack()));
                return true;
            }
            return false;
        }

        private static <K, V> boolean putAll(Map<? extends K, ? extends V> source, Map<? super K, ? super V> destination) {
            var changed = false;
            for (var entry : source.entrySet()) {
                if (!destination.containsKey(entry.getKey())) {
                    destination.put(entry.getKey(), entry.getValue());
                    changed = true;
                }
            }
            return changed;
        }

        @Override
        public GeneratedResourcePack resourcePack() {
            return resourcePack.get();
        }

        @Override
        public GeneratedResourcePack resourcePackBySha1(String sha1Hex) {
            GeneratedResourcePack pack = resourcePacksBySha1.get(sha1Hex);
            if (pack == null) {
                throw new IllegalArgumentException("Unknown resource pack '" + sha1Hex + "'");
            }
            return pack;
        }

        @UnmodifiableView
        @Override
        public Map<Key, LocalResourceSource> backgrounds() {
            return Collections.unmodifiableMap(resources.backgrounds());
        }

        @UnmodifiableView
        @Override
        public Map<Key, LocalResourceSource> buttons() {
            return Collections.unmodifiableMap(resources.buttons());
        }
    }

    private record Resources(Map<Key, LocalResourceSource> backgrounds, Map<Key, LocalResourceSource> buttons) {
    }
}
