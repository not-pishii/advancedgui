package me.supcheg.advancedgui.platform.paper.resourcepack;

import lombok.RequiredArgsConstructor;
import me.supcheg.advancedgui.api.controller.ResourcePackConfiguration;
import me.supcheg.advancedgui.resourcepack.ResourcePackHttpServer;
import me.supcheg.advancedgui.resourcepack.ResourcePackProvider;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.io.Closeable;
import java.io.IOException;

@RequiredArgsConstructor
public final class ResourcePackSender implements Listener, Closeable {
    private final Plugin plugin;
    private final ResourcePackConfiguration configuration;
    private final ResourcePackProvider packProvider;

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        send(event.getPlayer());
    }

    public void sendToAllOnline() {
        Bukkit.getOnlinePlayers().forEach(this::send);
    }

    private void send(Player player) {
        var pack = packProvider.resourcePack();
        player.sendResourcePacks(
                ResourcePackRequest.resourcePackRequest()
                        .packs(ResourcePackInfo.resourcePackInfo(
                                pack.id(),
                                ResourcePackHttpServer.downloadUri(configuration, pack.sha1Hex()),
                                pack.sha1Hex()
                        ))
                        .required(configuration.required())
                        .replace(true)
                        .build()
        );
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void close() throws IOException {
        PlayerJoinEvent.getHandlerList().unregister(this);
    }
}
