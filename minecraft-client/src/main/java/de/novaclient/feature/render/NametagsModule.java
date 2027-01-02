package de.novaclient.feature.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.ScreenPoint;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

/** Clean name plates with head, health and equipment instead of the ones of the game. */
public final class NametagsModule extends Module implements ScreenOverlay {
	private record Tag(LivingEntity entity, float x, float y, float away) {
	}

	private final ModeSetting form = mode("form", "Form", "Glas", "Schlicht", "Nur Schrift");
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting mobs = bool("mobs", "Mobs", false);
	private final BoolSetting head = bool("head", "Kopf des Spielers", true);
	private final BoolSetting health = bool("health", "Leben anzeigen", true);
	private final BoolSetting bar = bool("bar", "Balken für das Leben", true);
	private final BoolSetting gear = bool("gear", "Rüstung und Items darüber", true);
	private final BoolSetting enchants = bool("enchants", "Wichtige Verzauberungen dazu", false);
	private final BoolSetting distance = bool("distance", "Entfernung anzeigen", true);
	private final BoolSetting ping = bool("ping", "Ping von Spielern zeigen", false);
	private final BoolSetting walls = bool("walls", "Durch Wände", true);
	private final BoolSetting invisible = bool("invisible", "Auch Unsichtbare", false);
	private final NumberSetting opacity = number("opacity", "Hintergrund (%)", 78, 0, 100, 2);
	private final NumberSetting size = number("size", "Größe (%)", 100, 60, 200, 10);
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 64, 16, 128, 8);
	private final Map<Integer, Boolean> visible = new HashMap<>();
	private final Map<Integer, Anim> shares = new HashMap<>();

	public NametagsModule() {
		super("nametags", "Nametags", Category.RENDER, "Schöne Namensschilder mit Kopf, Leben, Rüstung und Entfernung, immer gestochen scharf.");
		opacity.showIf(() -> form.index() != 2);
		enchants.showIf(gear::on);
	}

	/** True if this module draws the name, so the game must not. */
	public boolean replaces(Entity entity) {
		if (!isEnabled() || !(entity instanceof LivingEntity living) || entity instanceof ArmorStand || !living.isAlive() || living.isInvisible() && !invisible.on()) {
			return false;
		}
		return entity instanceof Player ? players.on() : mobs.on();
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.player.tickCount % 3 != 0 || walls.on()) {
			return;
		}
		visible.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (replaces(entity)) {
				visible.put(entity.getId(), client.player.hasLineOfSight(entity));
			}
		}
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		List<Tag> tags = new ArrayList<>();
		float units = client.getWindow().getWidth() / width;
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!replaces(entity) || entity == client.getCameraEntity() && client.options.getCameraType().isFirstPerson() || !walls.on() && !visible.getOrDefault(entity.getId(), true)) {
				continue;
			}
			Vec3 place = entity.getPosition(partialTick).add(0, entity.getBbHeight() + 0.32, 0);
			double away = place.distanceTo(camera);
			float[] at = away > range.get() ? null : ScreenPoint.of(place);
			if (at != null && at[0] > -200 && at[0] < width * units + 200 && at[1] > -100 && at[1] < height * units + 100) {
				tags.add(new Tag((LivingEntity) entity, at[0] / units, at[1] / units, (float) away));
			}
		}
		// The nearest on top
		tags.sort(Comparator.comparingDouble((Tag tag) -> tag.away).reversed());
		for (Tag tag : tags) {
			draw(canvas, client, tag);
		}
		if (shares.size() > 200) {
			shares.clear();
		}
	}

	private static int latency(Minecraft client, LivingEntity entity) {
		PlayerInfo info = entity instanceof Player player ? client.player.connection.getPlayerInfo(player.getUUID()) : null;
		return info == null ? -1 : info.getLatency();
	}

	private void draw(Canvas canvas, Minecraft client, Tag tag) {
		LivingEntity entity = tag.entity;
		// Names get smaller with the distance, but never unreadable.
		float scale = size.asFloat() / 100 * Mth.clamp(1.18F - tag.away / 70, 0.62F, 1.08F);
		float fade = Mth.clamp((range.asFloat() - tag.away) / 6, 0, 1);
		boolean friend = entity instanceof Player player && Targets.isFriend(player);
		float life = Mth.clamp(entity.getHealth() / Math.max(1, entity.getMaxHealth()), 0, 1);
		float share = shares.computeIfAbsent(entity.getId(), key -> new Anim(life)).glide(life, Anim.NORMAL);
		int color = share > 0.5F ? Colors.mix(ThemeManager.WARNING, ThemeManager.SUCCESS, share * 2 - 1) : Colors.mix(ThemeManager.ERROR, ThemeManager.WARNING, share * 2);
		String name = entity.getDisplayName().getString();
		String points = health.on() ? String.format(Locale.GERMANY, "%.1f", entity.getHealth() + entity.getAbsorptionAmount()).replace(",0", "") : "";
		String far = distance.on() && entity != client.player ? Math.round(tag.away) + " m" : "";
		int delay = ping.on() ? latency(client, entity) : -1;
		boolean face = head.on() && entity instanceof AbstractClientPlayer;
		boolean plain = form.index() == 2;

		float wide = UiFont.SEMIBOLD.width(name, 12) + (face ? 21 : 0) + (friend ? 14 : 0);
		wide += points.isEmpty() ? 0 : UiFont.SEMIBOLD.width(points, 11.5F) + 19;
		wide += far.isEmpty() ? 0 : UiFont.MEDIUM.width(far, 10) + 7;
		wide += delay < 0 ? 0 : 17;
		float boxWidth = wide + 18;
		float boxHeight = 24;
		canvas.save();
		canvas.opacity(fade);
		canvas.translate(tag.x, tag.y);
		canvas.scale(scale, 0, 0);
		float left = -boxWidth / 2;
		float top = -boxHeight - 2;
		int edge = friend ? ThemeManager.SUCCESS : ThemeManager.accent(0);
		if (!plain) {
			float strength = opacity.asFloat() / 100;
			canvas.shadow(left + 2, top + 3, boxWidth - 4, boxHeight - 2, 8, 9, Colors.fade(0xFF000000, 0.5F * strength));
			canvas.rect(left, top, boxWidth, boxHeight, 8, Colors.fade(ThemeManager.background(), strength));
			if (form.index() == 0) {
				canvas.gradientY(left, top, boxWidth, boxHeight / 2, 8, Colors.fade(0xFFFFFFFF, 0.12F * strength), 0x00FFFFFF);
				canvas.spot(left, top, boxWidth, boxHeight, 8, 0, left, top, 60, Colors.fade(edge, 0.34F * strength));
				canvas.outlineGradient(left, top, boxWidth, boxHeight, 8, canvas.hairline(), Colors.fade(edge, 0.85F), 0x28FFFFFF);
			}
		}
		float x = left + 9;
		float middle = top + boxHeight / 2 - (bar.on() && !plain ? 1 : 0);
		if (face) {
			x += 21;
		}
		if (friend) {
			canvas.icon(Icon.STAR_FILLED, x + 5, middle, 11, ThemeManager.SUCCESS);
			x += 14;
		}
		x += write(canvas, UiFont.SEMIBOLD, 12, name, x, middle, friend ? Colors.mix(ThemeManager.SUCCESS, 0xFFFFFFFF, 0.45F) : 0xFFFFFFFF, plain);
		if (!points.isEmpty()) {
			canvas.icon(Icon.HEART_FULL, x + 12, middle, 11, color);
			x += 19 + write(canvas, UiFont.SEMIBOLD, 11.5F, points, x + 19, middle, Colors.mix(color, 0xFFFFFFFF, 0.25F), plain);
		}
		if (!far.isEmpty()) {
			x += 7 + write(canvas, UiFont.MEDIUM, 10, far, x + 7, middle, 0xFFA9ACBF, plain);
		}
		if (delay >= 0) {
			// Four bars like those of a phone
			int good = delay < 80 ? 4 : delay < 150 ? 3 : delay < 250 ? 2 : 1;
			int paint = good > 2 ? ThemeManager.SUCCESS : good == 2 ? ThemeManager.WARNING : ThemeManager.ERROR;
			for (int i = 0; i < 4; i++) {
				float high = 3 + i * 2;
				canvas.rect(x + 6 + i * 2.8F, middle + 4.5F - high, 2, high, 0.6F, i < good ? paint : 0x40FFFFFF);
			}
		}
		if (bar.on()) {
			float line = plain ? top + boxHeight - 1 : top + boxHeight - 3.4F;
			canvas.rect(left + 7, line, boxWidth - 14, 2, 1, 0x38FFFFFF);
			if (share > 0) {
				canvas.gradientX(left + 7, line, Math.max(2, (boxWidth - 14) * share), 2, 1, Colors.mix(color, 0xFF000000, 0.12F), Colors.mix(color, 0xFFFFFFFF, 0.25F));
			}
			float gold = Math.min(1, entity.getAbsorptionAmount() / Math.max(1, entity.getMaxHealth()));
			if (gold > 0) {
				canvas.rect(left + 7, line, Math.max(2, (boxWidth - 14) * gold), 2, 1, 0xC0FFD94A);
			}
		}
		if (entity.hurtTime > 0 && !plain) {
			canvas.rect(left, top, boxWidth, boxHeight, 8, Colors.fade(ThemeManager.ERROR, 0.30F * entity.hurtTime / 10F));
		}
		List<ItemStack> items = gear.on() && tag.away < 40 ? items(entity) : List.of();
		for (int i = 0; i < items.size(); i++) {
			float itemX = -items.size() * 10 + i * 20 + 1;
			ItemStack stack = items.get(i);
			if (!plain) {
				canvas.rect(itemX, top - 22, 18, 20, 5, Colors.fade(ThemeManager.background(), 0.62F * opacity.asFloat() / 100));
			}
			if (stack.isDamageableItem()) {
				float rest = 1 - (float) stack.getDamageValue() / stack.getMaxDamage();
				canvas.rect(itemX + 2, top - 4.2F, 14 * rest, 1.4F, 0.7F, Colors.mix(ThemeManager.ERROR, ThemeManager.SUCCESS, rest));
			}
		}
		// Heads and items at the end, so that the drawing is split only once.
		if (face) {
			canvas.face(((AbstractClientPlayer) entity).getSkin(), left + 8, middle - 7.5F, 15);
		}
		for (int i = 0; i < items.size(); i++) {
			canvas.item(items.get(i), -items.size() * 10 + i * 20 + 2, top - 21, 16, false);
		}
		if (enchants.on()) {
			for (int i = 0; i < items.size(); i++) {
				String text = best(items.get(i));
				if (!text.isEmpty()) {
					write(canvas, UiFont.SEMIBOLD, 7.5F, text, -items.size() * 10 + i * 20 + 10 - UiFont.SEMIBOLD.width(text, 7.5F) / 2, top - 27, 0xFFE3D5FF, true);
				}
			}
		}
		canvas.restore();
	}

	private static float write(Canvas canvas, UiFont font, float size, String text, float x, float middle, int color, boolean shadow) {
		if (shadow) {
			canvas.textCentered(font, size, text, x + 0.8F, middle + 0.9F, 0xC0000000);
		}
		return canvas.textCentered(font, size, text, x, middle, color);
	}

	/** The enchantment that matters most in a fight, in short. */
	private static String best(ItemStack stack) {
		String found = "";
		for (var entry : stack.getEnchantments().entrySet()) {
			int level = entry.getIntValue();
			if (entry.getKey().is(Enchantments.SHARPNESS)) {
				return "Sch " + level;
			}
			if (entry.getKey().is(Enchantments.PROTECTION)) {
				return "P " + level;
			}
			if (entry.getKey().is(Enchantments.BLAST_PROTECTION)) {
				return "Ex " + level;
			}
			if (entry.getKey().is(Enchantments.POWER) || entry.getKey().is(Enchantments.DENSITY)) {
				found = "St " + level;
			}
		}
		return found;
	}

	private static List<ItemStack> items(LivingEntity entity) {
		List<ItemStack> items = new ArrayList<>();
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
			if (!entity.getItemBySlot(slot).isEmpty()) {
				items.add(entity.getItemBySlot(slot));
			}
		}
		return items;
	}
}
