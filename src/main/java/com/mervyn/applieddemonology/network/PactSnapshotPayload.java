package com.mervyn.applieddemonology.network;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.menu.PactNetworkSnapshot;
import com.mervyn.applieddemonology.menu.PactTerminalMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PactSnapshotPayload(PactNetworkSnapshot snapshot) implements CustomPacketPayload {
    public static final Type<PactSnapshotPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "pact_snapshot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PactSnapshotPayload> STREAM_CODEC =
            PactNetworkSnapshot.STREAM_CODEC.map(PactSnapshotPayload::new, PactSnapshotPayload::snapshot);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(PactSnapshotPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof PactTerminalMenu menu) {
                menu.setClientSnapshot(payload.snapshot());
            }
        });
    }
}
