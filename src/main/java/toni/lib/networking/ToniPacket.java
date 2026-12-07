package toni.lib.networking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import toni.lib.utils.VersionUtils;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

//? if >=1.21 {
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import toni.lib.networking.codecs.StreamCodec;
*///?}

//? fabric {
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
//?}
//? if fabric && >=1.21 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
//?}
//? if fabric && <1.21 {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
*///?}
//? neoforge {
/*import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
*///?}
//? forge {
/*import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
*///?}

/**
 * A server-to-client packet that works the same on every loader and version. Subclass it with a codec, then:
 * {@code new MyPacket(...).registerType()} on both sides while the mod loads (constructor or common setup),
 * {@code new MyPacket(...).registerClientHandler(packet -> ...)} on the client, and {@code send} / {@code sendToAll}
 * from the server. Handlers run on the client thread. Each loader's own networking is used (Fabric API on Fabric).
 */
//? if >=1.21 {
public abstract class ToniPacket<TPacket extends ToniPacket> implements CustomPacketPayload
//?} else {
/*public abstract class ToniPacket<TPacket extends ToniPacket>
*///?}
{
    public Identifier Resource;
    public StreamCodec<FriendlyByteBuf, TPacket> CODEC;

    //? if >=1.21 {
    public CustomPacketPayload.Type<TPacket> ID;

    @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    //?}

    //? neoforge {
    /*private static final List<ToniPacket<?>> PENDING = new ArrayList<>();
    private static boolean payloadsRegistered;
    *///?}
    //? if neoforge || forge {
    /*// by packet id: registerType() and registerClientHandler() are usually called on different instances
    private static final Map<Identifier, BiConsumer<Object, LocalPlayer>> CLIENT_HANDLERS = new ConcurrentHashMap<>();
    *///?}
    //? forge {
    /*private static final Map<Identifier, Boolean> CHANNELS = new ConcurrentHashMap<>();
    *///?}

    public ToniPacket(String modid, String path, StreamCodec<FriendlyByteBuf, TPacket> codec) {
        Resource = VersionUtils.resource(modid, path);
        CODEC = codec;

        //? if >=1.21 {
        ID = new CustomPacketPayload.Type<>(Resource);
        //?}
    }

    /** Both sides, while mods load: the constructor / initializer or common setup. Fabric before 1.21 needs nothing. */
    public void registerType()
    {
        //? if fabric && >=26.1 {
        PayloadTypeRegistry.clientboundPlay().register(ID, CODEC);
        //?}
        //? if fabric && >=1.21 && <26.1 {
        /*PayloadTypeRegistry.playS2C().register(ID, CODEC);
        *///?}
        //? neoforge {
        /*synchronized (PENDING) {
            if (payloadsRegistered)
                throw new IllegalStateException("ToniPacket " + Resource + " was registered too late: call registerType() from the mod constructor or common setup");
            PENDING.add(this);
        }
        *///?}
        //? forge {
        /*if (CHANNELS.putIfAbsent(Resource, Boolean.TRUE) != null) return;
        final Identifier id = Resource;
        final StreamCodec<FriendlyByteBuf, TPacket> codec = CODEC;
        NetworkRegistry.newEventChannel(id, () -> "1", version -> true, version -> true)
            .addListener((NetworkEvent.ServerCustomPayloadEvent event) -> {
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

    //? neoforge {
    /*// Called once by TxniLib's own entry class on RegisterPayloadHandlersEvent.
    public static void registerPayloads(PayloadRegistrar registrar) {
        synchronized (PENDING) {
            payloadsRegistered = true;
            for (ToniPacket<?> packet : PENDING) packet.registerPayload(registrar);
            PENDING.clear();
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void registerPayload(PayloadRegistrar registrar) {
        final Identifier id = Resource;
        registrar.playToClient((CustomPacketPayload.Type) ID, (StreamCodec) CODEC, (payload, context) -> {
            BiConsumer<Object, LocalPlayer> handler = CLIENT_HANDLERS.get(id);
            if (handler != null) handler.accept(payload, (LocalPlayer) context.player());
        });
    }
    *///?}

    /** Client only. */
    @SuppressWarnings("unchecked")
    public void registerClientHandler(BiConsumer<TPacket, LocalPlayer> consumer)
    {
        //? if fabric && >=1.21 {
        ClientPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> consumer.accept(payload, context.player()));
        //?}
        //? if fabric && <1.21 {
        /*final StreamCodec<FriendlyByteBuf, TPacket> codec = CODEC;
        ClientPlayNetworking.registerGlobalReceiver(Resource, (client, handler, buf, responseSender) ->
        {
            TPacket packet = codec.decode(buf);
            client.execute(() -> consumer.accept(packet, client.player));
        });
        *///?}
        //? if neoforge || forge {
        /*CLIENT_HANDLERS.put(Resource, (packet, player) -> consumer.accept((TPacket) packet, player));
        *///?}
    }

    /** Client only. */
    public void registerClientHandler(Consumer<TPacket> consumer)
    {
        registerClientHandler((packet, player) -> consumer.accept(packet));
    }

    public void sendToAll(MinecraftServer server)
    {
        for (ServerPlayer player : server.getPlayerList().getPlayers())
            send(player);
    }

    @SuppressWarnings("unchecked")
    public void send(ServerPlayer player)
    {
        //? if fabric && >=1.21 {
        ServerPlayNetworking.send(player, this);
        //?}
        //? if fabric && <1.21 {
        /*FriendlyByteBuf buf = PacketByteBufs.create();
        CODEC.encode(buf, (TPacket) this);
        ServerPlayNetworking.send(player, Resource, buf);
        *///?}
        //? neoforge {
        /*PacketDistributor.sendToPlayer(player, this);
        *///?}
        //? forge {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        CODEC.encode(buf, (TPacket) this);
        player.connection.send(new ClientboundCustomPayloadPacket(Resource, buf));
        *///?}
    }
}
