package fr.gorillavive;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GorillaNetwork implements ModInitializer {
    public static final String MOD_ID = "gorillavive";

    public record StatePayload(boolean gorilla) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<StatePayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(MOD_ID, "state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC =
                CustomPacketPayload.codec(StatePayload::write, StatePayload::new);

        public StatePayload(RegistryFriendlyByteBuf buf) {
            this(buf.readBoolean());
        }

        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeBoolean(this.gorilla);
        }

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BroadcastPayload(UUID player, boolean gorilla) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<BroadcastPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(MOD_ID, "broadcast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BroadcastPayload> CODEC =
                CustomPacketPayload.codec(BroadcastPayload::write, BroadcastPayload::new);

        public BroadcastPayload(RegistryFriendlyByteBuf buf) {
            this(buf.readUUID(), buf.readBoolean());
        }

        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeUUID(this.player);
            buf.writeBoolean(this.gorilla);
        }

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static final Set<UUID> GORILLAS = ConcurrentHashMap.newKeySet();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(StatePayload.TYPE, StatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BroadcastPayload.TYPE, BroadcastPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(StatePayload.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            UUID id = sender.getUUID();
            if (payload.gorilla()) {
                GORILLAS.add(id);
            } else {
                GORILLAS.remove(id);
            }
            broadcast(context.server(), sender, id, payload.gorilla());
        });

        ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> {
            if (ServerPlayNetworking.canSend(listener, BroadcastPayload.TYPE)) {
                for (UUID id : GORILLAS) {
                    sender.sendPacket(new BroadcastPayload(id, true));
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> {
            UUID id = listener.getPlayer().getUUID();
            if (GORILLAS.remove(id)) {
                broadcast(server, null, id, false);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> GORILLAS.clear());
    }

    private static void broadcast(MinecraftServer server, ServerPlayer except, UUID id, boolean gorilla) {
        BroadcastPayload packet = new BroadcastPayload(id, gorilla);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p != except && ServerPlayNetworking.canSend(p, BroadcastPayload.TYPE)) {
                ServerPlayNetworking.send(p, packet);
            }
        }
    }
}
