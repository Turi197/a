package com.zerox.client.module.modules.combat;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class CrystalAuraModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting placeRange = addAndReturn(ModuleSetting.number("PlaceRange", 4.5, 2.0, 6.0, 0.25));
    private final ModuleSetting breakRange = addAndReturn(ModuleSetting.number("BreakRange", 4.8, 2.0, 6.5, 0.25));
    private final ModuleSetting autoSwitch = addAndReturn(ModuleSetting.bool("AutoSwitch", true));
    private final ModuleSetting rotate = addAndReturn(ModuleSetting.bool("Rotate", true));
    private final ModuleSetting playersOnly = addAndReturn(ModuleSetting.bool("PlayersOnly", true));

    private EndCrystalEntity trackedCrystal;

    public CrystalAuraModule(AntiCheatBypassManager bypassManager) {
        super("CrystalAura", "Places and detonates End Crystals near targets within AC cadence", Category.COMBAT);
        this.bypassManager = bypassManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public EndCrystalEntity getTrackedCrystal() {
        return trackedCrystal;
    }

    @Override
    protected void onDisable() {
        trackedCrystal = null;
    }

    @Override
    protected void onTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            trackedCrystal = null;
            return;
        }

        double maxBreakSq = breakRange.getNumberValue() * breakRange.getNumberValue();
        EndCrystalEntity crystalToBreak = null;
        double bestCrystalDistSq = Double.MAX_VALUE;

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof EndCrystalEntity crystal && crystal.isAlive()) {
                double dSq = player.squaredDistanceTo(crystal);
                if (dSq <= maxBreakSq && dSq < bestCrystalDistSq) {
                    bestCrystalDistSq = dSq;
                    crystalToBreak = crystal;
                }
            }
        }

        this.trackedCrystal = crystalToBreak;
        boolean acReady = bypassManager == null || bypassManager.canDispatchAction();

        if (crystalToBreak != null && acReady) {
            if (rotate.isEnabled()) {
                applyLookToward(player, crystalToBreak.getPos().add(0.0, crystalToBreak.getHeight() * 0.5, 0.0));
            }
            client.interactionManager.attackEntity(player, crystalToBreak);
            player.swingHand(Hand.MAIN_HAND);
            if (bypassManager != null) {
                bypassManager.markActionDispatched();
            }
            return;
        }

        LivingEntity target = findTarget(player, client, placeRange.getNumberValue() + 3.0);
        if (target == null) {
            return;
        }

        BlockPos basePos = findBestCrystalBase(client, player, target, placeRange.getNumberValue());
        if (basePos == null) {
            return;
        }

        int crystalSlot = findCrystalSlot(player);
        if (crystalSlot == -1) {
            return;
        }

        int previousSlot = player.getInventory().selectedSlot;
        if (crystalSlot != previousSlot) {
            if (!autoSwitch.isEnabled()) {
                return;
            }
            player.getInventory().selectedSlot = crystalSlot;
        }

        Vec3d hitVec = Vec3d.ofCenter(basePos).add(0.0, 0.5, 0.0);
        if (rotate.isEnabled()) {
            applyLookToward(player, hitVec);
        }

        if (acReady) {
            BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, basePos, false);
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hitResult);
            player.swingHand(Hand.MAIN_HAND);
            if (bypassManager != null) {
                bypassManager.markActionDispatched();
            }
        }

        if (crystalSlot != previousSlot) {
            player.getInventory().selectedSlot = previousSlot;
        }
    }

    private LivingEntity findTarget(ClientPlayerEntity player, MinecraftClient client, double searchRadius) {
        double maxSq = searchRadius * searchRadius;
        LivingEntity best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == player || !living.isAlive()) {
                continue;
            }
            if (playersOnly.isEnabled() && !(living instanceof PlayerEntity)) {
                continue;
            }
            double dSq = player.squaredDistanceTo(living);
            if (dSq <= maxSq && dSq < bestDistSq) {
                bestDistSq = dSq;
                best = living;
            }
        }
        return best;
    }

    private BlockPos findBestCrystalBase(MinecraftClient client, ClientPlayerEntity player, LivingEntity target, double maxPlaceRange) {
        BlockPos center = target.getBlockPos();
        double maxSq = maxPlaceRange * maxPlaceRange;
        BlockPos bestPos = null;
        double bestScore = Double.MAX_VALUE;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos candidate = center.add(dx, dy, dz);
                    if (player.squaredDistanceTo(Vec3d.ofCenter(candidate).add(0.0, 0.5, 0.0)) > maxSq) {
                        continue;
                    }
                    if (!isValidCrystalPlacement(client, candidate)) {
                        continue;
                    }
                    double distToTarget = candidate.getSquaredDistance(center);
                    if (distToTarget < bestScore) {
                        bestScore = distToTarget;
                        bestPos = candidate;
                    }
                }
            }
        }
        return bestPos;
    }

    private boolean isValidCrystalPlacement(MinecraftClient client, BlockPos basePos) {
        if (client.world == null) {
            return false;
        }
        BlockState baseState = client.world.getBlockState(basePos);
        if (!baseState.isOf(Blocks.OBSIDIAN) && !baseState.isOf(Blocks.BEDROCK)) {
            return false;
        }
        BlockPos above1 = basePos.up();
        BlockPos above2 = basePos.up(2);
        if (!client.world.getBlockState(above1).isAir() || !client.world.getBlockState(above2).isAir()) {
            return false;
        }
        Box crystalBox = new Box(above1.getX(), above1.getY(), above1.getZ(), above1.getX() + 1.0, above1.getY() + 2.0, above1.getZ() + 1.0);
        return client.world.getOtherEntities(null, crystalBox).isEmpty();
    }

    private int findCrystalSlot(ClientPlayerEntity player) {
        if (player.getOffHandStack().isOf(Items.END_CRYSTAL)) {
            return player.getInventory().selectedSlot;
        }
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isOf(Items.END_CRYSTAL)) {
                return i;
            }
        }
        return -1;
    }

    private void applyLookToward(ClientPlayerEntity player, Vec3d point) {
        Vec3d eye = player.getEyePos();
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));

        float nextYaw = bypassManager != null ? bypassManager.smoothYaw(player.getYaw(), targetYaw) : targetYaw;
        float nextPitch = bypassManager != null ? bypassManager.smoothPitch(player.getPitch(), targetPitch) : targetPitch;

        player.setYaw(nextYaw);
        player.setPitch(MathHelper.clamp(nextPitch, -90.0f, 90.0f));
    }
}
