package com.ghostclient.event;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public record Render2DEvent(DrawContext context, RenderTickCounter tickCounter) {
}
