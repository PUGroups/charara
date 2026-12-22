#!/usr/bin/env python3
"""Synthesises the sound effects that were added after the first release (the sky, the hearts, the lucky wheel) as 22050 Hz
mono 16-bit WAV files in assets/sfx. The older sounds were rendered from the old web version.

    python3 tools/make-sfx.py [outdir]
"""
import os
import sys
import wave

import numpy as np

SR = 22050
RNG = np.random.default_rng(20261220)


def t_axis(sec):
    return np.arange(int(SR * sec)) / SR


def env(n, attack, release, decay=None):
    """Fast attack, optional exponential decay, linear release at the end."""
    e = np.ones(n)
    a = max(1, int(SR * attack))
    e[:a] = np.linspace(0.0, 1.0, a)
    if decay:
        e *= np.exp(-np.arange(n) / (SR * decay))
    r = max(1, int(SR * release))
    e[-r:] *= np.linspace(1.0, 0.0, r)
    return e


def lowpass(x, cutoff):
    """One-pole low pass; `cutoff` may be a single number or an array (Hz) of the same length."""
    c = np.broadcast_to(np.asarray(cutoff, dtype=float), x.shape)
    y = np.zeros_like(x)
    acc = 0.0
    for i in range(len(x)):
        a = 1.0 - np.exp(-2.0 * np.pi * c[i] / SR)
        acc += a * (x[i] - acc)
        y[i] = acc
    return y


def highpass(x, cutoff):
    return x - lowpass(x, cutoff)


def tone(freq, sec, partials=((1, 1.0),), detune=0.0):
    t = t_axis(sec)
    f = np.broadcast_to(np.asarray(freq, dtype=float), t.shape)
    phase = 2.0 * np.pi * np.cumsum(f) / SR
    y = np.zeros_like(t)
    for mult, amp in partials:
        y += amp * np.sin(phase * mult)
        if detune:
            y += amp * np.sin(phase * mult * (1.0 + detune))
    return y


def bell(freq, sec, decay, amp=1.0):
    """A soft bell: a few partials, the upper ones dying faster."""
    t = t_axis(sec)
    y = np.zeros_like(t)
    for mult, a, d in ((1.0, 1.0, 1.0), (2.0, 0.35, 0.6), (2.76, 0.22, 0.45), (4.1, 0.1, 0.3), (5.4, 0.06, 0.22)):
        y += a * np.sin(2 * np.pi * freq * mult * t) * np.exp(-t / (decay * d))
    y *= np.minimum(1.0, t / 0.003)
    return amp * y


def place(buf, sound, at):
    i = int(SR * at)
    end = min(len(buf), i + len(sound))
    buf[i:end] += sound[: end - i]


def echo(x, delay, gain, taps=3):
    out = np.concatenate([x, np.zeros(int(SR * delay * taps) + 1)])
    for k in range(1, taps + 1):
        d = int(SR * delay * k)
        out[d : d + len(x)] += x * (gain**k)
    return out


def finish(x, peak=0.8):
    x = x - np.mean(x)
    m = np.max(np.abs(x)) or 1.0
    x = x / m * peak
    n = len(x)
    f = min(n, int(SR * 0.004))
    x[-f:] *= np.linspace(1.0, 0.0, f)
    return x


# ---------------------------------------------------------------- the sounds
def cloud():
    """A soft airy puff with a little rising 'bloop' in it."""
    n = int(SR * 0.42)
    t = np.arange(n) / SR
    noise = RNG.standard_normal(n)
    sweep = 3600.0 * np.exp(-t / 0.11) + 500.0
    air = lowpass(noise, sweep) * env(n, 0.012, 0.18, 0.11)
    glide = 330.0 + 190.0 * (1.0 - np.exp(-t / 0.05))
    bloop = tone(glide, 0.42, ((1, 1.0), (2, 0.18))) * env(n, 0.006, 0.2, 0.09) * 0.32
    return finish(air * 1.3 + bloop, 0.7)


def blast(f0, sec):
    n = int(SR * sec)
    p = ((1, 1.0), (2, 0.72), (3, 0.5), (4, 0.3), (5, 0.18), (6, 0.1))
    horn = tone(f0, sec, p, detune=0.006) * env(n, 0.03, 0.1)
    breath = highpass(lowpass(RNG.standard_normal(n), 2500.0), 400.0) * 0.05 * env(n, 0.03, 0.1)
    return horn + breath


def boat():
    """The two blasts of a ship's horn, in a harbour that gives a little echo."""
    buf = np.zeros(int(SR * 1.2))
    place(buf, blast(196.0, 0.3), 0.0)
    place(buf, blast(147.0, 0.52), 0.4)
    buf = lowpass(buf, 2600.0)
    return finish(echo(buf, 0.16, 0.22, 2), 0.7)


def skystar():
    """A little run of bright bells: something nice dropped out of the sky."""
    buf = np.zeros(int(SR * 1.1))
    place(buf, bell(523.25, 0.9, 0.35, 0.28), 0.0)
    for k, f in enumerate((1046.5, 1318.5, 1568.0, 2093.0, 2637.0)):
        place(buf, bell(f, 0.7, 0.16, 0.7 if k < 4 else 0.55), 0.045 + k * 0.07)
    shimmer = highpass(RNG.standard_normal(len(buf)), 5200.0) * 0.05
    shimmer *= np.exp(-np.maximum(0.0, np.arange(len(buf)) / SR - 0.3) / 0.12) * np.minimum(1.0, np.arange(len(buf)) / SR / 0.05)
    return finish(buf + shimmer, 0.82)


def heart():
    """A heart came back: two warm bell notes."""
    buf = np.zeros(int(SR * 1.0))
    place(buf, bell(659.25, 0.8, 0.30, 0.8), 0.0)
    place(buf, bell(987.77, 0.8, 0.34, 0.9), 0.13)
    return finish(buf, 0.8)


def heartlose():
    """A heart was lost: a soft thump and a sinking sigh."""
    n = int(SR * 0.5)
    t = np.arange(n) / SR
    glide = 300.0 - 130.0 * (1.0 - np.exp(-t / 0.18))
    sigh = tone(glide, 0.5, ((1, 1.0), (2, 0.2))) * env(n, 0.01, 0.2, 0.2)
    thump = lowpass(RNG.standard_normal(n), 420.0) * np.exp(-t / 0.035) * 1.4
    return finish(sigh * 0.8 + thump, 0.75)


def wheeltick():
    """One peg of the lucky wheel going by."""
    n = int(SR * 0.05)
    t = np.arange(n) / SR
    click = np.sin(2 * np.pi * 1750.0 * t) * np.exp(-t / 0.006)
    click += highpass(RNG.standard_normal(n), 2000.0) * np.exp(-t / 0.003) * 0.5
    return finish(click, 0.6)


def wheelwin():
    """The wheel stopped on a prize: a rising run and a bright chord."""
    buf = np.zeros(int(SR * 1.5))
    for k, f in enumerate((523.25, 659.25, 783.99, 1046.5)):
        place(buf, bell(f, 0.6, 0.2, 0.6), k * 0.09)
    for f in (523.25, 659.25, 783.99, 1046.5, 1318.5):
        place(buf, bell(f, 1.0, 0.45, 0.4), 0.42)
    return finish(buf, 0.82)


def wheelnone():
    """The wheel stopped on nothing: two soft falling notes, not a harsh buzz."""
    buf = np.zeros(int(SR * 0.7))
    for k, f in enumerate((392.0, 293.66)):
        n = int(SR * 0.32)
        s = tone(f, 0.32, ((1, 1.0), (2, 0.25), (3, 0.08))) * env(n, 0.012, 0.12, 0.25)
        place(buf, s, k * 0.24)
    return finish(buf, 0.6)


SOUNDS = {
    "cloud": cloud, "boat": boat, "skystar": skystar,
    "heart": heart, "heartlose": heartlose,
    "wheeltick": wheeltick, "wheelwin": wheelwin, "wheelnone": wheelnone,
}


def write(path, x):
    pcm = np.clip(x * 32767.0, -32768, 32767).astype("<i2")
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets", "sfx")
    os.makedirs(out, exist_ok=True)
    for name, fn in SOUNDS.items():
        x = fn()
        write(os.path.join(out, name + ".wav"), x)
        print("%-10s %.2fs peak %.2f rms %.3f" % (name, len(x) / SR, np.max(np.abs(x)), np.sqrt(np.mean(x * x))))


if __name__ == "__main__":
    main()
