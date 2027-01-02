package de.novaclient.feature.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class OldHittingModule extends Module {
	private final ModeSetting style = mode("style", "Haltung", "Klassisch", "Quer vor dem Körper", "Hoch erhoben", "Gedreht", "Schild-Haltung", "Kreisendes Schwert", "Ruhig und tief");
	private final NumberSetting speed = number("speed", "Tempo", 18, 4, 40, 1);
	private final NumberSetting strength = number("strength", "Stärke (%)", 100, 30, 160, 5);
	private final BoolSetting self = bool("self", "Von selbst blocken, solange du kämpfst", false);
	private final BoolSetting bounce = bool("bounce", "Beim Schlagen kurz ausschwingen", true);
	private final BoolSetting axes = bool("axes", "Auch mit Axt", false);
	private final BoolSetting swing = bool("swing", "Beim Schlagen weiter blocken", true);
	private float blocking;

	public OldHittingModule() {
		super("old_hitting", "Old Hitting", Category.COSMETICS, "Schwert blocken wie in der 1.8 in sieben Haltungen (Rechtsklick oder von selbst im Kampf, nur Optik).");
	}

	public void apply(PoseStack pose) {
		Minecraft client = Minecraft.getInstance();
		ItemStack held = client.player == null ? ItemStack.EMPTY : client.player.getMainHandItem();
		boolean wanted = isEnabled() && client.screen == null && (client.options.keyUse.isDown() || self.on() && Combat.target() != null) && (held.is(ItemTags.SWORDS) || axes.on() && held.is(ItemTags.AXES))
				&& (swing.on() || !client.player.swinging);
		blocking += ((wanted ? 1 : 0) - blocking) * (1 - (float) Math.exp(-AnimationManager.delta() * speed.asFloat()));
		if (blocking < 0.01F) {
			return;
		}
		float b = blocking * strength.asFloat() / 100;
		if (bounce.on()) {
			float swinging = client.player.getAttackAnim(client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
			b *= 1 - 0.55F * Mth.sin(Mth.sqrt(swinging) * Mth.PI);
		}
		pose.translate(0.56F, -0.52F, -0.72F);
		switch (style.index()) {
			case 1 -> {
				pose.translate(-0.30F * b, 0.14F * b, 0.02F * b);
				pose.mulPose(Axis.YP.rotationDegrees(12 * b));
				pose.mulPose(Axis.ZP.rotationDegrees(78 * b));
				pose.mulPose(Axis.XP.rotationDegrees(-20 * b));
			}
			case 2 -> {
				pose.translate(-0.10F * b, 0.34F * b, 0.06F * b);
				pose.mulPose(Axis.YP.rotationDegrees(30 * b));
				pose.mulPose(Axis.ZP.rotationDegrees(28 * b));
				pose.mulPose(Axis.XP.rotationDegrees(-58 * b));
			}
			case 3 -> {
				pose.translate(-0.18F * b, 0.18F * b, 0);
				pose.mulPose(Axis.YP.rotationDegrees(62 * b));
				pose.mulPose(Axis.ZP.rotationDegrees(40 * b));
				pose.mulPose(Axis.XP.rotationDegrees(-72 * b));
			}
			case 4 -> {
				pose.translate(-0.42F * b, 0.20F * b, 0.02F * b);
				pose.mulPose(Axis.YP.rotationDegrees(82 * b));
				pose.mulPose(Axis.ZP.rotationDegrees(8 * b));
				pose.mulPose(Axis.XP.rotationDegrees(-14 * b));
			}
			case 5 -> {
				pose.translate(-0.24F * b, 0.24F * b, 0);
				pose.mulPose(Axis.YP.rotationDegrees(20 * b));
				pose.mulPose(Axis.XP.rotationDegrees(-30 * b));
				pose.translate(0, 0.12F * b, 0);
				pose.mulPose(Axis.ZP.rotationDegrees(AnimationManager.time() * 900 % 360 * b));
				pose.translate(0, -0.12F * b, 0);
			}
			case 6 -> {
				pose.translate(-0.10F * b, 0.02F * b, 0.02F * b);
				pose.mulPose(Axis.YP.rotationDegrees(14 * b));
				pose.mulPose(Axis.ZP.rotationDegrees(64 * b));
				pose.mulPose(Axis.XP.rotationDegrees(-10 * b));
			}
			default -> {
				pose.translate(-0.16F * b, 0.16F * b, 0.04F * b);
				pose.mulPose(Axis.YP.rotationDegrees(24 * b));
				pose.mulPose(Axis.ZP.rotationDegrees(46 * b));
				pose.mulPose(Axis.XP.rotationDegrees(-34 * b));
			}
		}
		pose.translate(-0.56F, 0.52F, 0.72F);
	}
}
