package me.supcheg.advancedgui.api.gui.background;

import me.supcheg.advancedgui.api.builder.Buildable;
import me.supcheg.advancedgui.api.resource.ResourceSource;
import me.supcheg.advancedgui.code.RecordInterface;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.function.Consumer;

@RecordInterface
public interface BackgroundNode extends Buildable<BackgroundNode, BackgroundNodeBuilder> {
    static BackgroundNodeBuilder backgroundNode() {
        return new BackgroundNodeBuilderImpl();
    }

    static BackgroundNode backgroundNode(Consumer<BackgroundNodeBuilder> consumer) {
        return Buildable.configureAndBuild(backgroundNode(), consumer);
    }

    ResourceSource resource();

    @Nullable
    Integer horizontalAlignment();
}
