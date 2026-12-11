package me.supcheg.advancedgui.platform.paper.render;

import lombok.RequiredArgsConstructor;
import me.supcheg.advancedgui.api.gui.background.Background;
import me.supcheg.advancedgui.api.gui.background.BackgroundNode;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;

@RequiredArgsConstructor
public class DefaultBackgroundComponentRenderer implements Renderer<Background, Component> {
    private final Renderer<BackgroundNode, Component> nodeComponentRenderer;

    @Override
    public Component render(Background input) {
        var component = MutableComponent.create(PlainTextContents.EMPTY);
        component.getSiblings().addAll(nodeComponentRenderer.renderAll(input.nodes()));
        return component;
    }
}
