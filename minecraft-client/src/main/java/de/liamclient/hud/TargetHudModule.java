package de.liamclient.hud;

import de.liamclient.gui.Draw;
import de.liamclient.gui.Theme;
import de.liamclient.module.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/** Name and health of whoever you are fighting. */
public final class TargetHudModule extends HudModule {
	private static final int WIDTH = 110;
	private static final int KEEP_TICKS = 60;

	private LivingEntity target;
	private int ticksLeft;

	public TargetHudModule() {
		super("target_hud", "Ziel-Anzeige", "Name und Leben deines Gegners.", 0.62, 0.62);
	}

	/** Called for every attack and by the combat modules. */
	public void setTarget(Entity entity) {
		if (entity instanceof LivingEntity living) {
			target = living;
			ticksLeft = KEEP_TICKS;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.hitResult instanceof EntityHitResult hit) {
			setTarget(hit.getEntity());
		}
		if (target != null && (--ticksLeft <= 0 || target.isRemoved() || target.level() != client.level)) {
			target = null;
		}
	}

	@Override
	public int width(Minecraft client, boolean preview) {
		return target != null || preview ? WIDTH : 0;
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return 34;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		String name = target != null ? target.getName().getString() : "Gegner";
		float health = target != null ? target.getHealth() : 14;
		float max = target != null ? target.getMaxHealth() : 20;
		Draw.pill(graphics, x, y, WIDTH, 34);
		graphics.drawString(client.font, Draw.fit(client.font, name, WIDTH - 14), x + 7, y + 5, Theme.TEXT);
		graphics.drawString(client.font, Math.round(health) + " / " + Math.round(max) + " Leben", x + 7, y + 15, Theme.MUTED);
		int bar = WIDTH - 14;
		Draw.round(graphics, x + 7, y + 26, bar, 4, 2, Theme.SWITCH_OFF);
		Draw.round(graphics, x + 7, y + 26, Math.round(bar * Math.min(1, health / Math.max(1, max))), 4, 2, Theme.accent());
	}
}
