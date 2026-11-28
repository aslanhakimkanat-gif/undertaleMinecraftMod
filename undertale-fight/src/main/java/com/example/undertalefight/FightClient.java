package com.example.undertalefight;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.ActionResult;

public class FightClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            // В одиночной игре событие приходит и на серверной стороне: её пропускаем.
            if (!world.isClient || player.isSpectator()) {
                return ActionResult.PASS;
            }
            if (!(entity instanceof LivingEntity target) || entity instanceof ArmorStandEntity) {
                return ActionResult.PASS;
            }
            // Если на сервере нет мода, бьём как обычно.
            if (!ClientPlayNetworking.canSend(FightPayload.ID)) {
                return ActionResult.PASS;
            }

            MinecraftClient client = MinecraftClient.getInstance();
            if (!(client.currentScreen instanceof FightScreen)) {
                client.setScreen(new FightScreen(target));
            }
            return ActionResult.FAIL; // обычный удар отменяется
        });
    }
}
