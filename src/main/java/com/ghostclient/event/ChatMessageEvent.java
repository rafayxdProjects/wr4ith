package com.ghostclient.event;

import net.minecraft.text.Text;

/**
 * Posted for every message added to the in-game chat (server chat, system messages, action bar).
 */
public record ChatMessageEvent(Text message) {
}
