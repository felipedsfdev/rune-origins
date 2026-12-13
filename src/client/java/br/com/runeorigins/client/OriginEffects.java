package br.com.runeorigins.client;

import br.com.runeorigins.Origin;
import br.com.runeorigins.OriginVfx;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayDeque;

final class OriginEffects {
    private enum Pattern { ARC, HELIX, WAVE, SPARK }

    private record Profile(Pattern pattern, ParticleOptions highlight, float radius, int ticks) { }

    private static final int MAX_EFFECTS = 18;
    private static final ArrayDeque<Effect> EFFECTS = new ArrayDeque<>();

    private static final class Effect {
        private final ClientLevel level;
        private final OriginVfx.Cue cue;
        private final Profile profile;
        private final DustParticleOptions dust;
        private final DustParticleOptions glint;
        private final float yaw;
        private int age;

        private Effect(ClientLevel level, OriginVfx.Cue cue, Origin origin) {
            this.level = level;
            this.cue = cue;
            profile = profile(origin, cue.slot());
            int rgb = OriginPalette.accent(origin);
            var color = new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
            dust = new DustParticleOptions(color, .82f);
            glint = new DustParticleOptions(new Vector3f(color).lerp(new Vector3f(1f, .96f, .86f), .45f), .56f);
            yaw = cue.yaw() * Mth.DEG_TO_RAD + Mth.HALF_PI;
        }

        private boolean tick(ClientLevel current) {
            if (level != current || age >= profile.ticks) return true;
            float progress = (float) age / profile.ticks;
            switch (profile.pattern) {
                case ARC -> {
                    float turn = yaw - 1.55f + progress * 3.4f;
                    for (int point = 0; point < 4; point++) {
                        float distance = profile.radius * (.35f + point * .19f);
                        polar(point == 3 ? glint : dust, distance, turn + point * .095f, .38f + .8f * progress, 0);
                    }
                    if (age % 3 == 0) polar(profile.highlight, profile.radius, turn, .6f + progress * .5f, .045);
                }
                case HELIX -> {
                    float turn = yaw + age * .46f;
                    float distance = profile.radius * (1 - progress * .55f);
                    for (int strand = 0; strand < 2; strand++) {
                        float angle = turn + strand * Mth.PI;
                        polar(dust, distance, angle, .24f + progress * 1.7f, .025);
                        polar(glint, distance * .77f, angle - .21f, .45f + progress * 1.65f, .01);
                    }
                    if (age % 4 == 0) polar(profile.highlight, distance, -turn, .3f + progress * 1.6f, .055);
                }
                case WAVE -> {
                    if (age % 2 == 0) {
                        float distance = profile.radius * (.16f + progress * .83f);
                        for (int segment = 0; segment < 8; segment++) {
                            float angle = yaw + segment * Mth.TWO_PI / 8 + age * .17f;
                            polar(segment % 2 == 0 ? dust : glint, distance, angle, .16f + .24f * (1 - progress), .01);
                        }
                        if (age % 4 == 0) polar(profile.highlight, distance, yaw + age, .28f, .055);
                    }
                }
                case SPARK -> {
                    for (int point = 0; point < 4; point++) {
                        float angle = yaw + point * Mth.HALF_PI + age * .44f;
                        float distance = profile.radius * (.38f + Mth.sin(age * .38f + point) * .21f);
                        polar(point % 2 == 0 ? glint : dust, distance, angle, .22f + point * .24f + progress * 1.1f, .06);
                    }
                    if (age % 2 == 0) polar(profile.highlight, profile.radius * progress, yaw + age * .5f, .68f, .075);
                }
            }
            age++;
            return false;
        }

        private void polar(ParticleOptions particle, float radius, float angle, float height, double lift) {
            double dx = Mth.cos(angle);
            double dz = Mth.sin(angle);
            var center = cue.position();
            level.addParticle(particle, center.x + radius * dx, center.y + height, center.z + radius * dz, dx * .025, lift, dz * .025);
        }
    }

    private static Profile profile(Origin origin, int slot) {
        return switch (origin) {
            case DARKIN -> slot == 0 ? new Profile(Pattern.ARC, ParticleTypes.CRIT, 2.8f, 12)
                : new Profile(Pattern.HELIX, ParticleTypes.SOUL_FIRE_FLAME, 1.35f, 20);
            case PIRATE -> slot == 0 ? new Profile(Pattern.WAVE, ParticleTypes.BUBBLE_POP, 1.6f, 14)
                : new Profile(Pattern.ARC, ParticleTypes.SMOKE, 2.2f, 10);
            case UNDEAD -> new Profile(Pattern.HELIX, ParticleTypes.SOUL, 1.2f, 21);
            case VOID -> new Profile(Pattern.HELIX, ParticleTypes.REVERSE_PORTAL, 1.8f, 22);
            case NINJA -> new Profile(Pattern.ARC, ParticleTypes.SMOKE, 1.7f, 12);
            case HEX -> new Profile(Pattern.SPARK, ParticleTypes.ELECTRIC_SPARK, 1.4f, 16);
            case ZAUN -> new Profile(slot == 3 ? Pattern.WAVE : Pattern.SPARK, ParticleTypes.SNEEZE, slot == 1 ? 2f : 1.4f, 17);
            case ROBOT -> new Profile(slot == 1 ? Pattern.WAVE : Pattern.SPARK, ParticleTypes.WAX_ON, 1.7f, 16);
            case NOXUS -> new Profile(slot == 0 ? Pattern.ARC : Pattern.WAVE, ParticleTypes.ASH, 2.15f, 16);
            case ICE -> new Profile(Pattern.WAVE, ParticleTypes.SNOWFLAKE, 2.2f, 22);
            case YORDLE -> new Profile(slot == 2 ? Pattern.HELIX : Pattern.WAVE, ParticleTypes.HEART, 1.75f, 18);
            case VASTAYA -> new Profile(slot == 0 ? Pattern.ARC : Pattern.HELIX, ParticleTypes.SPORE_BLOSSOM_AIR, 1.9f, 18);
            case NONE -> throw new IllegalArgumentException("Origin visual is missing");
        };
    }

    static void queue(ClientLevel level, OriginVfx.Cue cue) {
        Origin origin = Origin.byId(cue.origin());
        if (level == null || origin == Origin.NONE || cue.slot() >= origin.abilities.length) return;
        if (EFFECTS.size() >= MAX_EFFECTS) EFFECTS.removeFirst();
        EFFECTS.addLast(new Effect(level, cue, origin));
    }

    static void tick(ClientLevel level) { EFFECTS.removeIf(effect -> effect.tick(level)); }
    static void clear() { EFFECTS.clear(); }

    private OriginEffects() { }
}
