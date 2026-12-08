#!/usr/bin/env python3
# Makes the sounds of the app, from nothing but code: royalty-free, the same at every run.
# Writes AAC files (afconvert, macOS) into the Compose resources of shared.
# Usage: scripts/generate_sounds.py
import math, os, random, struct, subprocess, tempfile, wave

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = f"{ROOT}/shared/src/commonMain/composeResources/files/sounds"
RATE = 22050
random.seed(2026)


def silence(seconds):
    return [0.0] * int(seconds * RATE)


def add(buffer, sound, at=0.0, gain=1.0):
    start = int(at * RATE)
    for i, value in enumerate(sound):
        if start + i < len(buffer):
            buffer[start + i] += value * gain
    return buffer


def tone(freq, seconds, partials=((1.0, 1.0),), attack=0.005, decay=None, glide_to=None):
    """A tone of partials (ratio, gain), with a short attack and an exponential decay (time to -60 dB)."""
    n = int(seconds * RATE)
    out = []
    phases = [0.0] * len(partials)
    for i in range(n):
        t = i / RATE
        f = freq if glide_to is None else freq * (glide_to / freq) ** (t / seconds)
        env = min(1.0, t / attack) if attack > 0 else 1.0
        if decay:
            env *= 10 ** (-3 * t / decay)
        value = 0.0
        for k, (ratio, gain) in enumerate(partials):
            phases[k] += 2 * math.pi * f * ratio / RATE
            value += gain * math.sin(phases[k])
        out.append(value * env)
    return out


def noise(seconds, cutoff=800.0):
    """Noise through a one-pole low-pass filter."""
    a = 1 - math.exp(-2 * math.pi * cutoff / RATE)
    y = 0.0
    out = []
    for _ in range(int(seconds * RATE)):
        y += a * (random.uniform(-1, 1) - y)
        out.append(y)
    return out


def normalized(buffer, peak):
    top = max(abs(v) for v in buffer) or 1.0
    return [v * peak / top for v in buffer]


def faded(buffer, seconds):
    n = int(seconds * RATE)
    for i in range(min(n, len(buffer))):
        buffer[len(buffer) - 1 - i] *= i / n
    return buffer


BELL = ((1.0, 1.0), (2.0, 0.45), (3.0, 0.25), (4.2, 0.12))
CHURCH_BELL = ((0.5, 0.5), (1.0, 1.0), (1.19, 0.6), (1.5, 0.45), (2.0, 0.4), (2.52, 0.25), (3.0, 0.15))
GONG = ((1.0, 1.0), (2.32, 0.7), (3.81, 0.45), (5.17, 0.3), (6.8, 0.18))


def mission_solved():
    out = silence(1.2)
    add(out, tone(659.25, 1.0, BELL, decay=0.7), 0.0, 0.8)
    add(out, tone(880.0, 1.0, BELL, decay=0.9), 0.12)
    return normalized(out, 0.8)


def last_minute():
    out = silence(1.8)
    for i, at in enumerate((0.0, 0.45, 0.9)):
        add(out, tone(1046.5, 0.25, ((1.0, 1.0), (3.0, 0.3)), decay=0.12), at, 0.7)
        add(out, tone(110.0, 0.4, ((1.0, 1.0), (2.0, 0.4)), decay=0.3), at, 0.9)
    add(out, tone(523.25, 0.6, ((1.0, 1.0), (2.0, 0.3)), decay=0.5, glide_to=698.46), 1.2, 0.5)
    return normalized(out, 0.8)


def victory():
    out = silence(2.8)
    for i, freq in enumerate((523.25, 659.25, 783.99, 1046.5)):
        add(out, tone(freq, 2.4 - i * 0.15, BELL, decay=1.8), i * 0.14, 0.7)
    add(out, tone(261.63, 2.0, ((1.0, 1.0), (2.0, 0.5), (3.0, 0.2)), attack=0.05, decay=1.6), 0.42, 0.5)
    return normalized(faded(out, 0.4), 0.8)


def defeat():
    out = silence(2.8)
    for i, freq in enumerate((196.0, 155.56, 130.81)):
        add(out, tone(freq, 1.6, ((1.0, 1.0), (2.0, 0.5), (3.0, 0.3), (4.0, 0.15)), attack=0.03, decay=1.4), i * 0.45, 0.7)
    return normalized(faded(out, 0.5), 0.75)


def intro_gong():
    out = silence(5.0)
    add(out, noise(0.08, cutoff=3000.0), 0.0, 0.4)
    add(out, tone(98.0, 5.0, GONG, attack=0.02, decay=4.5), 0.0)
    return normalized(faded(out, 0.6), 0.85)


def intro_suspense():
    out = silence(5.0)
    swell = noise(4.0, cutoff=900.0)
    for i in range(len(swell)):
        swell[i] *= (i / len(swell)) ** 2
    add(out, swell, 0.0, 0.7)
    rise = tone(110.0, 4.0, ((1.0, 1.0), (1.5, 0.4), (2.0, 0.3)), attack=3.5, glide_to=220.0)
    add(out, rise, 0.0, 0.6)
    add(out, tone(55.0, 1.0, ((1.0, 1.0), (2.0, 0.5)), decay=0.8), 4.0, 1.0)
    add(out, noise(0.15, cutoff=2500.0), 4.0, 0.6)
    return normalized(faded(out, 0.3), 0.85)


def intro_bells():
    out = silence(5.5)
    for at in (0.0, 1.3, 2.6):
        add(out, tone(392.0, 2.9, CHURCH_BELL, attack=0.003, decay=2.6), at, 0.7)
    return normalized(faded(out, 0.6), 0.85)


def countdown():
    # A short low knock under a high tick: a second struck before the game starts
    out = silence(0.5)
    add(out, tone(80.0, 0.3, ((1.0, 1.0), (2.0, 0.4)), attack=0.002, decay=0.2), 0.0, 0.9)
    add(out, tone(1568.0, 0.12, ((1.0, 1.0), (2.76, 0.3)), attack=0.001, decay=0.06), 0.0, 0.5)
    return normalized(faded(out, 0.1), 0.8)


SOUNDS = {
    "mission_solved": mission_solved,
    "last_minute": last_minute,
    "victory": victory,
    "defeat": defeat,
    "intro_gong": intro_gong,
    "intro_suspense": intro_suspense,
    "intro_bells": intro_bells,
    # Last: each sound draws its noise from the same seeded stream, which a sound added before the
    # others would shift
    "countdown": countdown,
}


def write_wav(path, samples):
    with wave.open(path, "wb") as file:
        file.setnchannels(1)
        file.setsampwidth(2)
        file.setframerate(RATE)
        file.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32767)) for v in samples))


os.makedirs(OUT, exist_ok=True)
with tempfile.TemporaryDirectory() as tmp:
    for name, make in SOUNDS.items():
        wav = f"{tmp}/{name}.wav"
        write_wav(wav, make())
        subprocess.run(["afconvert", "-f", "m4af", "-d", "aac", "-b", "64000", wav, f"{OUT}/{name}.m4a"], check=True)
        print(name, os.path.getsize(f"{OUT}/{name}.m4a"))
