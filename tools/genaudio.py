#!/usr/bin/env python3
"""Synthesise Tawam's audio. Nothing here is sampled from anywhere: every sound is
built from oscillators and filtered noise in this file, so the whole audio set is
original and free of third-party rights.

    python3 tools/genaudio.py sfx     -> app/res/raw/near.wav, app/res/raw/start.wav
    python3 tools/genaudio.py music   -> app/res/raw/music1..5.ogg (needs ffmpeg+libvorbis)

The eight effects shipped since 1.0 (tap, die, clear, shard, key, star, unlock, win,
tick) are synthesised tones of the same kind and are committed in app/res/raw.

Music: one seamless loop per world. Each loop is a whole number of bars, rendered
with a tail and then folded back onto the start, so the last note's release becomes
the first note's attack and the loop point cannot be heard.
"""
import math
import os
import struct
import subprocess
import sys
import wave

import numpy as np

SR = 22050
RAW = os.path.join(os.path.dirname(__file__), "..", "app", "res", "raw")


# ---------------------------------------------------------------- helpers

def env(n, attack, decay, sustain=0.0, release=0.0):
    """Attack / exponential decay envelope, in samples."""
    t = np.arange(n) / SR
    a = np.clip(t / max(attack, 1e-4), 0.0, 1.0)
    if release > 0:
        sus = 1.0 - decay * np.clip((t - attack) / max(release, 1e-4), 0.0, 1.0)
        e = np.minimum(a, np.clip(sus, 0.0, 1.0))
    else:
        e = a * (sustain + (1.0 - sustain) * np.exp(-t / max(decay, 1e-4)))
    return e


def tone(freq, dur, amp=1.0, attack=0.004, decay=0.18, harmonics=(1.0, 0.32, 0.14),
         detune=0.0, sustain=0.0):
    n = int(dur * SR)
    t = np.arange(n) / SR
    x = np.zeros(n)
    for i, h in enumerate(harmonics):
        if h <= 0:
            continue
        f = freq * (i + 1) * (1.0 + detune)
        x += h * np.sin(2 * math.pi * f * t + i * 0.7)
    return amp * x * env(n, attack, decay, sustain)


def noise(dur, amp=1.0, attack=0.002, decay=0.05, seed=1, highpass=True):
    n = int(dur * SR)
    rng = np.random.default_rng(seed)
    x = rng.standard_normal(n)
    if highpass:
        x = np.diff(np.concatenate(([0.0], x)))
    return amp * x * env(n, attack, decay)


def sweep_noise(dur, f0, f1, amp=1.0, seed=3, q=6.0):
    """Noise through a one-pole resonator whose centre glides from f0 to f1."""
    n = int(dur * SR)
    rng = np.random.default_rng(seed)
    src = rng.standard_normal(n)
    out = np.zeros(n)
    y1 = y2 = 0.0
    for i in range(n):
        f = f0 + (f1 - f0) * (i / n)
        w = 2 * math.pi * f / SR
        r = math.exp(-w / (2 * q))
        a1 = 2 * r * math.cos(w)
        a2 = -r * r
        y = (1 - r) * src[i] + a1 * y1 + a2 * y2
        y2, y1 = y1, y
        out[i] = y
    return amp * out * env(n, 0.006, dur * 0.45)


def mix(*parts):
    n = max(len(p) for p in parts)
    out = np.zeros(n)
    for p in parts:
        out[:len(p)] += p
    return out


def write_wav(path, x, sr=SR):
    peak = float(np.max(np.abs(x))) or 1.0
    x = x / peak * 0.88
    data = np.clip(x * 32767.0, -32768, 32767).astype("<i2")
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(sr)
        w.writeframes(data.tobytes())
    return len(x) / sr, peak


# ---------------------------------------------------------------- effects

def sfx():
    os.makedirs(RAW, exist_ok=True)

    # a near miss: air rushing past, then a small bright ping as the edge goes by
    near = mix(
        sweep_noise(0.20, 900, 4200, amp=0.55, seed=7),
        tone(2350, 0.13, amp=0.18, attack=0.001, decay=0.05, harmonics=(1.0, 0.2)),
    )
    d, _ = write_wav(os.path.join(RAW, "near.wav"), near)

    # a level opening: a soft rising fifth that settles
    start = mix(
        tone(523.25, 0.42, amp=0.30, attack=0.010, decay=0.16, harmonics=(1.0, 0.25, 0.08)),
        tone(783.99, 0.40, amp=0.22, attack=0.055, decay=0.16, harmonics=(1.0, 0.22, 0.06)),
        tone(1046.5, 0.34, amp=0.10, attack=0.090, decay=0.13, harmonics=(1.0, 0.15)),
    )
    d2, _ = write_wav(os.path.join(RAW, "start.wav"), start)
    print("near.wav %.2fs   start.wav %.2fs" % (d, d2))


# ---------------------------------------------------------------- music

WORLDS = [
    # bpm, root (midi), minor, arp rate, pad amp, arp amp, bells, shaker, bass, bright
    dict(bpm=82, root=60, minor=False, arp=2, pad=0.115, arpA=0.105, bell=False, shk=False, bass=False, bright=1.0),
    dict(bpm=90, root=62, minor=False, arp=2, pad=0.105, arpA=0.115, bell=False, shk=False, bass=False, bright=1.15),
    dict(bpm=74, root=65, minor=False, arp=4, pad=0.120, arpA=0.070, bell=True, shk=False, bass=False, bright=0.85),
    dict(bpm=96, root=67, minor=False, arp=4, pad=0.100, arpA=0.105, bell=False, shk=True, bass=False, bright=1.30),
    dict(bpm=86, root=64, minor=True, arp=2, pad=0.115, arpA=0.095, bell=False, shk=False, bass=True, bright=0.95),
]

MAJOR = [[0, 4, 7, 12], [-3, 0, 4, 9], [5, 9, 12, 16], [7, 11, 14, 19]]
MINOR = [[0, 3, 7, 12], [-4, 0, 3, 8], [-2, 2, 5, 9], [7, 10, 14, 19]]


def hz(midi):
    return 440.0 * 2.0 ** ((midi - 69) / 12.0)


def music_track(cfg, bars=8, seed=0):
    """One loop. Oscillator frequencies are quantised so a whole number of cycles fits
    the loop, and the loop is taken from the second repetition, so the last sample hands
    over to the first exactly: no fade, no click, no tail to trim."""
    beat = 60.0 / cfg["bpm"]
    bar = 4 * beat
    total = bars * bar
    n = int(total * SR)
    tail = int(2.0 * SR)
    buf = np.zeros(2 * n + tail)
    chords = MINOR if cfg["minor"] else MAJOR
    root = cfg["root"]

    def q(f):
        """Nearest frequency that completes whole cycles in one loop of n samples."""
        return max(1.0, round(f * n / SR)) * SR / n

    def put(x, at):
        i = int(at * SR)
        j = min(len(buf), i + len(x))
        buf[i:j] += x[:j - i]

    for rep in range(2):
        base = rep * total
        for b in range(bars):
            ch = chords[(b // 2) % len(chords)]
            at = base + b * bar
            for k, semi in enumerate(ch):
                v = tone(q(hz(root + semi)), bar * 2.4, amp=cfg["pad"] / (1.0 + k * 0.45),
                         attack=0.55 + k * 0.06, decay=1.4, sustain=0.55,
                         harmonics=(1.0, 0.22 * cfg["bright"], 0.09 * cfg["bright"]),
                         detune=0.0016)
                put(v, at + k * 0.035)

        step = bar / (4.0 * cfg["arp"])
        i = 0
        while i * step < total:
            b = int(i * step / bar)
            ch = chords[(b // 2) % len(chords)]
            semi = ch[i % len(ch)] + 12
            accent = 1.0 if i % cfg["arp"] == 0 else 0.62
            put(tone(q(hz(root + semi)), 0.55, amp=cfg["arpA"] * accent, attack=0.004, decay=0.13,
                     harmonics=(1.0, 0.30, 0.10)), base + i * step)
            i += 1

        if cfg["bell"]:
            for b in range(bars):
                ch = chords[(b // 2) % len(chords)]
                semi = ch[(b * 3) % len(ch)] + 24
                put(tone(q(hz(root + semi)), 1.9, amp=0.055, attack=0.006, decay=0.55,
                         harmonics=(1.0, 0.12, 0.05)), base + b * bar + 2 * beat)

        if cfg["shk"]:
            for i in range(int(total / (beat / 2))):
                put(noise(0.045, amp=0.030 if i % 2 else 0.045, decay=0.012, seed=100 + i),
                    base + i * beat / 2)

        if cfg["bass"]:
            for b in range(bars):
                ch = chords[(b // 2) % len(chords)]
                f = q(hz(root + ch[0] - 12))
                put(tone(f, 0.9, amp=0.100, attack=0.010, decay=0.22, harmonics=(1.0, 0.18, 0.05)),
                    base + b * bar)
                put(tone(f, 0.9, amp=0.070, attack=0.010, decay=0.20, harmonics=(1.0, 0.12)),
                    base + b * bar + 2.5 * beat)

    x = buf[n:2 * n].copy()
    x = np.tanh(x * 1.15) / math.tanh(1.15)
    return x


def music():
    os.makedirs(RAW, exist_ok=True)
    for i, cfg in enumerate(WORLDS):
        x = music_track(cfg, bars=8, seed=i)
        tmp = "/tmp/music%d.wav" % (i + 1)
        dur, peak = write_wav(tmp, x)
        out = os.path.join(RAW, "music%d.ogg" % (i + 1))
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp,
                        "-c:a", "libvorbis", "-q:a", "2", "-ar", str(SR), "-ac", "1", out], check=True)
        size = os.path.getsize(out)
        # loop seam continuity: how far the two ends are from meeting
        seam = abs(float(x[0]) - float(x[-1]))
        rms = float(np.sqrt(np.mean(x ** 2)))
        print("music%d.ogg  %.1fs  %d KB  seam %.4f  peak %.2f  rms %.3f"
              % (i + 1, dur, size // 1024, seam, peak, rms))


if __name__ == "__main__":
    what = sys.argv[1] if len(sys.argv) > 1 else "all"
    if what in ("sfx", "all"):
        sfx()
    if what in ("music", "all"):
        music()
