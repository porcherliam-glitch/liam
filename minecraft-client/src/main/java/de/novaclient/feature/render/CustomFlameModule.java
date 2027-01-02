package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** The fire in front of your eyes and on burning creatures. The screen mixin asks this module. */
public final class CustomFlameModule extends Module {
	private final boolean none;
	private final ModeSetting kind;
	private final NumberSetting height;
	private final NumberSetting opacity;
	private final NumberSetting glow;
	private final BoolSetting body;
	private final BoolSetting others;

	/** @param none no flames at all */
	public CustomFlameModule(boolean none) {
		super(none ? "no_flame" : "custom_flame", none ? "No Flame" : "Custom Flame", Category.RENDER,
				none ? "Keine Flammen vor den Augen, wenn du brennst, auf Wunsch auch nicht an Figuren." : "Niedrigere, blaue oder durchsichtige Flammen, wenn du brennst, mit warmem Schein am Rand.");
		this.none = none;
		kind = none ? null : mode("kind", "Flammen", "Blaue Seelenflammen", "Normale Flammen");
		height = none ? null : number("height", "Höhe (%)", 60, 20, 100, 5);
		opacity = none ? null : number("opacity", "Deckkraft (%)", 70, 10, 100, 5);
		glow = none ? null : number("glow", "Schein am Bildrand (%)", 40, 0, 100, 5);
		body = none ? bool("body", "Auch an deiner Figur (Außenansicht)", false) : null;
		others = none ? bool("others", "Auch an anderen", false) : null;
	}

	public boolean isGone() {
		return none && isEnabled();
	}

	/** True if this creature must not burn visibly. */
	public boolean isGone(Entity entity) {
		return isGone() && (entity == Minecraft.getInstance().player ? body : others).on();
	}

	public TextureAtlasSprite sprite(TextureAtlasSprite original) {
		return isEnabled() && kind.index() == 0 ? Minecraft.getInstance().getAtlasManager()
				.get(new Material(original.atlasLocation(), Identifier.withDefaultNamespace("block/soul_fire_1"))) : original;
	}

	/** How far the flames sink. */
	public float sinks() {
		return isEnabled() ? 0.55F * (1 - height.asFloat() / 100) : 0;
	}

	public float opacity(float original) {
		return isEnabled() ? original * opacity.asFloat() / 100 : original;
	}

	/** Light from the lower edge while you burn. */
	public void drawGlow(Canvas canvas, Minecraft client, float width, float heightOfScreen) {
		if (none || !isEnabled() || glow.get() <= 0 || !client.player.isOnFire() || !client.options.getCameraType().isFirstPerson()) {
			return;
		}
		float flicker = 0.82F + 0.18F * Mth.sin(AnimationManager.time() * 13) * Mth.sin(AnimationManager.time() * 7.3F);
		int color = Colors.fade(kind.index() == 0 ? 0xFF38C8FF : 0xFFFF7A1F, glow.asFloat() / 100 * flicker);
		canvas.gradientY(0, heightOfScreen * 0.62F, width, heightOfScreen * 0.38F, 0, Colors.fade(color, 0), Colors.fade(color, 0.55F));
		canvas.gradientX(0, 0, width * 0.16F, heightOfScreen, 0, Colors.fade(color, 0.35F), Colors.fade(color, 0));
		canvas.gradientX(width * 0.84F, 0, width * 0.16F, heightOfScreen, 0, Colors.fade(color, 0), Colors.fade(color, 0.35F));
	}
}
