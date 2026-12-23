package com.example.snowsim;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.Arrays;

public final class SnowFestPackets {
    private SnowFestPackets() {}

    public enum CutsceneKind { INTRO, OUTRO }

    public record TriggerCutscenePayload(
            CutsceneKind kind,
            String title,
            String[] lines,
            int durationTicks
    ) implements CustomPayload {
        public static final Id<TriggerCutscenePayload> ID =
                new Id<>(Identifier.of(SnowSimMod.MOD_ID, "trigger_cutscene"));
        public static final PacketCodec<RegistryByteBuf, TriggerCutscenePayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT.xmap(i -> CutsceneKind.values()[Math.max(0, Math.min(i, CutsceneKind.values().length - 1))], Enum::ordinal),
                TriggerCutscenePayload::kind,
                PacketCodecs.STRING,
                TriggerCutscenePayload::title,
                PacketCodecs.STRING.collect(PacketCodecs.toList()).xmap(
                        list -> list.toArray(new String[0]),
                        Arrays::asList
                ),
                TriggerCutscenePayload::lines,
                PacketCodecs.VAR_INT,
                TriggerCutscenePayload::durationTicks,
                TriggerCutscenePayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record BuyUpgradePayload(String upgradeType) implements CustomPayload {
        public static final Id<BuyUpgradePayload> ID =
                new Id<>(Identifier.of(SnowSimMod.MOD_ID, "buy_upgrade"));
        public static final PacketCodec<RegistryByteBuf, BuyUpgradePayload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING,
                BuyUpgradePayload::upgradeType,
                BuyUpgradePayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(TriggerCutscenePayload.ID, TriggerCutscenePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BuyUpgradePayload.ID, BuyUpgradePayload.CODEC);
    }
}
