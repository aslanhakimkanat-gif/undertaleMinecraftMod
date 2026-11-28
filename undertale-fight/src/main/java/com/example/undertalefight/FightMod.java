package com.example.undertalefight;

import com.example.undertalefight.mixin.AttackCooldownAccessor;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FightMod implements ModInitializer {
    public static final String MOD_ID = "undertalefight";

    private static final Identifier DAMAGE_ID = Identifier.of(MOD_ID, "accuracy");
    private static final double MAX_DISTANCE = 6.0;
    private static final int MIN_TICKS_BETWEEN_STRIKES = 10;

    private final Map<UUID, Integer> lastStrike = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(FightPayload.ID, FightPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FightPayload.ID,
                (payload, context) -> strike(context.player(), payload));
    }

    private void strike(ServerPlayerEntity player, FightPayload payload) {
        if (!player.isAlive() || player.isSpectator() || !Float.isFinite(payload.accuracy())) {
            return;
        }

        Entity target = player.getServerWorld().getEntityById(payload.entityId());
        if (!(target instanceof LivingEntity living) || target == player || !living.isAlive()
                || !target.isAttackable()) {
            return;
        }

        // Расстояние от глаз до ближайшей точки хитбокса.
        Vec3d eye = player.getEyePos();
        Box box = target.getBoundingBox();
        Vec3d nearest = new Vec3d(
                MathHelper.clamp(eye.x, box.minX, box.maxX),
                MathHelper.clamp(eye.y, box.minY, box.maxY),
                MathHelper.clamp(eye.z, box.minZ, box.maxZ));
        if (eye.squaredDistanceTo(nearest) > MAX_DISTANCE * MAX_DISTANCE) {
            return;
        }

        int now = player.getServer().getTicks();
        Integer previous = lastStrike.get(player.getUuid());
        // now < previous бывает после перезахода в одиночный мир.
        if (previous != null && now >= previous && now - previous < MIN_TICKS_BETWEEN_STRIKES) {
            return;
        }
        lastStrike.put(player.getUuid(), now);

        EntityAttributeInstance damage = player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damage == null) {
            return;
        }

        damage.removeModifier(DAMAGE_ID);
        damage.addTemporaryModifier(new EntityAttributeModifier(
                DAMAGE_ID,
                FightMath.multiplier(payload.accuracy()) - 1.0,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        try {
            // Урон решает точность, поэтому перезарядка удара считается полной.
            ((AttackCooldownAccessor) player).undertalefight$setLastAttackedTicks(1000);
            player.attack(target);
        } finally {
            damage.removeModifier(DAMAGE_ID);
        }
    }
}
