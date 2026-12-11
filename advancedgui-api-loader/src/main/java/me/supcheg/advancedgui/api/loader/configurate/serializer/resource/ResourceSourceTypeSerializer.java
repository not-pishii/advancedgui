package me.supcheg.advancedgui.api.loader.configurate.serializer.resource;

import me.supcheg.advancedgui.api.Advancedgui;
import me.supcheg.advancedgui.api.resource.KeyResourceSource;
import me.supcheg.advancedgui.api.resource.LocalResourceSource;
import me.supcheg.advancedgui.api.resource.ResourceSource;
import net.kyori.adventure.key.Key;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.configurate.serialize.CoercionFailedException;
import org.spongepowered.configurate.serialize.ScalarSerializer;
import org.spongepowered.configurate.serialize.SerializationException;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

public final class ResourceSourceTypeSerializer extends ScalarSerializer<ResourceSource> {

    private static final ThreadLocal<@Nullable LoadContext> CONTEXT = new ThreadLocal<>();

    public ResourceSourceTypeSerializer() {
        super(ResourceSource.class);
    }

    public static void setContext(Path basePath, String namespace) {
        CONTEXT.set(new LoadContext(basePath, namespace));
    }

    public static void clearContext() {
        CONTEXT.remove();
    }

    @Override
    public ResourceSource deserialize(Type type, Object obj) throws SerializationException {
        if (!(obj instanceof CharSequence)) {
            throw new CoercionFailedException(obj, "string");
        }
        String raw = String.valueOf(obj);
        return isFilePath(raw) ? deserializeLocalResource(raw) : deserializeKeyResource(raw);
    }

    private static boolean isFilePath(String raw) {
        return raw.indexOf('.') >= 0 && raw.indexOf(':') < 0;
    }

    private ResourceSource deserializeLocalResource(String relativePath) throws SerializationException {
        @Nullable LoadContext context = CONTEXT.get();
        if (context == null) {
            throw new SerializationException(
                    "Cannot load local resource '" + relativePath + "' without a path context. " +
                    "Use GuiLoader.read(Path) instead of read(InputStream)."
            );
        }
        Path basePath = context.basePath().toAbsolutePath().normalize();
        Path file = basePath.resolve(relativePath).normalize();
        if (!file.startsWith(basePath)) {
            throw new SerializationException(
                    "Local resource '" + relativePath + "' resolves outside of the template directory " + basePath
            );
        }
        byte[] data;
        try {
            data = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new SerializationException(ResourceSource.class, e);
        }
        String keyPath = stripExtension(relativePath).replace('\\', '/');
        @SuppressWarnings("PatternValidation")
        Key key = Key.key(context.namespace(), keyPath);
        return new LocalResourceSource(key, data);
    }

    @SuppressWarnings("PatternValidation")
    private static ResourceSource deserializeKeyResource(String raw) {
        int sep = raw.indexOf(':');
        String namespace = sep >= 1 ? raw.substring(0, sep) : Advancedgui.NAMESPACE;
        String value = sep >= 0 ? raw.substring(sep + 1) : raw;
        return new KeyResourceSource(Key.key(namespace, value));
    }

    private static String stripExtension(String path) {
        int dot = path.lastIndexOf('.');
        return dot >= 0 ? path.substring(0, dot) : path;
    }

    @Override
    protected Object serialize(ResourceSource item, Predicate<Class<?>> typeSupported) {
        return item.key().asString();
    }

    public record LoadContext(Path basePath, String namespace) {
        public static @Nullable LoadContext current() {
            return CONTEXT.get();
        }
    }
}
