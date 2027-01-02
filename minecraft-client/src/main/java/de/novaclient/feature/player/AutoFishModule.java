package de.novaclient.feature.player;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.mixin.FishingHookAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class AutoFishModule extends Module implements WorldEffect {
	private final NumberSetting pause = number("pause", "Pause bis zum Auswerfen (Ticks)", 15, 5, 60, 5);
	private final NumberSetting reaction = number("reaction", "Reaktion nach dem Biss (Ticks)", 3, 1, 15, 1);
	private final BoolSetting select = bool("select", "Angel von selbst in die Hand nehmen", false);
	private final BoolSetting careful = bool("careful", "Aufhören, bevor die Angel kaputtgeht", true);
	private final BoolSetting hit = bool("hit", "Gefangenes zählen und melden", false);
	private final BoolSetting stuck = bool("stuck", "Neu auswerfen, wenn der Haken nicht im Wasser liegt", true);
	private final BoolSetting show = bool("show", "Haken und Biss zeigen", true);
	private final ThemedColor color = themedColor();
	private int dry;
	private int caught;
	private int wait;
	private int bite;

	public AutoFishModule() {
		super("auto_fish", "Auto Fish", Category.PLAYER, "Zieht Fische heraus, wirft die Angel neu aus, auch wenn der Haken an Land liegt, und zeigt jeden Biss.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		ItemStack rod = client.player.getMainHandItem();
		if (!rod.is(Items.FISHING_ROD)) {
			int slot = select.on() ? Hotbar.find(client, this::isGood) : -1;
			if (slot >= 0) {
				Hotbar.select(client, slot);
			}
			return;
		}
		if (!isGood(rod)) {
			int slot = Hotbar.find(client, this::isGood);
			if (slot >= 0) {
				Hotbar.select(client, slot);
			} else {
				Toasts.error(name(), "Die Angel ist fast kaputt");
				setEnabled(false);
			}
			return;
		}
		FishingHook hook = client.player.fishing;
		if (hook == null) {
			bite = 0;
			dry = 0;
			if (--wait == 0) {
				use(client);
			} else if (wait < -60) {
				wait = pause.asInt();
			}
			return;
		}
		dry = hook.isInWater() ? 0 : dry + 1;
		if (stuck.on() && dry > 60) {
			dry = 0;
			use(client);
			wait = pause.asInt();
			return;
		}
		if (((FishingHookAccessor) hook).nova$biting() && ++bite == reaction.asInt()) {
			use(client);
			caught++;
			if (hit.on()) {
				Toasts.success(name(), caught + " gefangen");
			}
			wait = pause.asInt();
		}
	}

	private boolean isGood(ItemStack stack) {
		return stack.is(Items.FISHING_ROD) && (!careful.on() || stack.getMaxDamage() - stack.getDamageValue() > 3);
	}

	private static void use(Minecraft client) {
		client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
		client.player.swing(InteractionHand.MAIN_HAND);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		FishingHook hook = client.player.fishing;
		if (!show.on() || hook == null) {
			return;
		}
		Vec3 at = hook.getPosition(partialTick);
		float time = AnimationManager.time();
		boolean biting = ((FishingHookAccessor) hook).nova$biting();
		int tint = biting ? ThemeManager.SUCCESS : color.argb();
		for (int i = 0; i < 2; i++) {
			float wave = (time * (biting ? 1.6F : 0.5F) + i * 0.5F) % 1;
			canvas.ground(Shape.RING, at.x, at.y + 0.05, at.z, biting ? 1.6F : 1.0F, 0, Colors.fade(tint, 1 - wave), 1, 0.1F + 0.8F * wave, 0.04F, 0);
		}
		canvas.throughWalls(true);
		canvas.label(at.add(0, 0.55, 0), biting ? "Biss!" : "Angel", caught + " gefangen", tint);
	}
}
