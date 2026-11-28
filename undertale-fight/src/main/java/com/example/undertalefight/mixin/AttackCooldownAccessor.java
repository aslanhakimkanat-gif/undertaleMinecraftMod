package com.example.undertalefight.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface AttackCooldownAccessor {
    @Accessor("lastAttackedTicks")
    void undertalefight$setLastAttackedTicks(int ticks);
}
