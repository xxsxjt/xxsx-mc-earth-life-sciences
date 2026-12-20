package com.xxsx.earth.life.compat;

import com.xxsx.earth.life.LifeLoreIntegration;
import com.xxsx.earth.lore.api.GateResult;
import com.xxsx.earth.lore.api.LoreApi;
import com.xxsx.earth.lore.api.LoreMachines;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Isolated optional Earth: Lore bridge for Earth: Life Sciences (Plan A v0.9.6).
 * Only loaded reflectively by LifeLoreIntegration when earth_lore is installed.
 */
public final class LifeLoreCompat implements LifeLoreIntegration.LoreHooks {

    public LifeLoreCompat() {
    }

    @Override
    public boolean knows(ServerPlayer player, Identifier node) {
        return player != null && LoreApi.knows(player, node);
    }

    @Override
    public boolean knows(UUID playerUuid, Identifier node) {
        return playerUuid != null && LoreApi.knows(playerUuid, node);
    }

    @Override
    public void setMachineOwner(BlockEntity be, ServerPlayer player) {
        if (be != null && player != null) {
            LoreMachines.setOwner(be, player);
        }
    }

    @Override
    public void claimMachine(BlockEntity be, ServerPlayer player) {
        if (be != null && player != null) {
            LoreMachines.claim(be, player);
        }
    }

    @Override
    public Optional<UUID> machineOwner(BlockEntity be) {
        return be == null ? Optional.empty() : LoreMachines.owner(be);
    }

    @Override
    public boolean isMachineLocked(BlockEntity be, Block block) {
        if (be == null || block == null) {
            return false;
        }
        GateResult gate = LoreMachines.check(be, block);
        return gate.locked();
    }

    @Override
    public void setMachineFault(BlockEntity be, String faultCode, List<Identifier> missingNodes) {
        if (be != null) {
            LoreMachines.setFault(be, faultCode, missingNodes);
        }
    }

    @Override
    public void clearMachineFault(BlockEntity be) {
        if (be != null) {
            LoreMachines.clearFault(be);
        }
    }
}
