package toni.lib.networking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import toni.lib.utils.VersionUtils;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import toni.lib.networking.codecs.StreamCodec;

//? fabric {
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
//?}
//? if fabric && <1.21 {
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
//?}
//? forge {
/*import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
*///?}
//? if forge && >=1.17 {
/*import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.event.EventNetworkChannel;
*///?}
//? if forge && <1.17 {
/*import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.event.EventNetworkChannel;
*///?}

/**
 * A packet that works the same on every loader and version. Subclass it with a codec. A packet class goes one way:
 * <ul>
 * <li>server to client: {@code new MyPacket(...).registerType()} on both sides while the mod loads (constructor or
 * common setup), {@code registerClientHandler(packet -> ...)} on the client, {@code send} / {@code sendToAll} from
 * the server;</li>
 * <li>client to server: {@code registerServerType()} on both sides while the mod loads,
 * {@code registerServerHandler((packet, player) -> ...)} on both sides too (the integrated server needs it), and
 * {@code sendToServer()} from the client.</li>
 * </ul>
 * Handlers run on the game thread of their side. A side without the mod is never sent to: {@code canSend(player)} and
 * {@code canSendToServer()} tell whether the other side takes the packet. Each loader's own networking is used
 * (Fabric API on Fabric).
 */
public abstract class ToniPacket<TPacket extends ToniPacket>
{
    public Identifier Resource;
    public StreamCodec<FriendlyByteBuf, TPacket> CODEC;

    //? if forge {
    /*// by packet id: registerType() and registerClientHandler() are usually called on different instances
    private static final Map<Identifier, BiConsumer<Object, LocalPlayer>> CLIENT_HANDLERS = new ConcurrentHashMap<>();
    private static final Map<Identifier, BiConsumer<Object, ServerPlayer>> SERVER_HANDLERS = new ConcurrentHashMap<>();
*///?}
    //? forge {
    /*private static final Map<Identifier, EventNetworkChannel> CHANNELS = new ConcurrentHashMap<>();
*///?}

    public ToniPacket(String modid, String path, StreamCodec<FriendlyByteBuf, TPacket> codec) {
        Resource = VersionUtils.resource(modid, path);
        CODEC = codec;

    }

    /** Both sides, while mods load: the constructor / initializer or common setup. Fabric before 1.21 needs nothing. */
    public void registerType()
    {
        //? forge {
        /*if (CHANNELS.containsKey(Resource)) return;
        final Identifier id = Resource;
        final StreamCodec<FriendlyByteBuf, TPacket> codec = CODEC;
        EventNetworkChannel channel = NetworkRegistry.newEventChannel(id, () -> "1", version -> true, version -> true);
        CHANNELS.put(id, channel);
        channel.addListener((NetworkEvent.ServerCustomPayloadEvent event) -> {
                FriendlyByteBuf buf = event.getPayload();
                if (buf == null) return;
                TPacket packet = codec.decode(buf);
                NetworkEvent.Context context = event.getSource().get();
                context.enqueueWork(() -> {
                    BiConsumer<Object, LocalPlayer> handler = CLIENT_HANDLERS.get(id);
                    if (handler != null) handler.accept(packet, Minecraft.getInstance().player);
                });
                context.setPacketHandled(true);
            });
*///?}
    }

    /** Both sides, while mods load: makes this a client-to-server packet. Fabric before 1.21 needs nothing. */
    public void registerServerType()
    {
        //? forge {
        /*if (CHANNELS.containsKey(Resource)) return;
        final Identifier id = Resource;
        final StreamCodec<FriendlyByteBuf, TPacket> codec = CODEC;
        EventNetworkChannel channel = NetworkRegistry.newEventChannel(id, () -> "1", version -> true, version -> true);
        CHANNELS.put(id, channel);
        channel.addListener((NetworkEvent.ClientCustomPayloadEvent event) -> {
                FriendlyByteBuf buf = event.getPayload();
                if (buf == null) return;
                TPacket packet = codec.decode(buf);
                NetworkEvent.Context context = event.getSource().get();
                ServerPlayer sender = context.getSender();
                context.enqueueWork(() -> {
                    BiConsumer<Object, ServerPlayer> handler = SERVER_HANDLERS.get(id);
                    if (handler != null && sender != null) handler.accept(packet, sender);
                });
                context.setPacketHandled(true);
            });
*///?}
    }

    /** Client only. */
    @SuppressWarnings("unchecked")
    public void registerClientHandler(BiConsumer<TPacket, LocalPlayer> consumer)
    {
        //? if fabric && <1.21 {
        final StreamCodec<FriendlyByteBuf, TPacket> codec = CODEC;
        ClientPlayNetworking.registerGlobalReceiver(Resource, (client, handler, buf, responseSender) ->
        {
            TPacket packet = codec.decode(buf);
            client.execute(() -> consumer.accept(packet, client.player));
        });
        //?}
        //? if forge {
        /*CLIENT_HANDLERS.put(Resource, (packet, player) -> consumer.accept((TPacket) packet, player));
*///?}
    }

    /** Client only. */
    public void registerClientHandler(Consumer<TPacket> consumer)
    {
        registerClientHandler((packet, player) -> consumer.accept(packet));
    }

    /** Both sides (a client runs the integrated server): what the server does with a client-to-server packet. */
    @SuppressWarnings("unchecked")
    public void registerServerHandler(BiConsumer<TPacket, ServerPlayer> consumer)
    {
        //? if fabric && <1.21 {
        final StreamCodec<FriendlyByteBuf, TPacket> codec = CODEC;
        ServerPlayNetworking.registerGlobalReceiver(Resource, (server, player, handler, buf, responseSender) ->
        {
            TPacket packet = codec.decode(buf);
            server.execute(() -> consumer.accept(packet, player));
        });
        //?}
        //? if forge {
        /*SERVER_HANDLERS.put(Resource, (packet, player) -> consumer.accept((TPacket) packet, player));
*///?}
    }

    /** Client only: whether the server it is connected to takes this client-to-server packet. */
    public boolean canSendToServer()
    {
        //? if fabric && <1.21 {
        return ClientPlayNetworking.canSend(Resource);
        //?}
        //? forge {
        /*var connection = Minecraft.getInstance().getConnection();
        EventNetworkChannel channel = CHANNELS.get(Resource);
        return connection != null && channel != null && channel.isRemotePresent(connection.getConnection());
*///?}
    }

    /** Client only. Does nothing on a server that does not take the packet. */
    @SuppressWarnings("unchecked")
    public void sendToServer()
    {
        if (!canSendToServer()) return;
        //? if fabric && <1.21 {
        FriendlyByteBuf buf = PacketByteBufs.create();
        CODEC.encode(buf, (TPacket) this);
        ClientPlayNetworking.send(Resource, buf);
        //?}
        //? forge {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        CODEC.encode(buf, (TPacket) this);
        Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(Resource, buf));
*///?}
    }

    /** Whether that player's client takes this server-to-client packet (it has the mod). */
    public boolean canSend(ServerPlayer player)
    {
        //? if fabric && <1.21 {
        return ServerPlayNetworking.canSend(player, Resource);
        //?}
        //? forge {
        /*EventNetworkChannel channel = CHANNELS.get(Resource);
        return channel != null && channel.isRemotePresent(player.connection.connection);
*///?}
    }

    /** To every player whose client takes the packet. */
    public void sendToAll(MinecraftServer server)
    {
        for (ServerPlayer player : server.getPlayerList().getPlayers())
            if (canSend(player)) send(player);
    }

    @SuppressWarnings("unchecked")
    public void send(ServerPlayer player)
    {
        //? if fabric && <1.21 {
        FriendlyByteBuf buf = PacketByteBufs.create();
        CODEC.encode(buf, (TPacket) this);
        ServerPlayNetworking.send(player, Resource, buf);
        //?}
        //? forge {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        CODEC.encode(buf, (TPacket) this);
        player.connection.send(new ClientboundCustomPayloadPacket(Resource, buf));
*///?}
    }
}
