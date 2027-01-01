package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.Identifier;

/** The fire in front of your eyes. The screen mixin asks this module. */
public final class CustomFlameModule extends Module {
	private final boolean none;
	private final BoolSetting soul;
	private final NumberSetting height;
	private final NumberSetting opacity;

	/** @param none no flames at all */
	public CustomFlameModule(boolean none) {
		super(none ? "no_flame" : "custom_flame", none ? "No Flame" : "Custom Flame", Category.RENDER,
				none ? "Keine Flammen vor den Augen, wenn du brennst." : "Niedrigere, blaue oder durchsichtige Flammen, wenn du brennst.");
		this.none = none;
		soul = none ? null : bool("soul", "Blaue Seelenflammen", true);
		height = none ? null : number("height", "Höhe (%)", 60, 20, 100, 5);
		opacity = none ? null : number("opacity", "Deckkraft (%)", 70, 10, 100, 5);
	}

	public boolean isGone() {
		return none && isEnabled();
	}

	public TextureAtlasSprite sprite(TextureAtlasSprite original) {
		return isEnabled() && soul.on() ? Minecraft.getInstance().getAtlasManager()
				.get(new Material(original.atlasLocation(), Identifier.withDefaultNamespace("block/soul_fire_1"))) : original;
	}

	/** How far the flames sink. */
	public float sinks() {
		return isEnabled() ? 0.55F * (1 - height.asFloat() / 100) : 0;
	}

	public float opacity(float original) {
		return isEnabled() ? original * opacity.asFloat() / 100 : original;
	}
}
