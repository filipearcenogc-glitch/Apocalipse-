"""Gera os modelos 3D e as texturas das armas. Uso: python3 ferramentas/armas.py
Cano para +X, cima +Y, largura em Z com centro em 8. Lâminas crescem para +Y."""
import json, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from tintas import pintar

BASE = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/aqui_ainda_cresce")
D = 3  # pixels por unidade
class Arma:
    def __init__(s, nome): s.nome, s.e, s.r = nome, [], np.random.default_rng(sum(map(ord, nome)))

    def c(s, x0, y0, x1, y1, z, mat, extra="", giro=0, eixo=None, z0=None):
        """z é meia largura; z0 desloca do centro. giro em passos de 22.5 no eixo Z."""
        m = 8 + (z0 or 0)
        s.e.append((x0, y0, m - z, x1, y1, m + z, mat, extra, giro, eixo or ((x0 + x1) / 2, y1)))
        return s

    def salvar(s, tela):
        faces = []
        for i, (x0, y0, z0, x1, y1, z1, mat, extra, g, o) in enumerate(s.e):
            for f, (w, h) in {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0), "west": (z1 - z0, y1 - y0),
                              "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}.items():
                faces.append((max(1, round(h * D)), max(1, round(w * D)), i, f, mat, extra))
        faces.sort(key=lambda q: (-q[0], -q[1]))
        T = 128
        while True:
            x = y = alto = 0; lugar = {}
            for h, w, i, f, _, _ in faces:
                if x + w > T: x, y, alto = 0, y + alto, 0
                if y + h > T: break
                lugar[i, f] = (x, y, w, h); x += w; alto = max(alto, h)
            if len(lugar) == len(faces): break
            T *= 2
        im = np.zeros((T, T, 4), np.uint8)
        for h, w, i, f, mat, extra in faces:
            x, y, _, _ = lugar[i, f]
            ex = extra if f in ("north", "south") or "ranhura" in extra and f == "up" or "furos" in extra and f in ("up", "down") else ""
            p = pintar(w, h, mat, s.r, ex)
            if "fio" in ex and f == "north": p = p[:, ::-1]
            im[y:y + h, x:x + w, :3], im[y:y + h, x:x + w, 3] = p, 255
        Image.fromarray(im).save(f"{BASE}/textures/item/{s.nome}.png")
        el = []
        k = 16 / T
        for i, (x0, y0, z0, x1, y1, z1, mat, extra, g, o) in enumerate(s.e):
            q = {"from": [round(v, 3) for v in (x0, y0, z0)], "to": [round(v, 3) for v in (x1, y1, z1)]}
            if g: q["rotation"] = {"angle": g * 22.5, "axis": "z", "origin": [o[0], o[1], 8]}
            q["faces"] = {}
            for f in ("north", "south", "east", "west", "up", "down"):
                x, y, w, h = lugar[i, f]
                q["faces"][f] = {"uv": [round(v * k, 4) for v in (x, y, x + w, y + h)], "texture": "#0"}
            el.append(q)
        json.dump({"gui_light": "front", "textures": {"0": f"aqui_ainda_cresce:item/{s.nome}", "particle": f"aqui_ainda_cresce:item/{s.nome}"},
                   "display": tela, "elements": el}, open(f"{BASE}/models/item/{s.nome}.json", "w"), separators=(",", ":"))
        print(s.nome, len(el), "peças,", T)


def tela_de_fogo(e3, p3, e1, p1, eg, pg):
    m = lambda r, t, e: {"rotation": r, "translation": t, "scale": [e] * 3}
    return {"thirdperson_righthand": m([0, 90, 0], p3, e3), "thirdperson_lefthand": m([0, 90, 0], p3, e3),
            "firstperson_righthand": m([0, 86, 3], p1, e1), "firstperson_lefthand": m([0, 86, 3], p1, e1),
            "ground": m([0, 0, 0], [0, 2, 0], e3 * .8), "gui": m([12, -28, 24], pg, eg), "fixed": m([0, 180, 0], [-pg[0], pg[1], 0], eg)}


def tela_de_corte(e3, e1, eg, pg):
    m = lambda r, t, e: {"rotation": r, "translation": t, "scale": [e] * 3}
    return {"thirdperson_righthand": m([0, -90, 10], [0, 4.5, .5], e3), "thirdperson_lefthand": m([0, 90, -10], [0, 4.5, .5], e3),
            "firstperson_righthand": m([0, -90, -20], [1.13, 3.6, 1.13], e1), "firstperson_lefthand": m([0, 90, 20], [1.13, 3.6, 1.13], e1),
            "ground": m([0, 0, 90], [0, 2, 0], e3 * .7), "gui": m([0, -25, -42], pg, eg), "fixed": m([0, 180, 45], [0, 0, 0], eg)}


# ---------------------------------------------------------------- armas de fogo
a = Arma("pistola")
a.c(2.6, 9, 13, 11.3, 1.15, "aco", "rebite").c(2.5, 9.3, 5, 11.4, 1.25, "escuro", "ranhura").c(7.2, 10.2, 9.6, 11.36, 1.2, "furo")
a.c(13, 9.5, 14.6, 10.8, .65, "escuro").c(14.6, 9.85, 14.7, 10.45, .3, "furo")
a.c(3.2, 7.7, 12.2, 9, .95, "ferrugem", "rebite").c(9.6, 6.9, 12, 7.7, .7, "escuro")
a.c(3.1, 2.4, 6, 8, 1.05, "fita", giro=-1, eixo=(4.6, 8)).c(2.9, 1.8, 6.2, 2.5, 1.2, "aco", giro=-1, eixo=(4.6, 8)).c(3.4, 5.6, 5.7, 7.4, 1.16, "couro", giro=-1, eixo=(4.6, 8))
a.c(6.4, 5.5, 9.4, 5.9, .4, "aco").c(9, 5.5, 9.4, 7.8, .4, "aco").c(7.3, 6.2, 7.8, 7.8, .3, "latao", giro=1)
a.c(12, 11.3, 12.6, 12.1, .25, "laranja").c(3, 11.3, 3.6, 12, .7, "escuro").c(1.8, 10.2, 2.8, 11.9, .35, "aco", giro=1)
a.c(5.6, 9.6, 8.6, 10.2, 1.22, "amarelo")
a.salvar(tela_de_fogo(.8, [0, -.4, -2], .72, [1.5, 4, -1], .95, [0, 0, 0]))

a = Arma("submetralhadora")
a.c(1.5, 8, 12.5, 10.6, 1.3, "aco", "rebite").c(5, 9.2, 9, 10.2, 1.36, "furo").c(8.4, 9.4, 9.2, 10, 2.4, "claro")
a.c(12.5, 8.2, 19, 10.3, 1.05, "escuro", "furos").c(19, 8.8, 21.4, 9.7, .45, "aco").c(18.4, 8, 19.2, 10.6, 1.25, "ferrugem")
a.c(8.8, 1.2, 10.7, 8, .75, "escuro", "ranhura").c(10.8, .4, 12.6, 7, .75, "escuro", "ranhura").c(8.6, 3.6, 12.8, 5.2, .95, "fita")
a.c(3, 2.8, 5.6, 8, 1, "madeira_escura", giro=-1, eixo=(4.4, 8)).c(2.9, 4.4, 5.7, 5.6, 1.1, "fita", giro=-1, eixo=(4.4, 8))
a.c(5.8, 6, 8.4, 6.4, .35, "aco").c(6.6, 6.4, 7, 8, .25, "latao", giro=1)
a.c(-5.5, 9.3, 1.5, 9.9, .4, "claro").c(-5.5, 6.4, -.4, 7, .4, "claro").c(-.6, 6.4, 1.8, 7, .4, "claro", giro=1, eixo=(-.6, 6.7)).c(-6.2, 5.6, -5.4, 10.5, .95, "ferrugem")
a.c(13.4, 5, 15.2, 8.2, .8, "madeira").c(17.6, 10.3, 18.2, 11.9, .3, "laranja").c(2.4, 10.6, 3.4, 11.7, .8, "escuro").c(4, 10.6, 11.6, 11, .5, "escuro", "ranhura")
a.c(12.6, 8.1, 13.6, 10.4, 1.4, "vermelho")
a.salvar(tela_de_fogo(.72, [0, -.4, -1.5], .66, [1.5, 4.2, -1], .7, [-.5, .5, 0]))

a = Arma("espingarda")
a.c(1, 7.4, 8, 10.8, 1.35, "ferrugem", "rebite").c(3.4, 8.8, 6.6, 10.2, 1.42, "furo").c(1, 10.6, 8, 11.1, .9, "aco")
a.c(8, 9.3, 23, 10.7, .75, "aco").c(23, 9.55, 23.1, 10.45, .45, "furo").c(8, 7.6, 20.5, 8.9, .65, "escuro").c(20.2, 7.4, 21, 10.9, .9, "claro")
a.c(11.5, 6.9, 17, 9.2, 1.25, "madeira", "ranhura").c(9.2, 7.4, 10, 10.9, .95, "fita").c(22, 10.7, 22.5, 11.3, .25, "latao")
a.c(-1.6, 5.8, 1.2, 9.6, 1, "madeira", giro=1, eixo=(1.2, 9)).c(-7, 4, -1, 8, 1.1, "madeira").c(-7.7, 3.7, -6.9, 8.2, 1.2, "couro").c(-5, 3.8, -2.6, 8.2, 1.25, "pano")
a.c(1.6, 5.4, 4.6, 5.8, .4, "aco").c(4.2, 5.4, 4.6, 7.5, .4, "aco").c(2.6, 6, 3, 7.5, .25, "latao", giro=1)
for i in range(4): a.c(1.5 + i * 1.6, 7.9, 2.6 + i * 1.6, 9.9, .5, "vermelho", z0=1.9).c(1.5 + i * 1.6, 7.3, 2.6 + i * 1.6, 7.9, .5, "latao", z0=1.9)
a.salvar(tela_de_fogo(.7, [0, 0, -2.2], .66, [1.5, 4.2, -1], .62, [0, .5, 0]))

a = Arma("fuzil")
a.c(0, 7.5, 10.6, 10.2, 1.15, "aco", "rebite").c(.4, 10.2, 9.6, 11.1, .95, "escuro", "ranhura").c(4.4, 9, 7.6, 9.9, 1.22, "furo").c(6.8, 9.2, 7.6, 9.7, 2.3, "claro")
a.c(10.6, 7.6, 17, 9.9, 1.2, "madeira", "ranhura").c(10.6, 9.9, 17, 10.9, .6, "ferrugem").c(12.2, 7.4, 13.8, 11.1, 1.35, "fita")
a.c(17, 8.5, 23, 9.4, .5, "aco").c(23, 8.1, 25.4, 9.8, .85, "escuro", "ranhura").c(20.4, 9.4, 21.2, 11.8, .35, "aco").c(20, 11.4, 21.6, 11.8, .6, "aco").c(9, 11.1, 10, 11.9, .7, "escuro")
a.c(6.6, 4.4, 9.4, 7.6, .8, "laranja", "ranhura").c(7.3, 1.6, 10, 4.7, .8, "laranja", "ranhura", giro=1, eixo=(8.4, 4.6)).c(8.9, -.4, 11.6, 1.7, .85, "escuro", giro=1, eixo=(10, 1.8))
a.c(1.6, 2.9, 4, 7.6, .95, "couro", giro=-1, eixo=(2.8, 7.6)).c(4, 5.6, 6.5, 6, .35, "aco").c(4.8, 6, 5.2, 7.5, .25, "latao", giro=1)
a.c(-7.5, 5.2, 0, 8.6, 1, "madeira").c(-8.3, 4.8, -7.4, 9, 1.15, "aco").c(-5.6, 5, -3.4, 8.8, 1.15, "pano").c(-1, 6.6, .4, 9.6, 1.05, "madeira")
a.c(-2.6, 5.6, -2, 6.6, 1.3, "aco").c(17.2, 7.6, 21.6, 8.1, .3, "claro").c(1.4, 7.8, 3.8, 9.6, 1.22, "amarelo", "faixa")
a.salvar(tela_de_fogo(.68, [0, 0, -1.8], .64, [1.5, 4.4, -1], .57, [-.3, .7, 0]))

a = Arma("rifle_de_precisao")
a.c(0, 7.4, 10, 9.9, 1.05, "verde", "rebite").c(3.6, 8.7, 7, 9.7, 1.12, "furo").c(2.2, 9, 2.9, 9.6, 2.6, "claro").c(1.9, 8.4, 3.2, 9.1, .45, "escuro", z0=2.6)
a.c(10, 7.2, 17.4, 9.2, 1.1, "madeira_escura", "ranhura").c(11, 7, 12.8, 9.5, 1.25, "pano").c(15, 7, 16.2, 9.5, 1.25, "pano")
a.c(10, 9, 24.6, 9.9, .5, "aco").c(24.6, 8.2, 30, 10.7, 1.25, "vermelho", "ranhura").c(24.2, 8, 24.9, 10.9, 1.4, "escuro").c(29.8, 8.1, 30.4, 10.8, 1.35, "escuro").c(30.4, 9.1, 30.5, 9.8, .35, "furo")
a.c(3, 11.4, 12, 13.2, .9, "escuro").c(11.4, 11, 14.6, 13.6, 1.3, "aco").c(14.6, 11.4, 14.7, 13.2, .9, "lente").c(1.4, 11.1, 3.4, 13.5, 1.2, "aco").c(1.3, 11.5, 1.4, 13.1, .8, "lente")
a.c(6.6, 13.2, 8.2, 14.2, .6, "aco", "ranhura").c(4, 9.9, 5.2, 11.5, .6, "claro").c(10, 9.9, 11.2, 11.5, .6, "claro").c(8, 11.2, 9.6, 13.4, 1.1, "fita")
a.c(5.6, 4.4, 8, 7.5, .75, "escuro", "ranhura").c(1.2, 3.2, 3.6, 7.6, .9, "couro", giro=-1, eixo=(2.4, 7.6)).c(3.6, 5.6, 5.6, 6, .3, "aco").c(4.2, 6, 4.6, 7.5, .22, "latao", giro=1)
a.c(-8, 4.6, 0, 8.2, .95, "madeira_escura").c(-8.9, 4.2, -7.9, 9, 1.1, "couro").c(-6.6, 8.2, -1.6, 9.5, .85, "pano").c(-4.8, 4.4, -3, 8.4, 1.1, "pano")
a.c(17.2, 6.4, 18.2, 9, .9, "aco").c(11.2, 6, 17.6, 6.6, .3, "claro", z0=.8).c(11.2, 6, 17.6, 6.6, .3, "claro", z0=-.8)
a.salvar(tela_de_fogo(.66, [0, 0, -1.6], .62, [1.5, 3.6, -1], .5, [-.8, .3, 0]))

# ---------------------------------------------------------------- brancas
a = Arma("faca")
a.c(7, .4, 9, 5.6, .7, "fita").c(6.8, -.4, 9.2, .5, .85, "aco").c(6.1, 5.4, 9.9, 6.2, .8, "ferrugem").c(6.9, 6.2, 9.1, 12, .3, "claro", "fio").c(7.3, 12, 9.1, 13.4, .3, "claro", "fio").c(7.9, 13.4, 9.1, 14.6, .28, "claro", "fio").c(8.5, 14.6, 9.1, 15.5, .25, "claro")
a.c(6.7, 6.8, 7, 7.3, .3, "aco").c(6.7, 7.8, 7, 8.3, .3, "aco").c(6.7, 8.8, 7, 9.3, .3, "aco")
a.salvar(tela_de_corte(.85, .7, .95, [0, 0, 0]))

a = Arma("facao")
a.c(7, -2, 9.2, 5, .8, "madeira_escura", "rebite").c(6.8, 1, 9.4, 2.6, .95, "couro").c(6.6, -2.8, 9.8, -1.8, .95, "aco").c(6, 5, 10.4, 6, .95, "ferrugem")
a.c(6.6, 6, 10, 12, .38, "aco", "fio").c(6.3, 12, 10.3, 18, .38, "aco", "fio sangue").c(7.2, 18, 10.3, 19.4, .36, "aco", "fio").c(8.6, 19.4, 10.3, 20.6, .34, "aco", "fio")
a.c(7.2, 15.6, 8.4, 16.8, .42, "furo").c(6, 8, 6.7, 8.8, .36, "aco").c(6, 9.6, 6.7, 10.4, .36, "aco").c(6, 11.2, 6.7, 12, .36, "aco")
a.salvar(tela_de_corte(.8, .54, .78, [-1, -1, 0]))

a = Arma("taco_com_pregos")
a.c(7.2, -2, 8.8, 5.4, .8, "fita").c(6.8, -3, 9.2, -1.9, 1.2, "madeira").c(6.9, 5.4, 9.1, 9, 1.1, "madeira").c(6.4, 9, 9.6, 19, 1.6, "madeira", "sangue").c(6.8, 19, 9.2, 19.8, 1.2, "madeira_escura")
a.c(6.2, 10, 9.8, 10.7, 1.8, "ferrugem").c(6.2, 16.6, 9.8, 17.3, 1.8, "ferrugem")
for i, y in enumerate((11.6, 13.4, 15.2, 18)):
    a.c(4 + i % 2 * .6, y, 12 - i % 2 * .6, y + .5, .25, "claro").c(7.75, y + .7, 8.25, y + 1.2, 3.8 - i % 2 * .5, "claro")
a.salvar(tela_de_corte(.8, .52, .76, [-1, -1, 0]))
