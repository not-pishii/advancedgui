package me.supcheg.advancedgui.platform.paper.render;

import io.papermc.paper.adventure.PaperAdventure;
import lombok.RequiredArgsConstructor;
import me.supcheg.advancedgui.api.gui.background.BackgroundNode;
import me.supcheg.advancedgui.platform.paper.resourcepack.BackgroundImageMeta;
import me.supcheg.advancedgui.platform.paper.resourcepack.BackgroundImageMetaLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.ResourceLocation;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.awt.Color;

@RequiredArgsConstructor
public class DefaultBackgroundNodeComponentRenderer implements Renderer<BackgroundNode, Component> {
    private final BackgroundImageMetaLookup backgroundImageMetaLookup;
    private final Renderer<Integer, Component> spaceComponentRenderer;

    @Override
    public Component render(BackgroundNode input) {
        MutableComponent result = MutableComponent.create(PlainTextContents.EMPTY);

        @Nullable Integer horizontalAlignment = input.horizontalAlignment();
        if (horizontalAlignment != null) {
            result.append(spaceComponentRenderer.render(horizontalAlignment));
        }

        BackgroundImageMeta meta = backgroundImageMetaLookup.findBackgroundImageMeta(input.resource().key());
        result.append(
                Component.literal(meta.data())
                        .setStyle(createWhiteStyle(PaperAdventure.asVanilla(meta.font())))
        );

        return result;
    }

    private static Style createWhiteStyle(ResourceLocation font) {
        return Style.EMPTY
                .withFont(font)
                .withColor(Color.WHITE.getRGB());
    }
}
