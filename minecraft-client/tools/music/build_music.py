"""Composes and plays the songs of the client. Everything is calculated here, no recordings are used.

Usage: python build_music.py [names...]      (needs numpy, scipy and ffmpeg)
"""
import pathlib
import subprocess
import sys

import numpy as np
from scipy.signal import butter, fftconvolve, lfilter, sosfilt

RATE = 44100
OUT = pathlib.Path(__file__).resolve().parents[2] / 'src/main/resources/assets/novaclient/music'
NAMES = ['C', 'C#', 'D', 'D#', 'E', 'F', 'F#', 'G', 'G#', 'A', 'A#', 'B']


def pitch(name):
    """Frequency of a note such as 'A4' or 'F#3'."""
    number = NAMES.index(name[:-1]) + 12 * (int(name[-1]) + 1)
    return 440 * 2 ** ((number - 69) / 12)


def chord(text):
    return [pitch(name) for name in text.split()]


def seconds(length):
    return np.arange(int(length * RATE)) / RATE


def low(signal, cut, order=2):
    return sosfilt(butter(order, min(cut, RATE * 0.45), 'low', fs=RATE, output='sos'), signal)


def high(signal, cut, order=2):
    return sosfilt(butter(order, cut, 'high', fs=RATE, output='sos'), signal)


def band(signal, a, b, order=2):
    return sosfilt(butter(order, [a, b], 'band', fs=RATE, output='sos'), signal)


def envelope(length, attack, hold, release, total=None):
    """Rises, stays and fades; the release follows after the length."""
    n = int((total or length + release) * RATE) + 2
    t = np.arange(n) / RATE
    rise = np.clip(t / max(attack, 1e-4), 0, 1)
    rise = rise * rise * (3 - 2 * rise)
    fall = np.where(t > length, np.exp(-(t - length) / max(release, 1e-3) * 4), 1)
    return rise * fall * (hold + (1 - hold) * np.exp(-t * 3))


def balance(mixed, tone):
    """Brings the share of deep and bright tones close to what ears are used to, in soft steps."""
    n = mixed.shape[1]
    spectrum = np.fft.rfft(mixed, axis=1)
    f = np.fft.rfftfreq(n, 1 / RATE)
    power = (np.abs(spectrum) ** 2).sum(0)
    edges = 32 * 2 ** (np.arange(0, 28) / 3)
    middles = np.sqrt(edges[1:] * edges[:-1])
    have = np.array([power[(f >= a) & (f < b)].sum() for a, b in zip(edges, edges[1:])])
    # Every third of an octave about equally loud, a little warmth, less at both ends
    want = np.ones_like(middles)
    want *= 1 / (1 + (42 / middles) ** 4) * (1 + 0.9 * np.exp(-(np.log2(middles / 95) / 1.1) ** 2)) / (1 + (middles / 2600) ** 1.25) / (1 + (middles / tone) ** 6)
    have, want = have / have.sum(), want / want.sum()
    change = 10 * np.log10((want + 1e-7) / (have + 1e-7)) * 0.75
    change = np.clip(np.convolve(np.pad(change, 1, 'edge'), [0.25, 0.5, 0.25], 'valid'), -11, 10)
    curve = np.interp(np.log2(np.maximum(f, 20)), np.log2(middles), change)
    return np.fft.irfft(spectrum * 10 ** (curve / 20), n, axis=1)


class Song:
    """A stereo picture of the song with separate shares for room and pumping."""

    def __init__(self, tempo, bars, seed=1, swing=0.0, beats=4):
        self.beat = 60 / tempo
        self.bar = self.beat * beats
        self.length = self.bar * bars + 5
        n = int(self.length * RATE)
        self.dry = np.zeros((2, n))
        self.pump = np.zeros((2, n))
        self.wet = np.zeros((2, n))
        self.kicks = []
        self.swing = swing
        self.random = np.random.default_rng(seed)
        self.cache = {}

    def at(self, bar, beat=0.0):
        """Time of a place in the song; every second sixteenth comes a little later with swing."""
        part = round(beat * 4) % 2
        return bar * self.bar + beat * self.beat + part * self.swing * self.beat * 0.25

    def add(self, when, sound, volume=1.0, pan=0.0, room=0.0, pumped=False):
        start = int(when * RATE)
        if start < 0 or start >= self.dry.shape[1]:
            return
        if sound.ndim == 1:
            angle = (pan + 1) * np.pi / 4
            sound = np.stack([sound * np.cos(angle), sound * np.sin(angle)]) * 1.2
        end = min(self.dry.shape[1], start + sound.shape[1])
        piece = sound[:, :end - start] * volume
        (self.pump if pumped else self.dry)[:, start:end] += piece
        if room:
            self.wet[:, start:end] += piece * room

    def kept(self, key, make):
        if key not in self.cache:
            self.cache[key] = make()
        return self.cache[key]

    def kick(self, when, volume=1.0, **more):
        self.kicks.append(when)
        self.add(when, self.kept('kick' + str(more), lambda: kick(**more)), volume)

    def finish(self, name, room=2.4, wet=0.35, pump=0.0, loud=0.8, tone=16000, warm=1.25):
        t = np.arange(self.dry.shape[1]) / RATE
        duck = np.ones_like(t)
        if pump:
            for when in self.kicks:
                a = int(when * RATE)
                b = min(len(t), a + int(0.34 * RATE))
                duck[a:b] = np.minimum(duck[a:b], 1 - pump * np.exp(-(t[a:b] - t[a]) * 11))
        mixed = self.dry + self.pump * duck
        # A room of noise that fades, different on both sides
        n = int(room * RATE)
        fade = np.exp(-np.arange(n) / RATE * 6.2 / room)
        for side in range(2):
            impulse = low(high(self.random.normal(size=n) * fade, 240), 6500)
            impulse /= np.sqrt(np.sum(impulse ** 2))
            mixed[side] += fftconvolve(self.wet[side] * duck, impulse)[:mixed.shape[1]] * wet
        mixed = np.stack([low(high(side, 32), tone) for side in mixed])
        mixed = balance(mixed, tone)
        mixed /= np.percentile(np.abs(mixed), 99.7) + 1e-9
        mixed = np.tanh(mixed * warm) / np.tanh(warm)
        end = np.clip((self.length - t) / 4.5, 0, 1)
        mixed *= end * np.clip(t / 0.02, 0, 1) * loud
        OUT.mkdir(parents=True, exist_ok=True)
        target = OUT / (name + '.ogg')
        data = (np.clip(mixed.T, -1, 1) * 32000).astype('<i2').tobytes()
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(RATE), '-ac', '2', '-i', '-', '-c:a', 'libvorbis', '-q:a', '7',
                        '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', str(target)], input=data, check=True)
        print(f'{name}: {self.length:.0f} s, {target.stat().st_size / 1e6:.1f} MB')


# ---------------------------------------------------------------------- drums

NOISE = np.random.default_rng(7).normal(size=RATE * 6)


def kick(deep=46, punch=170, length=0.42, click=0.35):
    t = seconds(length)
    tone = np.sin(2 * np.pi * (deep * t + punch / 32 * (1 - np.exp(-t * 32))))
    return np.tanh(tone * np.exp(-t * 7.5) * 1.8) * 0.9 + high(NOISE[:len(t)], 2500) * np.exp(-t * 320) * click


def snare(tone=190, length=0.28, air=1.0):
    t = seconds(length)
    body = np.sin(2 * np.pi * tone * t * (1 + 0.5 * np.exp(-t * 60))) * np.exp(-t * 24)
    return body * 0.6 + band(NOISE[1000:1000 + len(t)], 1100, 8500) * np.exp(-t * 17) * 0.55 * air


def clap(length=0.3):
    t = seconds(length)
    bursts = sum(np.where(t >= d, np.exp(-(t - d) * (170 if d < 0.03 else 22)), 0) for d in (0, 0.011, 0.022, 0.033))
    return band(NOISE[3000:3000 + len(t)], 900, 5200) * bursts * 0.55


def hat(length=0.06, cut=7500):
    t = seconds(length * 3)
    return high(NOISE[9000:9000 + len(t)], cut, 4) * np.exp(-t / length * 2.2) * 0.45


def rim(length=0.08):
    t = seconds(length)
    return (np.sin(2 * np.pi * 1700 * t) + np.sin(2 * np.pi * 2400 * t)) * np.exp(-t * 85) * 0.35


def crash(length=2.6):
    t = seconds(length)
    return high(NOISE[20000:20000 + len(t)], 4200, 3) * np.exp(-t * 1.9) * 0.4


def riser(length):
    t = seconds(length)
    grow = t / length
    noise = np.resize(NOISE, len(t))
    return (band(noise, 400, 1400) * (1 - grow) + band(noise, 2500, 9000) * grow) * grow ** 2 * 0.5


# ---------------------------------------------------------------------- instruments

def saw(frequency, t, phase=0.0):
    """Sawtooth out of a limited number of partials, which does not whistle."""
    count = int(min(40, 9000 // frequency))
    wave = np.zeros_like(t)
    for k in range(1, count + 1):
        wave += np.sin(2 * np.pi * k * (frequency * t + phase)) / k * (1 if k % 2 else -1)
    return wave * 0.6


def pad(tones, length, cut=1800, attack=0.7, release=1.2, width=0.006, voices=3, brightness=0.25):
    """Many slightly different saws, soft and wide."""
    t = seconds(length + release)
    sides = []
    for side in (-1, 1):
        wave = np.zeros_like(t)
        for i, tone in enumerate(tones):
            for voice in range(voices):
                shift = (voice - (voices - 1) / 2) * width + side * width * 0.3
                wave += saw(tone * (1 + shift), t, (i * 0.37 + voice * 0.61 + side * 0.13) % 1)
        dark = low(wave, cut * 0.45)
        bright = low(wave, cut)
        move = 0.5 + 0.5 * np.sin(2 * np.pi * 0.11 * t + side)
        sides.append(dark * (1 - brightness * move) + bright * brightness * (0.4 + move))
    return np.stack(sides) * envelope(length, attack, 0.9, release, len(t) / RATE)[:len(t)] / (len(tones) * voices) * 1.3


def keys(frequency, length, hardness=1.0):
    """Electric piano."""
    t = seconds(length + 0.6)
    bell = np.sin(2 * np.pi * frequency * 14 * t) * np.exp(-t * 22) * 0.22 * hardness
    tine = np.sin(2 * np.pi * frequency * t + (1.1 * hardness) * np.exp(-t * 2.6) * np.sin(2 * np.pi * frequency * t) + bell)
    warm = np.sin(2 * np.pi * frequency * 2 * t) * np.exp(-t * 3.2) * 0.14
    trembling = 1 + 0.10 * np.sin(2 * np.pi * 4.6 * t)
    return (tine + warm) * envelope(length, 0.004, 0.35, 0.5, len(t) / RATE)[:len(t)] * trembling * 0.5


def piano(frequency, length, force=0.8):
    """Struck strings: higher partials fade sooner and are a little too high."""
    t = seconds(length + 1.0)
    wave = np.zeros_like(t)
    for k in range(1, int(min(16, 9000 // frequency)) + 1):
        stretched = frequency * k * np.sqrt(1 + 0.0004 * k * k)
        level = force ** (k * 0.45) / k ** 1.15 * (0.35 + abs(np.sin(np.pi * k * 0.13)))
        wave += level * np.sin(2 * np.pi * stretched * t + k) * np.exp(-t * (0.9 + 0.45 * k) * (frequency / 300) ** 0.4)
    knock = low(NOISE[:len(t)], 700) * np.exp(-t * 90) * 0.10
    return (wave + knock) * envelope(length, 0.002, 1, 0.5, len(t) / RATE)[:len(t)] * 0.55


def string(frequency, length, bright=0.5, seed=3):
    """Plucked string."""
    n = int((length + 0.8) * RATE)
    period = int(RATE / frequency)
    start = np.zeros(n)
    start[:period] = low(np.random.default_rng(seed).uniform(-1, 1, period), 1500 + 6500 * bright)
    feedback = np.zeros(period + 2)
    feedback[0] = 1
    damping = 0.4985 - 0.0008 * (frequency / 400)
    feedback[period] = -damping
    feedback[period + 1] = -damping
    wave = lfilter([1], feedback, start)
    fade = np.clip((n - np.arange(n)) / (0.5 * RATE), 0, 1)
    return high(wave, 70) * fade * 0.6


def bell(frequency, length=2.4):
    t = seconds(length)
    wave = np.zeros_like(t)
    for ratio, level, speed in ((1, 1, 1.6), (2.0, 0.55, 2.4), (3.01, 0.32, 3.4), (4.2, 0.20, 5), (5.43, 0.12, 7), (8.9, 0.05, 11)):
        wave += level * np.sin(2 * np.pi * frequency * ratio * t) * np.exp(-t * speed)
    return wave * np.clip(t / 0.003, 0, 1) * 0.35


def pluck(frequency, length, cut=3600, width=0.007):
    t = seconds(length + 0.25)
    wave = saw(frequency * (1 - width), t) + saw(frequency * (1 + width), t, 0.3) + 0.5 * saw(frequency * 0.5, t, 0.1)
    closed = low(wave, cut * 0.18)
    opened = low(wave, cut)
    sweep = np.exp(-t * 9)
    return (closed * (1 - sweep) + opened * sweep) * envelope(length, 0.003, 0.35, 0.2, len(t) / RATE)[:len(t)] * 0.33


def lead(frequency, length, cut=3200, glide=None):
    t = seconds(length + 0.3)
    f = np.full_like(t, frequency)
    if glide:
        f = frequency + (glide - frequency) * np.exp(-t * 26)
    f = f * (1 + 0.006 * np.sin(2 * np.pi * 5.3 * t) * np.clip((t - 0.18) * 4, 0, 1))
    phase = 2 * np.pi * np.cumsum(f) / RATE
    wave = sum(np.sin(phase * k) / k for k in range(1, int(min(24, 9000 // frequency)) + 1, 1))
    wave += 0.6 * sum(np.sin(phase * 1.005 * k + 1) / k for k in range(1, int(min(16, 9000 // frequency)) + 1, 2))
    return low(wave, cut) * envelope(length, 0.012, 0.85, 0.18, len(t) / RATE)[:len(t)] * 0.32


def bass(frequency, length, dirt=1.6, cut=900):
    t = seconds(length + 0.08)
    wave = np.sin(2 * np.pi * frequency * t) + 0.45 * saw(frequency, t) + 0.15 * np.sin(4 * np.pi * frequency * t)
    return low(np.tanh(wave * dirt), cut) * envelope(length, 0.005, 0.8, 0.05, len(t) / RATE)[:len(t)] * 0.6


def eight(frequency, length, glide=None, dirt=2.2):
    """Long, deep drum bass that may slide to another tone."""
    t = seconds(length + 0.1)
    f = np.full_like(t, frequency)
    if glide:
        f = glide + (frequency - glide) * np.exp(-np.clip(t - length * 0.45, 0, None) * 18)
    phase = 2 * np.pi * np.cumsum(f) / RATE + 5.5 * (1 - np.exp(-t * 38))
    return np.tanh(np.sin(phase) * dirt) * envelope(length, 0.003, 0.75, 0.07, len(t) / RATE)[:len(t)] * 0.62


def cowbell(frequency, length=0.30):
    t = seconds(length)
    wave = np.sign(np.sin(2 * np.pi * frequency * t)) + np.sign(np.sin(2 * np.pi * frequency * 1.481 * t))
    return np.tanh(band(wave, 420, 5200) * 1.4) * np.exp(-t * 9) * 0.42


def reese(frequency, length, speed=0.5):
    t = seconds(length + 0.06)
    wave = saw(frequency * 0.994, t) + saw(frequency * 1.006, t, 0.4) + np.sin(2 * np.pi * frequency * 0.5 * t)
    move = 0.5 + 0.5 * np.sin(2 * np.pi * speed * t)
    return np.tanh((low(wave, 320) * (1 - move) + low(wave, 1500) * move) * 1.5) * envelope(length, 0.006, 0.95, 0.04, len(t) / RATE)[:len(t)] * 0.5


# ---------------------------------------------------------------------- songs

def neon_drive():
    """Synthwave: pumping chords, running bass, a melody that sings."""
    song = Song(104, 62, seed=3)
    chords = ['A3 C4 E4 G4', 'F3 A3 C4 E4', 'C3 G3 C4 E4', 'G3 B3 D4 F#4']
    roots = ['A1', 'F1', 'C2', 'G1']
    melody = [('E5', 0, 1.5), ('D5', 1.5, .5), ('C5', 2, 1), ('A4', 3, 1), ('C5', 4, 1.5), ('D5', 5.5, .5), ('E5', 6, 2), ('G5', 8, 1.5), ('E5', 9.5, .5), ('D5', 10, 1), ('C5', 11, 1),
              ('D5', 12, 2), ('B4', 14, 1), ('G4', 15, 1)]
    second = [('A5', 0, .75), ('G5', .75, .75), ('E5', 1.5, 1.5), ('C5', 3, 1), ('F5', 4, .75), ('E5', 4.75, .75), ('C5', 5.5, 2.5), ('E5', 8, .75), ('G5', 8.75, .75), ('C6', 9.5, 2.5),
              ('B5', 12, 1), ('A5', 13, 1), ('G5', 14, 1), ('D5', 15, 1)]
    for bar in range(60):
        part = bar // 8
        tones = chord(chords[bar % 4])
        full = part not in (0, 4, 7)
        song.add(song.at(bar), song.kept(('pad', bar % 4), lambda: pad(tones, song.bar * 0.98, 2600, 0.05, 0.3, brightness=0.45)), 0.50 if full else 0.62, room=0.4, pumped=True)
        root = pitch(roots[bar % 4])
        if part > 0 and part != 4:
            for i in range(8):
                f = root * (2 if i % 2 else 1)
                song.add(song.at(bar, i / 2), song.kept(('bass', f), lambda: bass(f, song.beat * 0.42, 1.8, 1100)), 0.62, pumped=True)
        if part != 7:
            for i in range(16):
                f = tones[(0, 1, 2, 3, 2, 1, 3, 2)[i % 8]] * (2 if i % 4 < 2 else 4)
                song.add(song.at(bar, i / 4), song.kept(('arp', f), lambda: pluck(f, 0.12)), 0.20 if full else 0.16, pan=0.55 * np.sin(i * 0.8), room=0.5, pumped=True)
        if full:
            for beat in range(4):
                song.kick(song.at(bar, beat), 0.95)
                song.add(song.at(bar, beat + 0.5), song.kept('hat', lambda: hat(0.05)), 0.34, pan=0.2)
                for quarter in (0.25, 0.75):
                    song.add(song.at(bar, beat + quarter), song.kept('small', lambda: hat(0.02)), 0.16, pan=-0.25)
            for beat in (1, 3):
                song.add(song.at(bar, beat), song.kept('snare', lambda: snare(180, 0.36) + np.pad(clap(0.3), (0, int(0.06 * RATE)))), 0.62, room=0.75)
        if bar % 8 == 0 and part:
            song.add(song.at(bar), song.kept('crash', crash), 0.32, room=0.3)
        if bar % 8 == 7:
            song.add(song.at(bar), song.kept('riser', lambda: riser(song.bar)), 0.30, room=0.3)
    for start, notes in ((16, melody), (24, second), (40, melody), (48, second)):
        for turn in range(2):
            for name, beat, length in notes:
                f = pitch(name)
                sound = song.kept(('lead', f, length), lambda: lead(f, length * song.beat * 0.94))
                when = start * song.bar + (turn * 16 + beat) * song.beat
                song.add(when, sound, 0.42, pan=-0.12, room=0.55)
                song.add(when + song.beat * 0.75, sound, 0.12, pan=0.5, room=0.4)
    song.finish('neon_drive', room=2.2, wet=0.42, pump=0.62)


def night_rain():
    """Lo-fi: electric piano, soft drums behind the beat, rain on the window."""
    song = Song(78, 50, seed=5, swing=0.45)
    chords = ['F3 A3 C4 E4 G4', 'E3 G3 B3 D4', 'D3 F3 A3 C4 E4', 'C3 E3 G3 B3 D4', 'F3 A3 C4 E4 G4', 'E3 G#3 B3 D4', 'A3 C4 E4 G4 B4', 'A3 C4 E4 G4']
    roots = ['F2', 'E2', 'D2', 'C2', 'F2', 'E2', 'A1', 'G2']
    tune = [('E5', .5, 1), ('G5', 1.5, .5), ('A5', 2, 1.5), ('G5', 4.5, 1), ('D5', 5.5, 1.5), ('C5', 8.5, .5), ('E5', 9, 1), ('A4', 10, 1.5), ('B4', 12.5, 1), ('D5', 13.5, .5), ('G4', 14, 1.5)]
    for bar in range(48):
        tones = chord(chords[bar % 8])
        for hit, (beat, length, force) in enumerate(((0, 1.6, 1.0), (1.75, 0.6, 0.6), (2.5, 1.3, 0.8))):
            for i, tone in enumerate(tones):
                song.add(song.at(bar, beat) + i * 0.012 + song.random.uniform(0, 0.008), song.kept(('keys', tone, hit), lambda: keys(tone, length * song.beat, force)),
                         0.24 * force, pan=(i - 2) * 0.16, room=0.35)
        if bar >= 4:
            root = pitch(roots[bar % 8])
            for beat, length, factor in ((0, 1.3, 1), (1.5, 0.4, 1), (2.5, 1.0, 1.5 if bar % 2 else 1)):
                song.add(song.at(bar, beat), song.kept(('bass', root, factor), lambda: bass(root * factor, length * song.beat, 1.1, 420)), 0.62)
        if bar >= 8 and not 32 <= bar < 36:
            for beat in (0, 1.75, 2.5) if bar % 2 else (0, 2.5):
                song.kick(song.at(bar, beat), 0.72, deep=50, punch=110, click=0.12)
            for beat in (1, 3):
                song.add(song.at(bar, beat) + 0.014, song.kept('snare', lambda: low(snare(170, 0.24, 0.9) + np.pad(rim(), (0, int(0.16 * RATE))), 5200)), 0.44, room=0.3)
            for i in range(8):
                song.add(song.at(bar, i / 2) + song.random.uniform(0, 0.012), song.kept('hat', lambda: low(hat(0.035, 6000), 9000)), 0.26 if i % 2 else 0.17, pan=0.3)
    for start in (8, 16, 24, 36, 40):
        for name, beat, length in tune:
            f = pitch(name) * (1 if start != 24 else 0.5)
            sound = song.kept(('tune', f, length), lambda: bell(f, 1.6) * 0.5 + np.resize(np.pad(keys(f, length * song.beat, 0.7), (0, RATE * 2)), int(1.6 * RATE)))
            song.add(song.at(start) + beat * song.beat, sound, 0.28, pan=0.25, room=0.8)
    # Rain and the crackle of an old record
    t = np.arange(song.dry.shape[1]) / RATE
    for side in range(2):
        rain = band(song.random.normal(size=len(t)), 900, 7000) * (0.020 + 0.006 * np.sin(2 * np.pi * 0.07 * t + side))
        drops = np.zeros(len(t))
        places = song.random.integers(0, len(t), 2600)
        drops[places] = song.random.uniform(0.1, 1, len(places)) ** 3
        song.dry[side] += rain + band(drops, 1500, 9000) * 0.9
    song.finish('night_rain', room=1.8, wet=0.34, pump=0.18, tone=9500, warm=1.1)


def stardust():
    """Ambient: wide chords that breathe and bells far away."""
    song = Song(60, 38, seed=11)
    chords = ['D3 A3 D4 F#4 A4 E5', 'B2 F#3 B3 D4 F#4 C#5', 'G2 D3 B3 D4 F#4 A4', 'A2 E3 A3 C#4 E4 B4', 'D3 A3 D4 F#4 A4 E5', 'F#3 C#4 E4 A4 C#5', 'G2 D3 G3 B3 D4 F#4', 'E3 B3 E4 G4 B4 F#5', 'A2 E3 A3 D4 E4 B4']
    scale = ['D5', 'E5', 'F#5', 'A5', 'B5', 'D6', 'E6', 'F#6']
    for i in range(18):
        tones = chord(chords[i % 9])
        song.add(song.at(i * 2), pad(tones, song.bar * 2.05, 1500 + 900 * np.sin(i / 17 * np.pi), 2.6, 3.4, 0.0045, 3, 0.35), 0.72, room=0.55)
        song.add(song.at(i * 2), low(np.sin(2 * np.pi * tones[0] / 2 * seconds(song.bar * 2.4)), 200) * envelope(song.bar * 2, 2, 1, 2, song.bar * 2.4)[:len(seconds(song.bar * 2.4))], 0.20)
        place = 3
        for k in range(song.random.integers(5, 9)):
            place = int(np.clip(place + song.random.integers(-2, 3), 0, 7))
            f = pitch(scale[place])
            when = song.at(i * 2) + (1 + k) * song.beat * 0.9 + song.random.uniform(0, 0.3)
            pan = song.random.uniform(-0.8, 0.8)
            sound = song.kept(('bell', f), lambda: bell(f, 3.2))
            for echo in range(4):
                song.add(when + echo * song.beat * 0.75, sound, 0.20 * 0.45 ** echo, pan=pan * (-1) ** echo, room=1.0)
        if i >= 4:
            for k, name in enumerate(('D4', 'F#4', 'A4', 'E4') if i % 2 else ('A3', 'E4', 'F#4', 'D4')):
                f = pitch(name)
                song.add(song.at(i * 2, k * 2 + 0.5), song.kept(('piano', f), lambda: piano(f, 1.8, 0.62)), 0.34, pan=-0.3 + 0.2 * k, room=0.9)
    song.finish('stardust', room=5.0, wet=0.75, loud=0.8, tone=12000, warm=0.9)


def phantom():
    """Phonk: cowbells, sliding deep bass and hard drums for fights."""
    song = Song(140, 84, seed=21)
    riff = [('D5', 0), ('D5', .75), ('F5', 1.5), ('D5', 2), ('C5', 2.75), ('D5', 3.5), ('A4', 4), ('D5', 4.75), ('G5', 5.5), ('F5', 6), ('D5', 6.75), ('C5', 7.5)]
    other = [('A5', 0), ('G5', .75), ('F5', 1.5), ('G5', 2), ('D5', 2.75), ('F5', 3.5), ('D5', 4), ('C5', 4.75), ('D5', 5.5), ('A4', 6), ('C5', 6.75), ('D5', 7.5)]
    deep = [('D2', 0, 1.4, None), ('D2', 1.5, .9, None), ('D2', 2.75, 1.1, 'F2'), ('A#1', 4, 1.4, None), ('A#1', 5.5, .9, 'C2'), ('C2', 6.75, 1.1, 'D2')]
    for bar in range(0, 80, 2):
        part = bar // 16
        quiet = bar < 8 or 48 <= bar < 56
        notes = other if (bar // 8) % 2 and bar >= 16 else riff
        for name, beat in notes:
            f = pitch(name)
            sound = song.kept(('cow', f), lambda: cowbell(f))
            song.add(song.at(bar) + beat * song.beat, sound, 0.40, pan=-0.15, room=0.45)
            song.add(song.at(bar) + (beat + 0.75) * song.beat, sound, 0.10, pan=0.6, room=0.3)
        tones = chord('D3 A3 D4 F4' if bar % 4 == 0 else 'A#2 F3 A#3 D4')
        song.add(song.at(bar), song.kept(('pad', bar % 4), lambda: pad(tones, song.bar * 2, 900, 0.4, 0.6, brightness=0.3)), 0.34, room=0.5, pumped=True)
        if not quiet:
            for name, beat, length, slide in deep:
                f = pitch(name)
                song.add(song.at(bar) + beat * song.beat, song.kept(('eight', name, length, slide), lambda: eight(f, length * song.beat, pitch(slide) if slide else None)), 0.66, pumped=True)
            for k in range(2):
                for beat in (0, 1.5, 2.75):
                    song.kick(song.at(bar + k, beat), 0.92, deep=44, punch=210)
                song.add(song.at(bar + k, 2), song.kept('clap', lambda: clap(0.32) + np.pad(snare(210, 0.25), (0, int(0.07 * RATE)))), 0.66, room=0.4)
                for i in range(16):
                    if i % 2 == 0 or part > 1 and i in (7, 13, 15):
                        song.add(song.at(bar + k, i / 4), song.kept('hat', lambda: hat(0.028)), 0.30 if i % 4 else 0.22, pan=0.25 * (-1) ** i)
                if bar % 8 == 6 and k:
                    for i in range(6):
                        song.add(song.at(bar + k, 3) + i * song.beat / 6, song.kept('hat', lambda: hat(0.028)), 0.16 + 0.04 * i, pan=-0.3 + 0.12 * i)
        if bar % 16 == 14 or bar == 6:
            song.add(song.at(bar), song.kept('riser', lambda: riser(song.bar * 2)), 0.34, room=0.3)
        if bar % 16 == 0 and bar or bar == 8:
            song.add(song.at(bar), song.kept('crash', crash), 0.36, room=0.3)
    song.finish('phantom', room=1.6, wet=0.34, pump=0.55, warm=1.9)


def morning_forest():
    """Calm guitar picking with piano and soft strings."""
    song = Song(88, 50, seed=33)
    chords = ['G2 D3 G3 B3 D4 G4', 'E3 G3 B3 E4 G4 B4', 'C3 G3 C4 E4 G4 C5', 'D3 A3 D4 F#4 A4 D5']
    other = ['C3 G3 C4 E4 G4 C5', 'G2 D3 G3 B3 D4 G4', 'A2 E3 A3 C4 E4 A4', 'D3 A3 D4 F#4 A4 D5']
    tune = [('B4', 0, 1.5), ('D5', 1.5, .5), ('G5', 2, 2), ('F#5', 4, 1), ('E5', 5, 1), ('B4', 6, 2), ('C5', 8, 1.5), ('E5', 9.5, .5), ('G5', 10, 2), ('A5', 12, 1), ('F#5', 13, 1), ('D5', 14, 2)]
    for bar in range(48):
        part = bar // 8
        tones = chord((other if part in (2, 4) else chords)[bar % 4])
        for i, k in enumerate((0, 2, 3, 4, 1, 3, 5, 3)):
            f = tones[k]
            song.add(song.at(bar, i / 2) + song.random.uniform(0, 0.010), song.kept(('string', f), lambda: string(f, 2.2, 0.55, int(f))), 0.34 if i % 4 else 0.44, pan=-0.35 + 0.08 * k, room=0.3)
        if part >= 1:
            song.add(song.at(bar), song.kept(('strings', part in (2, 4), bar % 4), lambda: pad(tones[1:5], song.bar, 1700, 0.9, 1.0, 0.005, 3, 0.3)), 0.34, room=0.6)
        if part >= 2 and part != 5:
            song.add(song.at(bar), song.kept(('bass', tones[0]), lambda: bass(tones[0] / 2, song.beat * 1.8, 0.9, 380)), 0.48)
            song.add(song.at(bar, 2), song.kept(('bass', tones[0]), lambda: bass(tones[0] / 2, song.beat * 1.8, 0.9, 380)), 0.36)
            for beat in range(4):
                song.add(song.at(bar, beat + 0.5), song.kept('shaker', lambda: band(hat(0.05, 5000), 5000, 11000)), 0.30, pan=0.4)
            song.kick(song.at(bar), 0.42, deep=52, punch=70, click=0.05)
            song.kick(song.at(bar, 2.5), 0.32, deep=52, punch=70, click=0.05)
    for start in (8, 16, 32, 36, 40):
        for name, beat, length in tune:
            f = pitch(name)
            song.add(song.at(start) + beat * song.beat, song.kept(('piano', f, length), lambda: piano(f, length * song.beat * 1.1, 0.72)), 0.48, pan=0.2, room=0.55)
    song.finish('morning_forest', room=2.6, wet=0.40, tone=14000, warm=0.95)


def last_boss():
    """Drum and bass: broken beat, growling bass, a dark choir."""
    song = Song(174, 104, seed=44)
    chords = ['E3 B3 E4 G4', 'C3 G3 C4 E4', 'A2 E3 A3 C4', 'B2 F#3 B3 D#4']
    roots = ['E1', 'C1', 'A1', 'B1']
    line = [('E5', 0, 3), ('F#5', 3, 1), ('G5', 4, 3), ('E5', 7, 1), ('C5', 8, 3), ('E5', 11, 1), ('D#5', 12, 4)]
    for bar in range(100):
        part = bar // 16
        full = part in (1, 2, 4, 5)
        tones = chord(chords[bar // 2 % 4])
        root = pitch(roots[bar // 2 % 4])
        if bar % 2 == 0:
            song.add(song.at(bar), song.kept(('choir', bar // 2 % 4), lambda: pad(tones + [tones[0] * 4], song.bar * 2, 2100, 0.25, 0.5, 0.008, 3, 0.4)), 0.46, room=0.6, pumped=True)
        for i in range(8):
            f = tones[(0, 2, 1, 3, 2, 3, 1, 2)[i]] * 4
            song.add(song.at(bar, i / 2), song.kept(('arp', f), lambda: pluck(f, 0.10, 4500)), 0.16, pan=0.5 * np.cos(i), room=0.5, pumped=True)
        if full:
            for beat, length in ((0, 1.4), (1.5, 0.9), (2.5, 1.4)):
                f = root * (2 if beat == 1.5 and bar % 2 else 1) * 2
                song.add(song.at(bar, beat), song.kept(('reese', f, length), lambda: reese(f, length * song.beat * 0.96, 1 / (length * song.beat))), 0.58, pumped=True)
            for beat in (0, 2.5) if bar % 4 != 3 else (0, 1.75, 2.5):
                song.kick(song.at(bar, beat), 0.95, deep=50, punch=190, length=0.30)
            for beat in (1, 3):
                song.add(song.at(bar, beat), song.kept('snare', lambda: snare(215, 0.24, 1.2)), 0.80, room=0.35)
            for beat in (1.75, 2.25, 3.75):
                song.add(song.at(bar, beat), song.kept('ghost', lambda: snare(215, 0.14, 0.9)), 0.15)
            for i in range(8):
                song.add(song.at(bar, i / 2), song.kept('hat', lambda: hat(0.045)), 0.30 if i % 2 else 0.20, pan=0.25)
        elif part == 3 and bar % 2 == 0:
            song.kick(song.at(bar), 0.8, deep=42, punch=90, length=0.8)
        if bar % 16 == 12:
            song.add(song.at(bar), song.kept('riser', lambda: riser(song.bar * 4)), 0.42, room=0.35)
        if bar % 16 == 0 and bar:
            song.add(song.at(bar), song.kept('crash', crash), 0.40, room=0.4)
    for start in (16, 32, 64, 80):
        for turn in range(4):
            for name, beat, length in line:
                f = pitch(name) * (2 if turn > 1 else 1)
                song.add(song.at(start) + (turn * 16 + beat) * song.beat, song.kept(('lead', f, length), lambda: lead(f, length * song.beat * 0.95, 3800, f * 0.94)), 0.34, pan=0.1 * (-1) ** turn,
                         room=0.6)
    song.finish('last_boss', room=2.4, wet=0.40, pump=0.5, warm=1.8)


SONGS = {song.__name__: song for song in (neon_drive, night_rain, stardust, phantom, morning_forest, last_boss)}

if __name__ == '__main__':
    for key in sys.argv[1:] or SONGS:
        SONGS[key]()
