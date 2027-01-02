package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Armor and held items with their remaining durability. */
public final class ArmorModule extends HudModule {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
	};

	private final ModeSetting direction = mode("direction", "Anordnung", "Untereinander", "Nebeneinander");
	private final ModeSetting form = mode("form", "Form", "Mit Balken", "Mit Ring", "Nur Zahl");
	private final BoolSetting percent = bool("percent", "Haltbarkeit in Prozent", false);
	private final BoolSetting hand = bool("hand", "Auch das Item in der Hand", true);
	private final BoolSetting offhand = bool("offhand", "Auch die zweite Hand", false);
	private final BoolSetting number = bool("number", "Zahl zeigen", true);
	private final NumberSetting warn = number("warn", "Warnen unter (%)", 10, 0, 50, 5);
	private final BoolSetting sound = bool("sound", "Mit Ton warnen", true);
	private final Set<EquipmentSlot> warned = EnumSet.noneOf(EquipmentSlot.class);
	private final Map<Integer, Anim> shares = new HashMap<>();

	public ArmorModule() {
		super("armor", "Rüstung", "Rüstung und Haltbarkeit, mit Ringen oder Balken.", 0.992, 0.8, true);
		number.showIf(() -> form.index() != 2);
	}

	@Override
	public void onTick(Minecraft client) {
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = client.player.getItemBySlot(slot);
			boolean weak = slot.isArmor() && stack.isDamageableItem() && (1 - stack.getDamageValue() / (double) stack.getMaxDamage()) * 100 < warn.get();
			if (weak && warned.add(slot)) {
				Toasts.error(name(), stack.getHoverName().getString() + " geht gleich kaputt");
				if (sound.on()) {
					SoundFx.play("hit.glass", 0.7F, 0.8F);
				}
			} else if (!weak) {
				warned.remove(slot);
			}
		}
	}

	private boolean vertical() {
		return direction.index() == 0;
	}

	private float cellWidth() {
		return form.index() == 1 ? number.on() ? 70 : 34 : 72;
	}

	private float cellHeight() {
		return form.index() == 1 ? 32 : 27;
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		int count = items(client, preview).size();
		return count == 0 ? 0 : (vertical() ? 1 : count) * cellWidth() + 6;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return (vertical() ? items(client, preview).size() : 1) * cellHeight() + 6;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 11);
		List<ItemStack> items = items(client, preview);
		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);
			float left = 3 + (vertical() ? 0 : i * cellWidth());
			float middle = 3 + (vertical() ? i * cellHeight() : 0) + cellHeight() / 2;
			boolean ring = form.index() == 1;
			if (!ring) {
				canvas.rect(left + 3, middle - 11, 22, 22, 7, 0x12FFFFFF);
			}
			if (stack.isDamageableItem()) {
				int rest = stack.getMaxDamage() - stack.getDamageValue();
				float share = shares.computeIfAbsent(i, key -> new Anim(1)).glide((float) rest / stack.getMaxDamage(), Anim.NORMAL);
				int color = health(share);
				// What is nearly broken beats like a heart.
				float alarm = share * 100 < warn.asFloat() && AnimationManager.enabled() ? 0.5F + 0.5F * Mth.sin(AnimationManager.time() * 8) : 0;
				String text = percent.on() ? Math.round(share * 100) + " %" : String.valueOf(rest);
				if (ring) {
					canvas.arc(left + 16, middle, 13.5F, 2.4F, 0, 1, 0x22FFFFFF, 0x22FFFFFF);
					canvas.shadow(left + 6, middle - 10, 20, 20, 10, 8, Colors.fade(color, 0.16F + 0.5F * alarm));
					canvas.arc(left + 16, middle, 13.5F, 2.4F, 0, share, color, Colors.mix(color, 0xFFFFFFFF, 0.25F));
					if (number.on()) {
						canvas.textCentered(UiFont.SEMIBOLD, 11.5F, text, left + 35, middle, Colors.mix(ThemeManager.TEXT, ThemeManager.ERROR, alarm));
					}
				} else {
					boolean bar = form.index() == 0;
					if (number.on() || !bar) {
						canvas.textCentered(UiFont.SEMIBOLD, 11.5F, text, left + 31, bar ? middle - 3 : middle, Colors.mix(bar ? ThemeManager.TEXT : Colors.mix(color, 0xFFFFFFFF, 0.3F), ThemeManager.ERROR, alarm));
					}
					if (bar) {
						float line = number.on() ? middle + 6 : middle - 1.5F;
						canvas.rect(left + 31, line, 34, 3, 1.5F, 0x28FFFFFF);
						canvas.shadow(left + 31, line, 34 * share, 3, 1.5F, 4, Colors.fade(color, 0.4F + 0.5F * alarm));
						canvas.gradientX(left + 31, line, Math.max(3, 34 * share), 3, 1.5F, Colors.mix(color, 0xFF000000, 0.15F), Colors.mix(color, 0xFFFFFFFF, 0.2F));
					}
				}
			} else if (stack.getCount() > 1) {
				canvas.textCentered(UiFont.SEMIBOLD, 11.5F, "× " + stack.getCount(), left + (ring ? 35 : 31), middle, ThemeManager.TEXT);
			}
		}
		// All items after all texts, so the drawing is split only once.
		for (int i = 0; i < items.size(); i++) {
			float left = 3 + (vertical() ? 0 : i * cellWidth());
			float middle = 3 + (vertical() ? i * cellHeight() : 0) + cellHeight() / 2;
			float size = form.index() == 1 ? 16 : 18;
			canvas.item(items.get(i), left + (form.index() == 1 ? 16 : 14) - size / 2, middle - size / 2, size, false);
		}
	}

	private List<ItemStack> items(Minecraft client, boolean preview) {
		List<ItemStack> result = new ArrayList<>(SLOTS.length);
		if (client.player != null) {
			for (EquipmentSlot slot : SLOTS) {
				ItemStack stack = client.player.getItemBySlot(slot);
				if (!stack.isEmpty() && (slot != EquipmentSlot.MAINHAND || hand.on()) && (slot != EquipmentSlot.OFFHAND || offhand.on())) {
					result.add(stack);
				}
			}
		}
		if (result.isEmpty() && preview) {
			result.add(new ItemStack(Items.IRON_HELMET));
			result.add(new ItemStack(Items.IRON_CHESTPLATE));
			result.add(new ItemStack(Items.IRON_LEGGINGS));
			result.add(new ItemStack(Items.IRON_BOOTS));
		}
		return result;
	}
}
