package com.example.snowsim;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SnowSimMod implements ModInitializer {
    public static final String MOD_ID = "snowsim";

    public static final Item SNOW_SHOVEL = registerItem("snow_shovel", new Item(new Item.Settings().maxCount(1)));
    public static final Item BIG_SHOVEL = registerItem("big_shovel", new Item(new Item.Settings().maxCount(1)));
    public static final Item MEGA_SHOVEL = registerItem("mega_shovel", new Item(new Item.Settings().maxCount(1)));
    public static final Item TITAN_SHOVEL = registerItem("titan_shovel", new Item(new Item.Settings().maxCount(1)));
    public static final Item ABYSS_SHOVEL = registerItem("abyss_shovel", new Item(new Item.Settings().maxCount(1)));
    public static final Item SNOW_DYNAMITE = registerItem("snow_dynamite", new Item(new Item.Settings().maxCount(64)));
    public static final Item FLAMETHROWER = registerItem("flamethrower", new Item(new Item.Settings().maxCount(1)));

    public static final class PlayerState {
        public long backpackSnow = 0L;
        public long backpackCapacity = 500L;
        public long balance = 0L;
        public long totalSnow = 0L;
        public int harvesters = 0;
        public int digLvl = 0;
        public int cdLvl = 0;
        public int yieldLvl = 0;
    }

    private static final Map<UUID, PlayerState> STATES = new ConcurrentHashMap<>();

    public static PlayerState getState(ServerPlayerEntity player) {
        return STATES.computeIfAbsent(player.getUuid(), id -> new PlayerState());
    }

    public static void syncPlayer(ServerPlayerEntity player) {
        PlayerState st = getState(player);
        ServerPlayNetworking.send(player, new BackpackSyncPayload(
                st.backpackSnow, st.backpackCapacity, st.balance, st.totalSnow, st.harvesters,
                st.digLvl, st.cdLvl, st.yieldLvl
        ));
    }

    public record BackpackSyncPayload(
            long backpackSnow,
            long backpackCapacity,
            long balance,
            long totalSnow,
            int harvesters,
            int digLvl,
            int cdLvl,
            int yieldLvl
    ) implements CustomPayload {
        public static final Id<BackpackSyncPayload> ID = new Id<>(Identifier.of(MOD_ID, "backpack_sync"));
        public static final PacketCodec<RegistryByteBuf, BackpackSyncPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_LONG, BackpackSyncPayload::backpackSnow,
                PacketCodecs.VAR_LONG, BackpackSyncPayload::backpackCapacity,
                PacketCodecs.VAR_LONG, BackpackSyncPayload::balance,
                PacketCodecs.VAR_LONG, BackpackSyncPayload::totalSnow,
                PacketCodecs.VAR_INT, BackpackSyncPayload::harvesters,
                PacketCodecs.VAR_INT, BackpackSyncPayload::digLvl,
                PacketCodecs.VAR_INT, BackpackSyncPayload::cdLvl,
                PacketCodecs.VAR_INT, BackpackSyncPayload::yieldLvl,
                BackpackSyncPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(BackpackSyncPayload.ID, BackpackSyncPayload.CODEC);
        SnowFestPackets.registerCommon();

        ServerPlayNetworking.registerGlobalReceiver(SnowFestPackets.BuyUpgradePayload.ID, (payload, ctx) ->
                ctx.server().execute(() -> {
                    ServerPlayerEntity player = ctx.player();
                    PlayerState st = getState(player);
                    String type = payload.upgradeType();
                    int currentLvl = switch (type) {
                        case "DIG_SPEED" -> st.digLvl;
                        case "COOLDOWN" -> st.cdLvl;
                        case "YIELD" -> st.yieldLvl;
                        default -> 5;
                    };
                    if (currentLvl >= 5) {
                        player.sendMessage(Text.literal("Улучшение уже максимального уровня (5/5)."), false);
                        return;
                    }
                    long price = ShopService.upgradePrice(type, currentLvl);
                    if (st.balance < price) {
                        player.sendMessage(Text.literal("Недостаточно средств! Нужно " + price + "$"), false);
                        return;
                    }
                    st.balance -= price;
                    switch (type) {
                        case "DIG_SPEED" -> st.digLvl++;
                        case "COOLDOWN" -> st.cdLvl++;
                        case "YIELD" -> st.yieldLvl++;
                    }
                    player.sendMessage(Text.literal("Улучшение " + type + " повышено до " + (currentLvl + 1) + "/5!"), false);
                    syncPlayer(player);
                })
        );

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            String[] introLines = {
                    "Ты отправился в зимний лес за едой для семьи...",
                    "Но внезапно поднялась сильная метель.",
                    "Гора снега отрезала путь назад.",
                    "Пробейся через сугробы, продавай снег 1:1 и вернись домой."
            };
            ServerPlayNetworking.send(player, new SnowFestPackets.TriggerCutscenePayload(
                    SnowFestPackets.CutsceneKind.INTRO, "Зимний поход", introLines, 220
            ));
            syncPlayer(player);
        });
    }

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(MOD_ID, name), item);
    }
}
