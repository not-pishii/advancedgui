package me.supcheg.advancedgui.platform.paper.render;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;

import java.util.Objects;

public class IdentityRenderCache<I, O> implements Renderer<I, O> {
    private final LoadingCache<Key<I>, O> cache;

    public IdentityRenderCache(Renderer<? super I,? extends O> delegate) {
        this.cache = CacheBuilder.newBuilder()
                .maximumSize(1024)
                .build(CacheLoader.from(key -> delegate.render(key.value())));
    }

    @Override
    public O render(I input) {
        return cache.getUnchecked(new Key<>(input));
    }

    private record Key<I>(I value) {
        @Override
        public boolean equals(Object obj) {
            return obj instanceof Key(var other) && Objects.equals(this.value, other);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(value);
        }
    }
}
