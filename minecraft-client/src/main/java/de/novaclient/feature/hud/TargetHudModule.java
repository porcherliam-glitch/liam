package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Name and health of whoever you are fighting. */
public final class TargetHudModule extends HudModule {
	private final ModeSetting form = mode("form", "Form", "Karte", "Ring", "Schmal");
	private final NumberSetting keep = number("keep", "Anzeigen für (Sek.)", 3, 0.5, 15, 0.5);
	private final BoolSetting distance = bool("distance", "Entfernung zeigen", true);
	private final BoolSetting armor = bool("armor", "Rüstung und Waffe zeigen", true);
	private final BoolSetting odds = bool("odds", "Balken: wer gerade vorne liegt", true);
	private final ModeSetting barColor = mode("bar_color", "Farbe des Balkens", "Thema", "Nach Leben");
	private final BoolSetting shake = bool("shake", "Zucken, wenn du triffst", true);
	private final BoolSetting follow = bool("follow", "Neben dem Gegner schweben", false);

	private LivingEntity target;
	/** Stays while the display fades out. */
	private LivingEntity drawn;
	private int ticksLeft;
	private float healthBefore;
	private final Anim visible = new Anim(0);
	private final Anim bar = new Anim(1);
	private final Anim lostHealth = new Anim(1);
	private final Anim flash = new Anim(0);
	private final Anim lead = new Anim(0.5F);
	private long faded = -1;

	public TargetHudModule() {
		super("target_hud", "TargetHUD", "Kopf, Name, Leben und Ausrüstung deines Gegners.", 0.66, 0.62, true);
		odds.showIf(() -> form.index() == 0);
		armor.showIf(() -> form.index() == 0);
	}

	/** Called for every attack and by the combat modules. */
	public void setTarget(Entity entity) {
		if (entity instanceof LivingEntity living) {
			target = living;
			ticksLeft = Math.round(keep.asFloat() * 20);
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

	/** Once per picture. */
	private float appear(boolean preview) {
		if (faded != AnimationManager.frame()) {
			faded = AnimationManager.frame();
			visible.to(target != null || preview, Anim.NORMAL);
			if (target != null && target != drawn) {
				drawn = target;
				healthBefore = target.getHealth();
				bar.set(share());
				lostHealth.set(share());
			}
			if (target == null && visible.get() <= 0.01F) {
				drawn = null;
			}
		}
		return Anim.easeOut(visible.get());
	}

	private float share() {
		return drawn == null ? 0.7F : Mth.clamp(drawn.getHealth() / Math.max(1, drawn.getMaxHealth()), 0, 1);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		if (appear(preview) <= 0.01F) {
			return 0;
		}
		return form.index() == 1 ? 172 : form.index() == 2 ? 190 : 208;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return form.index() == 1 ? 62 : form.index() == 2 ? 30 : 58 + (odds.on() ? 12 : 0) + (armor.on() && !gear(preview).isEmpty() ? 25 : 0);
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		float appear = appear(preview);
		float health = drawn != null ? drawn.getHealth() : 14;
		float extra = drawn != null ? drawn.getAbsorptionAmount() : 4;
		float max = Math.max(1, drawn != null ? drawn.getMaxHealth() : 20);
		if (health < healthBefore - 0.01F) {
			flash.set(1);
		}
		healthBefore = health;
		float hit = flash.to(0, 7);
		float now = bar.to(share(), Anim.NORMAL);
		// The pale part shows what the last hits took away.
		float before = Math.max(now, lostHealth.to(share(), 3.5F));
		canvas.save();
		canvas.opacity(appear);
		canvas.scale(0.92F + 0.08F * appear, width / 2, height / 2);
		if (follow.on() && drawn != null && !preview) {
			moveBeside(canvas, client, width, height);
		}
		if (shake.on() && hit > 0) {
			canvas.translate(Mth.sin(hit * 22) * 3 * hit, 0);
		}
		switch (form.index()) {
			case 1 -> ring(canvas, client, width, height, now, before, health, extra, max, hit);
			case 2 -> slim(canvas, client, width, height, now, before, health, extra, hit);
			default -> card(canvas, client, width, height, now, before, health, extra, max, hit, preview);
		}
		canvas.restore();
	}

	/** Floats to the right of the opponent instead of staying at its place. */
	private void moveBeside(Canvas canvas, Minecraft client, float width, float height) {
		float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 place = client.gameRenderer.projectPointToScreen(drawn.getPosition(partialTick).add(0, drawn.getBbHeight() * 0.7, 0));
		if (place.z > 1 || Math.abs(place.x) > 1 || Math.abs(place.y) > 1) {
			return;
		}
		float unit = pixelsPerUnit();
		float screenWidth = client.getWindow().getWidth();
		float screenHeight = client.getWindow().getHeight();
		float wantedX = (float) Mth.clamp((place.x * 0.5 + 0.5) * screenWidth + 40 * unit, 0, screenWidth - width * unit);
		float wantedY = (float) Mth.clamp((0.5 - place.y * 0.5) * screenHeight - height * unit / 2, 0, screenHeight - height * unit);
		canvas.translate((wantedX - x(screenWidth, width * unit)) / unit, (wantedY - y(screenHeight, height * unit)) / unit);
	}

	private String title() {
		return drawn != null ? drawn.getName().getString() : "Gegner";
	}

	private int color(float now, float offset) {
		return barColor.index() == 1 ? Colors.mix(health(now), offset > 0 ? 0xFFFFFFFF : 0xFF000000, offset > 0 ? 0.15F : 0.12F) : ThemeManager.accent(offset);
	}

	private static String number(float value) {
		return String.format(Locale.GERMANY, "%.1f", value).replace(",0", "");
	}

	/** The head of a player, or the spawn egg of a creature. */
	private void picture(Canvas canvas, float x, float y, float size, float hit) {
		canvas.rect(x, y, size, size, size * 0.26F, Colors.fade(ThemeManager.accent(0), 0.24F));
		canvas.outlineGradient(x, y, size, size, size * 0.26F, 1, Colors.mix(ThemeManager.accent(0), ThemeManager.ERROR, hit), Colors.mix(ThemeManager.accent(1), ThemeManager.ERROR, hit));
		if (drawn instanceof AbstractClientPlayer player) {
			canvas.face(player.getSkin(), x + size * 0.13F, y + size * 0.13F, size * 0.74F);
		} else if (drawn != null && SpawnEggItem.byId(drawn.getType()) != null) {
			canvas.item(new ItemStack(SpawnEggItem.byId(drawn.getType())), x + size * 0.15F, y + size * 0.15F, size * 0.7F, false);
		} else {
			canvas.icon(drawn == null ? "user-round" : "swords", x + size / 2, y + size / 2, size * 0.56F, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.4F));
		}
		if (hit > 0) {
			canvas.rect(x, y, size, size, size * 0.26F, Colors.fade(ThemeManager.ERROR, 0.45F * hit));
		}
	}

	private void bar(Canvas canvas, float x, float y, float width, float height, float now, float before, float extraShare) {
		float round = height / 2;
		canvas.rect(x, y, width, height, round, 0x30FFFFFF);
		if (before > now) {
			canvas.rect(x, y, Math.max(height, width * before), height, round, Colors.fade(0xFFFFFFFF, 0.75F));
		}
		if (now > 0) {
			float wide = Math.max(height, width * now);
			canvas.shadow(x, y, wide, height, round, 7, Colors.fade(color(now, 0), 0.5F));
			canvas.gradientX(x, y, wide, height, round, color(now, 0), color(now, 1));
			canvas.rect(x + 2, y + 1, Math.max(1, wide - 4), Math.max(1, height * 0.25F), 0.5F, 0x48FFFFFF);
		}
		if (extraShare > 0) {
			canvas.gradientX(x, y + height + 1.5F, Math.max(2, width * Math.min(1, extraShare)), 2, 1, 0xFFFFE98A, 0xFFE89F1E);
		}
	}

	private void card(Canvas canvas, Minecraft client, float width, float height, float now, float before, float health, float extra, float max, float hit, boolean preview) {
		plate(canvas, 0, 0, width, height, 14);
		picture(canvas, 8, 8, 42, hit);
		String hearts = number(health + extra);
		float heartsWidth = UiFont.SEMIBOLD.width(hearts, 13);
		canvas.textRight(UiFont.SEMIBOLD, 13, hearts, width - 22, 17, Colors.mix(health(now), 0xFFFFFFFF, 0.25F));
		canvas.icon(Icon.HEART_FULL, width - 14, 17, 12, Colors.mix(0xFFFF5468, 0xFFFFFFFF, hit));
		canvas.textCentered(UiFont.SEMIBOLD, 13, UiFont.SEMIBOLD.fit(title(), 13, width - 92 - heartsWidth), 58, 17, ThemeManager.TEXT);
		bar(canvas, 58, 27, width - 68, 7, now, before, extra / max);
		String info = drawn != null && distance.on() && client.player != null ? String.format(Locale.GERMANY, "%.1f m", Targets.reachDistance(client.player, drawn)) : "3,2 m";
		canvas.textCentered(UiFont.MEDIUM, 9.5F, info, 58, 45, ThemeManager.MUTED);
		if (drawn != null && drawn.getArmorValue() > 0) {
			canvas.icon(Icon.SHIELD_FULL, width - 15, 45, 10, 0xFFA9B9D8);
			canvas.textRight(UiFont.SEMIBOLD, 9.5F, String.valueOf(drawn.getArmorValue()), width - 22, 45, 0xFFC3CEE6);
		}
		float y = 58;
		if (odds.on()) {
			float own = client.player == null ? 20 : (client.player.getHealth() + client.player.getAbsorptionAmount()) * (1 + client.player.getArmorValue() * 0.05F);
			float other = (health + extra) * (1 + (drawn == null ? 0 : drawn.getArmorValue()) * 0.05F);
			float share = lead.glide(own / Math.max(0.1F, own + other), Anim.SLOW);
			canvas.gradientX(8, y, (width - 16) * share - 1, 4, 2, ThemeManager.accent(0), ThemeManager.accent(1));
			canvas.rect(8 + (width - 16) * share + 1, y, (width - 16) * (1 - share) - 1, 4, 2, Colors.fade(ThemeManager.ERROR, 0.7F));
			canvas.circle(8 + (width - 16) * share, y + 2, 3.2F, 0xFFFFFFFF);
			y += 12;
		}
		if (armor.on()) {
			List<ItemStack> gear = gear(preview);
			for (int i = 0; i < gear.size(); i++) {
				ItemStack stack = gear.get(i);
				float x = 8 + i * 25;
				canvas.rect(x, y - 1, 22, 20, 6, 0x12FFFFFF);
				if (stack.isDamageableItem()) {
					float share = 1 - (float) stack.getDamageValue() / stack.getMaxDamage();
					canvas.rect(x + 3, y + 16.5F, 16 * share, 1.5F, 0.75F, health(share));
				}
			}
			for (int i = 0; i < gear.size(); i++) {
				canvas.item(gear.get(i), 8 + i * 25 + 3.5F, y, 15, false);
			}
		}
	}

	private void ring(Canvas canvas, Minecraft client, float width, float height, float now, float before, float health, float extra, float max, float hit) {
		plate(canvas, 0, 0, width, height, 31);
		canvas.arc(31, 31, 25, 4, 0, 1, 0x28FFFFFF, 0x28FFFFFF);
		if (before > now) {
			canvas.arc(31, 31, 25, 4, 0, before, 0xC0FFFFFF, 0xC0FFFFFF);
		}
		canvas.shadow(12, 12, 38, 38, 19, 12, Colors.fade(color(now, 0), 0.3F + 0.5F * hit));
		canvas.arc(31, 31, 25, 4, 0, now, color(now, 1), color(now, 0));
		if (extra > 0) {
			canvas.arc(31, 31, 29, 2, 0, Math.min(1, extra / max), 0xFFFFE98A, 0xFFE89F1E);
		}
		picture(canvas, 17, 17, 28, hit);
		canvas.textCentered(UiFont.SEMIBOLD, 13, UiFont.SEMIBOLD.fit(title(), 13, width - 78), 66, 22, ThemeManager.TEXT);
		canvas.icon(Icon.HEART_FULL, 71, 39, 12, 0xFFFF5468);
		float end = 79 + canvas.textCentered(UiFont.SEMIBOLD, 11.5F, number(health + extra), 79, 39.5F, Colors.mix(health(now), 0xFFFFFFFF, 0.3F));
		if (distance.on()) {
			canvas.textCentered(UiFont.MEDIUM, 10, drawn == null || client.player == null ? "3,2 m" : String.format(Locale.GERMANY, "%.1f m", Targets.reachDistance(client.player, drawn)), end + 9, 39.5F, ThemeManager.MUTED);
		}
	}

	private void slim(Canvas canvas, Minecraft client, float width, float height, float now, float before, float health, float extra, float hit) {
		plate(canvas, 0, 0, width, height, 10);
		picture(canvas, 4, 4, 22, hit);
		canvas.textCentered(UiFont.SEMIBOLD, 11.5F, UiFont.SEMIBOLD.fit(title(), 11.5F, width - 78), 32, 11, ThemeManager.TEXT);
		canvas.textRight(UiFont.SEMIBOLD, 11, number(health + extra), width - 9, 11, Colors.mix(health(now), 0xFFFFFFFF, 0.3F));
		bar(canvas, 32, 20, width - 41, 4.5F, now, before, 0);
	}

	private List<ItemStack> gear(boolean preview) {
		List<ItemStack> gear = new ArrayList<>();
		if (drawn != null) {
			for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				if (!drawn.getItemBySlot(slot).isEmpty()) {
					gear.add(drawn.getItemBySlot(slot));
				}
			}
		} else if (preview) {
			gear.add(new ItemStack(Items.DIAMOND_SWORD));
			gear.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
		}
		return gear;
	}
}
