package me.supcheg.advancedgui.platform.paper.network;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.supcheg.advancedgui.api.Advancedgui;
import me.supcheg.advancedgui.platform.paper.view.GuiView;
import me.supcheg.advancedgui.platform.paper.view.GuiViewLookup;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.concurrent.Executor;

@Slf4j
@RequiredArgsConstructor
public class AdvancedGuiChannelInboundHandler extends SimpleChannelInboundHandler<Packet<?>> {
    public static final String NAME = Advancedgui.NAMESPACE + "_packet_handler";

    private final ServerPlayer targetPlayer;
    private final PacketHandlerLookup packetHandlerLookup;
    private final GuiViewLookup guiViewLookup;
    private final Executor executor;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Packet<?> msg) {
        handlePacket(ctx, msg);
    }

    private <T extends Packet<?>> void handlePacket(ChannelHandlerContext ctx, T packet) {
        Optional<GuiView> view = guiViewLookup.lookupGuiView(targetPlayer);

        if (view.isEmpty()) {
            ctx.fireChannelRead(packet);
            return;
        }

        Optional<PacketHandler<T>> handler = packetHandlerLookup.findPacketHandler(packet.type());

        if (handler.isEmpty() || !isTargetedAt(view.get(), packet)) {
            ctx.fireChannelRead(packet);
            return;
        }

        try {
            executor.execute(() -> {
                try {
                    handler.get().handlePacket(targetPlayer, view.get(), packet);
                } catch (Exception e) {
                    log.error("Failed to handle {} for {}", packet, targetPlayer.getScoreboardName(), e);
                }
            });
        } catch (Exception e) {
            log.error("Failed to schedule {} handling for {}", packet, targetPlayer.getScoreboardName(), e);
        }
    }

    private static boolean isTargetedAt(GuiView view, Packet<?> packet) {
        return switch (packet) {
            case ServerboundContainerClickPacket click -> click.containerId() == view.containerState().containerId();
            case ServerboundContainerClosePacket close -> close.getContainerId() == view.containerState().containerId();
            case ServerboundRenameItemPacket ignored -> view.supportsInput();
            default -> true;
        };
    }
}
