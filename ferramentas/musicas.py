"""Compõe a trilha do mod do zero, só com matemática: nenhum som vem de fora. Uso: python3 ferramentas/musicas.py [nome]"""
import os, subprocess, sys
import numpy as np

T = 32000
SAI = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/aqui_ainda_cresce/sounds/musica")
NOTA = lambda m: 440 * 2 ** ((m - 69) / 12)


class Faixa:
    def __init__(s, seg, semente): s.n, s.r = int(seg * T), np.random.default_rng(semente); s.seco, s.molhado = np.zeros((s.n + 12 * T, 2)), np.zeros((s.n + 12 * T, 2))

    def poe(s, onda, t, vol, pan=0, eco=.6):
        i = int(t * T); o = onda[:len(s.seco) - i]; e = np.stack([o * np.sqrt((1 - pan) / 2), o * np.sqrt((1 + pan) / 2)], 1) * vol
        s.seco[i:i + len(o)] += e * (1 - eco); s.molhado[i:i + len(o)] += e * eco

    def filtro(s, x, lo, hi):
        f = np.fft.rfft(x); q = np.fft.rfftfreq(len(x), 1 / T); f *= 1 / (1 + (lo / np.maximum(q, 1)) ** 4) / (1 + (q / hi) ** 4); return np.fft.irfft(f, len(x))

    def coro(s, m, seg, brilho=900, sobe=3, desce=4):
        """Várias serras desafinadas, abafadas: cordas ou coro distante."""
        t = np.arange(int(seg * T)) / T; o = np.zeros(len(t))
        for d in s.r.normal(0, .07, 5):
            f = NOTA(m + d); fase = 2 * np.pi * f * t + .35 * np.sin(2 * np.pi * s.r.uniform(.1, .3) * t + s.r.uniform(0, 6)) + s.r.uniform(0, 6)
            for k in range(1, 9):
                if f * k < T / 2: o += np.sin(fase * k) / k / (1 + (f * k / brilho) ** 2)
        return o / 5 * np.minimum(1, t / sobe) * np.minimum(1, (seg - t) / desce)

    def piano(s, m, forca=1):
        """Piano velho, um pouco desafinado."""
        t = np.arange(6 * T) / T; f = NOTA(m + s.r.normal(0, .05)); o = np.zeros(len(t))
        for k in range(1, 10):
            fk = f * k * np.sqrt(1 + .0006 * k * k)
            if fk < T / 2: o += np.sin(2 * np.pi * fk * t + s.r.uniform(0, 6)) * np.exp(-t * (.7 + k * .55)) / k ** (1.7 - .5 * forca)
        bate = s.r.normal(0, 1, len(t)) * np.exp(-t * 70) * .12
        return (o + bate) * np.minimum(1, t / .004)

    def metal(s, f0, dura=5):
        """Chapa batida ao longe."""
        t = np.arange(int(dura * T)) / T; o = np.zeros(len(t))
        for k in (1, 1.47, 2.09, 2.56, 3.42, 4.07, 5.43): o += np.sin(2 * np.pi * f0 * k * s.r.uniform(.99, 1.01) * t) * np.exp(-t * (.6 + k * .5)) / k
        return o * np.minimum(1, t / .003)

    def tambor(s, f=48, dura=1.6, pele=.25):
        t = np.arange(int(dura * T)) / T
        return np.sin(2 * np.pi * (f * t + f * .09 * (1 - np.exp(-t * 26)) * 1.6)) * np.exp(-t * 4) + s.filtro(s.r.normal(0, 1, len(t)), 80, 900) * np.exp(-t * 22) * pele

    def vento(s, vol, lo=180, hi=700):
        n = len(s.seco); x = s.filtro(s.r.normal(0, 1, n), lo, hi); t = np.arange(n) / T
        x *= .45 + .3 * np.sin(2 * np.pi * t / 17.3) + .25 * np.sin(2 * np.pi * t / 7.1 + 2)
        s.poe(x, 0, vol, -.3, .3); s.poe(np.roll(x, T // 3), 0, vol, .3, .3)

    def guitarra(s, m, seg, dist=5):
        t = np.arange(int(seg * T)) / T; o = np.zeros(len(t))
        for q in (0, 7, 12):
            f = NOTA(m + q + s.r.normal(0, .04)); o += 2 * ((f * t) % 1) - 1
        return s.filtro(np.tanh(o * dist) * np.exp(-t * 1.1), 70, 1500) * np.minimum(1, t / .005)

    def salvar(s, nome, pico=.72):
        m = int(4.5 * T); t = np.arange(m) / T; fim = np.zeros_like(s.seco)
        for c in range(2):  # sala enorme e vazia
            ir = s.filtro(s.r.normal(0, 1, m) * np.exp(-t * 1.25), 120, 2600); ir /= np.sqrt((ir ** 2).sum())
            N = len(s.seco) + m; fim[:, c] = s.seco[:, c] + np.fft.irfft(np.fft.rfft(s.molhado[:, c], N) * np.fft.rfft(ir, N), N)[:len(s.seco)] * .9
        fim = fim[:s.n + 5 * T]; fim = np.tanh(fim / np.percentile(np.abs(fim), 99.7) * .8); q = np.ones(len(fim)); q[:2 * T] = np.linspace(0, 1, 2 * T); q[-5 * T:] = np.linspace(1, 0, 5 * T)
        fim *= q[:, None] * pico / np.abs(fim).max()
        os.makedirs(SAI, exist_ok=True)
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(T), "-ac", "2", "-i", "-", "-map_metadata", "-1", "-c:a", "libvorbis", "-q:a", "1.5", f"{SAI}/{nome}.ogg"], input=fim.astype(np.float32).tobytes(), check=True)
        print(nome, round(len(fim) / T), "s", os.path.getsize(f"{SAI}/{nome}.ogg") // 1024, "KB")


def acordes(f, lista, dura, vol, brilho=900, baixo=True, t0=0):
    for i, ac in enumerate(lista):
        for k, m in enumerate(ac): f.poe(f.coro(m, dura + 4, brilho), t0 + i * dura, vol, (-1) ** k * .35, .7)
        if baixo: f.poe(f.coro(ac[0] - 12, dura + 4, 260), t0 + i * dura, vol * 2.2, 0, .3)


def cinzas():
    """Andar sozinho por uma estrada vazia."""
    f = Faixa(112, 11); f.vento(.05)
    acordes(f, [(45, 52, 60), (41, 53, 57), (43, 50, 59), (40, 52, 55)] * 2, 14, .16, 700)
    tema = [(0, 76, 1), (1.5, 72, .7), (3, 71, .8), (6, 69, .9), (9, 64, .6), (14, 69, 1), (15.5, 65, .7), (17.5, 64, .8), (21, 60, .7), (28, 74, 1), (29.5, 71, .7), (31, 69, .7), (34, 67, .9), (38, 62, .6), (42, 71, .9), (44, 68, .8), (46.5, 64, .9)]
    for p in (8, 60):
        for t, m, v in tema:
            if p + t < 112: f.poe(f.piano(m, v), p + t, .5 * v, f.r.uniform(-.3, .3), .55)
    for t in (24, 51, 79, 101): f.poe(f.metal(f.r.uniform(150, 240)), t, .1, f.r.uniform(-.8, .8), .9)
    f.salvar("cinzas")


def estrada_morta():
    """Violoncelo sem ninguém para ouvir."""
    f = Faixa(108, 12); f.vento(.06, 120, 500)
    acordes(f, [(38, 45, 53), (38, 46, 53), (36, 43, 51), (41, 48, 56), (38, 45, 53), (34, 46, 50)], 18, .13, 520)
    for t, m, d in ((10, 62, 6), (16, 65, 4), (20, 64, 4), (24, 57, 8), (36, 58, 6), (42, 62, 4), (46, 60, 9), (58, 65, 5), (63, 68, 5), (68, 67, 9), (80, 62, 5), (85, 61, 5), (90, 57, 12)):
        f.poe(f.coro(m, d + 2, 1500, .8, 2), t, .34, -.2, .55)
    for i in range(9): f.poe(f.tambor(44, 2.4, .1), 6 + i * 12, .5, 0, .6); f.poe(f.tambor(44, 2.4, .1), 6.7 + i * 12, .3, 0, .6)
    f.salvar("estrada_morta")


def noite():
    """Alguma coisa respira no escuro."""
    f = Faixa(104, 13); f.vento(.07, 90, 380)
    acordes(f, [(33, 45, 46), (33, 44, 51), (32, 44, 45), (33, 39, 46)], 26, .16, 420)
    for i in range(16): f.poe(f.metal(f.r.uniform(300, 900), 4), 5 + i * 6 + f.r.uniform(-1.5, 1.5), .06, f.r.uniform(-.9, .9), .95)
    for t in (18, 44, 70, 92):  # sirene enterrada
        n = np.arange(7 * T) / T; fr = 210 + 90 * np.sin(np.pi * n / 7); f.poe(np.sin(2 * np.pi * np.cumsum(fr) / T) * np.sin(np.pi * n / 7) ** 2, t, .1, .5, .97)
    for i in range(26): f.poe(f.tambor(40, 1.2, .05), 2 + i * 4, .42, 0, .3); f.poe(f.tambor(40, 1.2, .05), 2.42 + i * 4, .26, 0, .3)
    for t, m in ((30, 81), (31.5, 80), (56, 81), (57.5, 75), (84, 81), (85.5, 80), (87, 74)): f.poe(f.piano(m, .5), t, .22, .4, .8)
    f.salvar("noite")


def cacada():
    """Combate: tambores de lata e guitarra enferrujada."""
    f = Faixa(76, 14); b = 60 / 132 / 2; n = int(76 / b)
    pad = "x..x..x.x..x..xx"; lata = "....x.......x.x."; riff = [33, 0, 33, 36, 0, 33, 32, 0, 33, 0, 33, 39, 0, 38, 36, 32]
    for i in range(n):
        t, c = i * b, i // 64
        if pad[i % 16] == "x": f.poe(f.tambor(56, .9, .5), t, .95, 0, .18)
        if lata[i % 16] == "x": f.poe(f.metal(210, .8) + f.filtro(f.r.normal(0, 1, int(.8 * T)), 600, 5000) * np.exp(-np.arange(int(.8 * T)) / T * 16) * .6, t, .3, .2, .3)
        if i % 2 == 0: f.poe(f.filtro(f.r.normal(0, 1, T // 8), 3500, 9000) * np.exp(-np.arange(T // 8) / T * 60), t, .22, -.3, .1)
        if c % 4 and riff[i % 16]: f.poe(f.guitarra(riff[i % 16] + (0, 0, 3, -1)[c % 4], .5), t, .42, -.25 if i % 2 else .25, .15)
    for k in range(5): f.poe(f.coro((57, 56, 60, 59, 57)[k], 16, 1300, 2, 2), k * 15, .16, 0, .6); f.poe(f.coro((58, 57, 61, 60, 58)[k], 9, 1300, 4, 2), 6 + k * 15, .1, .5, .7)
    f.salvar("cacada", .66)


def tronos():
    """Os reinos: marcha lenta e correntes."""
    f = Faixa(100, 15); f.vento(.03)
    acordes(f, [(38, 50, 53, 57), (34, 50, 53, 58), (36, 48, 55, 60), (33, 49, 52, 57), (38, 50, 53, 57)], 20, .13, 800)
    for i in range(50):
        f.poe(f.tambor(52, 1.8, .3), i * 2, .8 if i % 2 == 0 else .5, 0, .4)
        if i % 4 == 3: f.poe(f.tambor(62, .8, .5), i * 2 + 1.33, .4, .3, .4); f.poe(f.tambor(62, .8, .5), i * 2 + 1.66, .5, -.3, .4)
        if i % 2: f.poe(f.metal(340, 1.4), i * 2, .11, .6, .5)
    for p in (8, 48):
        for t, m, d in ((0, 62, 3), (3, 65, 1), (4, 64, 3), (8, 62, 2), (10, 57, 5), (16, 58, 3), (19, 62, 1), (20, 60, 4), (25, 57, 6), (32, 61, 3), (35, 62, 5)): f.poe(f.coro(m, d + 1.2, 1800, .25, .9), p + t, .4, -.1, .5)
    f.salvar("tronos")


def ultimo_abrigo():
    """O fogo aceso, por uma noite: a única faixa com esperança."""
    f = Faixa(98, 16); n = np.arange(len(f.seco))
    for t in np.sort(f.r.uniform(0, 98, 420)): f.poe(f.filtro(f.r.normal(0, 1, T // 40), 900, 6000) * np.exp(-np.arange(T // 40) / T * 220), t, f.r.uniform(.05, .3), f.r.uniform(-.5, .5), .1)
    ac = [(41, 53, 57, 60), (40, 52, 55, 60), (38, 50, 57, 65), (45, 52, 60, 64), (41, 53, 57, 60), (43, 50, 59, 62), (36, 48, 55, 64), (36, 48, 55, 60)]
    acordes(f, ac, 12, .09, 700)
    for i, a in enumerate(ac):
        for k in range(12): f.poe(f.piano(a[(0, 1, 2, 3, 2, 1)[k % 6]] + (12 if k % 6 == 3 else 0), .4), i * 12 + k, .26, (k % 3 - 1) * .25, .45)
    for t, m in ((13, 72), (16, 71), (18, 67), (25, 69), (28, 74), (30, 72), (36, 69), (49, 72), (52, 77), (54, 76), (61, 74), (64, 71), (72, 72), (76, 67), (84, 64)): f.poe(f.piano(m, .9), t, .42, 0, .55)
    f.salvar("ultimo_abrigo")


TODAS = dict(cinzas=cinzas, estrada_morta=estrada_morta, noite=noite, cacada=cacada, tronos=tronos, ultimo_abrigo=ultimo_abrigo)
def sirene():
    """Sirene de manivela ao longe, para a noite de terror."""
    f = Faixa(24, 77); t = np.arange(f.n) / T
    giro = np.interp(t, [0, 4, 6.5, 10, 13.5, 16, 24], [.15, 1, 1, .55, 1, 1, .1]); fase = 2 * np.pi * np.cumsum(140 + 330 * giro) / T
    o = sum(np.sin(fase * k) / k ** 1.3 for k in range(1, 9)) + .5 * sum(np.sin(fase * 1.2 * k) / k ** 1.4 for k in range(1, 7))
    o = f.filtro(o * giro ** 1.5 * np.minimum(1, t / 2), 150, 1300) * (.85 + .15 * np.sin(2 * np.pi * .7 * t)); f.poe(o, 0, .5, 0, .75); f.vento(.03)
    f.salvar("../sirene", .6)


TODAS["sirene"] = sirene

if __name__ == "__main__":
    for q in sys.argv[1:] or TODAS: TODAS[q]()
