package fr.gorillavive;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GorillaClientNet {
    private static final Set<UUID> REMOTE = ConcurrentHashMap.newKeySet();
    private static boolean sent = false;

    private GorillaClientNet() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(GorillaNetwork.BroadcastPayload.TYPE, (payload, context) -> {
            if (payload.gorilla()) {
                REMOTE.add(payload.player());
            } else {
                REMOTE.remove(payload.player());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            REMOTE.clear();
            sent = false;
        });
    }

    public static boolean isRemoteGorilla(UUID id) {
        return REMOTE.contains(id);
    }

    public static void update(boolean gorilla) {
        if (gorilla == sent) return;
        try {
            if (ClientPlayNetworking.canSend(GorillaNetwork.StatePayload.TYPE)) {
                ClientPlayNetworking.send(new GorillaNetwork.StatePayload(gorilla));
                sent = gorilla;
            }
        } catch (Throwable ignored) {
        }
    }
}
