"""Gera a forma e a textura das máquinas de guerra: cliente/Formas.java, as texturas e os itens. Uso: python3 ferramentas/maquinas.py
Medidas em pixels, com o chão em y=0, a frente em -z e a largura em x com centro em 0."""
import json, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import tintas
from tintas import pintar

tintas.MAT.update({"concreto": ((128, 126, 118), 14, 18), "areia": ((142, 122, 84), 12, 20), "verde_velho": ((82, 88, 58), 14, 24), "azulado": ((66, 84, 96), 12, 26), "vinho": ((108, 34, 28), 14, 28),
    "carne": ((126, 92, 82), 20, 16), "carne_viva": ((118, 38, 34), 22, 20), "couro_de_boi": ((92, 62, 42), 16, 14), "caixote": ((134, 98, 60), 14, 30), "lona": ((120, 110, 80), 10, 16)})
RAIZ = os.path.join(os.path.dirname(__file__), "..", "src/main")
ASSETS = f"{RAIZ}/resources/assets/aqui_ainda_cresce"


class Maquina:
    def __init__(s, nome): s.nome, s.partes, s.caixas, s.r = nome, {}, [], np.random.default_rng(sum(map(ord, nome)))

    def parte(s, nome, x=0, y=0, z=0, pai=None, giro=(0, 0, 0)):
        s.partes[nome] = ((x, y, z), pai, giro); s.atual = nome
        return s

    def c(s, x, y, z, w, h, d, mat, extra=""):
        """Canto menor e tamanho inteiro, sempre em coordenadas do mundo, mesmo dentro de uma parte móvel."""
        s.caixas.append((s.atual, x, y, z, w, h, d, mat, extra))
        return s

    def dos_dois(s, x, y, z, w, h, d, mat, extra=""):
        return s.c(x, y, z, w, h, d, mat, extra).c(-x - w, y, z, w, h, d, mat, extra)

    def roda(s, nome, x, z, raio, larg, dentro):
        """Dois quadrados cruzados fazem uma roda de oito lados."""
        l = round(raio * 1.5); m = l / 2
        s.parte(nome, x, raio, z).c(x - larg / 2, raio - m, z - m, larg, l, l, "borracha", "sulco").c(x + (larg / 2 - 1 if dentro < 0 else -larg / 2), raio - 3, z - 3, 1, 6, 6, "ferrugem", "rebite")
        s.c(x - larg / 2 - 1, raio - 2, z - 2, larg + 2, 4, 4, "aco")
        s.parte(nome + "_x", x, raio, z, nome, (np.pi / 4, 0, 0)).c(x - larg / 2 + .05, raio - m, z - m, larg, l, l, "borracha", "sulco")
        return s

    def salvar(s, tamanho, escala, giro, item=True, brilho=()):
        ordem = sorted(range(len(s.caixas)), key=lambda i: -(s.caixas[i][5] + s.caixas[i][6]))
        T = [256, 256]; lugar = {}
        while True:
            x = y = alto = 0; ok = True; lugar.clear()
            for i in ordem:
                _, _, _, _, w, h, d, _, _ = s.caixas[i]
                L, A = 2 * (w + d), d + h
                if x + L > T[0]: x, y, alto = 0, y + alto, 0
                if y + A > T[1] or L > T[0]: ok = False; break
                lugar[i] = (x, y); x += L; alto = max(alto, A)
            if ok: break
            T[T[0] > T[1]] *= 2
        im = np.zeros((T[1], T[0], 4), np.uint8); luz = im.copy(); uv = {}
        for i, (_, _, _, _, w, h, d, mat, extra) in enumerate(s.caixas):
            u, v = lugar[i]
            f = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "west": (u, v + d, d, h), "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}
            uv[i] = f
            for lado, (a, b, fw, fh) in f.items():
                p = pintar(fw, fh, mat, s.r, extra)
                if fw > 9 and fh > 7 and mat not in ("borracha", "pano", "areia", "concreto", "lona", "couro_de_boi", "carne", "carne_viva", "osso", "verde_acido"): p = gastar(p, s.r)
                if mat.startswith("carne"): p = veias(p, s.r)
                if lado == "down": p = p * .6
                if mat in brilho:
                    p = np.clip(p * 1.15, 0, 255); luz[b:b + fh, a:a + fw, :3], luz[b:b + fh, a:a + fw, 3] = p, 255
                im[b:b + fh, a:a + fw, :3], im[b:b + fh, a:a + fw, 3] = p, 255
        Image.fromarray(im).save(f"{ASSETS}/textures/entity/{s.nome}.png")
        if brilho: Image.fromarray(luz).save(f"{ASSETS}/textures/entity/{s.nome}_brilho.png")
        if item:
            Image.fromarray(im).save(f"{ASSETS}/textures/item/{s.nome}.png")
            s.item(uv, T, escala, giro)
        # Java: y cresce para baixo, com o chão em 24.
        J = [f"    static LayerDefinition {s.nome}() {{", "        MeshDefinition m = new MeshDefinition();", "        PartDefinition raiz = m.getRoot();"]
        num = lambda v: f"{round(float(v), 3):g}F" if round(float(v), 3) % 1 else f"{int(round(float(v)))}"
        for p, ((px, py, pz), pai, g) in s.partes.items():
            b = "".join(f".texOffs({lugar[i][0]}, {lugar[i][1]}).addBox({num(x - px)}, {num(py - y - h)}, {num(z - pz)}, {w}, {h}, {d})" for i, (q, x, y, z, w, h, d, _, _) in enumerate(s.caixas) if q == p)
            (ox, oy, oz) = s.partes[pai][0] if pai else (0, 24, 0)
            onde = (px - ox, oy - py, pz - oz)
            pose = f"PartPose.offset({', '.join(map(num, onde))})" if not any(g) else f"PartPose.offsetAndRotation({', '.join(map(num, onde + g))})"
            J.append(f"        PartDefinition {p} = {pai or 'raiz'}.addOrReplaceChild(\"{p}\", CubeListBuilder.create(){b}, {pose});")
        J += [f"        return LayerDefinition.create(m, {T[0]}, {T[1]});", "    }"]
        print(s.nome, len(s.caixas), "caixas,", T)
        return "\n".join(J)

    def item(s, uv, T, escala, giro):
        el = []
        for i, (p, x, y, z, w, h, d, _, _) in enumerate(s.caixas):
            k = escala
            de = [8 + x * k, y * k, 8 + z * k]
            q = {"from": [round(float(v), 3) for v in de], "to": [round(float(v), 3) for v in (de[0] + w * k, de[1] + h * k, de[2] + d * k)], "faces": {}}
            g = s.partes[p][2]
            if g[0]: o = s.partes[p][0]; q["rotation"] = {"angle": 45 if g[0] > 0 else -22.5, "axis": "x", "origin": [round(float(8 + o[0] * k), 3), round(float(o[1] * k), 3), round(float(8 + o[2] * k), 3)]}
            for lado, (a, b, fw, fh) in uv[i].items(): q["faces"][lado] = {"uv": [a * 16 / T[0], b * 16 / T[1], (a + fw) * 16 / T[0], (b + fh) * 16 / T[1]], "texture": "#0"}
            el.append(q)
        m = lambda r, t, e: {"rotation": r, "translation": t, "scale": [e] * 3}
        tela = {"gui": m([24, 135, 0], [0, 1.5, 0], giro), "fixed": m([0, 180, 0], [0, 2, 0], .8), "ground": m([0, 0, 0], [0, 2, 0], .5), "thirdperson_righthand": m([60, 45, 0], [0, 2.5, 0], .45), "firstperson_righthand": m([0, 135, 0], [0, 3, 0], .5)}
        json.dump({"gui_light": "side", "textures": {"0": f"aqui_ainda_cresce:item/{s.nome}", "particle": f"aqui_ainda_cresce:item/{s.nome}"}, "display": tela, "elements": el}, open(f"{ASSETS}/models/item/{s.nome}.json", "w"), separators=(",", ":"))


def gastar(p, r):
    """Ferrugem que escorre, tinta descascada e sujeira perto do chão."""
    h, w, _ = p.shape
    for _ in range(max(1, w * h // 160)):
        x, y = r.integers(1, w - 1), r.integers(0, h - 3)
        L, A = r.integers(1, 4), r.integers(2, max(3, h // 2))
        t = np.linspace(.75, 0, min(A, h - y))[:, None, None]
        q = p[y:y + A, x:x + L]
        p[y:y + A, x:x + L] = q * (1 - t) + np.array((104, 56, 32)) * t
    for _ in range(w * h // 260):
        x, y = r.integers(1, w - 3), r.integers(1, h - 2); p[y:y + 2, x:x + r.integers(2, 4)] = np.array((150, 148, 142)) + r.normal(0, 10)
    s = np.linspace(0, .35, max(1, h // 2))[:, None, None]
    p[h - len(s):] = p[h - len(s):] * (1 - s) + np.array((78, 66, 50)) * s
    return p


def veias(p, r):
    """Pele doente: veia escura que serpenteia, ferida aberta e pus."""
    h, w, _ = p.shape
    for _ in range(max(1, w * h // 190)):
        x, y = r.integers(0, w), r.integers(0, h)
        for _ in range(r.integers(4, 14)):
            p[y % h, x % w] = p[y % h, x % w] * .62 + np.array((52, 22, 46)) * .3; x += r.integers(-1, 2); y += r.integers(0, 2)
    for _ in range(w * h // 420):
        x, y = r.integers(0, max(1, w - 4)), r.integers(0, max(1, h - 3)); p[y:y + r.integers(1, 4), x:x + r.integers(2, 5)] = np.array((112, 26, 24)) + r.normal(0, 10)
    for _ in range(w * h // 500): p[r.integers(0, h), r.integers(0, w)] = (176, 172, 92)
    return p


# ---------------------------------------------------------------- carro de guerra
a = Maquina("carro_de_guerra")
a.parte("corpo").c(-10, 7, -22, 20, 4, 44, "escuro", "rebite").c(-9, 11, -23, 18, 6, 14, "vinho", "rebite").c(-8, 10, -24, 16, 6, 1, "aco", "ranhura")
a.c(-5, 17, -20, 10, 4, 10, "aco", "ranhura").c(-3, 21, -19, 6, 3, 8, "claro", "rebite").c(-2, 24, -20, 4, 3, 4, "escuro", "ranhura")
for z in (-19, -16, -13): a.dos_dois(5, 18, z, 3, 2, 2, "ferrugem")
a.dos_dois(9, 11, -20, 2, 3, 26, "claro", "furos").dos_dois(9, 14, 4, 2, 13, 2, "claro").dos_dois(8, 26, 4, 4, 2, 2, "escuro")
a.dos_dois(10, 9, -8, 1, 9, 18, "vinho", "rebite").dos_dois(11, 11, -7, 1, 5, 12, "ferrugem", "rebite").dos_dois(11, 14, -2, 1, 5, 6, "amarelo", "faixa")
a.dos_dois(3, 11, -3, 6, 2, 7, "couro").dos_dois(3, 13, 3, 6, 9, 2, "couro").c(-9, 11, -9, 18, 6, 2, "escuro", "furos").c(4, 16, -7, 5, 5, 1, "borracha").c(6, 14, -8, 1, 4, 3, "aco")
a.dos_dois(9, 17, -9, 2, 16, 2, "aco").dos_dois(9, 17, 5, 2, 16, 2, "aco").c(-11, 32, -9, 22, 2, 2, "aco").c(-11, 32, 5, 22, 2, 2, "aco").dos_dois(9, 32, -7, 2, 2, 12, "aco").c(-5, 34, -8, 3, 3, 2, "lente").c(2, 34, -8, 3, 3, 2, "lente")
a.dos_dois(1, 18, -9, 8, 1, 1, "aco").dos_dois(1, 22, -9, 8, 1, 1, "aco").dos_dois(1, 26, -9, 8, 1, 1, "aco")
a.c(-11, 11, 8, 22, 1, 15, "ferrugem", "ranhura").dos_dois(10, 12, 8, 1, 7, 15, "ferrugem", "rebite").c(-10, 12, 22, 20, 7, 1, "vinho", "faixa").dos_dois(4, 12, 17, 5, 7, 5, "vermelho", "ranhura").dos_dois(10, 19, 12, 1, 3, 1, "aco").dos_dois(10, 19, 17, 1, 3, 1, "aco")
a.c(-15, 6, -27, 30, 5, 3, "aco", "rebite").dos_dois(9, 14, -25, 4, 4, 2, "amarelo").dos_dois(9, 18, -25, 4, 1, 2, "escuro").c(-3, 11, -27, 6, 6, 3, "osso", "furos").c(-2, 9, -27, 4, 2, 2, "osso", "ranhura").dos_dois(3, 15, -27, 4, 2, 2, "osso").dos_dois(6, 17, -27, 2, 4, 2, "osso")
for x in (2, 7, 12): a.dos_dois(x, 7, -32, 2, 2, 5, "claro").dos_dois(x, 7, -34, 1, 1, 2, "claro")
a.dos_dois(9, 19, 21, 1, 26, 1, "madeira").c(10, 34, 21, 1, 10, 13, "vermelho", "dentes").c(-10, 36, 21, 1, 8, 9, "pano")
a.dos_dois(11, 15, -21, 7, 2, 11, "ferrugem", "rebite").dos_dois(11, 19, 7, 7, 2, 14, "vinho", "rebite")
a.parte("torre", 0, 19, 11).c(-2, 12, 9, 4, 12, 4, "aco").c(-4, 24, 7, 8, 2, 8, "ferrugem", "rebite").dos_dois(3, 26, 9, 1, 6, 3, "aco").c(-8, 25, 4, 5, 9, 1, "ferrugem", "rebite").c(3, 25, 4, 5, 9, 1, "ferrugem", "rebite")
a.parte("cano", 0, 30, 11, "torre").c(-2, 28, 6, 4, 4, 10, "escuro", "rebite").c(-1, 29, -10, 2, 2, 16, "aco", "furos").c(-2, 28, -12, 4, 4, 3, "escuro", "ranhura").c(-7, 27, 8, 5, 5, 6, "verde", "rebite").c(-3, 30, 9, 2, 1, 3, "latao").c(-3, 28, 16, 1, 3, 3, "madeira").c(2, 28, 16, 1, 3, 3, "madeira")
a.roda("roda_fe", 14, -15, 8, 6, 1).roda("roda_fd", -14, -15, 8, 6, -1).roda("roda_te", 14, 14, 9, 7, 1).roda("roda_td", -14, 14, 9, 7, -1)
CARRO = a.salvar(None, .27, 1.05)

# ---------------------------------------------------------------- blindado
a = Maquina("blindado")
a.parte("corpo").c(-16, 8, -28, 32, 14, 56, "verde_velho", "rebite").c(-13, 22, -20, 26, 4, 44, "azulado", "rebite").c(-15, 12, -30, 30, 9, 2, "ferrugem", "rebite").c(-12, 18, -31, 9, 3, 1, "furo").c(3, 18, -31, 9, 3, 1, "furo")
a.dos_dois(16, 19, -27, 6, 2, 54, "ferrugem", "rebite").dos_dois(21, 13, -24, 1, 7, 13, "verde_velho", "rebite").dos_dois(21, 12, -9, 1, 8, 15, "amarelo", "faixa").dos_dois(21, 13, 8, 1, 7, 15, "vinho", "rebite")
a.c(-22, 4, -38, 44, 12, 3, "ferrugem", "rebite").c(-22, 3, -39, 44, 3, 3, "claro", "dentes").dos_dois(10, 9, -36, 4, 4, 8, "aco")
for x in (3, 10, 17): a.dos_dois(x, 14, -42, 2, 2, 5, "claro").dos_dois(x, 14, -45, 1, 1, 3, "claro")
a.c(-4, 17, -39, 8, 7, 2, "osso", "furos").c(-3, 14, -39, 6, 3, 2, "osso", "ranhura").dos_dois(4, 21, -39, 5, 2, 2, "osso").dos_dois(8, 23, -39, 2, 5, 2, "osso")
a.dos_dois(9, 22, 14, 6, 10, 6, "vermelho", "ranhura").dos_dois(9, 22, 21, 6, 9, 6, "verde", "ranhura").c(-7, 26, 14, 14, 3, 9, "pano").c(-6, 29, 15, 12, 2, 7, "couro")
a.dos_dois(13, 20, 25, 3, 18, 3, "claro", "furos").dos_dois(12, 38, 25, 5, 2, 3, "escuro").c(-11, 11, 28, 22, 8, 2, "escuro", "ranhura").c(-4, 9, 30, 8, 6, 3, "borracha")
a.dos_dois(14, 22, -24, 3, 4, 3, "lente").dos_dois(18, 21, -20, 1, 26, 1, "madeira").c(18, 36, -19, 1, 11, 14, "vermelho", "dentes").c(-18, 38, -19, 1, 8, 10, "pano")
a.dos_dois(17, 21, -8, 4, 5, 9, "areia").dos_dois(17, 21, 2, 4, 4, 8, "areia")
a.parte("torre", 0, 28, 0).c(-11, 26, -12, 22, 9, 24, "verde_velho", "rebite").c(-9, 28, -15, 18, 6, 3, "ferrugem", "rebite").dos_dois(11, 26, -10, 2, 8, 9, "ferrugem", "rebite").dos_dois(11, 27, 1, 1, 7, 9, "amarelo", "faixa")
a.c(-9, 27, 12, 18, 7, 5, "azulado", "ranhura").dos_dois(5, 35, -5, 2, 2, 10, "aco").c(-6, 35, 4, 12, 9, 2, "aco", "rebite").c(-10, 35, 6, 2, 16, 1, "escuro").dos_dois(8, 35, -11, 3, 3, 4, "escuro", "ranhura")
a.parte("cano", 0, 34, -12, "torre").c(-4, 29, -20, 8, 7, 8, "aco", "rebite").c(-2, 31, -44, 4, 4, 24, "escuro").c(-3, 30, -34, 6, 6, 4, "ferrugem", "ranhura").c(-3, 30, -49, 6, 6, 6, "aco", "furos").c(-1, 32, -50, 2, 2, 1, "furo").c(4, 32, -26, 2, 2, 12, "claro", "furos")
for n, z in (("f", -19), ("m", 0), ("t", 19)): a.roda(f"roda_{n}e", 18, z, 9, 7, 1).roda(f"roda_{n}d", -18, z, 9, 7, -1)
BLINDADO = a.salvar(None, .2, 1.1)

# ---------------------------------------------------------------- canhão de defesa
a = Maquina("canhao_de_defesa")
a.parte("corpo").c(-10, 0, -10, 20, 5, 20, "concreto").c(-7, 5, -7, 14, 3, 14, "ferrugem", "rebite")
for x, z, w, d in ((-13, -14, 12, 5), (1, -14, 12, 5), (-14, -8, 5, 9), (9, -8, 5, 9), (-14, 2, 5, 9), (9, 2, 5, 9)): a.c(x, 0, z, w, 4, d, "areia").c(x + (.5 if w > d else 0), 4, z + (0 if w > d else .5), w - 1 if w > d else w, 4, d if w > d else d - 1, "areia")
a.c(-4, 8, -4, 8, 11, 8, "aco", "rebite").dos_dois(4, 8, -2, 3, 6, 4, "ferrugem", "rebite").c(8, 8, 8, 6, 5, 5, "verde", "rebite").c(9, 13, 9, 1, 2, 3, "latao").c(11, 13, 9, 1, 2, 3, "latao")
a.parte("torre", 0, 19, 0).c(-7, 18, -7, 14, 3, 14, "escuro", "rebite").dos_dois(6, 21, -4, 2, 9, 7, "aco", "rebite")
a.c(-13, 19, -9, 9, 17, 2, "verde_velho", "rebite").c(4, 19, -9, 9, 17, 2, "vinho", "rebite").c(-4, 19, -9, 8, 5, 2, "ferrugem", "rebite").c(-4, 32, -9, 8, 5, 2, "amarelo", "faixa").dos_dois(13, 21, -8, 2, 13, 6, "ferrugem", "rebite")
a.c(-4, 16, 8, 8, 2, 7, "couro").c(-1, 10, 7, 2, 6, 2, "aco").c(-2, 37, -10, 4, 4, 3, "osso", "furos").dos_dois(9, 36, -9, 1, 5, 1, "claro").dos_dois(5, 36, -9, 1, 3, 1, "claro")
a.parte("cano", 0, 27, 0, "torre").c(-6, 24, -6, 12, 7, 15, "aco", "rebite").c(-5, 31, -3, 10, 2, 9, "escuro", "ranhura")
a.dos_dois(2, 26, -32, 3, 3, 26, "escuro", "furos").dos_dois(1, 25, -18, 5, 5, 3, "ferrugem", "rebite").dos_dois(1, 25, -36, 5, 5, 4, "aco", "furos").c(-1, 30, -10, 2, 5, 1, "claro").dos_dois(6, 25, -2, 5, 6, 6, "verde", "rebite").dos_dois(3, 25, 9, 1, 2, 5, "madeira")
CANHAO = a.salvar(None, .33, 1.05)

# ---------------------------------------------------------------- carroça das caravanas, puxada por um boi
a = Maquina("carroca")
a.parte("corpo").c(-12, 12, -6, 24, 3, 38, "madeira_escura").c(-13, 15, -6, 2, 9, 38, "caixote", "ranhura").c(11, 15, -6, 2, 9, 38, "caixote", "ranhura").c(-11, 15, 30, 22, 9, 2, "caixote", "ranhura")
a.dos_dois(13, 17, 0, 1, 5, 12, "ferrugem", "rebite").dos_dois(13, 16, 16, 1, 6, 10, "amarelo", "faixa").c(-12, 10, 3, 24, 2, 3, "aco").c(-12, 10, 22, 24, 2, 3, "aco")
a.c(-11, 15, -6, 22, 7, 2, "caixote", "ranhura").c(-10, 20, -11, 20, 2, 7, "couro").c(-10, 14, -12, 20, 2, 6, "madeira_escura").dos_dois(9, 14, -12, 1, 9, 2, "aco")
a.c(-10, 15, 6, 9, 9, 10, "caixote", "rebite").c(0, 15, 5, 10, 11, 9, "caixote", "rebite").c(-10, 15, 17, 8, 11, 8, "vermelho", "ranhura").c(-1, 15, 16, 11, 8, 12, "lona").c(0, 23, 17, 9, 5, 9, "pano").c(-9, 24, 7, 7, 4, 7, "lona").c(2, 26, 6, 6, 5, 6, "verde", "ranhura")
# arcos e a lona por cima, rasgada na frente
for z in (4, 16, 28): a.dos_dois(11, 24, z, 1, 17, 1, "aco").c(-11, 41, z, 22, 1, 1, "aco")
a.c(-12, 42, 3, 24, 1, 27, "lona").dos_dois(12, 30, 3, 1, 12, 27, "lona").c(-11, 31, 30, 22, 11, 1, "lona").c(-13, 26, 4, 1, 4, 9, "pano").c(12, 25, 15, 1, 5, 8, "pano")
a.dos_dois(7, 12, -40, 2, 2, 34, "madeira").c(-8, 17, -37, 16, 3, 3, "madeira").c(13, 24, -4, 1, 30, 1, "madeira").c(13, 42, -3, 1, 10, 13, "vermelho", "dentes").c(-14, 27, -7, 2, 2, 2, "aco").c(-15, 21, -8, 4, 6, 4, "lente")
a.c(-6, 10, -42, 12, 13, 24, "couro_de_boi").c(-5, 21, -40, 10, 3, 9, "couro_de_boi").c(-7, 12, -30, 14, 12, 3, "couro").c(-5, 9, -24, 10, 3, 5, "carne").c(-3, 23, -30, 6, 2, 8, "pano").c(-1, 12, -18, 2, 10, 1, "couro_de_boi")
a.parte("cabeca", 0, 19, -42).c(-4, 14, -52, 8, 9, 10, "couro_de_boi").c(-3, 13, -56, 6, 6, 4, "carne").dos_dois(4, 21, -48, 5, 2, 2, "osso").dos_dois(8, 23, -48, 2, 5, 2, "osso").dos_dois(4, 18, -45, 3, 2, 1, "couro_de_boi").c(-5, 15, -53, 10, 1, 1, "aco").dos_dois(2, 19, -53, 1, 2, 1, "furo")
for n, x, z in (("fe", 2, -40), ("fd", -6, -40), ("te", 2, -22), ("td", -6, -22)): a.parte("pata_" + n, x + 2, 11, z + 2).c(x, 2, z, 4, 9, 4, "couro_de_boi").c(x, 0, z, 4, 2, 4, "furo")
a.roda("roda_fe", 15, 4, 8, 3, 1).roda("roda_fd", -15, 4, 8, 3, -1).roda("roda_te", 15, 23, 10, 4, 1).roda("roda_td", -15, 23, 10, 4, -1)
CARROCA = a.salvar(None, 1, 1, item=False)

# ---------------------------------------------------------------- Colosso: desenhado na metade do tamanho, porque o jogo o mostra dobrado
a = Maquina("colosso")
a.parte("bacia", 0, 30, 0).c(-11, 26, -7, 22, 9, 14, "carne").c(-12, 28, -8, 24, 4, 16, "couro", "rebite").c(-5, 19, -9, 10, 11, 2, "ferrugem", "rebite").dos_dois(8, 20, -7, 5, 9, 2, "amarelo", "faixa").c(-7, 20, 7, 14, 10, 1, "pano")
a.parte("tronco", 0, 33, 0, "bacia", (.22, 0, 0)).c(-13, 33, -8, 26, 14, 16, "carne").c(-17, 45, -10, 34, 17, 20, "carne").c(-9, 36, -10, 18, 9, 2, "carne_viva", "ranhura").c(-12, 48, -12, 11, 9, 2, "carne").c(1, 48, -12, 11, 9, 2, "carne")
a.dos_dois(4, 46, -13, 8, 2, 2, "osso").dos_dois(5, 42, -12, 7, 2, 2, "osso").c(-14, 60, -7, 28, 5, 15, "carne").c(-4, 46, 10, 8, 16, 3, "osso", "ranhura")
# o que grudou nele pelo caminho: porta de carro, placa, vergalhão, um poste
a.c(-18, 47, -12, 9, 13, 3, "vinho", "rebite").c(-16, 54, -13, 6, 5, 1, "lente").c(9, 38, -10, 8, 9, 2, "amarelo", "faixa").c(13, 50, 8, 2, 26, 2, "aco").c(9, 74, 8, 10, 2, 2, "aco").c(18, 72, 7, 4, 2, 4, "lente").c(-15, 58, 6, 2, 16, 2, "ferrugem").c(-10, 60, 7, 2, 12, 2, "ferrugem").c(-18, 36, 2, 5, 9, 9, "concreto")
# os tumores acesos das costas: é aqui que dói
a.c(-9, 48, 9, 9, 9, 6, "verde_acido").c(2, 52, 9, 10, 10, 7, "verde_acido").c(-5, 38, 7, 8, 8, 5, "verde_acido").c(-12, 60, 4, 7, 7, 7, "verde_acido").c(5, 62, 2, 6, 5, 6, "verde_acido")
a.parte("cabeca", 0, 58, -10, "tronco").c(-6, 54, -19, 12, 12, 11, "carne").c(-7, 62, -20, 14, 4, 6, "osso").dos_dois(2, 59, -20, 3, 2, 1, "verde_acido").c(-1, 57, -20, 2, 2, 1, "furo").c(-6, 66, -17, 5, 3, 6, "carne_viva").c(1, 65, -15, 5, 4, 5, "ferrugem", "rebite")
a.parte("queixo", 0, 55, -11, "cabeca").c(-6, 50, -20, 12, 5, 10, "carne").c(-4, 55, -20, 1, 2, 1, "osso").c(-1, 55, -20, 1, 2, 1, "osso").c(2, 55, -20, 1, 2, 1, "osso").c(-6, 48, -21, 12, 3, 3, "ferrugem", "rebite")
# braço direito: virou uma maça de concreto e ferro
a.parte("braco_d", -19, 58, 0, "tronco").c(-29, 44, -7, 12, 19, 14, "carne").c(-31, 58, -8, 14, 7, 16, "ferrugem", "rebite").c(-30, 60, -2, 2, 9, 2, "aco").c(-25, 62, 2, 2, 8, 2, "aco")
a.parte("mao_d", -23, 45, 0, "braco_d", (-.3, 0, 0)).c(-28, 27, -6, 10, 19, 12, "carne_viva").c(-32, 10, -10, 18, 19, 20, "concreto").c(-33, 14, -11, 20, 4, 22, "ferrugem", "rebite").c(-35, 20, -3, 4, 3, 3, "aco").c(-15, 12, 2, 5, 2, 2, "aco").c(-27, 5, -4, 2, 6, 2, "aco").c(-21, 4, 3, 2, 7, 2, "aco").c(-30, 16, -13, 8, 7, 3, "amarelo", "faixa").c(-24, 15, 9, 2, 3, 6, "aco")
a.parte("braco_e", 19, 58, 0, "tronco").c(17, 45, -5, 9, 17, 11, "carne").c(16, 58, -6, 11, 5, 13, "couro", "rebite").c(20, 46, 5, 5, 5, 4, "verde_acido")
a.parte("mao_e", 21, 46, 0, "braco_e", (-.4, 0, 0)).c(17, 28, -4, 8, 18, 9, "carne").c(18, 32, 4, 5, 9, 2, "osso").c(16, 22, -5, 10, 7, 10, "carne_viva").c(16, 14, -6, 3, 9, 3, "osso").c(20, 13, -6, 3, 10, 3, "osso").c(24, 15, -5, 2, 8, 3, "osso").c(15, 17, 2, 3, 6, 3, "osso")
a.parte("perna_d", -7, 29, 0).c(-14, 14, -6, 11, 15, 12, "carne").c(-15, 17, -8, 9, 6, 2, "ferrugem", "rebite")
a.parte("pe_d", -8, 14, 0, "perna_d").c(-13, 3, -5, 10, 12, 10, "carne").c(-15, 0, -10, 13, 4, 16, "concreto").c(-14, 6, -6, 12, 3, 12, "aco", "rebite")
a.parte("perna_e", 7, 29, 0).c(3, 14, -6, 11, 15, 12, "carne").c(8, 18, 5, 5, 6, 3, "verde_acido")
a.parte("pe_e", 8, 14, 0, "perna_e").c(4, 3, -5, 9, 12, 10, "carne_viva").c(3, 0, -9, 11, 4, 14, "carne").c(4, 0, -12, 3, 3, 3, "osso").c(8, 0, -12, 3, 3, 3, "osso")
COLOSSO = a.salvar(None, 1, 1, item=False, brilho=("verde_acido",))

open(f"{RAIZ}/java/br/aquiaindacresce/cliente/Formas.java", "w").write("""package br.aquiaindacresce.cliente;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Escrito por ferramentas/maquinas.py. Não edite à mão: mude a ferramenta e rode de novo. */
final class Formas {
    private Formas() {}

""" + "\n\n".join((CARRO, BLINDADO, CANHAO, CARROCA, COLOSSO)) + "\n}\n")


# ---------------------------------------------------------------- estandarte de cerco
r = np.random.default_rng(7)
im = np.zeros((64, 64, 4), np.uint8)
def tinta(x, y, w, h, mat, extra=""): im[y:y + h, x:x + w, :3], im[y:y + h, x:x + w, 3] = pintar(w, h, mat, r, extra), 255
tinta(0, 0, 28, 40, "vinho"); tinta(28, 0, 8, 64, "madeira_escura"); tinta(36, 0, 24, 8, "madeira"); tinta(36, 8, 28, 28, "areia"); tinta(36, 36, 16, 16, "osso"); tinta(52, 36, 12, 12, "aco")
CAVEIRA = ["..######..", ".########.", "##########", "##..##..##", "##..##..##", "####..####", ".########.", "..#.##.#..", "..#.##.#..", "....##...."]
for y, l in enumerate(CAVEIRA):
    for x, q in enumerate(l):
        if q == "#": im[8 + y * 2:10 + y * 2, 4 + x * 2:6 + x * 2, :3] = np.array((206, 196, 168)) + r.normal(0, 8, (2, 2, 1))
for x in range(28): im[40 - r.integers(0, 7) - (x % 9 == 4) * 5:40, x, 3] = 0
Image.fromarray(im).save(f"{ASSETS}/textures/block/estandarte_de_cerco.png")
def cubo(de, ate, u): return {"from": de, "to": ate, "faces": {f: {"uv": [v / 4 for v in u], "texture": "#t"} for f in ("north", "south", "east", "west", "up", "down")}}
partes = [cubo([7, 0, 7], [9, 32, 9], (28, 0, 36, 64)), cubo([0, 29, 6], [16, 30.5, 10], (36, 0, 60, 8)), cubo([1, 9, 6.2], [15, 29, 6.6], (0, 0, 28, 40)), cubo([1, 9, 9.4], [15, 29, 9.8], (0, 0, 28, 40)),
          cubo([2, 0, 2], [8, 3, 6], (36, 8, 64, 36)), cubo([8, 0, 3], [14, 3, 7], (36, 8, 64, 36)), cubo([3, 0, 10], [12, 3, 14], (36, 8, 64, 36)), cubo([4, 3, 9], [10, 5, 12], (36, 8, 64, 36)), cubo([-.5, 28.5, 5.8], [.8, 31, 10.2], (52, 36, 64, 48)), cubo([15.2, 28.5, 5.8], [16.5, 31, 10.2], (52, 36, 64, 48))]
json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"t": "aqui_ainda_cresce:block/estandarte_de_cerco", "particle": "minecraft:block/oak_planks"},
           "display": {"gui": {"rotation": [10, 200, 0], "translation": [0, -3.5, 0], "scale": [.48] * 3}, "ground": {"scale": [.3] * 3}, "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [.4] * 3}}, "elements": partes},
          open(f"{ASSETS}/models/block/estandarte_de_cerco.json", "w"), separators=(",", ":"))
json.dump({"variants": {"": {"model": "aqui_ainda_cresce:block/estandarte_de_cerco"}}}, open(f"{ASSETS}/blockstates/estandarte_de_cerco.json", "w"))
json.dump({"parent": "aqui_ainda_cresce:block/estandarte_de_cerco"}, open(f"{ASSETS}/models/item/estandarte_de_cerco.json", "w"))


# ---------------------------------------------------------------- portão dos reinos, um feitio por material de muralha
for k, (mat, extra) in enumerate((("madeira_escura", ""), ("ferrugem", "rebite"), ("aco", "rebite"))):
    rp = np.random.default_rng(90 + k)
    t = pintar(16, 16, mat, rp, extra)
    for x in (0, 5, 10): t[:, x] = t[:, x] * .55  # tábuas ou chapas em pé
    for y in (3, 12):  # travessas
        t[y:y + 2] = pintar(16, 2, ("escuro", "aco", "claro")[k], rp, ""); t[y + 2 if y < 12 else 14] *= .6
        for x in (2, 7, 12): t[y, x] = (196, 190, 172)
    if k == 2:
        for x in range(16):
            for y in (7, 8): t[y, x] = (198, 152, 36) if (x + y) % 6 < 3 else (30, 30, 32)
    Image.fromarray(t.clip(0, 255).astype(np.uint8)).save(f"{ASSETS}/textures/block/portao_{k}.png")
    json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": f"aqui_ainda_cresce:block/portao_{k}"}}, open(f"{ASSETS}/models/block/portao_{k}.json", "w"))
json.dump({"variants": {f"feitio={k}": {"model": f"aqui_ainda_cresce:block/portao_{k}"} for k in range(3)}}, open(f"{ASSETS}/blockstates/portao_do_reino.json", "w"))

# ---------------------------------------------------------------- projetos: papel azul com o desenho a giz
DESENHOS = {
    "projeto_de_armaduras": ["..##....##..", ".####..####.", "############", "############", "##.######.##", "...######...", "...######...", "...######..."],
    "projeto_de_armas": ["............", ".#..........", "############", "############", "##.###..#...", "##.#.#..#...", "##...#......", "............"],
    "projeto_de_carro": ["............", "...#####....", "..#..#..#...", "############", "############", "############", ".##......##.", ".##......##."],
    "projeto_de_canhao": ["............", "########....", "..#########.", "....######..", ".....###....", ".....###....", "...#######..", "..#########."]}
for nome, des in DESENHOS.items():
    q = np.zeros((16, 16, 4), np.uint8); q[1:15, 1:15, :3] = np.array((44, 78, 122)) + r.normal(0, 5, (14, 14, 1)); q[1:15, 1:15, 3] = 255
    q[1:15:4, 1:15, :3] = q[1:15:4, 1:15, :3] + 14; q[1:15, 1:15:4, :3] = q[1:15, 1:15:4, :3] + 14
    m = np.array([[c == "#" for c in l] for l in des]); borda = m.copy(); borda[1:-1, 1:-1] &= ~(m[:-2, 1:-1] & m[2:, 1:-1] & m[1:-1, :-2] & m[1:-1, 2:])
    q[4:12, 2:14, :3][m] = (84, 124, 170); q[4:12, 2:14, :3][borda] = (226, 236, 240)
    q[13, 1:15, :3] = (30, 54, 88); q[1:15, 14, :3] = (30, 54, 88); q[1:3, 13:15, 3] = 0; q[2, 12, :3] = (200, 190, 160); q[14, 1:3, 3] = 0; q[10:12, 3:5, :3] = q[10:12, 3:5, :3] * .8 + np.array((90, 60, 30)) * .2
    Image.fromarray(q).save(f"{ASSETS}/textures/item/{nome}.png")
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"aqui_ainda_cresce:item/{nome}"}}, open(f"{ASSETS}/models/item/{nome}.json", "w"))


# ---------------------------------------------------------------- armadilha de vergalhão
r = np.random.default_rng(21); im = np.zeros((32, 32, 4), np.uint8)
def tinta(x, y, w, h, mat, extra=""): im[y:y + h, x:x + w, :3], im[y:y + h, x:x + w, 3] = pintar(w, h, mat, r, extra), 255
tinta(0, 0, 16, 16, "ferrugem", "rebite"); tinta(16, 0, 8, 16, "aco"); tinta(24, 0, 8, 16, "claro"); tinta(0, 16, 16, 8, "amarelo", "faixa"); tinta(16, 16, 16, 16, "escuro", "ranhura")
Image.fromarray(im).save(f"{ASSETS}/textures/block/armadilha_de_vergalhao.png")
def peca(de, ate, u, giro=None):
    q = {"from": de, "to": ate, "faces": {f: {"uv": [v / 2 for v in u], "texture": "#t"} for f in ("north", "south", "east", "west", "up", "down")}}
    if giro: q["rotation"] = {"angle": giro[0], "axis": giro[1], "origin": [(a + b) / 2 if i != 1 else a for i, (a, b) in enumerate(zip(de, ate))]}
    return q
partes = [peca([0, 0, 0], [16, 1, 16], (0, 0, 16, 16)), peca([0, 1, 0], [16, 2, 1.5], (0, 16, 16, 24)), peca([0, 1, 14.5], [16, 2, 16], (0, 16, 16, 24)), peca([0, 1, 7], [16, 2.4, 9], (16, 16, 32, 32))]
for i, (x, z) in enumerate(((3, 3.5), (8, 2.6), (13, 4), (4.5, 8), (11, 8.2), (2.6, 12.6), (8, 13), (13.4, 12))):
    h = (9, 12, 8, 13, 11, 8, 12, 10)[i]; g = ((22.5, "x"), (-22.5, "x"), (22.5, "z"), (-22.5, "z"))[i % 4]
    partes += [peca([x - .7, 1, z - .7], [x + .7, h, z + .7], (16, 0, 24, 16), g)]
json.dump({"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"t": "aqui_ainda_cresce:block/armadilha_de_vergalhao", "particle": "aqui_ainda_cresce:block/armadilha_de_vergalhao"}, "elements": partes}, open(f"{ASSETS}/models/block/armadilha_de_vergalhao.json", "w"), separators=(",", ":"))
json.dump({"variants": {"": {"model": "aqui_ainda_cresce:block/armadilha_de_vergalhao"}}}, open(f"{ASSETS}/blockstates/armadilha_de_vergalhao.json", "w"))
json.dump({"parent": "aqui_ainda_cresce:block/armadilha_de_vergalhao"}, open(f"{ASSETS}/models/item/armadilha_de_vergalhao.json", "w"))
