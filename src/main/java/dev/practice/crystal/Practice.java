package dev.practice.crystal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.List;

/** All state is touched only on the integrated server thread. */
class Practice {
    private static class Pad {
        final BlockPos pos;
        boolean filled;
        int timer;
        Pad(BlockPos pos, int timer) { this.pos = pos; this.timer = timer; }
    }

    private final List<Pad> pads = new ArrayList<>();
    private ServerLevel level;
    private ServerPlayer player;
    private Config.Scenario scenario;
    private int score, age;

    boolean running() { return level != null; }

    void start(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) return;
        player = server.getPlayerList().getPlayers().get(0);
        level = player.level();
        Config c = CrystalPractice.config;
        scenario = c.scenario;
        score = 0;
        age = 0;
        int r = c.radius;
        int[][] offsets = {{r,0},{-r,0},{0,r},{0,-r},{r,r},{-r,-r},{r,-r},{-r,r}};
        for (int i = 0; i < c.count; i++) {
            BlockPos p = player.blockPosition().offset(offsets[i][0], 0, offsets[i][1]);
            if (!level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir()
                    || !level.getBlockState(p.above(2)).isAir() || level.getBlockState(p.below()).isAir()) continue;
            if (scenario != Config.Scenario.OBSIDIAN) level.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
            pads.add(new Pad(p, (pads.size() + 1) * c.interval));
        }
        if (pads.isEmpty()) {
            say("No space: use flat open ground");
            level = null;
        } else say("Practice started: " + scenario);
    }

    void tick(MinecraftServer server) {
        if (!running()) return;
        if (server.isPublished() || player.isRemoved() || player.level() != level) { stop(); return; }
        Config c = CrystalPractice.config;
        age++;
        for (Pad pad : pads) {
            BlockPos above = pad.pos.above();
            List<EndCrystal> crystals = level.getEntitiesOfClass(EndCrystal.class, new AABB(above));
            boolean present = scenario == Config.Scenario.OBSIDIAN
                    ? level.getBlockState(pad.pos).is(Blocks.OBSIDIAN) : !crystals.isEmpty();
            if (scenario == Config.Scenario.CRYSTAL_BREAK) {
                if (present) pad.filled = true;
                else if (pad.filled) { pad.filled = false; pad.timer = c.respawn; say("Score: " + ++score); }
                else if (--pad.timer <= 0) {
                    EndCrystal e = new EndCrystal(level, above.getX() + 0.5, above.getY(), above.getZ() + 0.5);
                    e.setShowBottom(false);
                    level.addFreshEntity(e);
                    pad.filled = true;
                }
            } else {
                // Placement drills: count the placement, then clear it after the respawn delay.
                if (present && !pad.filled) { pad.filled = true; pad.timer = c.respawn; say("Score: " + ++score); }
                if (pad.filled && --pad.timer <= 0) {
                    if (scenario == Config.Scenario.OBSIDIAN) level.removeBlock(pad.pos, false);
                    else crystals.forEach(EndCrystal::discard);
                    pad.filled = false;
                } else if (!pad.filled && age % 10 == 0) {
                    BlockPos mark = scenario == Config.Scenario.OBSIDIAN ? pad.pos : above;
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            mark.getX() + 0.5, mark.getY() + 0.2, mark.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0);
                }
                if (scenario == Config.Scenario.CRYSTAL_PLACE && !level.getBlockState(pad.pos).is(Blocks.OBSIDIAN))
                    level.setBlockAndUpdate(pad.pos, Blocks.OBSIDIAN.defaultBlockState());
            }
        }
    }

    void stop() {
        if (!running()) return;
        for (Pad pad : pads) {
            level.getEntitiesOfClass(EndCrystal.class, new AABB(pad.pos.above())).forEach(EndCrystal::discard);
            if (level.getBlockState(pad.pos).is(Blocks.OBSIDIAN)) level.removeBlock(pad.pos, false);
        }
        pads.clear();
        say("Practice stopped. Score: " + score);
        level = null;
    }

    private void say(String s) {
        if (player != null) player.displayClientMessage(Component.literal(s), true);
    }
}
