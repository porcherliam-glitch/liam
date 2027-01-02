package de.novaclient.fx;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import de.novaclient.NovaClient;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Plays the songs of the client and songs (.ogg) out of a folder, and knows the lines of their texts (.lrc with the same name). */
public final class MusicPlayer {
	private static final Pattern TIME = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");

	/** The songs that come with the client. */
	public enum Included {
		NEON_DRIVE("Neon Drive", 104), NIGHT_RAIN("Night Rain", 78), STARDUST("Stardust", 60), PHANTOM("Phantom", 140), MORNING_FOREST("Morning Forest", 88), LAST_BOSS("Last Boss", 174);

		private final String title;
		private final int tempo;

		Included(String title, int tempo) {
			this.title = title;
			this.tempo = tempo;
		}

		public String title() {
			return title;
		}
	}

	/** @param file null for a song of the client */
	private record Track(String title, Path file, Included included) {
		private InputStream open() throws IOException {
			return file != null ? Files.newInputStream(file)
					: Minecraft.getInstance().getResourceManager().open(NovaClient.id("music/" + included.name().toLowerCase(Locale.ROOT) + ".ogg"));
		}
	}

	/** The game asks the sound for its data, which comes from the file instead of the resources. */
	private static final class Song extends AbstractSoundInstance implements FabricSoundInstance, TickableSoundInstance {
		private static final float SILENT = 0.01F;
		private final Track track;
		private boolean leaving;

		private Song(Track track) {
			super(NovaClient.id("music"), SoundSource.MASTER, SoundInstance.createUnseededRandom());
			this.track = track;
			this.volume = fade > 0 ? SILENT : loudness;
			this.relative = true;
			this.attenuation = Attenuation.NONE;
		}

		@Override
		public boolean isStopped() {
			return leaving && volume <= SILENT;
		}

		/** Goes softly to the wanted loudness, and out when another song begins. */
		@Override
		public void tick() {
			float goal = leaving ? SILENT : Math.max(SILENT, loudness);
			float step = fade <= 0 ? 1 : 0.05F / fade;
			volume += Mth.clamp(goal - volume, -step, step);
		}

		@Override
		public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeat) {
			try {
				return CompletableFuture.completedFuture(new JOrbisAudioStream(track.open()));
			} catch (IOException exception) {
				return CompletableFuture.failedFuture(exception);
			}
		}
	}

	private static List<Track> songs = List.of();
	private static int source;
	private static int index;
	private static Song playing;
	private static long started;
	private static float loudness = 0.6F;
	private static float fade;
	private static int ownTempo;
	private static Map<Float, String> lines = new TreeMap<>();

	private MusicPlayer() {
	}

	public static Path folder() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/music");
	}

	/** @param kind 0 for all songs, 1 only for those of the client, 2 only for the ones in the folder */
	public static void source(int kind) {
		source = kind;
	}

	/** Called every tick, so that the slider works while a song is running. */
	public static void set(float volume, float seconds, int tempo) {
		loudness = volume;
		fade = seconds;
		ownTempo = tempo;
	}

	/** Beats since the song began, or -1 if nobody knows its tempo. */
	public static float beats() {
		int tempo = playing == null ? 0 : playing.track.included == null ? ownTempo : playing.track.included.tempo;
		return tempo == 0 ? -1 : seconds() * tempo / 60;
	}

	/** 1 exactly on a beat, falling to 0 until the next one. */
	public static float pulse() {
		float beats = beats();
		if (beats < 0) {
			return 0;
		}
		float left = 1 - beats % 1;
		return left * left;
	}

	/** Looks for songs. Returns how many there are. */
	public static int scan() {
		List<Track> found = new ArrayList<>();
		if (source != 1) {
			try {
				Files.createDirectories(folder());
				try (Stream<Path> files = Files.list(folder())) {
					files.filter(file -> file.toString().toLowerCase(Locale.ROOT).endsWith(".ogg")).sorted().forEach(file -> {
						String name = file.getFileName().toString();
						found.add(new Track(name.substring(0, name.length() - 4), file, null));
					});
				}
			} catch (IOException exception) {
				NovaClient.LOGGER.warn("Could not read the music folder", exception);
			}
		}
		if (source != 2) {
			for (Included song : Included.values()) {
				found.add(new Track(song.title, null, song));
			}
		}
		songs = found;
		return songs.size();
	}

	/** Plays a certain song. */
	public static boolean play(String title, float volume) {
		stop();
		scan();
		for (int i = 0; i < songs.size(); i++) {
			if (songs.get(i).title.equals(title)) {
				index = i;
				return play(0, volume);
			}
		}
		return false;
	}

	/** Any other song. */
	public static boolean shuffle(float volume) {
		return play(songs.size() < 2 ? 1 : ThreadLocalRandom.current().nextInt(1, songs.size()), volume);
	}

	/** @param step 0 for the same song again, 1 for the next one, -1 for the one before */
	public static boolean play(int step, float volume) {
		stop();
		if (scan() == 0) {
			return false;
		}
		index = Math.floorMod(index + step, songs.size());
		Track track = songs.get(index);
		lines = track.file == null ? Map.of() : readLines(track.file);
		loudness = volume;
		playing = new Song(track);
		started = System.nanoTime();
		Minecraft.getInstance().getSoundManager().play(playing);
		return true;
	}

	public static void stop() {
		if (playing != null) {
			if (fade > 0 && seconds() > 1) {
				playing.leaving = true;
			} else {
				Minecraft.getInstance().getSoundManager().stop(playing);
			}
			playing = null;
		}
	}

	public static boolean isPlaying() {
		return playing != null;
	}

	/** True if the song came to its end. */
	public static boolean isOver() {
		return playing != null && seconds() > 2 && !Minecraft.getInstance().getSoundManager().isActive(playing);
	}

	public static float seconds() {
		return playing == null ? 0 : (System.nanoTime() - started) / 1.0E9F;
	}

	public static String title() {
		if (playing == null) {
			return "";
		}
		return playing.track.title;
	}

	/** The line of the text that belongs to this moment, or an empty text. */
	public static String line() {
		String now = "";
		for (Map.Entry<Float, String> entry : lines.entrySet()) {
			if (entry.getKey() > seconds()) {
				break;
			}
			now = entry.getValue();
		}
		return playing == null ? "" : now;
	}

	/** Seconds from the beginning of the current line to the next one. */
	public static float lineLength() {
		float begin = 0;
		for (float time : lines.keySet()) {
			if (time > seconds()) {
				return time - begin;
			}
			begin = time;
		}
		return 5;
	}

	/** Seconds since the current line began. */
	public static float lineAge() {
		float begin = 0;
		for (float time : lines.keySet()) {
			if (time > seconds()) {
				break;
			}
			begin = time;
		}
		return seconds() - begin;
	}

	/** Reads lines like "[01:23.45] Text". */
	public static Map<Float, String> parse(List<String> file) {
		Map<Float, String> result = new TreeMap<>();
		for (String line : file) {
			Matcher matcher = TIME.matcher(line);
			List<Float> times = new ArrayList<>();
			int end = 0;
			while (matcher.find()) {
				times.add(Integer.parseInt(matcher.group(1)) * 60 + Float.parseFloat(matcher.group(2)));
				end = matcher.end();
			}
			for (float time : times) {
				result.put(time, line.substring(end).trim());
			}
		}
		return result;
	}

	private static Map<Float, String> readLines(Path song) {
		String name = song.getFileName().toString();
		Path text = song.resolveSibling(name.substring(0, name.length() - 4) + ".lrc");
		if (!Files.exists(text)) {
			return Map.of();
		}
		try {
			return parse(Files.readAllLines(text));
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not read the text of a song", exception);
			return Map.of();
		}
	}
}
