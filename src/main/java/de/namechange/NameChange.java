package de.namechange;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Server-Teil: merkt sich die Aenderungen und verteilt sie an alle. */
public class NameChange implements ModInitializer {
    private final Map<UUID, Sync> changes = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Sync.TYPE, Sync.CODEC);
        PayloadTypeRegistry.playS2C().register(Sync.TYPE, Sync.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Sync.TYPE, (payload, context) -> {
            // Die UUID kommt vom Server, damit niemand andere umbenennen kann.
            UUID id = context.player().getUUID();
            Sync sync = new Sync(id, payload.name(), payload.skin());
            changes.put(id, sync);
            for (ServerPlayer player : context.server().getPlayerList().getPlayers()) {
                if (ServerPlayNetworking.canSend(player, Sync.TYPE)) {
                    ServerPlayNetworking.send(player, sync);
                }
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.player, Sync.TYPE)) {
                changes.values().forEach(sender::sendPacket);
            }
        });
    }
}
