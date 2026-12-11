package me.supcheg.advancedgui.platform.paper.network;

import io.netty.channel.ChannelHandlerContext;
import me.supcheg.advancedgui.platform.paper.view.GuiView;
import me.supcheg.advancedgui.platform.paper.view.GuiViewLookup;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdvancedGuiChannelInboundHandlerTests {
    private final ServerPlayer player = null;
    private final PacketHandlerLookup packetHandlerLookup = mock(PacketHandlerLookup.class);
    private final GuiViewLookup guiViewLookup = mock(GuiViewLookup.class);
    private final ChannelHandlerContext ctx = mock(ChannelHandlerContext.class);

    private final AdvancedGuiChannelInboundHandler handler = new AdvancedGuiChannelInboundHandler(
            player,
            packetHandlerLookup,
            guiViewLookup,
            Runnable::run
    );

    private final Packet<?> packet = packet();

    @Test
    void forwardsPacketWhenNoGuiViewIsOpen() {
        when(guiViewLookup.lookupGuiView(player)).thenReturn(Optional.empty());

        handler.channelRead0(ctx, packet);

        verify(ctx).fireChannelRead(packet);
        verifyNoInteractions(packetHandlerLookup);
    }

    @Test
    void forwardsPacketWhenThereIsNoHandlerForItsType() {
        when(guiViewLookup.lookupGuiView(player)).thenReturn(Optional.of(mock(GuiView.class)));
        when(packetHandlerLookup.findPacketHandler(any())).thenReturn(Optional.empty());

        handler.channelRead0(ctx, packet);

        verify(ctx).fireChannelRead(packet);
    }

    @Test
    void handlesPacketWhenViewAndHandlerExist() {
        GuiView view = mock(GuiView.class);
        PacketHandler<Packet<?>> packetHandler = mock(PacketHandler.class);

        when(guiViewLookup.lookupGuiView(player)).thenReturn(Optional.of(view));
        when(packetHandlerLookup.findPacketHandler(any())).thenReturn(Optional.of(packetHandler));

        handler.channelRead0(ctx, packet);

        verify(packetHandler).handlePacket(player, view, packet);
        verify(ctx, never()).fireChannelRead(packet);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Packet<?> packet() {
        Packet packet = mock(Packet.class);
        PacketType type = mock(PacketType.class);
        when(packet.type()).thenReturn(type);
        return packet;
    }
}
