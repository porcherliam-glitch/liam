package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/** Name and health of whoever you are fighting. */
public final class TargetHudModule extends HudModule {
	private static final float WIDTH = 190;

	private final NumberSetting keep = number("keep", "Anzeigen für (Sek.)", 3, 0.5, 15, 0.5);
	private final BoolSetting distance = bool("distance", "Entfernung zeigen", true);
	private final BoolSetting armor = bool("armor", "Rüstung und Waffe zeigen", true);
	private final BoolSetting odds = bool("odds", "Zeigen, wer gerade vorne liegt", false);
	private final ModeSetting barColor = mode("bar_color", "Farbe des Balkens", "Thema", "Nach Leben");
	private LivingEntity target;
	private int ticksLeft;
	private LivingEntity shown;
	private final Anim bar = new Anim(1);
	private final Anim lostHealth = new Anim(1);

	public TargetHudModule() {
		super("target_hud", "TargetHUD", "Name und Leben deines Gegners.", 0.66, 0.62, true);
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

	@Override
	public float width(Minecraft client, boolean preview) {
		return target != null || preview ? WIDTH : 0;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return armor.on() && !gear(preview).isEmpty() ? 74 : 50;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		String name = target != null ? target.getName().getString() : "Gegner";
		float health = target != null ? target.getHealth() : 14;
		float max = Math.max(1, target != null ? target.getMaxHealth() : 20);
		float share = Math.min(1, health / max);
		if (target != shown) {
			shown = target;
			bar.set(share);
			lostHealth.set(share);
		}
		plate(canvas, 0, 0, width, height, 11);
		canvas.rect(9, 9, 32, 32, 9, Colors.fade(ThemeManager.accent(0), 0.2F));
		canvas.icon(target == null || target instanceof Player ? Icon.PLAYER : Icon.COMBAT, 25, 25, 18, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F));
		String hearts = Math.round(health) + " / " + Math.round(max);
		float heartsWidth = UiFont.SEMIBOLD.width(hearts, 10);
		canvas.textRight(UiFont.SEMIBOLD, 10, hearts, width - 11, 17, ThemeManager.MUTED);
		canvas.textCentered(UiFont.SEMIBOLD, 12.5F, UiFont.SEMIBOLD.fit(name, 12.5F, width - 71 - heartsWidth), 50, 17, ThemeManager.TEXT);
		String info = target != null && distance.on() && client.player != null ? String.format(Locale.GERMANY, "%.1f m", target.distanceTo(client.player)) : "";
		if (target != null && odds.on() && client.player != null) {
			float own = client.player.getHealth() + client.player.getAbsorptionAmount();
			info += (info.isEmpty() ? "" : "   ") + (own > health + 1 ? "Du liegst vorne" : own < health - 1 ? "Gegner liegt vorne" : "Gleichstand");
		}
		if (!info.isEmpty()) {
			canvas.textCentered(UiFont.MEDIUM, 9, info, 50, 42, ThemeManager.FAINT);
		}
		float space = width - 61;
		// The pale part shows what the last hits took away.
		float now = bar.to(share, Anim.NORMAL);
		float before = Math.max(now, lostHealth.to(share, 3.5F));
		canvas.rect(50, 27, space, 6, 3, 0x26FFFFFF);
		canvas.rect(50, 27, space * before, 6, 3, Colors.fade(ThemeManager.ERROR, 0.65F));
		if (barColor.index() == 1) {
			int life = now > 0.5F ? Colors.mix(ThemeManager.WARNING, ThemeManager.SUCCESS, now * 2 - 1) : Colors.mix(ThemeManager.ERROR, ThemeManager.WARNING, now * 2);
			canvas.rect(50, 27, space * now, 6, 3, life);
		} else {
			canvas.gradientX(50, 27, space * now, 6, 3, ThemeManager.accent(0), ThemeManager.accent(0.8F));
		}
		if (armor.on()) {
			List<ItemStack> gear = gear(preview);
			for (int i = 0; i < gear.size(); i++) {
				canvas.item(gear.get(i), 10 + i * 24, 50, 18, false);
			}
		}
	}

	private List<ItemStack> gear(boolean preview) {
		List<ItemStack> gear = new ArrayList<>();
		if (target != null) {
			for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				if (!target.getItemBySlot(slot).isEmpty()) {
					gear.add(target.getItemBySlot(slot));
				}
			}
		} else if (preview) {
			gear.add(new ItemStack(Items.DIAMOND_SWORD));
			gear.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
		}
		return gear;
	}
}
