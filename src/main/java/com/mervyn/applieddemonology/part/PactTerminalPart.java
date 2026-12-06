package com.mervyn.applieddemonology.part;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.menu.PactNetworkSnapshot;
import com.mervyn.applieddemonology.menu.PactTerminalMenu;

import appeng.api.networking.IGrid;

import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.parts.PartModel;
import appeng.parts.reporting.AbstractDisplayPart;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class PactTerminalPart extends AbstractDisplayPart {
    public static final ResourceLocation MODEL_FRONT_OFF =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "part/pact_terminal_off");
    public static final ResourceLocation MODEL_FRONT_ON =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "part/pact_terminal_on");

    public static final IPartModel MODELS_OFF = new PartModel(MODEL_BASE, MODEL_FRONT_OFF, MODEL_STATUS_OFF);
    public static final IPartModel MODELS_ON = new PartModel(MODEL_BASE, MODEL_FRONT_ON, MODEL_STATUS_ON);
    public static final IPartModel MODELS_HAS_CHANNEL = new PartModel(MODEL_BASE, MODEL_FRONT_ON, MODEL_STATUS_HAS_CHANNEL);

    public PactTerminalPart(IPartItem<?> partItem) {
        super(partItem, false);
    }

    private void openScreen(Player player) {
        if (!isClientSide() && player instanceof ServerPlayer serverPlayer) {
            IGrid grid = getMainNode().getGrid();
            PactNetworkSnapshot initial = (grid != null && isActive())
                    ? PactNetworkSnapshot.capture(grid)
                    : PactNetworkSnapshot.EMPTY;
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, p) -> new PactTerminalMenu(id, inv, this, initial),
                            Component.translatable("item.applied_demonology.pact_terminal")
                    ),
                    buf -> PactNetworkSnapshot.STREAM_CODEC.encode(buf, initial)
            );
        }
    }

    @Override
    public boolean onUseWithoutItem(Player player, Vec3 pos) {
        openScreen(player);
        return true;
    }

    @Override
    public boolean onUseItemOn(ItemStack heldItem, Player player, InteractionHand hand, Vec3 pos) {
        if (heldItem.isEmpty()) {
            openScreen(player);
            return true;
        }
        return super.onUseItemOn(heldItem, player, hand, pos);
    }

    @Override
    public IPartModel getStaticModels() {
        return selectModel(MODELS_OFF, MODELS_ON, MODELS_HAS_CHANNEL);
    }
}
