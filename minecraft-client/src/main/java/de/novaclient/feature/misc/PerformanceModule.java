package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/** Switches costly details off and puts them back afterwards. */
public final class PerformanceModule extends Module {
	private final BoolSetting shadows = bool("shadows", "Schatten von Mobs aus", true);
	private final BoolSetting particles = bool("particles", "Weniger Partikel", true);
	private final BoolSetting distance = bool("distance", "Mobs nur in der Nähe zeigen", true);
	private final BoolSetting clouds = bool("clouds", "Wolken aus", true);
	private final NumberSetting near = number("near", "Mobs zeigen bis (%)", 50, 50, 100, 5);
	private final BoolSetting smooth = bool("smooth", "Weiches Licht aus", false);
	private boolean hadSmooth;
	private String applied = "";
	private boolean hadShadows;
	private ParticleStatus hadParticles;
	private double hadDistance;
	private CloudStatus hadClouds;
	private boolean changed;

	public PerformanceModule() {
		super("performance", "Performance", Category.MISC, "Mehr FPS: schaltet teure Details ab.");
		near.showIf(distance::on);
	}

	@Override
	public void onTick(Minecraft client) {
		String now = shadows.get() + " " + particles.get() + " " + distance.get() + " " + clouds.get() + " " + near.get() + " " + smooth.get();
		if (changed && now.equals(applied)) {
			return;
		}
		// A setting was changed while the module is on: first everything back to normal.
		onDisable(client);
		applied = now;
		changed = true;
		Options options = client.options;
		hadShadows = options.entityShadows().get();
		hadParticles = options.particles().get();
		hadDistance = options.entityDistanceScaling().get();
		hadClouds = options.cloudStatus().get();
		hadSmooth = options.ambientOcclusion().get();
		if (smooth.on()) {
			options.ambientOcclusion().set(false);
		}
		if (shadows.on()) {
			options.entityShadows().set(false);
		}
		if (particles.on()) {
			options.particles().set(ParticleStatus.MINIMAL);
		}
		if (distance.on()) {
			options.entityDistanceScaling().set(near.get() / 100);
		}
		if (clouds.on()) {
			options.cloudStatus().set(CloudStatus.OFF);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (changed) {
			changed = false;
			client.options.entityShadows().set(hadShadows);
			client.options.ambientOcclusion().set(hadSmooth);
			client.options.particles().set(hadParticles);
			client.options.entityDistanceScaling().set(hadDistance);
			client.options.cloudStatus().set(hadClouds);
		}
	}
}
