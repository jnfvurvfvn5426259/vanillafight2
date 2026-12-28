package com.vanillafight;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class FightMod implements ModInitializer {
    // Action ids from the client
    public static final int M1 = 1, M1_JUMP = 2, RUSH = 3, LAUNCH = 4, SLAM = 5, KICK = 6,
            ULT = 7, DASH = 8, BLOCK_ON = 9, BLOCK_OFF = 10, EMOTE = 20;
    public static final int EMOTES = 8;

    private static final class State {
        int combo;
        long lastHit, busyUntil;
        boolean blocking;
        final Map<Integer, Long> cooldown = new HashMap<>();
    }
    private record Task(long at, Runnable run) {}

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static long now;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(Net.Action.TYPE, Net.Action.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Net.Anim.TYPE, Net.Anim.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Net.Action.TYPE,
                (payload, context) -> handle(context.player(), payload.id()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            now++;
            List<Task> due = new ArrayList<>();
            TASKS.removeIf(t -> t.at <= now && due.add(t));
            due.forEach(t -> t.run.run());
        });

        // Blocking stops damage that comes from in front of you
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer p)) return true;
            State s = STATES.get(p.getUUID());
            Vec3 from = source.getSourcePosition();
            if (s == null || !s.blocking || from == null) return true;
            if (from.subtract(p.position()).normalize().dot(p.getLookAngle()) < 0.2) return true;
            sound(p, SoundEvents.SHIELD_BLOCK.value(), 1.2f);
            return false;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { STATES.clear(); TASKS.clear(); });
    }

    private static void handle(ServerPlayer p, int action) {
        if (!p.isAlive() || p.isSpectator()) return;
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        if (action == BLOCK_OFF) { s.blocking = false; anim(p, 0); return; }
        if (action == BLOCK_ON) { s.blocking = true; anim(p, 12); return; }
        if (s.blocking) return;
        if (action >= EMOTE && action < EMOTE + EMOTES) { anim(p, action); return; }
        if (now < s.busyUntil) return;

        switch (action) {
            case M1, M1_JUMP -> {
                if (now - s.lastHit > 20) s.combo = 0;
                s.lastHit = now;
                s.combo++;
                s.busyUntil = now + 5;
                if (s.combo < 4) {
                    anim(p, s.combo);
                    later(2, () -> hit(p, 3.0, 3f, 0.15, 0.05));
                } else {
                    s.combo = 0;
                    s.busyUntil = now + 16;
                    if (action == M1_JUMP && !p.onGround()) { anim(p, 8); later(4, () -> hit(p, 3.5, 6f, 0.3, -1.0)); }
                    else if (action == M1_JUMP) { anim(p, 7); later(3, () -> hit(p, 3.0, 5f, 0.1, 0.8)); }
                    else { anim(p, 4); later(3, () -> hit(p, 3.0, 5f, 1.4, 0.35)); }
                }
            }
            case RUSH -> { if (ready(s, RUSH, 160)) {
                s.busyUntil = now + 24;
                anim(p, 6);
                for (int i = 0; i < 8; i++) later(3 + i * 2, () -> hit(p, 3.2, 1.5f, 0.05, 0.02));
                later(21, () -> hit(p, 3.2, 4f, 1.6, 0.4));
            }}
            case LAUNCH -> { if (ready(s, LAUNCH, 200)) {
                s.busyUntil = now + 14;
                anim(p, 7);
                later(4, () -> { hit(p, 3.5, 7f, 0.1, 1.1); move(p, 0, 0.9, 0); });
            }}
            case SLAM -> { if (ready(s, SLAM, 240)) {
                s.busyUntil = now + 18;
                anim(p, 8);
                later(7, () -> blast(p, 5.0, 8f, ParticleTypes.EXPLOSION));
            }}
            case KICK -> { if (ready(s, KICK, 180)) {
                s.busyUntil = now + 16;
                anim(p, 9);
                Vec3 l = p.getLookAngle();
                move(p, l.x * 1.6, 0.35, l.z * 1.6);
                for (int i = 3; i <= 7; i += 2) later(i, () -> hit(p, 3.0, 3f, 1.2, 0.4));
            }}
            case ULT -> { if (ready(s, ULT, 1200)) {
                s.busyUntil = now + 40;
                anim(p, 10);
                sound(p, SoundEvents.WARDEN_SONIC_CHARGE, 1.3f);
                later(30, () -> blast(p, 8.0, 18f, ParticleTypes.SONIC_BOOM));
            }}
            case DASH -> { if (ready(s, DASH, 30)) {
                anim(p, 11);
                Vec3 l = p.getLookAngle();
                move(p, l.x * 1.5, 0.2, l.z * 1.5);
                particles(p, p.position(), ParticleTypes.CLOUD, 12);
            }}
            default -> {}
        }
    }

    private static boolean ready(State s, int id, int ticks) {
        if (now < s.cooldown.getOrDefault(id, 0L)) return false;
        s.cooldown.put(id, now + ticks);
        return true;
    }

    private static void later(int ticks, Runnable r) { TASKS.add(new Task(now + ticks, r)); }

    private static void move(ServerPlayer p, double x, double y, double z) {
        p.setDeltaMovement(x, y, z);
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
    }

    /** Hits everything in front of the player. */
    private static void hit(ServerPlayer p, double range, float damage, double push, double lift) {
        if (!p.isAlive()) return;
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f);
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        ServerLevel level = (ServerLevel) p.level();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> e != p && e.isAlive() && p.hasLineOfSight(e))) {
            Vec3 to = e.position().subtract(p.position());
            if (to.length() > range || to.normalize().dot(look) < 0.4) continue;
            damage(p, e, damage, flat.x * push, lift, flat.z * push);
        }
    }

    /** Hits everything around the player. */
    private static void blast(ServerPlayer p, double range, float damage, ParticleOptions fx) {
        if (!p.isAlive()) return;
        ServerLevel level = (ServerLevel) p.level();
        particles(p, p.position(), fx, 6);
        sound(p, SoundEvents.GENERIC_EXPLODE.value(), 1.0f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> e != p && e.isAlive() && e.distanceTo(p) <= range)) {
            Vec3 away = e.position().subtract(p.position()).normalize();
            damage(p, e, damage, away.x * 1.3, 0.7, away.z * 1.3);
        }
    }

    private static void damage(ServerPlayer p, LivingEntity e, float amount, double x, double y, double z) {
        ServerLevel level = (ServerLevel) p.level();
        try { var f = net.minecraft.world.entity.Entity.class.getDeclaredField("invulnerableTime"); f.setAccessible(true); f.setInt(e, 0); } catch (ReflectiveOperationException ex) { throw new RuntimeException(ex); }
        if (!e.hurtServer(level, level.damageSources().playerAttack(p), amount)) return;
        e.setDeltaMovement(x, y, z);
        if (e instanceof ServerPlayer sp) sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp));
        particles(p, e.position(), ParticleTypes.CRIT, 14);
        sound(p, SoundEvents.PLAYER_ATTACK_CRIT, 0.9f);
    }

    private static void particles(ServerPlayer p, Vec3 at, ParticleOptions fx, int count) {
        ((ServerLevel) p.level()).sendParticles(fx, at.x, at.y + 1, at.z, count, 0.4, 0.4, 0.4, 0.1);
    }

    private static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 1f, pitch);
    }

    private static void anim(ServerPlayer p, int anim) {
        Net.Anim packet = new Net.Anim(p.getId(), anim);
        ServerPlayNetworking.send(p, packet);
        for (ServerPlayer other : PlayerLookup.tracking(p))
            if (other != p) ServerPlayNetworking.send(other, packet);
    }
}
