package br.com.runeorigins.rune;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class Electrocute extends RuneBehavior {
    private static final int WINDOW = seconds(10);
    private static final int COOLDOWN = seconds(40);
    private static final float BONUS_DAMAGE = 10;

    private record Hits(long until, Set<UUID> projectiles) { }
    private final Map<UUID, Hits> targets = new HashMap<>();

    @Override float projectile(Projectile projectile, LivingEntity target, long now) {
        if (now < cooldownUntil) return 0;
        UUID targetId = target.getUUID();
        Hits hits = targets.get(targetId);
        if (hits == null || now >= hits.until()) {
            hits = new Hits(now + WINDOW, new HashSet<>());
            targets.put(targetId, hits);
        }
        if (!hits.projectiles().add(projectile.getUUID()) || hits.projectiles().size() < 3) return 0;
        targets.clear();
        cooldownUntil = now + COOLDOWN;
        return BONUS_DAMAGE;
    }

    @Override void tick(ServerPlayer player, long now) {
        if (!targets.isEmpty()) targets.values().removeIf(hits -> now >= hits.until());
    }
}
