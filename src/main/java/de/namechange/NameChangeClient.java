package de.namechange;

import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.network.chat.Component;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class NameChangeClient implements ClientModInitializer {
    public static final Map<UUID, String> NAMES = new ConcurrentHashMap<>();
    public static final Map<UUID, PlayerSkin> SKINS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> SKIN_NAMES = new ConcurrentHashMap<>();

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Sync.TYPE, (sync, context) -> apply(sync));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            NAMES.clear();
            SKINS.clear();
            SKIN_NAMES.clear();
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            for (String type : new String[] {"name", "skin"}) {
                dispatcher.register(literal(type)
                        .then(literal("change").then(argument("wert", StringArgumentType.word())
                                .executes(c -> change(type, StringArgumentType.getString(c, "wert")))))
                        .then(literal("reset").executes(c -> change(type, ""))));
            }
        });
    }

    private static int change(String type, String value) {
        if (!value.isEmpty() && !value.matches("[A-Za-z0-9_]{1,16}")) {
            say("Nur Buchstaben, Zahlen und _ (höchstens 16 Zeichen).");
            return 0;
        }
        UUID me = Minecraft.getInstance().player.getUUID();
        String name = type.equals("name") ? value : NAMES.getOrDefault(me, "");
        String skin = type.equals("skin") ? value : SKIN_NAMES.getOrDefault(me, "");
        Sync sync = new Sync(me, name, skin);

        apply(sync); // sofort bei mir
        if (ClientPlayNetworking.canSend(Sync.TYPE)) {
            ClientPlayNetworking.send(sync); // und bei den anderen
            say("Geändert. Andere mit der Mod sehen es auch.");
        } else {
            say("Geändert, aber nur für dich (Server hat die Mod nicht).");
        }
        return 1;
    }

    private static void apply(Sync sync) {
        UUID id = sync.player();
        if (sync.name().isEmpty()) NAMES.remove(id);
        else NAMES.put(id, sync.name());

        String skin = sync.skin();
        if (skin.isEmpty()) {
            SKIN_NAMES.remove(id);
            SKINS.remove(id);
        } else if (!skin.equals(SKIN_NAMES.put(id, skin))) {
            SKINS.remove(id);
            loadSkin(id, skin);
        }
    }

    private static void loadSkin(UUID id, String skinName) {
        Minecraft mc = Minecraft.getInstance();
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("https://api.mojang.com/users/profiles/minecraft/" + skinName)).build();

        HttpClient.newHttpClient().sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApplyAsync(response -> {
                    if (response.statusCode() != 200) throw new IllegalStateException();
                    String hex = JsonParser.parseString(response.body())
                            .getAsJsonObject().get("id").getAsString();
                    UUID uuid = UUID.fromString(hex.replaceFirst(
                            "(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
                    ProfileResult result = mc.services().sessionService().fetchProfile(uuid, true);
                    return result.profile();
                })
                .thenCompose(profile -> CompletableFuture
                        .supplyAsync(() -> mc.getSkinManager().get(profile), mc)
                        .thenCompose(future -> future))
                .whenComplete((loaded, error) -> mc.execute(() -> {
                    // Inzwischen wurde ein anderer Skin gewaehlt
                    if (!skinName.equals(SKIN_NAMES.get(id))) return;
                    if (error != null) {
                        SKIN_NAMES.remove(id);
                        say("Skin von " + skinName + " konnte nicht geladen werden.");
                    } else {
                        loaded.ifPresent(s -> SKINS.put(id, s));
                    }
                }));
    }

    private static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), false);
    }
}
