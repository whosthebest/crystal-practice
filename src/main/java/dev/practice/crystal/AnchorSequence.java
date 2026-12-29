package dev.practice.crystal;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

class AnchorSequence {
    private int step = -1, wait, oldSlot;
    private BlockPos anchor, front;

    void start(Minecraft mc) {
        if (step >= 0 || !CrystalPractice.config.anchorEnabled || mc.screen != null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            CrystalPractice.message(mc, "Look at a block first");
            return;
        }
        anchor = hit.getBlockPos().relative(hit.getDirection());
        Direction toPlayer = Direction.getApproximateNearest(
                mc.player.getX() - (anchor.getX() + 0.5), 0, mc.player.getZ() - (anchor.getZ() + 0.5));
        front = anchor.relative(toPlayer);
        oldSlot = mc.player.getInventory().getSelectedSlot();
        step = 0;
        wait = 0;
        if (!use(mc, Items.RESPAWN_ANCHOR, hit)) finish(mc, "Could not place anchor");
        else next();
    }

    void tick(Minecraft mc) {
        if (step < 0) return;
        if (mc.player == null || mc.level == null || mc.screen != null) { finish(mc, "Sequence cancelled"); return; }
        if (--wait > 0) return;
        Config c = CrystalPractice.config;
        if (!mc.level.getBlockState(anchor).is(Blocks.RESPAWN_ANCHOR)) { finish(mc, "Anchor missing"); return; }
        if (step == 1) {
            if (c.charge && !use(mc, Items.GLOWSTONE, face(anchor, Direction.UP))) finish(mc, "Charge failed (need glowstone)");
            else next();
        } else if (step == 2) {
            // Click the floor under the front space, so the glowstone does not charge the anchor again.
            if (c.shield && (!mc.level.getBlockState(front).canBeReplaced()
                    || mc.level.getBlockState(front.below()).canBeReplaced()
                    || !use(mc, Items.GLOWSTONE, face(front.below(), Direction.UP))))
                finish(mc, "No room or floor for front glowstone");
            else finish(mc, "Sequence complete");
        }
    }

    private void next() {
        step++;
        wait = CrystalPractice.config.anchorDelay;
    }

    private static BlockHitResult face(BlockPos pos, Direction d) {
        Vec3 v = Vec3.atCenterOf(pos).add(d.getStepX() * 0.5, d.getStepY() * 0.5, d.getStepZ() * 0.5);
        return new BlockHitResult(v, d, pos, false);
    }

    private static boolean use(Minecraft mc, Item item, BlockHitResult hit) {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).is(item)) {
                inv.setSelectedSlot(i);
                return mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit).consumesAction();
            }
        }
        return false;
    }

    private void finish(Minecraft mc, String text) {
        step = -1;
        if (mc.player != null) mc.player.getInventory().setSelectedSlot(oldSlot);
        CrystalPractice.message(mc, text);
    }
}
