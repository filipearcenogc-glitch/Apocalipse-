"""Gera as texturas do pessoal da ilha e as peças 3D (cliente/Pecas.java). Uso: python3 ferramentas/gente.py
A folha tem 128x192 unidades, com 2 pixels por unidade. O corpo usa o canto 64x64 de sempre; as peças ficam no resto."""
import os, sys, glob
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import tintas
from tintas import pintar, MAT

RAIZ = os.path.join(os.path.dirname(__file__), "..", "src/main")
SAIDA = RAIZ + "/resources/assets/aqui_ainda_cresce/textures/entity"
D = 2
# pai -> grupo -> caixas (x, y, z, largura, altura, fundo, material, detalhes, inflar, giro)
P = {}


def g(pai, nome, *caixas): P[nome] = (pai, [tuple(c) + ("", 0, None)[len(c) - 7:] if len(c) < 10 else c for c in caixas])


def espelho(caixas): return [(-(c[0] + c[3]),) + tuple(c[1:9]) + ((c[9][0], -c[9][1], -c[9][2]) if len(c) > 9 and c[9] else None,) for c in caixas]


def par(pai, nome, *caixas):
    g("right_" + pai, nome + "_d", *caixas)
    P[nome + "_e"] = ("left_" + pai, espelho(P[nome + "_d"][1]))


g("head", "moicano", (-.5, -11.5, -4.5, 1, 4, 9, "cabelo", "ranhura"), (-.5, -13, -3.5, 1, 2, 2, "cabelo"), (-.5, -13.5, -.5, 1, 2, 2, "cabelo"), (-.5, -12.8, 2.5, 1, 2, 2, "cabelo"), (-.5, -9.5, 4.2, 1, 7, 1, "cabelo"))
g("head", "oculos", (-4, -5.6, -4, 8, 2, 8, "couro", "", .3), (-3.6, -6, -5.3, 3, 3, 1, "lente", "aro"), (.6, -6, -5.3, 3, 3, 1, "lente", "aro"))
g("head", "oculos_testa", (-4, -8, -4, 8, 2, 8, "couro", "", .35), (-3.6, -8.6, -5.4, 3, 3, 1, "lente", "aro"), (.6, -8.6, -5.4, 3, 3, 1, "lente", "aro"))
g("head", "mascara", (-2.5, -3.4, -6, 5, 3, 2, "escuro", "ranhura"), (-4.8, -3, -5.8, 2, 2, 3, "ferrugem"), (2.8, -3, -5.8, 2, 2, 3, "ferrugem"), (-4, -3, -4, 8, 1, 8, "couro", "", .3), (-1, -.8, -5.4, 2, 2, 1, "claro", "ranhura"))
g("head", "mandibula", (-3, -2.8, -5, 6, 3, 1, "osso", "presas"), (-4.5, -4, -4.6, 1, 4, 4, "osso"), (3.5, -4, -4.6, 1, 4, 4, "osso"))
g("head", "chifres", (-6, -8.4, -1.5, 2, 2, 2, "osso", "ranhura"), (-7, -11.4, -1.5, 2, 4, 2, "osso", "ranhura", -.2), (-6.4, -13.6, -1.5, 1, 3, 1, "osso"), (4, -8.4, -1.5, 2, 2, 2, "osso", "ranhura"), (5, -11.4, -1.5, 2, 4, 2, "osso", "ranhura", -.2), (5.4, -13.6, -1.5, 1, 3, 1, "osso"))
g("head", "galhada", (-2.6, -13, -1, 1, 6, 1, "osso"), (-5.5, -12.5, -1, 3, 1, 1, "osso"), (-5.5, -16, -1, 1, 4, 1, "osso"), (-3.6, -15.5, -1, 1, 3, 1, "osso"), (1.6, -13, -1, 1, 6, 1, "osso"), (2.5, -12.5, -1, 3, 1, 1, "osso"), (4.5, -16, -1, 1, 4, 1, "osso"), (2.6, -15.5, -1, 1, 3, 1, "osso"), (-3.5, -9.6, -6.5, 7, 3, 6, "osso", "caveira"))
g("head", "capacete", (-4, -8.2, -4, 8, 3, 8, "ferrugem", "rebite", .6), (-.5, -10, -4.8, 1, 2, 10, "aco"), (-5.6, -7.6, -1, 1, 2, 2, "claro"), (4.6, -7.6, -1, 1, 2, 2, "claro"), (-.5, -5.4, -5.2, 1, 3, 1, "aco"))
g("head", "capuz", (-4, -8, -4, 8, 8, 8, "tecido", "aberto", .7), (-1.5, -8.6, 3.6, 3, 5, 2, "tecido"))
g("head", "chapeu", (-7, -6.9, -7, 14, 1, 14, "couro"), (-4, -10, -4, 8, 3, 8, "couro", "fita_do_chapeu", .35))
g("head", "coroa", (-4, -8.4, -4, 8, 2, 8, "tinta", "rebite", .65), *[(x, -8 - h, z, 1, h, 1, "claro" if i % 2 else "ferrugem", "", .12) for i, (x, z, h) in enumerate(((-3.8, -4.9, 4), (-1.7, -5, 5), (.7, -5, 5), (2.8, -4.9, 4), (-5, -2, 4), (-5, 1.4, 4), (4, -2, 4), (4, 1.4, 4), (-2.4, 4, 4), (1.4, 4, 4)))])
g("body", "cachecol", (-4.5, -.9, -2.5, 9, 2, 5, "pano", "", .25), (1.2, 1, -3.3, 2, 6, 1, "pano", "rasgado"))
g("body", "mochila", (-3.5, 1, 2.3, 7, 8, 3, "couro", "rebite"), (-4.5, -1, 2.5, 9, 2, 2, "pano", "ranhura"), (3.5, 5, 2.7, 2, 3, 2, "claro"), (-2.5, 5, 5.2, 5, 3, 1, "tecido"), (-5, 2, 3, 1, 6, 1, "ferrugem"))
g("body", "placa", (-3.5, 1.2, -3.2, 7, 5, 1, "placa", "rebite"), (-3, 6.4, -3, 6, 2, 1, "ferrugem", "ranhura"))
g("body", "colar", (-3.4, 1.8, -3.3, 2, 2, 1, "osso", "caveira"), (-1, 2.8, -3.4, 2, 2, 1, "osso", "caveira"), (1.4, 1.8, -3.3, 2, 2, 1, "osso", "caveira"))
g("body", "barriga", (-3.5, 5, -4, 7, 6, 2, "barriga", "", .2), (-4, 10, -4, 8, 1, 2, "couro", "", .3))
g("body", "capa", (-4.5, 0, 2.3, 9, 17, 1, "tecido", "rasgado simbolo"))
g("body", "pelego", (-5, -1.2, -3, 10, 3, 6, "pelo", "", .3), (-2, -2.6, 1.6, 4, 3, 4, "pelo", "", 0))
par("arm", "pneu", (-4.2, -3.2, -3, 5, 4, 6, "borracha", "sulco"), (-3.4, -5.2, -2, 1, 2, 1, "claro"), (-3.4, -5.6, 0, 1, 3, 1, "claro"), (-5.4, -2, -.5, 2, 1, 1, "claro"))
par("arm", "ombreira", (-4, -3, -2.5, 4, 4, 5, "placa", "rebite"), (-4.4, 1, -2.2, 1, 2, 4, "ferrugem", "ranhura"))
par("arm", "manopla", (-3, 4.5, -2, 4, 4, 4, "couro", "rebite", .35), (-4.4, 5, -.5, 1, 1, 1, "claro"), (-4.4, 7, -.5, 1, 1, 1, "claro"))
g("left_arm", "coto", (-1, -2, -2, 4, 5, 4, "pano", "sangue", .12), (2.8, -.5, -.5, 1, 3, 1, "pano"))
g("left_arm", "braco_de_metal", (-1, -2, -2, 4, 4, 4, "placa", "rebite", .15), (0, 2, -1, 2, 4, 2, "escuro", "ranhura"), (-.5, 5, -1.5, 3, 2, 3, "ferrugem", "rebite"), (-.5, 7, -1, 1, 4, 2, "aco"), (1.5, 7, -1, 1, 4, 2, "aco"), (2.2, 1, 1, 1, 5, 1, "latao"), (-.5, 10.4, -1.5, 3, 1, 3, "escuro"), (-.6, 11, -2, 1, 3, 1, "claro"), (1.6, 11, -2, 1, 3, 1, "claro"), (.5, 11, 1, 1, 3, 1, "claro"))
g("left_leg", "perna_de_metal", (-2, 0, -2, 4, 5, 4, "couro", "ranhura", .12), (-1.5, 4.6, -1.5, 3, 2, 3, "ferrugem", "rebite"), (-1, 6, -1, 2, 5, 2, "aco", "ranhura"), (.9, 5, .8, 1, 5, 1, "latao"), (-1.5, 11, -3, 3, 1, 5, "claro"))
par("leg", "joelheira", (-1.5, 4, -3, 3, 3, 1, "placa", "rebite"))
par("leg", "saiote", (-2, -.6, -2.9, 4, 7, 1, "tecido", "rasgado"))
g("right_leg", "coldre", (-3.3, .6, -1.5, 1, 5, 3, "couro", "rebite"), (-3.4, -.8, -.6, 1, 2, 1, "madeira"))

# ---------------------------------------------------------------- encaixe na folha
LUGAR = {}
cx = [(nome, i, 2 * int(c[3] + c[5]) + 1, int(c[4] + c[5]) + 1) for nome, (_, l) in P.items() for i, c in enumerate(l)]
cx.sort(key=lambda q: -q[3])
usado = np.zeros((192, 128), bool); usado[:64, :64] = True
for nome, i, w, h in cx:
    for v in range(0, 193 - h):
        livre = np.flatnonzero(~usado[v:v + h].any(0))
        ok = next((u for u in livre if u + w <= 128 and not usado[v:v + h, u:u + w].any()), None)
        if ok is not None: break
    else: raise SystemExit("não coube " + nome)
    usado[v:v + h, ok:ok + w] = True; LUGAR[nome, i] = (int(ok), v)


def faces(u, v, w, h, d):
    return {"cima": (u + d, v, w, d), "baixo": (u + d + w, v, w, d), "direita": (u, v + d, d, h), "frente": (u + d, v + d, w, h), "esquerda": (u + d + w, v + d, d, h), "costas": (u + 2 * d + w, v + d, w, h)}


# ---------------------------------------------------------------- pintura do corpo
CORPO = {"cabeca": (0, 0, 8, 8, 8), "cabelo": (32, 0, 8, 8, 8), "tronco": (16, 16, 8, 12, 4), "bracoD": (40, 16, 4, 12, 4), "bracoE": (32, 48, 4, 12, 4), "pernaD": (0, 16, 4, 12, 4), "pernaE": (16, 48, 4, 12, 4),
         "colete": (16, 32, 8, 12, 4), "mangaD": (40, 32, 4, 12, 4), "mangaE": (48, 48, 4, 12, 4), "calcaD": (0, 32, 4, 12, 4), "calcaE": (0, 48, 4, 12, 4)}
TOM = [(222, 170, 132), (188, 130, 92), (138, 88, 58), (92, 58, 40)]


class Folha:
    def __init__(s, semente): s.a = np.zeros((384, 256, 4)); s.r = np.random.default_rng(semente)

    def f(s, parte, lado):
        u, v, w, h = faces(*CORPO[parte])[lado]
        return s.a[v * D:(v + h) * D, u * D:(u + w) * D]

    def ch(s, q, cor, x=0, y=0, w=99, h=99, ruido=5, alfa=255):
        z = q[y:y + h, x:x + w]
        z[..., :3] = np.array(cor[:3]) + s.r.normal(0, ruido, z.shape[:2] + (1,)); z[..., 3] = alfa

    def tom(s, q, k, x=0, y=0, w=99, h=99): q[y:y + h, x:x + w, :3] *= k

    def suja(s, q, n, cor=(58, 42, 30), forca=.45):
        h, w = q.shape[:2]
        for _ in range(n):
            x, y = s.r.integers(0, w), s.r.integers(0, h); l = s.r.integers(1, 4)
            z = q[y:y + 2, x:x + l]; z[..., :3] = z[..., :3] * (1 - forca) + np.array(cor) * forca

    def degrade(s, q, forte=.12):
        h, w = q.shape[:2]
        q[..., :3] *= np.linspace(1 + forte, 1 - forte, h)[:, None, None]
        q[:, 0, :3] *= .9; q[:, -1, :3] *= .9


LADOS = ("direita", "frente", "esquerda", "costas")


def pessoa(nome, semente, c):
    """c: tom, cabelo, estilo, barba, camisa, colete, calca, bota, tinta, tecido, pele_pintada, venda, camisa_nua, infectado"""
    s = Folha(semente); r = s.r
    pele = np.array(c.get("cor", TOM[c["tom"]]), float); cab = np.array(c["cabelo"], float); tinta = np.array(c["tinta"], float)
    # cabeça
    for l in LADOS + ("cima", "baixo"):
        q = s.f("cabeca", l); s.ch(q, pele); s.degrade(q) if l in LADOS else None; s.suja(q, 4, forca=.16)
    q = s.f("cabeca", "frente")
    s.tom(q, .86, 0, 9, 2, 5); s.tom(q, .86, 14, 9, 2, 5); s.tom(q, .8, 2, 7, 5, 1); s.tom(q, .8, 9, 7, 5, 1)
    for x, d in ((3, 1), (10, 0)):  # olhos
        s.ch(q, cab * .55, x - 1 + d * 0, 5, 4, 1, 3)
        s.ch(q, (226, 220, 206), x, 7, 3, 2, 2); s.ch(q, c.get("olho", (62, 84, 92)), x + d, 7, 2, 2, 2); s.ch(q, (16, 14, 14), x + d, 7, 1 + 0, 1, 0)
        s.tom(q, .72, x - 1, 6, 5, 1); s.tom(q, .82, x, 9, 3, 1)
    s.tom(q, .84, 7, 7, 1, 4); s.tom(q, 1.1, 8, 7, 1, 3); s.tom(q, .7, 6, 11, 4, 1)
    s.ch(q, pele * .52, 5, 13, 6, 1, 3); s.tom(q, .85, 6, 14, 4, 1)
    for l in ("direita", "esquerda"): z = s.f("cabeca", l); s.tom(z, .78, 7, 7, 3, 4); s.tom(z, 1.15, 8, 8, 1, 2)
    if c.get("cicatriz"):
        for i in range(8): s.ch(q, (150, 74, 64), 10 + i // 3, 4 + i, 1, 1, 3)
    if c.get("barba"):
        n = c["barba"]
        for y in range(10, 16):
            for x in range(16):
                if (y > 11 or x < 3 or x > 12) and not (y == 13 and 5 < x < 10) and r.random() < (.55 if n == 1 else .97): s.ch(q, cab * r.uniform(.7, 1.05), x, y, 1, 1, 4)
        for l in ("direita", "esquerda"):
            z = s.f("cabeca", l); f = slice(8, 16) if l == "direita" else slice(0, 8)
            k = z[11 if n == 2 else 12:, f]; k[..., :3] = cab * .85 + r.normal(0, 7, k.shape[:2] + (1,))
    pp = c.get("pintura")
    if pp == "olhos":  # faixa preta nos olhos
        for l in LADOS[:3]:
            z = s.f("cabeca", l); k = z[6:10] if l == "frente" else z[7:9]; k[..., :3] = k[..., :3] * .22 + tinta * .1
        for x in (3, 10): s.ch(q, (236, 232, 222), x, 7, 3, 1, 2); s.ch(q, (20, 18, 18), x + 1, 7, 1, 1, 0)
    if pp == "caveira":
        for l in LADOS: z = s.f("cabeca", l); z[..., :3] = z[..., :3] * .3 + np.array((212, 206, 190)) * .7
        for x in (2, 9): s.ch(q, (24, 18, 18), x, 5, 5, 5, 4)
        for x in (3, 10): s.ch(q, (214, 60, 40), x + 1, 7, 2, 1, 4)
        s.ch(q, (30, 22, 20), 7, 9, 2, 2, 3); s.ch(q, (26, 20, 18), 3, 12, 10, 3, 3)
        for x in range(3, 13, 2): s.ch(q, (222, 214, 194), x, 12, 1, 3, 4)
    if pp == "riscos":
        for x in (2, 4, 11, 13): s.ch(q, tinta, x, 9 + x % 3, 1, 4, 8)
    if pp == "metade": q[:, 8:, :3] = q[:, 8:, :3] * .35 + tinta * .65
    if c.get("venda"):
        s.ch(q, (26, 22, 20), 9, 6, 5, 4, 3)
        for i in range(9): s.ch(q, (30, 26, 22), min(15, i + 1), 1 + i // 2, 1, 1, 0)
    # cabelo: base pintada na cabeça e volume na camada de fora
    est = c["estilo"]
    if est != "careca":
        h = {"curto": 5, "longo": 14, "raspado": 5, "tranca": 6}[est]
        for l in LADOS + ("cima",):
            q = s.f("cabeca", l); o = s.f("cabelo", l)
            H, W = q.shape[:2]
            for x in range(W):
                n = H if l == "cima" else 3 + int(r.integers(0, 2)) if l == "frente" else h + int(r.integers(-1, 2))
                if l == "direita" and x > 12 or l == "esquerda" and x < 3: n = min(n, 9 if est == "longo" else 4)
                col = cab * r.uniform(.78, 1.12)
                if est == "raspado": q[:n, x, :3] = q[:n, x, :3] * .5 + col * .5; continue
                q[:n, x, :3] = col + r.normal(0, 5, (n, 1))
                m = n if l != "frente" else n - 1
                o[:m, x, :3] = col * 1.08 + r.normal(0, 6, (m, 1)); o[:m, x, 3] = 255
        if est == "tranca":
            o = s.f("cabelo", "costas"); s.ch(o, cab * .9, 6, 0, 4, 16, 9); o[::3, 6:10, :3] *= .7
    # tronco
    cam = np.array(c["camisa"], float)
    for l in LADOS + ("cima", "baixo"):
        q = s.f("tronco", l); s.ch(q, pele if c.get("nua") else cam, ruido=6); s.degrade(q)
        if not c.get("nua"):
            for _ in range(7): x = r.integers(0, q.shape[1]); s.tom(q, .84, x, r.integers(0, 14), 1, r.integers(3, 9))
        s.suja(q, 14, forca=.2)
    q = s.f("tronco", "frente")
    if c.get("nua"):
        s.tom(q, .8, 1, 7, 6, 1); s.tom(q, .8, 9, 7, 6, 1); s.tom(q, .84, 7, 3, 2, 15); s.tom(q, .87, 3, 11, 10, 1); s.tom(q, .87, 3, 14, 10, 1); s.tom(q, 1.08, 2, 3, 4, 3); s.tom(q, 1.08, 10, 3, 4, 3)
        if c.get("costela"):
            for y in (9, 11, 13): s.ch(q, (120, 24, 20), 9, y, 5, 1, 9); s.ch(q, (206, 194, 160), 10, y + 1, 4, 1, 6)
    else: s.ch(q, pele * .9, 6, 0, 4, 3); s.ch(q, pele * .85, 7, 3, 2, 1)
    # colete de couro aberto, com tiras, rebites e o símbolo do grupo
    col = np.array(c["colete"], float)
    if c.get("sem_colete") is None:
        for l in LADOS + ("cima",):
            o = s.f("colete", l); s.ch(o, col, ruido=6); s.degrade(o, .15); s.suja(o, 10, (28, 22, 18))
            if l == "cima": continue
            H, W = o.shape[:2]
            for x in range(W): o[H - int(r.integers(1, 5)):, x, 3] = 0
            s.tom(o, .7, 0, 11, W, 1); s.tom(o, 1.3, 0, 12, W, 1)
        o = s.f("colete", "frente"); o[:, 6:10, 3] = 0; o[:3, 5:11, 3] = 0
        for y in range(1, 18, 3): s.ch(o, (186, 182, 170), 5, y, 1, 1, 0); s.ch(o, (186, 182, 170), 10, y, 1, 1, 0)
        s.ch(o, tinta, 1, 4, 4, 4, 12); s.tom(o, .7, 2, 5, 2, 2)
        for i in range(16):  # bandoleira
            y = 3 + i; x = i
            if y < 20: s.ch(o, (70, 46, 30), x, y, 1, 3, 4); s.ch(o, (196, 150, 66) if i % 2 else (96, 66, 40), x, y + 1, 1, 1, 5)
        k = s.f("colete", "costas"); simbolo(s, k, c["simbolo"], tinta, 3, 4)
    for l in LADOS:  # cinto
        o = s.f("colete", l); s.ch(o, (52, 34, 24), 0, 20, 99, 3, 4)
        for x in range(1, o.shape[1], 3): s.ch(o, (170, 160, 140), x, 21, 1, 1, 6)
    s.ch(s.f("colete", "frente"), (150, 146, 138), 6, 19, 4, 5, 10); s.ch(s.f("colete", "frente"), (40, 34, 30), 7, 21, 2, 1, 2)
    # braços: pele, tatuagem, faixas e manga rasgada
    for b, m in (("bracoD", "mangaD"), ("bracoE", "mangaE")):
        for l in LADOS + ("cima", "baixo"):
            q = s.f(b, l); s.ch(q, pele); s.suja(q, 6, forca=.18)
            if l in LADOS:
                s.degrade(q); s.tom(q, .85, 0, 9, 9, 1); s.tom(q, 1.07, 2, 3, 3, 5)
                if c.get("tatuagem"):
                    for y in range(6, 14): s.ch(q, (44, 48, 56), (y * 3) % 7, y, 2, 1, 4)
        faixa = r.random() < .6
        for l in LADOS:
            o = s.f(m, l)
            if c.get("manga", 1):
                n = 6
                s.ch(o, cam * .9, 0, 0, 9, n, 6)
                for x in range(8): o[n - int(r.integers(0, 3)):n + 2, x, 3] = 0
            if faixa:
                s.ch(o, (170, 156, 126), 0, 13, 9, 7, 7)
                for x in range(8): o[13 + (x % 4), x, :3] *= .72; o[16 + (x % 4) - 1, x, :3] *= .72
            else: s.ch(o, (58, 40, 30), 0, 12, 9, 8, 5); s.ch(o, (180, 176, 166), 1, 14, 1, 1, 0); s.ch(o, (180, 176, 166), 5, 14, 1, 1, 0); s.ch(o, (180, 176, 166), 3, 17, 1, 1, 0)
            if m == "mangaD": s.ch(o, (40, 30, 26), 0, 20, 9, 4, 4)
        if m == "mangaD": s.ch(s.f(m, "baixo"), (40, 30, 26), ruido=4)
    # pernas
    cal, bota = np.array(c["calca"], float), np.array(c["bota"], float)
    for b, m in (("pernaD", "calcaD"), ("pernaE", "calcaE")):
        for l in LADOS + ("cima", "baixo"):
            q = s.f(b, l); s.ch(q, cal if l != "baixo" else bota * .6, ruido=6)
            if l not in LADOS: continue
            s.degrade(q, .15); s.suja(q, 10)
            for _ in range(4): s.tom(q, .82, r.integers(0, 7), r.integers(0, 12), 1, 5)
            if r.random() < .5: s.ch(q, pele * .85, 2, 9, 3, 2); s.tom(q, .7, 2, 8, 3, 1)
            s.ch(q, bota, 0, 17, 9, 7, 5); s.tom(q, 1.35, 0, 17, 9, 1); s.tom(q, .55, 0, 22, 9, 2)
            o = s.f(m, l); s.ch(o, bota * 1.12, 0, 15, 9, 7, 5)
            for y in (16, 19): s.ch(o, (44, 32, 24), 0, y, 9, 1, 2); s.ch(o, (180, 170, 148), 3, y, 2, 1, 0) if l != "costas" else None
        o = s.f(m, "frente" if r.random() < .5 else "direita"); s.ch(o, np.array(c["tecido"]) * .9, 1, 4, 5, 5, 9)
    if c.get("sangue"):
        for p_, l in (("tronco", "frente"), ("colete", "frente"), ("cabeca", "frente"), ("bracoD", "frente"), ("bracoE", "frente"), ("pernaD", "frente")):
            q = s.f(p_, l); s.suja(q, 9, (112, 8, 6), .7); s.suja(q, 5, (140, 10, 8), .7)
    if c.get("fungo"):
        for p_ in ("cabeca", "tronco", "bracoD", "bracoE", "pernaE"):
            for l in LADOS:
                q = s.f(p_, l)
                for _ in range(3): x, y = r.integers(0, q.shape[1]), r.integers(0, q.shape[0]); s.ch(q, (150, 214, 60), x, y, r.integers(1, 4), r.integers(1, 3), 16)
    # peças 3D
    if not c.get("infectado"):
        MAT["cabelo"] = (tuple(c.get("crista", c["cabelo"])), 12, 26); MAT["tecido"] = (tuple(c["tecido"]), 9, 14); MAT["tinta"] = (tuple(c["tinta"]), 14, 36)
        MAT["placa"] = (tuple(np.array(c["tinta"]) * .28 + np.array((84, 80, 78)) * .72), 14, 40); MAT["barriga"] = (tuple(pele), 6, 8)
        for (nm, i), (u, v) in LUGAR.items():
            b = P[nm][1][i]; w, h, d = int(b[3]), int(b[4]), int(b[5])
            for l, (x, y, a_, b_) in faces(u, v, w, h, d).items():
                p = pintar(a_ * D, b_ * D, b[6], r, b[7]); z = s.a[y * D:(y + b_) * D, x * D:(x + a_) * D]
                z[..., :3], z[..., 3] = p, 255
                if "rasgado" in b[7] and l != "cima":
                    if l == "baixo": z[..., 3] = 0
                    for k in range(z.shape[1]): z[z.shape[0] - int(r.integers(0, 7 if h > 9 else 4)):, k, 3] = 0
                if "simbolo" in b[7] and l == "costas": simbolo(s, z, c["simbolo"], tinta, 4, 8)
                if "aberto" in b[7] and l == "frente": z[4:, 2:-2, 3] = 0; z[4:6, 2:-2, :3] = 20; z[4, 2:-2, 3] = 255
                if "aberto" in b[7] and l == "baixo": z[..., 3] = 0
                if "aro" in b[7] and l == "frente": z[0], z[-1], z[:, 0], z[:, -1] = [(60, 52, 46, 255)] * 4; z[1, 1:3, :3] = (190, 236, 240)
                if "caveira" in b[7] and l == "frente":
                    H, W = z.shape[:2]
                    z[H // 3:H // 3 + max(1, H // 4), W // 6:W // 6 + max(1, W // 4), :3] = 24; z[H // 3:H // 3 + max(1, H // 4), W - W // 6 - max(1, W // 4):W - W // 6, :3] = 24; z[-1, ::2, :3] = 50
                if "presas" in b[7] and l == "frente": z[2:4, :, :3] = 34; z[1:4, ::2, :3] = (226, 216, 190)
                if "fita_do_chapeu" in b[7] and l in LADOS: z[-3:-1, :, :3] = tinta
    im = Image.fromarray(s.a.clip(0, 255).astype(np.uint8))
    if c.get("infectado"): im = im.crop((0, 0, 128, 128))
    im.save(f"{SAIDA}/{nome}.png", optimize=True)


SIMBOLOS = {"moeda": ["..####..", ".#....#.", "#..##..#", "#.#....#", "#..##..#", "#....#.#", ".#.##.#.", "..####.."], "pegada": [".#..#...", ".#..#.#.", "#.....#.", "#.###...", "..####..", ".######.", ".######.", "..#..#.."],
            "chama": ["...#....", "...##...", "..###...", ".####.#.", ".#####.#", "######.#", ".##..###", "..####.."], "lobo": ["#......#", "##....##", "########", "#.####.#", "########", ".######.", "..####..", "...##..."],
            "caveira": [".######.", "########", "#..##..#", "#..##..#", "########", ".##..##.", ".######.", ".#.##.#."], "risco": ["#.....#.", ".#...#..", "..#.#...", "...#....", "..#.#...", ".#...#..", "#.....#.", "........"],
            "broto": ["...#....", ".#.#.##.", "##.####.", ".####...", "...#....", "...#....", "..###...", ".#####.."]}


def simbolo(s, q, nome, cor, x, y):
    for j, l in enumerate(SIMBOLOS[nome]):
        for i, k in enumerate(l):
            if k == "#" and s.r.random() < .92 and y + j < q.shape[0] and x + i < q.shape[1]: q[y + j, x + i, :3] = np.array(cor) * s.r.uniform(.8, 1.1)


PRETO, CASTANHO, RUIVO, GRISALHO, LOIRO = (34, 28, 26), (84, 54, 34), (142, 66, 32), (128, 122, 114), (176, 136, 78)
GRUPOS = [  # um por reino, depois andarilho, bandido e aliado
    dict(camisa=(150, 122, 76), colete=(112, 76, 40), calca=(92, 78, 54), bota=(54, 38, 28), tinta=(220, 170, 44), tecido=(166, 132, 70), simbolo="moeda"),
    dict(camisa=(84, 88, 58), colete=(60, 58, 36), calca=(66, 62, 44), bota=(48, 38, 28), tinta=(126, 160, 66), tecido=(62, 78, 44), simbolo="pegada"),
    dict(camisa=(64, 58, 56), colete=(38, 34, 34), calca=(48, 44, 44), bota=(30, 26, 26), tinta=(232, 106, 30), tecido=(84, 50, 34), simbolo="chama"),
    dict(camisa=(98, 108, 118), colete=(58, 66, 76), calca=(56, 62, 72), bota=(38, 36, 38), tinta=(196, 212, 224), tecido=(82, 96, 112), simbolo="lobo"),
    dict(camisa=(92, 34, 30), colete=(44, 26, 24), calca=(44, 34, 32), bota=(28, 22, 22), tinta=(178, 30, 24), tecido=(96, 24, 22), simbolo="caveira"),
    dict(camisa=(138, 122, 98), colete=(96, 80, 60), calca=(86, 78, 66), bota=(58, 44, 34), tinta=(150, 134, 104), tecido=(118, 100, 74), simbolo="broto"),
    dict(camisa=(58, 52, 50), colete=(32, 28, 28), calca=(52, 44, 38), bota=(28, 24, 22), tinta=(206, 44, 34), tecido=(58, 46, 40), simbolo="risco"),
    dict(camisa=(74, 98, 122), colete=(82, 60, 42), calca=(66, 70, 72), bota=(52, 40, 32), tinta=(94, 176, 206), tecido=(60, 92, 116), simbolo="broto")]
JEITOS = [  # quatro pessoas por grupo
    dict(tom=0, cabelo=CASTANHO, estilo="curto", barba=1), dict(tom=2, cabelo=PRETO, estilo="careca", barba=2, nua=1, manga=0, tatuagem=1),
    dict(tom=1, cabelo=RUIVO, estilo="longo", cicatriz=1), dict(tom=3, cabelo=PRETO, estilo="tranca", manga=0, venda=1)]
PINTURA = [(None, "riscos", None, None), (None, "riscos", "riscos", "olhos"), ("olhos", None, "olhos", "metade"), ("riscos", "metade", "olhos", "riscos"), ("caveira", "caveira", "olhos", "caveira"), (None,) * 4, ("olhos", "metade", None, "riscos"), (None,) * 4]
CRISTA = [(196, 150, 40), (92, 140, 60), (232, 106, 30), (206, 218, 226), (170, 26, 22), (84, 54, 34), (206, 44, 34), (60, 140, 170)]

if __name__ == "__main__":
    for f in glob.glob(SAIDA + "/sobrevivente_*.png"): os.remove(f)
    for i, gr in enumerate(GRUPOS):
        for j, je in enumerate(JEITOS):
            c = {**gr, **je, "pintura": PINTURA[i][j], "crista": CRISTA[i]}
            if i == 4: c.update(estilo="careca" if j != 2 else "raspado", barba=0, venda=None, nua=j % 2 == 0, manga=0)
            if i == 6 and j != 2: c.update(estilo="raspado")
            pessoa(f"sobrevivente_{i}_{j}", i * 10 + j, c)
    REIS = [dict(tom=1, cabelo=GRISALHO, estilo="curto", barba=2, venda=1), dict(tom=2, cabelo=PRETO, estilo="longo", barba=2, pintura="riscos"), dict(tom=0, cabelo=RUIVO, estilo="raspado", barba=2, nua=1, manga=0, tatuagem=1, pintura="olhos"),
            dict(tom=0, cabelo=(214, 210, 200), estilo="longo", barba=2, cicatriz=1), dict(tom=0, cabelo=PRETO, estilo="careca", nua=1, manga=0, pintura="caveira", sangue=1)]
    for i, je in enumerate(REIS): pessoa(f"sobrevivente_{8 + i}_0", 200 + i, {**GRUPOS[i], **je, "crista": CRISTA[i]})
    AVULSOS = [("sobrevivente_13_0", {**GRUPOS[5], **JEITOS[2], "camisa": (206, 200, 186), "colete": (196, 190, 176), "calca": (104, 110, 112), "tinta": (184, 36, 30), "tecido": (200, 192, 178), "simbolo": "broto", "cicatriz": None, "manga": 1, "cabelo": GRISALHO, "crista": GRISALHO}),
               ("sobrevivente_14_0", {**GRUPOS[1], **JEITOS[0], "camisa": (110, 82, 54), "colete": (86, 66, 44), "calca": (78, 70, 48), "barba": 2, "cabelo": RUIVO, "tinta": (170, 120, 60), "tecido": (92, 78, 50), "crista": RUIVO}),
               ("sobrevivente_15_0", {**GRUPOS[3], **JEITOS[1], "camisa": (84, 90, 66), "colete": (66, 70, 50), "calca": (62, 66, 52), "nua": None, "manga": 1, "tinta": (150, 60, 44), "simbolo": "risco", "estilo": "raspado", "crista": PRETO})]
    for i, (n, c) in enumerate(AVULSOS): pessoa(n, 260 + i, c)
    for i, c in enumerate((dict(cor=(124, 142, 92), camisa=(84, 78, 72), calca=(62, 58, 54), estilo="curto"), dict(cor=(150, 150, 124), camisa=(104, 44, 38), calca=(48, 56, 74), estilo="longo", nua=1), dict(cor=(108, 138, 70), camisa=(74, 86, 58), calca=(66, 54, 42), estilo="careca", nua=1))):
        pessoa(f"infectado_{i}", 300 + i, {"tom": 0, "cabelo": (52, 46, 38), "bota": (40, 34, 30), "colete": (70, 60, 50), "tinta": (90, 80, 60), "tecido": (74, 66, 54), "simbolo": "risco", "olho": (226, 70, 40), "costela": 1, "sangue": 1, "fungo": 1, "infectado": 1, "sem_colete": 1 if i else None, "manga": i == 0, **c})
    # código das peças
    o = ["package br.aquiaindacresce.cliente;", "", "import net.minecraft.client.model.geom.PartPose;", "import net.minecraft.client.model.geom.builders.CubeDeformation;", "import net.minecraft.client.model.geom.builders.CubeListBuilder;", "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
         "/** Gerado por ferramentas/gente.py: mude lá, não aqui. */", "final class Pecas {", "    private Pecas() {}", "", "    static void montar(PartDefinition raiz) {"]
    for nome, (pai, l) in P.items():
        o.append(f'        raiz.getChild("{pai}").addOrReplaceChild("{nome}", CubeListBuilder.create()')
        for i, b in enumerate(l):
            u, v = LUGAR[nome, i]
            o.append(f"                .texOffs({u}, {v}).addBox({', '.join(f'{round(float(k), 3)}F' for k in b[:6])}, new CubeDeformation({float(b[8])}F))")
        o[-1] += ", PartPose.ZERO);"
    o += ["    }", "}", ""]
    open(RAIZ + "/java/br/aquiaindacresce/cliente/Pecas.java", "w").write("\n".join(o))
    print(len(P), "grupos de peças; folha usada", round(usado.mean() * 100), "%")
