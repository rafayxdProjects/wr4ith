package com.ghostclient.event;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Posted when the local player attacks an entity (manual click, Triggerbot or Kill Aura).
 */
public record AttackEvent(MinecraftClient client, PlayerEntity attacker, Entity target) {
}
