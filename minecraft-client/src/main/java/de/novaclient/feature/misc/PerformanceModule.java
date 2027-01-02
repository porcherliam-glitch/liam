package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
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
	private final BoolSetting blend = bool("blend", "Weiche Übergänge zwischen Biomen aus", true);
	private final BoolSetting vsync = bool("vsync", "VSync aus und Bilder ohne Obergrenze", true);
	private final NumberSetting view = number("view", "Sichtweite höchstens (Chunks, 0 = lassen)", 0, 0, 32, 1);
	private final BoolSetting report = bool("report", "Melden, was es bringt", true);
	private int hadBlend;
	private boolean hadVsync;
	private int hadLimit;
	private int hadView;
	private int before;
	private int measure = -1;
	private boolean hadSmooth;
	private String applied = "";
	private boolean hadShadows;
	private ParticleStatus hadParticles;
	private double hadDistance;
	private CloudStatus hadClouds;
	private boolean changed;

	public PerformanceModule() {
		super("performance", "Performance", Category.MISC, "Mehr FPS: schaltet teure Details ab, hebt die Bilder-Grenze auf und misst, wie viel es bringt.");
		near.showIf(distance::on);
	}

	@Override
	public void onTick(Minecraft client) {
		String now = shadows.get() + " " + particles.get() + " " + distance.get() + " " + clouds.get() + " " + near.get() + " " + smooth.get() + " " + blend.get() + " " + vsync.get() + " " + view.get();
		if (changed && now.equals(applied)) {
			if (measure > 0 && --measure == 0 && report.on()) {
				int gain = client.getFps() - before;
				Toasts.success(name(), gain > 0 ? client.getFps() + " statt " + before + " FPS" : "Läuft mit " + client.getFps() + " FPS");
			}
			return;
		}
		before = client.getFps();
		measure = 100;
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
		hadBlend = options.biomeBlendRadius().get();
		hadVsync = options.enableVsync().get();
		hadLimit = options.framerateLimit().get();
		hadView = options.renderDistance().get();
		if (blend.on()) {
			options.biomeBlendRadius().set(0);
		}
		if (vsync.on()) {
			options.enableVsync().set(false);
			options.framerateLimit().set(260);
		}
		if (view.get() > 1 && hadView > view.asInt()) {
			options.renderDistance().set(view.asInt());
		}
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
			if (client.options.biomeBlendRadius().get() != hadBlend) {
				client.options.biomeBlendRadius().set(hadBlend);
			}
			client.options.enableVsync().set(hadVsync);
			client.options.framerateLimit().set(hadLimit);
			if (client.options.renderDistance().get() != hadView) {
				client.options.renderDistance().set(hadView);
			}
		}
	}
}
