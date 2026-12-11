package me.supcheg.advancedgui.platform.paper.view;

import com.google.common.cache.CacheBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.supcheg.advancedgui.api.component.ComponentRenderContext;
import me.supcheg.advancedgui.api.gui.background.Background;
import me.supcheg.advancedgui.platform.paper.PlatformAudienceConverter;
import me.supcheg.advancedgui.platform.paper.gui.GuiImpl;
import me.supcheg.advancedgui.platform.paper.network.NetworkInjection;
import me.supcheg.advancedgui.platform.paper.render.ButtonDisplayRenderController;
import me.supcheg.advancedgui.platform.paper.render.DefaultButtonDisplayItemStackRenderer;
import me.supcheg.advancedgui.platform.paper.render.DefaultLayoutNonNullListItemStackRenderer;
import me.supcheg.advancedgui.platform.paper.render.Renderer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.renderer.ComponentRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentMap;

@Slf4j
@RequiredArgsConstructor
public class DefaultGuiViewer implements GuiViewer, GuiViewLookup, Listener {
    private final PlatformAudienceConverter audienceConverter;
    private final ComponentRenderer<ComponentRenderContext> componentRenderer;
    private final Renderer<Background, Component> backgroundComponentRenderer;
    private final NetworkInjection networkInjection;

    private final ConcurrentMap<ServerPlayer, GuiView> viewByServerPlayer = CacheBuilder.newBuilder()
            .weakKeys()
            .<ServerPlayer, GuiView>build()
            .asMap();

    @Override
    public GuiView open(Audience audience, GuiImpl gui) {
        ServerPlayer serverPlayer = audienceConverter.verifyAndConvert(audience);

        ComponentRenderContext renderContext = () -> serverPlayer.getBukkitEntity();
        var buttonItemStackRenderer = new DefaultButtonDisplayItemStackRenderer(componentRenderer, renderContext);

        var lazy = new Object() {
            @MonotonicNonNull
            GuiView view;
        };
        var displayRenderController = new ButtonDisplayRenderController(
                gui.layout(),
                buttonItemStackRenderer,
                (button, display) -> lazy.view.sendSlotWith(button.coordinate(), display)
        );

        var layoutNonNullListRenderer = new DefaultLayoutNonNullListItemStackRenderer(
                displayRenderController
        );

        GuiView view = new GuiView(
                this,
                gui,
                serverPlayer,
                backgroundComponentRenderer,
                layoutNonNullListRenderer,
                displayRenderController,
                buttonItemStackRenderer,
                new ContainerState(serverPlayer::nextContainerCounter)
        );
        lazy.view = view;

        networkInjection.inject(serverPlayer);

        viewByServerPlayer.compute(
                serverPlayer,
                (__, previousView) -> {
                    if (previousView != null) {
                        previousView.handleRemove();
                    }
                    return view;
                }
        );
        view.sendFull();

        return view;
    }

    void remove(GuiView view) {
        viewByServerPlayer.remove(view.serverPlayer(), view);
    }

    @Override
    public Optional<GuiView> lookupGuiView(ServerPlayer serverPlayer) {
        return Optional.ofNullable(viewByServerPlayer.get(serverPlayer));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        ServerPlayer serverPlayer = audienceConverter.verifyAndConvert(event.getPlayer());

        GuiView view = viewByServerPlayer.remove(serverPlayer);
        if (view != null) {
            view.handleQuit();
        }

        networkInjection.uninject(serverPlayer);
    }

    public void closeAll() {
        for (GuiView view : List.copyOf(viewByServerPlayer.values())) {
            try {
                view.handleRemove();
            } catch (Exception e) {
                log.error("An error occurred while closing {}", view, e);
            }
        }
        viewByServerPlayer.clear();
    }

    @Override
    public void tick() {
        for (GuiView view : List.copyOf(viewByServerPlayer.values())) {
            try {
                view.tick();
            } catch (Exception e) {
                log.error("An error occurred while ticking {}", view, e);
            }
        }
    }
}
