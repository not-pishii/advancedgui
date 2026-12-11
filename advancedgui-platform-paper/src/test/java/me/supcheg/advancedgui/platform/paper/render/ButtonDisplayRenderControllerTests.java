package me.supcheg.advancedgui.platform.paper.render;

import me.supcheg.advancedgui.api.button.Button;
import me.supcheg.advancedgui.api.button.display.ButtonDisplay;
import me.supcheg.advancedgui.api.button.display.UpdatableButtonDisplayProvider;
import me.supcheg.advancedgui.api.coordinate.Coordinate;
import me.supcheg.advancedgui.platform.paper.gui.LayoutImpl;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ButtonDisplayRenderControllerTests {
    private final ButtonDisplay first = mock(ButtonDisplay.class);
    private final ButtonDisplay second = mock(ButtonDisplay.class);

    @SuppressWarnings("unchecked")
    private final Renderer<ButtonDisplay, ItemStack> itemRenderer = mock(Renderer.class);

    @Test
    void rendersCurrentFrameOfUpdatableProviderInsteadOfRestartingTheLoop() {
        Button button = buttonWith(updatableProvider(Duration.ofSeconds(1)));
        ButtonDisplayRenderController controller = controller(button);

        for (int i = 0; i < 20; i++) {
            controller.tick();
        }

        controller.render(button);

        verify(itemRenderer).render(second);
    }

    @Test
    void nonUpdatableProviderAdvancesItsOwnLoopOnEveryRender() {
        UpdatableButtonDisplayProvider provider = mock(UpdatableButtonDisplayProvider.class);
        Iterator<ButtonDisplay> displays = List.of(first, second).iterator();
        when(provider.updatable()).thenReturn(false);
        when(provider.displaysLoop()).thenReturn(displays);

        Button button = buttonWith(provider);
        ButtonDisplayRenderController controller = controller(button);

        controller.render(button);
        controller.render(button);

        verify(itemRenderer).render(first);
        verify(itemRenderer).render(second);
    }

    @Test
    void clampsHugeSwitchDurationInsteadOfThrowing() {
        assertThatCode(() -> controller(buttonWith(updatableProvider(Duration.ofDays(1000)))))
                .doesNotThrowAnyException();
    }

    private ButtonDisplayRenderController controller(Button button) {
        @SuppressWarnings("unchecked")
        LayoutImpl<?> layout = mock(LayoutImpl.class);
        doReturn(Set.of(button)).when(layout).buttons();

        @SuppressWarnings("unchecked")
        BiConsumer<Button, ButtonDisplay> subscriber = mock(BiConsumer.class);

        return new ButtonDisplayRenderController(layout, itemRenderer, subscriber);
    }

    private Button buttonWith(UpdatableButtonDisplayProvider provider) {
        Button button = mock(Button.class);
        when(button.coordinate()).thenReturn(mock(Coordinate.class));
        when(button.displayProvider()).thenReturn(provider);
        return button;
    }

    private UpdatableButtonDisplayProvider updatableProvider(Duration switchDuration) {
        UpdatableButtonDisplayProvider provider = mock(UpdatableButtonDisplayProvider.class);
        when(provider.updatable()).thenReturn(true);
        when(provider.switchDuration()).thenReturn(switchDuration);
        when(provider.displaysLoop()).thenReturn(List.of(first, second).iterator());
        return provider;
    }
}
