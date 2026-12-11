package me.supcheg.advancedgui.platform.paper.render;

import io.papermc.paper.adventure.PaperAdventure;
import lombok.RequiredArgsConstructor;
import me.supcheg.advancedgui.api.button.description.Description;
import me.supcheg.advancedgui.api.button.display.ButtonDisplay;
import me.supcheg.advancedgui.api.component.ComponentRenderContext;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.renderer.ComponentRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import static io.papermc.paper.adventure.PaperAdventure.asVanilla;
import static me.supcheg.advancedgui.api.button.attribute.ButtonAttribute.glowing;

@RequiredArgsConstructor
public class DefaultButtonDisplayItemStackRenderer implements Renderer<ButtonDisplay, ItemStack> {
    private final ComponentRenderer<ComponentRenderContext> componentRenderer;
    private final ComponentRenderContext renderContext;

    @Override
    public ItemStack render(ButtonDisplay input) {
        ItemStack itemStack = new ItemStack(Items.PAPER);
        itemStack.set(DataComponents.ITEM_MODEL, model(input.resource().key()));
        itemStack.set(DataComponents.ITEM_NAME, name(input.name()));
        itemStack.set(DataComponents.LORE, lore(input.description()));

        if (input.hasAttribute(glowing())) {
            itemStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        return itemStack;
    }

    private ResourceLocation model(Key key) {
        return PaperAdventure.asVanilla(key);
    }

    private ItemLore lore(Description description) {
        var lines = description.lines().stream()
                .map(line -> componentRenderer.render(line, renderContext))
                .map(PaperAdventure::asVanilla)
                .toList();
        return new ItemLore(lines, lines);
    }

    private Component name(net.kyori.adventure.text.Component name) {
        return asVanilla(componentRenderer.render(name, renderContext));
    }
}
