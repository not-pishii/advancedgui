package me.supcheg.advancedgui.platform.paper.render;

import java.util.Collection;
import java.util.List;

public interface Renderer<I, O> {
    O render(I input);

    default List<O> renderAll(Collection<I> inputs) {
        return inputs.stream().map(this::render).toList();
    }
}
