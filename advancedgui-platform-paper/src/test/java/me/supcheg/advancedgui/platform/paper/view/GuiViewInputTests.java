package me.supcheg.advancedgui.platform.paper.view;

import me.supcheg.advancedgui.api.gui.background.Background;
import me.supcheg.advancedgui.api.layout.template.anvil.InputUpdateListener;
import me.supcheg.advancedgui.api.lifecycle.LifecycleListenerRegistry;
import me.supcheg.advancedgui.api.sequence.NamedPriority;
import me.supcheg.advancedgui.api.sequence.collection.SequencedSortedSets;
import me.supcheg.advancedgui.platform.paper.gui.AnvilLayoutImpl;
import me.supcheg.advancedgui.platform.paper.gui.GuiImpl;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static net.kyori.adventure.key.Key.key;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class GuiViewInputTests {

    @Test
    void invokesInputUpdateListenersWithTypedText() {
        var typedText = new AtomicReference<String>();

        InputUpdateListener listener = InputUpdateListener.inputUpdateListener(l -> l
                .priority(NamedPriority.NORMAL)
                .action(ctx -> typedText.set(ctx.text()))
        );

        AnvilLayoutImpl layout = new AnvilLayoutImpl(
                Set.of(),
                SequencedSortedSets.of(listener),
                mock(LifecycleListenerRegistry.class)
        );

        GuiImpl gui = new GuiImpl(
                key("advancedgui:test"),
                mock(Background.class),
                layout,
                mock(LifecycleListenerRegistry.class),
                null,
                null
        );

        GuiView view = new GuiView(
                null,
                gui,
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertThat(view.supportsInput()).isTrue();

        view.handleInput("hello");

        assertThat(typedText).hasValue("hello");
    }
}
