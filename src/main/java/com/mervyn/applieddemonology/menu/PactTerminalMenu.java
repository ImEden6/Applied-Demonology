package com.mervyn.applieddemonology.menu;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.network.PactSnapshotPayload;
import com.mervyn.applieddemonology.part.PactTerminalPart;
import com.mervyn.applieddemonology.registry.ModMenus;

import appeng.api.networking.IGrid;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class PactTerminalMenu extends AbstractContainerMenu {
    @Nullable
    private final PactTerminalPart part;
    @Nullable
    private final ServerPlayer serverPlayer;
    private PactNetworkSnapshot snapshot = PactNetworkSnapshot.EMPTY;
    private int syncTicks = 0;

    public PactTerminalMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf extraData) {
        super(ModMenus.PACT_TERMINAL.get(), containerId);
        this.part = null;
        this.serverPlayer = null;
        this.snapshot = PactNetworkSnapshot.STREAM_CODEC.decode(extraData);
    }

    public PactTerminalMenu(int containerId, Inventory playerInv, PactTerminalPart part, PactNetworkSnapshot initial) {
        super(ModMenus.PACT_TERMINAL.get(), containerId);
        this.part = part;
        this.serverPlayer = playerInv.player instanceof ServerPlayer sp ? sp : null;
        this.snapshot = initial;
    }

    public PactNetworkSnapshot getSnapshot() {
        return snapshot;
    }

    public void setClientSnapshot(PactNetworkSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.serverPlayer != null && this.part != null) {
            if (++this.syncTicks >= 10) {
                this.syncTicks = 0;
                pushSnapshot();
            }
        }
    }

    private void pushSnapshot() {
        if (this.serverPlayer == null || this.part == null) {
            return;
        }
        IGrid grid = this.part.getMainNode().getGrid();
        PactNetworkSnapshot snap = (grid != null && this.part.isActive())
                ? PactNetworkSnapshot.capture(grid)
                : PactNetworkSnapshot.EMPTY;
        this.snapshot = snap;
        PacketDistributor.sendToPlayer(this.serverPlayer, new PactSnapshotPayload(snap));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.part == null) {
            return true;
        }
        var be = this.part.getBlockEntity();
        return be != null && !be.isRemoved() && player.distanceToSqr(be.getBlockPos().getCenter()) <= 64.0;
    }
}
