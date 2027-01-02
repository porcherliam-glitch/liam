package de.novaclient.test;

import java.util.List;
import java.util.function.Predicate;

import de.novaclient.Modules;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Fx;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.SkyStyle;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.Setting;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Husk;

/** Switches on every visual effect in every variant; an effect that fails switches itself off, which is noticed here. */
@SuppressWarnings("UnstableApiUsage")
final class EffectsTest {
	private final ClientSmokeTest test;
	private final ClientGameTestContext context;
	private final TestInput input;

	EffectsTest(ClientSmokeTest test, ClientGameTestContext context) {
		this.test = test;
		this.context = context;
		this.input = context.getInput();
	}

	void skies() {
		prepare();
		look(0, -18);
		for (SkyStyle style : SkyStyle.values()) {
			mode(Modules.SKY, "style", style.title());
			context.runOnClient(c -> Modules.SKY.setEnabled(true));
			// Sun and black hole are in the north.
			look(style == SkyStyle.RETRO_SUN || style == SkyStyle.BLACK_HOLE ? 180 : 0, -18);
			context.waitTicks(3);
			shot("fx-sky-" + style.name().toLowerCase(java.util.Locale.ROOT));
		}
		works(Modules.SKY, "every sky");
		mode(Modules.SKY, "style", SkyStyle.DREAM.title());
		mode(Modules.SKY, "quality", "Niedrig");
		context.waitTicks(2);
		check(ClientSmokeTest.brightness(context.takeScreenshot("fx-sky-low")) > 60, "the sky also works in low quality");
		mode(Modules.SKY, "quality", "Hoch");
		mode(Modules.SKY, "style", SkyStyle.NEBULA.title());
		for (String type : List.of("Schnee", "Glühwürmchen", "Blütenblätter", "Sterne", "Herzen", "Blasen", "Glut")) {
			mode(Modules.WORLD_PARTICLES, "type", type);
			context.runOnClient(c -> Modules.WORLD_PARTICLES.setEnabled(true));
			context.waitTicks(3);
			if (!type.equals("Glut") && !type.equals("Sterne")) {
				// The middle of many frames: two games share this computer, and some frames have to wait.
				long[] nanos = new long[31];
				for (int i = 0; i < nanos.length; i++) {
					context.waitTick();
					nanos[i] = context.computeOnClient(c -> Fx.nanos());
				}
				java.util.Arrays.sort(nanos);
				double millis = nanos[nanos.length / 2] / 1_000_000.0;
				int triangles = context.computeOnClient(c -> Fx.triangles());
				check(millis < 1.5 && triangles < 150_000, String.format("%s needs %.2f ms per frame (%d triangles)", type, millis, triangles));
				shot("fx-particles-" + type.replaceAll("[^A-Za-z]", "_"));
			}
		}
		works(Modules.WORLD_PARTICLES, "particles in the air");
		reset(Modules.WORLD_PARTICLES);
		reset(Modules.SKY);
		context.runOnClient(c -> Modules.FOG.setEnabled(true));
		context.waitTicks(3);
		shot("fx-fog");
		works(Modules.FOG, "colored fog");
		reset(Modules.FOG);
	}

	void worn() {
		prepare();
		context.runOnClient(c -> Modules.SKY.setEnabled(true));
		// Closer, to see the details
		context.runOnClient(c -> c.options.fov().set(40));
		camera(CameraType.THIRD_PERSON_FRONT);
		look(0, 8);
		for (String hat : List.of("Strohhut", "Krone", "Heiligenschein", "Hörner", "Katzenohren", "Zauberhut")) {
			mode(Modules.CHINA_HAT, "type", hat);
			context.runOnClient(c -> Modules.CHINA_HAT.setEnabled(true));
			context.waitTicks(2);
			shot("fx-hat-" + hat.replaceAll("[^A-Za-z]", "_"));
		}
		works(Modules.CHINA_HAT, "every hat");
		for (String pet : List.of("Geist", "Flamme", "Planet", "Kristall", "Münze")) {
			mode(Modules.PET, "type", pet);
			context.runOnClient(c -> Modules.PET.setEnabled(true));
			context.waitTicks(3);
			shot("fx-pet-" + letters(pet));
		}
		works(Modules.PET, "every companion");
		camera(CameraType.THIRD_PERSON_BACK);
		look(0, 12);
		for (String wings : List.of("Engel", "Drache", "Energie", "Energie-Drache")) {
			mode(Modules.WINGS, "type", wings);
			context.runOnClient(c -> Modules.WINGS.setEnabled(true));
			context.waitTicks(2);
			shot("fx-wings-" + wings);
		}
		works(Modules.WINGS, "every pair of wings");
		reset(Modules.WINGS);
		for (String cape : List.of("Nova", "Galaxie", "Polarlicht", "Drachenschuppen", "Kirschblüte", "Ozean", "Glut")) {
			mode(Modules.CAPE, "design", cape);
			context.runOnClient(c -> Modules.CAPE.setEnabled(true));
			context.waitTicks(1);
			if (List.of("Nova", "Drachenschuppen", "Kirschblüte").contains(cape)) {
				shot("fx-cape-" + cape.replaceAll("[^A-Za-z]", "_"));
			}
		}
		context.waitFor(c -> c.player.getSkin().cape() != null && c.player.getSkin().cape().texturePath().getPath().endsWith("ember.png"), 200);
		check(client(c -> c.player.getSkin().cape() != null && c.player.getSkin().cape().texturePath().getPath().equals("textures/cape/ember.png")), "the cape is worn");
		for (String trail : List.of("Lichtband", "Schweif", "Funken", "Sterne", "Herzen")) {
			mode(Modules.TRAIL, "type", trail);
			context.runOnClient(c -> Modules.TRAIL.setEnabled(true));
			mode(Modules.JUMP_CIRCLES, "type", trail.equals("Lichtband") ? "Magiekreis" : trail.equals("Schweif") ? "Ring" : "Welle");
			context.runOnClient(c -> Modules.JUMP_CIRCLES.setEnabled(true));
			input.holdKey(options -> options.keyUp);
			input.holdKey(options -> options.keyJump);
			context.waitTicks(14);
			shot("fx-trail-" + trail);
			input.releaseKey(options -> options.keyUp);
			input.releaseKey(options -> options.keyJump);
			test.home();
			context.waitTicks(6);
		}
		works(Modules.TRAIL, "every trail");
		works(Modules.JUMP_CIRCLES, "jump circles");
		for (Module module : List.of(Modules.CHINA_HAT, Modules.PET, Modules.CAPE, Modules.TRAIL, Modules.JUMP_CIRCLES)) {
			reset(module);
		}
		context.runOnClient(c -> c.options.fov().set(70));
		camera(CameraType.FIRST_PERSON);
	}

	void fights() {
		prepare();
		context.runOnClient(c -> {
			Modules.DAMAGE_NUMBERS.setEnabled(true);
			Modules.HIT_PARTICLES.setEnabled(true);
			Modules.HIT_SOUNDS.setEnabled(true);
			Modules.KILL_EFFECT.setEnabled(true);
			Modules.TARGET_RING.setEnabled(true);
			Modules.NAMETAGS.setEnabled(true);
		});
		context.runOnClient(c -> Modules.NAMETAGS.settings().stream().filter(s -> s.id().equals("mobs"))
				.forEach(s -> ((de.novaclient.setting.BoolSetting) s).set(true)));
		test.command("give @p minecraft:netherite_sword");
		// From further up, so that the ground around the opponent can be seen
		look(0, 18);
		List<String> hits = List.of("Herzen", "Kristalle", "Seelen", "Sterne", "Funken", "Blasen", "Würfel", "Schneeflocken", "Flammen", "Welle");
		List<String> kills = List.of("Blitz", "Seele", "Explosion", "Sternenregen", "Magiekreis");
		List<String> rings = List.of("Ring", "Magiekreis", "Geister", "Kristall", "Rahmen");
		boolean numbers = false;
		boolean counted = true;
		boolean ring = true;
		for (int i = 0; i < 5; i++) {
			test.command("summon minecraft:husk 0.5 -60 3.2 {NoAI:1b,Silent:1b,Health:20f}");
			context.waitFor(c -> husk(c) != null);
			mode(Modules.TARGET_RING, "type", rings.get(i));
			mode(Modules.KILL_EFFECT, "type", kills.get(i));
			mode(Modules.HIT_PARTICLES, "type", hits.get(i));
			attack();
			context.waitTicks(3);
			ring &= client(c -> Combat.target() != null);
			numbers |= client(c -> Modules.DAMAGE_NUMBERS.shown() > 0);
			shot("fx-hit-" + i);
			mode(Modules.HIT_PARTICLES, "type", hits.get(i + 5));
			context.waitTicks(10);
			attack();
			context.waitTicks(5);
			shot("fx-hit-" + (i + 5));
			test.command("effect give @p minecraft:strength 5 20 true");
			context.waitTicks(12);
			attack();
			context.waitTicks(4);
			counted &= client(c -> Modules.KILL_EFFECT.shown() == 1);
			shot("fx-kill-" + i);
			test.command("effect clear @p");
			test.command("kill @e[type=minecraft:husk]");
			context.waitFor(c -> husk(c) == null);
		}
		check(ring, "the opponent is marked");
		check(numbers, "damage numbers appear");
		check(counted, "every kill is noticed");
		for (Module module : List.of(Modules.DAMAGE_NUMBERS, Modules.HIT_PARTICLES, Modules.HIT_SOUNDS, Modules.KILL_EFFECT, Modules.TARGET_RING, Modules.NAMETAGS)) {
			works(module, module.name());
			reset(module);
		}
		check(client(c -> Combat.target() == null), "the fight ends with the target");
	}

	void looks() {
		prepare();
		test.command("summon minecraft:husk 0.5 -60 4.5 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
		test.command("summon minecraft:creeper 2.5 -60 5.5 {NoAI:1b,Silent:1b,Rotation:[160f,0f]}");
		test.command("item replace entity @p weapon.mainhand with minecraft:netherite_sword");
		context.waitFor(c -> husk(c) != null);
		look(-8, 4);
		context.waitTicks(10);
		context.runOnClient(c -> Modules.ESP.setEnabled(true));
		for (String style : List.of("Einfacher Umriss", "Leuchten", "Farbe", "Hologramm", "Nebel", "Glas", "Farbverlauf")) {
			mode(Modules.ESP, "style", style);
			if (!style.equals("Einfacher Umriss")) {
				mode(Modules.HAND_GLOW, "style", style.equals("Leuchten") ? "Nur Leuchten" : style);
				context.runOnClient(c -> Modules.HAND_GLOW.setEnabled(true));
			}
			context.waitTicks(2);
			shot("fx-glow-" + style.replaceAll("[^A-Za-z]", "_"));
		}
		works(Modules.ESP, "every ESP look");
		works(Modules.HAND_GLOW, "glowing hand");
		reset(Modules.ESP);
		reset(Modules.HAND_GLOW);
		context.runOnClient(c -> Modules.SKY.setEnabled(true));
		for (String look : List.of("Eigene Werte", "Kino", "Traum", "Schwarz-Weiß")) {
			mode(Modules.PICTURE, "look", look);
			context.runOnClient(c -> Modules.PICTURE.setEnabled(true));
			context.waitTicks(2);
			shot("fx-look-" + look.replaceAll("[^A-Za-z]", "_"));
		}
		works(Modules.PICTURE, "every picture look");
		reset(Modules.PICTURE);
		context.runOnClient(c -> Modules.MOTION_BLUR.setEnabled(true));
		for (int i = 0; i < 4; i++) {
			int angle = i * 12;
			context.runOnClient(c -> c.player.setYRot(angle));
			context.waitTick();
		}
		shot("fx-motion-blur");
		works(Modules.MOTION_BLUR, "motion blur");
		reset(Modules.MOTION_BLUR);
		reset(Modules.SKY);
		test.command("kill @e[type=!player]");

		look(0, 48);
		context.runOnClient(c -> Modules.BLOCK_OVERLAY.setEnabled(true));
		context.waitTicks(6);
		shot("fx-block");
		works(Modules.BLOCK_OVERLAY, "block frame");
		reset(Modules.BLOCK_OVERLAY);

		// Totems
		look(0, 5);
		context.runOnClient(c -> Modules.TOTEM.setEnabled(true));
		for (String totem : List.of("Geist", "Flamme", "Kristall", "Herz", "Stern", "Planet")) {
			mode(Modules.TOTEM, "design", totem);
			test.command("item replace entity @p weapon.mainhand with minecraft:totem_of_undying");
			context.waitTicks(8);
			if (totem.equals("Geist") || totem.equals("Herz")) {
				shot("fx-totem-" + totem);
			}
		}
		int before = context.computeOnClient(c -> Particles.count());
		test.command("damage @p 1000 minecraft:generic");
		context.waitTicks(8);
		check(context.computeOnClient(c -> Particles.count()) > before + 50, "the totem bursts in its own way");
		shot("fx-totem-pop");
		reset(Modules.TOTEM);
		context.waitTicks(40);

		// Swings
		test.command("item replace entity @p weapon.mainhand with minecraft:netherite_sword");
		context.runOnClient(c -> Modules.VIEW_MODEL.setEnabled(true));
		context.waitTicks(10);
		for (String swing : List.of("Ruhig", "Wischer", "Stoß", "Hacken", "Drehung", "Salto")) {
			mode(Modules.VIEW_MODEL, "swing", swing);
			input.pressMouse(0);
			context.waitTicks(3);
			if (swing.equals("Wischer") || swing.equals("Drehung")) {
				shot("fx-swing-" + swing);
			}
			context.waitTicks(6);
		}
		works(Modules.VIEW_MODEL, "swing animations");
		reset(Modules.VIEW_MODEL);
	}

	void weapons() {
		prepare();
		context.runOnClient(c -> Modules.SKY.setEnabled(true));
		test.command("item replace entity @p weapon.mainhand with minecraft:netherite_sword");
		look(0, 2);
		context.waitTicks(10);
		List<String> swords = List.of("Nova-Klinge", "Katana", "Drachenschwert", "Eisklinge", "Laserschwert", "Königsschwert", "Seelensense", "Kirschblüte");
		for (String sword : swords) {
			mode(Modules.SWORDS, "design", sword);
			context.runOnClient(c -> Modules.SWORDS.setEnabled(true));
			context.waitTicks(3);
			shot("fx-sword-hand-" + letters(sword));
		}
		context.runOnClient(c -> c.options.fov().set(40));
		// A figure with a sword, seen from the side
		test.command("summon minecraft:armor_stand 0.5 -60 4.5 {ShowArms:1b,NoBasePlate:1b,Rotation:[-60f,0f],equipment:{mainhand:{id:\"minecraft:diamond_sword\",count:1}}}");
		look(0, 8);
		context.waitTicks(5);
		context.runOnClient(c -> Modules.SWORDS.settings().stream().filter(s -> s.id().equals("everyone")).forEach(s -> ((de.novaclient.setting.BoolSetting) s).set(true)));
		for (String sword : swords) {
			mode(Modules.SWORDS, "design", sword);
			context.waitTicks(2);
			shot("fx-sword-worn-" + letters(sword));
		}
		test.command("kill @e[type=minecraft:armor_stand]");
		context.runOnClient(c -> c.options.fov().set(70));
		works(Modules.SWORDS, "every sword");
		context.runOnClient(c -> c.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(c.player)));
		context.waitTicks(4);
		shot("fx-sword-inventory");
		context.setScreen(() -> null);

		look(0, 2);
		mode(Modules.SWORDS, "design", "Nova-Klinge");
		// Slow strokes, because this computer without a graphics card shows only a few pictures per second
		number(Modules.VIEW_MODEL, "swing_speed", 30);
		mode(Modules.VIEW_MODEL, "swing", "Wischer");
		number(Modules.WEAPON_TRAIL, "length", 250);
		context.runOnClient(c -> Modules.VIEW_MODEL.setEnabled(true));
		for (String trail : List.of("Lichtbogen", "Feuer", "Regenbogen", "Feine Linie")) {
			mode(Modules.WEAPON_TRAIL, "type", trail);
			context.runOnClient(c -> Modules.WEAPON_TRAIL.setEnabled(true));
			context.waitTicks(22);
			input.pressMouse(0);
			context.waitTicks(7);
			shot("fx-slash-" + letters(trail));
		}
		works(Modules.WEAPON_TRAIL, "every weapon trail");
		reset(Modules.WEAPON_TRAIL);
		reset(Modules.VIEW_MODEL);
		context.runOnClient(c -> Modules.OLD_HITTING.setEnabled(true));
		input.holdKey(options -> options.keyUse);
		context.waitTicks(10);
		shot("fx-sword-block");
		input.releaseKey(options -> options.keyUse);
		works(Modules.OLD_HITTING, "blocking with a sword");
		reset(Modules.OLD_HITTING);
		context.waitTicks(8);
		number(Modules.SWORD_INSPECT, "seconds", 5);
		context.runOnClient(c -> Modules.SWORD_INSPECT.setEnabled(true));
		for (int i = 0; i < 3; i++) {
			context.waitTicks(4);
			shot("fx-sword-inspect-" + i);
		}
		check(client(c -> Modules.SWORD_INSPECT.isRunning()), "the sword can be looked at");
		reset(Modules.SWORD_INSPECT);
		reset(Modules.SWORDS);

		test.command("summon minecraft:end_crystal 0.5 -60 3.8 {ShowBottom:0b,Invulnerable:1b}");
		look(0, 8);
		for (String crystal : List.of("Edelstein", "Planet", "Stern", "Herz")) {
			mode(Modules.CRYSTAL_LOOK, "type", crystal);
			context.runOnClient(c -> Modules.CRYSTAL_LOOK.setEnabled(true));
			context.waitTicks(4);
			shot("fx-crystal-" + letters(crystal));
		}
		works(Modules.CRYSTAL_LOOK, "every end crystal");
		reset(Modules.CRYSTAL_LOOK);
		test.command("kill @e[type=minecraft:end_crystal]");

		context.runOnClient(c -> {
			Modules.PROJECTILE_TRAIL.setEnabled(true);
			Modules.ITEM_PHYSICS.setEnabled(true);
		});
		look(0, -12);
		test.command("summon minecraft:snowball 5.5 -59 9.5 {Motion:[-0.55d,0.45d,0.05d]}");
		test.command("summon minecraft:arrow -6.5 -59 8.5 {Motion:[0.75d,0.5d,0.15d]}");
		context.waitTicks(11);
		shot("fx-projectile");
		works(Modules.PROJECTILE_TRAIL, "trail of arrows and pearls");
		reset(Modules.PROJECTILE_TRAIL);
		test.command("kill @e[type=!player]");
		for (String item : List.of("diamond_sword", "stone", "golden_apple", "diamond", "oak_log")) {
			test.command("summon minecraft:item " + (List.of("diamond_sword", "stone", "golden_apple", "diamond", "oak_log").indexOf(item) - 1.5)
					+ " -58.5 3.2 {PickupDelay:32767,Item:{id:\"minecraft:" + item + "\",count:1}}");
		}
		look(0, 35);
		context.waitTicks(3);
		shot("fx-items-falling");
		context.waitTicks(25);
		shot("fx-items-lying");
		works(Modules.ITEM_PHYSICS, "item physics");
		reset(Modules.ITEM_PHYSICS);
		reset(Modules.SKY);
		test.command("kill @e[type=!player]");
	}

	void ground() {
		prepare();
		test.command("fill 2 -60 7 6 -57 7 minecraft:stone_bricks");
		test.command("fill 2 -56 5 6 -56 9 minecraft:oak_planks");
		test.command("fill -6 -60 9 -5 -57 10 minecraft:oak_log");
		test.command("fill -7 -56 8 -4 -54 11 minecraft:oak_leaves[persistent=true]");
		test.command("fill -3 -61 4 0 -61 6 minecraft:water");
		test.command("setblock 1 -60 6 minecraft:glowstone");
		test.command("summon minecraft:husk -1.5 -60 8.5 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
		context.waitTicks(30);
		look(0, 14);
		for (Module ground : List.of(Modules.WET_GROUND, Modules.SNOW_GROUND, Modules.DARK_GROUND, Modules.WORLD_COLOR)) {
			context.runOnClient(c -> ground.setEnabled(true));
			context.waitTicks(4);
			shot("fx-ground-" + ground.id());
			works(ground, ground.name());
			reset(ground);
		}
		look(0, 12);
		context.runOnClient(c -> Modules.REALISTIC_WATER.setEnabled(true));
		context.waitTicks(4);
		shot("fx-water-real");
		works(Modules.REALISTIC_WATER, "realistic water");
		context.runOnClient(c -> Modules.SKY.setEnabled(true));
		mode(Modules.SKY, "style", SkyStyle.AURORA.title());
		context.runOnClient(c -> Modules.WET_GROUND.setEnabled(true));
		context.waitTicks(4);
		shot("fx-ground-sky");
		reset(Modules.WET_GROUND);
		reset(Modules.REALISTIC_WATER);
		reset(Modules.SKY);
		shot("fx-shade-off");
		context.runOnClient(c -> Modules.SHADER_LIGHT.setEnabled(true));
		context.waitTicks(3);
		shot("fx-shade-on");
		test.command("time set 23500");
		look(-90, 2);
		context.waitTicks(10);
		shot("fx-shade-sunrise");
		works(Modules.SHADER_LIGHT, "shadows and rays");
		reset(Modules.SHADER_LIGHT);
		test.command("time set noon");
		test.command("fill -4 -60 3 4 -60 7 minecraft:short_grass keep");
		test.command("setblock 0 -60 5 minecraft:sunflower[half=lower]");
		test.command("setblock 0 -59 5 minecraft:sunflower[half=upper]");
		look(0, 10);
		context.waitTicks(20);
		shot("fx-foliage-off");
		context.runOnClient(c -> Modules.WAVING_FOLIAGE.setEnabled(true));
		context.waitTicks(40);
		shot("fx-foliage-a");
		context.waitTicks(15);
		shot("fx-foliage-b");
		works(Modules.WAVING_FOLIAGE, "waving foliage");
		reset(Modules.WAVING_FOLIAGE);
		test.command("fill -4 -60 3 4 -59 7 minecraft:air replace minecraft:short_grass");
		test.command("fill 0 -60 5 0 -59 5 minecraft:air");
		look(0, 30);
		context.runOnClient(c -> Modules.WATER_COLOR.setEnabled(true));
		context.waitTicks(60);
		shot("fx-water");
		works(Modules.WATER_COLOR, "colored water");
		reset(Modules.WATER_COLOR);
		test.command("kill @e[type=!player]");
		test.command("fill -7 -60 4 6 -54 11 minecraft:air");
		test.command("fill -3 -61 4 0 -61 6 minecraft:grass_block");
	}

	private void hit(boolean critical) {
		context.runOnClient(c -> {
			for (var entity : c.level.entitiesForRendering()) {
				if (entity instanceof net.minecraft.world.entity.LivingEntity living && entity != c.player && entity.distanceTo(c.player) < 8) {
					Modules.SLASH_FX.onHit(living, critical);
					Modules.SWORD_ORBIT.onHit(living, critical);
					Modules.POWER_AURA.onHit();
					Modules.HIT_IMPACT.onHit(critical);
				}
			}
		});
	}

	/** The big effects of a fight, the new capes and the sharp skies. */
	void wow(String part) {
		prepare();
		test.command("fill -20 -60 -20 20 -50 20 minecraft:air");
		if (part.equals("wow") || part.contains("slash")) {
			test.command("summon minecraft:husk 0.5 -60 3.7 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
			test.command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
			test.command("time set 13500");
			context.waitTicks(10);
			look(0, 8);
			context.runOnClient(c -> Modules.SLASH_FX.setEnabled(true));
			number(Modules.SLASH_FX, "length", 400);
			for (String element : List.of("Licht", "Feuer", "Blitz", "Eis", "Schatten")) {
				mode(Modules.SLASH_FX, "element", element);
				mode(Modules.SLASH_FX, "form", element.equals("Feuer") ? "Kreuz" : element.equals("Eis") ? "Drei Klauen" : element.equals("Schatten") ? "Wirbel" : "Ein Schnitt");
				hit(true);
				context.waitTicks(8);
				shot("fx-slash-" + element);
				context.waitTicks(80);
			}
			works(Modules.SLASH_FX, "every element of the slashes");
			context.runOnClient(c -> Modules.SLASH_FX.setEnabled(false));
			context.runOnClient(c -> Modules.HIT_IMPACT.setEnabled(true));
			number(Modules.HIT_IMPACT, "length", 300);
			number(Modules.HIT_IMPACT, "strength", 150);
			for (String style : List.of("Wucht", "Anime", "Schnitt durchs Bild", "Farben")) {
				mode(Modules.HIT_IMPACT, "style", style);
				hit(true);
				context.waitTicks(3);
				shot("fx-impact-" + style.replace(' ', '_'));
				context.waitTicks(40);
			}
			works(Modules.HIT_IMPACT, "every style of the impact");
			context.runOnClient(c -> Modules.HIT_IMPACT.setEnabled(false));
			context.runOnClient(c -> Modules.SWORD_ORBIT.setEnabled(true));
			context.runOnClient(c -> ((de.novaclient.setting.BoolSetting) Modules.SWORD_ORBIT.settings().stream().filter(s -> s.id().equals("all")).findFirst().orElseThrow()).set(true));
			hit(true);
			context.waitTicks(4);
			shot("fx-orbit-attack");
			context.runOnClient(c -> Modules.SWORD_ORBIT.setEnabled(false));
			test.command("kill @e[type=minecraft:husk]");
		}
		if (part.equals("wow") || part.contains("aura")) {
			context.runOnClient(c -> c.options.fov().set(50));
			test.command("time set 13500");
			camera(CameraType.THIRD_PERSON_BACK);
			look(0, 8);
			context.waitTicks(20);
			context.runOnClient(c -> Modules.POWER_AURA.setEnabled(true));
			for (String style : List.of("Energie", "Feuer", "Blitze", "Schatten")) {
				mode(Modules.POWER_AURA, "style", style);
				context.waitTicks(25);
				shot("fx-aura-" + style);
			}
			works(Modules.POWER_AURA, "every power aura");
			context.runOnClient(c -> Modules.POWER_AURA.setEnabled(false));
			context.runOnClient(c -> Modules.SWORD_ORBIT.setEnabled(true));
			for (String form : List.of("Fächer hinter dem Rücken", "Kreisen um dich", "Krone über dem Kopf", "Schwebende Reihe")) {
				mode(Modules.SWORD_ORBIT, "form", form);
				context.waitTicks(10);
				shot("fx-orbit-" + form.replaceAll("[^A-Za-z]", "_"));
			}
			works(Modules.SWORD_ORBIT, "every formation of the swords");
			context.runOnClient(c -> Modules.SWORD_ORBIT.setEnabled(false));
			test.command("time set noon");
			context.runOnClient(c -> Modules.CAPE.setEnabled(true));
			for (String cape : List.of("Fuji", "Platine", "Gletscher", "König", "Gewitter", "Totenkopf", "Hologramm", "Gift", "Phönix")) {
				mode(Modules.CAPE, "design", cape);
				context.waitTicks(25);
				shot("fx-newcape-" + cape.replaceAll("[^A-Za-z]", "_"));
			}
			works(Modules.CAPE, "every new cape");
			context.runOnClient(c -> Modules.CAPE.setEnabled(false));
			camera(CameraType.FIRST_PERSON);
		}
		if (part.equals("wow") || part.contains("bones")) {
			test.command("time set noon");
			test.command("fill -6 -60 3 6 -58 3 minecraft:stone_bricks");
			test.command("summon minecraft:husk -1.5 -60 6.5 {Silent:1b,PersistenceRequired:1b,Health:12f}");
			test.command("summon minecraft:pillager 1.5 -60 6.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[200f,0f]}");
			test.command("summon minecraft:cow 3.6 -60 7.0 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[120f,0f]}");
			context.waitTicks(20);
			look(0, 4);
			context.runOnClient(c -> {
				for (String id : List.of("only", "bar", "look", "animals")) {
					((de.novaclient.setting.BoolSetting) Modules.ESP.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow()).set(true);
				}
				Modules.ESP.setEnabled(true);
			});
			for (String extra : List.of("3D-Box", "Ecken", "Skelett")) {
				mode(Modules.ESP, "extra", extra);
				context.waitTicks(8);
				shot("fx-esp-" + extra);
				works(Modules.ESP, "esp with " + extra);
			}
			context.runOnClient(c -> Modules.ESP.restoreDefaults());
			test.command("kill @e[type=!minecraft:player]");
			test.command("fill -6 -60 3 6 -58 3 minecraft:air");
		}
		if (part.equals("wow") || part.contains("packs")) {
			test.command("time set 13000");
			test.command("summon minecraft:husk 0.5 -60 3.9 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
			test.command("item replace entity @p hotbar.0 with minecraft:netherite_sword");
			context.waitTicks(10);
			int primary = context.computeOnClient(c -> de.novaclient.ui.theme.ThemeManager.primary());
			for (String pack : List.of("Anime", "Inferno", "Frost", "Schatten", "Galaxie", "Engel")) {
				mode(Modules.LOOK_PACK, "pack", pack);
				context.runOnClient(c -> Modules.LOOK_PACK.setEnabled(true));
				context.waitTicks(50);
				hit(true);
				context.runOnClient(c -> c.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND));
				context.waitTicks(3);
				shot("fx-pack-" + pack);
				context.waitTicks(20);
				works(Modules.SLASH_FX, "the look " + pack);
			}
			context.runOnClient(c -> Modules.LOOK_PACK.setEnabled(false));
			context.waitTicks(40);
			String left = context.<String, RuntimeException>computeOnClient(c -> (Modules.SLASH_FX.isEnabled() ? "slash " : "") + (Modules.SKY.isEnabled() ? "sky " : "") + (Modules.SWORDS.isEnabled() ? "swords " : "")
					+ (de.novaclient.ui.theme.ThemeManager.primary() == primary ? "" : Integer.toHexString(primary) + " is " + Integer.toHexString(de.novaclient.ui.theme.ThemeManager.primary())));
			test.check(left.isEmpty(), "switching the look off brings everything back " + left);
			test.command("kill @e[type=minecraft:husk]");
		}
		if (part.equals("wow") || part.contains("skies")) {
			context.runOnClient(c -> c.options.fov().set(85));
			context.runOnClient(c -> Modules.SKY.setEnabled(true));
			for (de.novaclient.fx.SkyStyle style : de.novaclient.fx.SkyStyle.values()) {
				if (style.picture() == null) {
					continue;
				}
				mode(Modules.SKY, "style", style.title());
				look(20, -18);
				context.waitFor(c -> de.novaclient.fx.SkyPictures.isReady(style), 1200);
				context.waitTicks(20);
				shot("fx-hdsky-" + style.picture());
			}
			works(Modules.SKY, "every sharp sky");
			context.runOnClient(c -> Modules.SKY.setEnabled(false));
		}
	}

	/** Your own figure and what surrounds it. */
	void figure() {
		prepare();
		test.command("item replace entity @p weapon.mainhand with minecraft:diamond_sword");
		look(0, 4);
		context.waitTicks(10);
		for (String type : List.of("Flammen", "Magie", "Blitze")) {
			mode(Modules.FLAME_HANDS, "type", type);
			context.runOnClient(c -> Modules.FLAME_HANDS.setEnabled(true));
			context.waitTicks(3);
			shot("fx-hand-" + type);
		}
		works(Modules.FLAME_HANDS, "burning hands");
		reset(Modules.FLAME_HANDS);
		context.runOnClient(c -> Modules.ECHO_HAND.setEnabled(true));
		number(Modules.VIEW_MODEL, "swing_speed", 30);
		mode(Modules.VIEW_MODEL, "swing", "Wischer");
		number(Modules.ECHO_HAND, "length", 300);
		context.runOnClient(c -> Modules.VIEW_MODEL.setEnabled(true));
		input.pressMouse(0);
		context.waitTicks(9);
		shot("fx-hand-echo");
		works(Modules.ECHO_HAND, "echo of the hand");
		reset(Modules.ECHO_HAND);
		reset(Modules.VIEW_MODEL);
		context.runOnClient(c -> Modules.CLICK_PULSE.setEnabled(true));
		input.pressMouse(0);
		context.waitTick();
		shot("fx-click");
		works(Modules.CLICK_PULSE, "click pulse");
		reset(Modules.CLICK_PULSE);

		context.runOnClient(c -> c.options.fov().set(45));
		for (String emote : List.of("Winken", "Tanzen", "Dab", "T-Pose", "Klatschen", "Jubeln", "Roboter", "Meditieren")) {
			mode(Modules.EMOTES, "emote", emote);
			context.waitTicks(8);
			context.runOnClient(c -> Modules.EMOTES.setEnabled(true));
			context.waitTicks(8);
			shot("fx-emote-" + letters(emote));
			context.runOnClient(c -> Modules.EMOTES.setEnabled(false));
		}
		check(client(c -> c.options.getCameraType().isFirstPerson()), "the camera comes back after an emote");
		camera(CameraType.THIRD_PERSON_FRONT);
		for (String shape : List.of("Großer Kopf", "Mini", "Riese", "Papier", "Muskeln")) {
			mode(Modules.PLAYER_MODEL, "shape", shape);
			context.runOnClient(c -> Modules.PLAYER_MODEL.setEnabled(true));
			context.waitTicks(2);
			shot("fx-shape-" + letters(shape));
		}
		works(Modules.PLAYER_MODEL, "every shape");
		reset(Modules.PLAYER_MODEL);
		context.runOnClient(c -> Modules.KORBLOX.setEnabled(true));
		context.waitTicks(2);
		shot("fx-shape-korblox");
		works(Modules.KORBLOX, "headless korblox");
		reset(Modules.KORBLOX);
		mode(Modules.SKIN_CHANGER, "skin", "Sunny");
		context.runOnClient(c -> Modules.SKIN_CHANGER.setEnabled(true));
		context.runOnClient(c -> Modules.SELF_VISUALS.setEnabled(true));
		context.waitTicks(3);
		shot("fx-skin");
		check(client(c -> c.player.getSkin().body().texturePath().getPath().endsWith("wide/sunny.png")), "the skin is changed");
		reset(Modules.SKIN_CHANGER);
		reset(Modules.SELF_VISUALS);
		context.runOnClient(c -> c.options.fov().set(60));
		camera(CameraType.THIRD_PERSON_BACK);
		for (String style : List.of("Ninja", "Zombie", "Cool", "Marschieren", "Schleichen", "Hüpfen")) {
			mode(Modules.WALK_STYLE, "style", style);
			context.runOnClient(c -> Modules.WALK_STYLE.setEnabled(true));
			input.holdKey(options -> options.keyUp);
			context.waitTicks(9);
			shot("fx-walk-" + letters(style));
			input.releaseKey(options -> options.keyUp);
			test.home();
		}
		works(Modules.WALK_STYLE, "every way to walk");
		reset(Modules.WALK_STYLE);
		number(Modules.IDLE_EMOTE, "after", 1);
		mode(Modules.IDLE_EMOTE, "emote", "Ungeduldig");
		context.runOnClient(c -> Modules.IDLE_EMOTE.setEnabled(true));
		context.waitTicks(30);
		shot("fx-idle");
		works(Modules.IDLE_EMOTE, "idle emote");
		reset(Modules.IDLE_EMOTE);
		context.runOnClient(c -> c.options.fov().set(70));
		camera(CameraType.FIRST_PERSON);

		look(0, -5);
		context.runOnClient(c -> Modules.SKY.setEnabled(true));
		context.runOnClient(c -> Modules.LINE_GLYPHS.setEnabled(true));
		context.waitTicks(40);
		shot("fx-air-glyphs");
		works(Modules.LINE_GLYPHS, "line glyphs");
		reset(Modules.LINE_GLYPHS);
		number(Modules.CELESTIAL_WEATHER, "amount", 20);
		context.runOnClient(c -> Modules.CELESTIAL_WEATHER.setEnabled(true));
		context.waitTicks(30);
		shot("fx-air-stars");
		works(Modules.CELESTIAL_WEATHER, "celestial weather");
		reset(Modules.CELESTIAL_WEATHER);
		reset(Modules.SKY);

		context.runOnClient(c -> Modules.WEATHER_NOTIFIER.setEnabled(true));
		context.waitTicks(2);
		mode(Modules.WEATHER_CHANGER, "weather", "Gewitter");
		context.runOnClient(c -> Modules.WEATHER_CHANGER.setEnabled(true));
		context.waitTicks(3);
		check(client(c -> c.level.getRainLevel(1) == 1 && c.level.getThunderLevel(1) == 1 && "Gewitter".equals(Modules.WEATHER_NOTIFIER.last())), "weather changer and notifier");
		shot("fx-air-storm");
		reset(Modules.WEATHER_CHANGER);
		reset(Modules.WEATHER_NOTIFIER);

		test.command("item replace entity @p weapon.mainhand with minecraft:map");
		look(0, 50);
		context.waitTicks(5);
		input.holdKey(options -> options.keyUse);
		context.waitTick();
		input.releaseKey(options -> options.keyUse);
		context.runOnClient(c -> Modules.MAP_ART.setEnabled(true));
		context.waitTicks(20);
		shot("fx-map");
		works(Modules.MAP_ART, "pictures on maps");
		reset(Modules.MAP_ART);

		test.command("summon minecraft:ender_pearl 4.5 -58 4.5 {Motion:[-0.1d,0.6d,0.35d]}");
		test.command("summon minecraft:firework_rocket -3.5 -58 9.5 {LifeTime:60}");
		look(0, 0);
		context.runOnClient(c -> Modules.PEARL_PREDICTION.setEnabled(true));
		context.runOnClient(c -> Modules.FIREWORK_SPOTS.setEnabled(true));
		context.waitTicks(4);
		shot("fx-pearl");
		check(client(c -> Modules.PEARL_PREDICTION.shown() == 1 && Modules.FIREWORK_SPOTS.count() == 1), "pearls and rockets are noticed");
		works(Modules.PEARL_PREDICTION, "pearl prediction");
		works(Modules.FIREWORK_SPOTS, "firework spots");
		reset(Modules.PEARL_PREDICTION);
		reset(Modules.FIREWORK_SPOTS);

		test.command("gamemode survival @p");
		test.command("effect give @p minecraft:fire_resistance 30 0 true");
		test.command("setblock 0 -60 0 minecraft:fire");
		context.runOnClient(c -> Modules.CUSTOM_FLAME.setEnabled(true));
		context.waitTicks(10);
		shot("fx-flame");
		works(Modules.CUSTOM_FLAME, "custom flame");
		test.command("setblock 0 -60 0 minecraft:air");
		reset(Modules.CUSTOM_FLAME);

		context.runOnClient(c -> Modules.HEAT_COLOR.setEnabled(true));
		test.command("summon minecraft:husk 0.5 -60 3.2 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
		context.waitFor(c -> husk(c) != null);
		attack();
		context.waitTicks(3);
		shot("fx-heat");
		works(Modules.HEAT_COLOR, "heat color");
		reset(Modules.HEAT_COLOR);
		for (Module module : List.of(Modules.NO_EXPLOSIONS, Modules.NO_BLOCK_ROTATION, Modules.NO_FLAME, Modules.SKIN_PROTECT)) {
			context.runOnClient(c -> module.setEnabled(true));
			context.waitTicks(5);
			works(module, module.name());
			reset(module);
		}
		test.command("kill @e[type=!player]");
		context.waitTicks(20);
	}

	private static String letters(String name) {
		return name.replaceAll("[^A-Za-z]", "_");
	}

	/** Every model and sound of the client exists and can be loaded. */
	void files() {
		context.runOnClient(c -> {
			for (String sound : List.of("menu.on", "menu.off", "menu.open", "menu.close", "menu.click", "menu.select", "menu.tick", "hit.click", "hit.bell", "hit.glass",
					"hit.bubble", "hit.laser", "hit.coin", "hit.bass", "hit.punch", "hit.pling", "hit.crystal", "kill")) {
				check(c.getSoundManager().getSoundEvent(de.novaclient.NovaClient.id(sound)) != null, "sound " + sound);
				SoundFx.play(sound, 0.2F, 1);
			}
			long missing = java.util.Arrays.stream(Model3d.values()).filter(model -> EffectsTest.class.getResource(
					"/assets/novaclient/models3d/" + model.name().toLowerCase(java.util.Locale.ROOT) + ".mesh") == null).count();
			check(missing == 0, "all 3D models are there");
		});
	}

	// Helpers

	private void prepare() {
		test.home();
		test.command("time set noon");
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		context.waitTicks(4);
	}

	private void look(float yaw, float pitch) {
		context.runOnClient(c -> {
			c.player.setYRot(yaw);
			c.player.setXRot(pitch);
			c.player.yBodyRot = yaw;
			c.player.yHeadRot = yaw;
		});
	}

	private void camera(CameraType type) {
		context.runOnClient(c -> c.options.setCameraType(type));
	}

	private void attack() {
		context.runOnClient(c -> {
			Entity target = husk(c);
			if (target != null) {
				c.gameMode.attack(c.player, target);
				c.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
			}
		});
	}

	private static Husk husk(Minecraft client) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof Husk husk && husk.isAlive()) {
				return husk;
			}
		}
		return null;
	}

	private void mode(Module module, String id, String option) {
		context.runOnClient(c -> {
			ModeSetting mode = (ModeSetting) module.settings().stream().filter((Setting<?> setting) -> setting.id().equals(id)).findFirst().orElseThrow();
			if (!mode.options().contains(option)) {
				throw new AssertionError(module.id() + " has no " + option);
			}
			mode.set(option);
		});
	}

	private void number(Module module, String id, double value) {
		context.runOnClient(c -> ((de.novaclient.setting.NumberSetting) module.settings().stream().filter((Setting<?> setting) -> setting.id().equals(id)).findFirst().orElseThrow()).set(value));
	}

	private void works(Module module, String what) {
		check(client(c -> module.isEnabled()), what + " works (" + context.computeOnClient(c -> Fx.shapes()) + " shapes)");
	}

	private void reset(Module module) {
		context.runOnClient(c -> module.restoreDefaults());
	}

	private boolean client(Predicate<Minecraft> condition) {
		return context.computeOnClient(condition::test);
	}

	private void check(boolean condition, String what) {
		test.check(condition, what);
	}

	private void shot(String name) {
		context.takeScreenshot(name);
	}
}
