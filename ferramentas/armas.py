"""Gera os modelos 3D e as texturas das armas. Uso: python3 ferramentas/armas.py
Cano para +X, cima +Y, largura em Z com centro em 8. Lâminas crescem para +Y."""
import json, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from tintas import pintar, MAT
MAT.update({"concreto": ((128, 126, 118), 14, 18), "carne_viva": ((118, 38, 34), 22, 20)})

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

# ---------------------------------------------------------------- arsenal novo
a = Arma("revolver")
a.c(7.4, 9.6, 15, 10.9, .6, "aco").c(15, 9.9, 15.1, 10.6, .32, "furo").c(8, 8.6, 13.4, 9.4, .4, "escuro").c(3.2, 10.8, 8.6, 11.4, .7, "aco").c(3, 7.6, 4.4, 11, .9, "aco", "rebite").c(7, 7.4, 8, 11, .9, "aco")
a.c(4.4, 8, 7, 10.7, 1.45, "claro", "ranhura").c(4.4, 8.5, 7, 10.2, 1.7, "escuro", "ranhura").c(3.4, 7.2, 8, 7.8, .8, "ferrugem")
a.c(2, 3, 4.6, 8, .95, "madeira", giro=-1, eixo=(4, 8)).c(1.8, 2.4, 4.8, 3.2, 1.1, "latao", giro=-1, eixo=(4, 8)).c(1.9, 10.4, 2.9, 12.2, .35, "claro", giro=1)
a.c(5, 5.6, 7.8, 6, .35, "aco").c(7.4, 5.6, 7.8, 7.4, .35, "aco").c(6, 6, 6.4, 7.4, .25, "latao").c(14, 10.9, 14.6, 11.7, .22, "laranja")
a.salvar(tela_de_fogo(.8, [0, -.4, -2], .74, [1.5, 4, -1], .95, [0, 0, 0]))

a = Arma("cano_serrado")
a.c(7, 9.4, 16.4, 10.9, .75, "aco", z0=.8).c(7, 9.4, 16.4, 10.9, .75, "aco", z0=-.8).c(16.4, 9.7, 16.5, 10.6, .45, "furo", z0=.8).c(16.4, 9.7, 16.5, 10.6, .45, "furo", z0=-.8).c(15.6, 9.2, 16.3, 11.1, 1.65, "ferrugem")
a.c(2.6, 7.6, 7.2, 11, 1.4, "ferrugem", "rebite").c(8, 8, 13.6, 9.5, 1.35, "madeira", "ranhura").c(9.4, 7.8, 11, 11.1, 1.62, "fita")
a.c(1, 3, 3.8, 9, 1.05, "madeira_escura", giro=-2, eixo=(3.4, 9)).c(1.1, 4.6, 3.7, 6.2, 1.2, "pano", giro=-2, eixo=(3.4, 9))
a.c(2.8, 11, 3.6, 12.2, .3, "claro", giro=1, z0=.6).c(2.8, 11, 3.6, 12.2, .3, "claro", giro=1, z0=-.6).c(4, 5.8, 6.8, 6.2, .35, "aco").c(6.4, 5.8, 6.8, 7.6, .35, "aco")
a.salvar(tela_de_fogo(.8, [0, -.4, -2], .74, [1.5, 4, -1], .9, [0, 0, 0]))

a = Arma("carabina")
a.c(.6, 7.8, 9, 10.4, 1.05, "latao", "rebite").c(3.4, 9, 6.8, 9.9, 1.12, "furo").c(9, 9.4, 24, 10.4, .5, "aco").c(24, 9.6, 24.1, 10.2, .28, "furo").c(9, 8.2, 22.4, 9.2, .5, "escuro").c(22, 8, 22.8, 10.6, .75, "claro")
a.c(9, 7.4, 17, 9.4, .95, "madeira", "ranhura").c(12, 7.2, 13.6, 10.6, 1.05, "couro")
a.c(-7.6, 4.4, .4, 8, .9, "madeira").c(-1, 6.8, 1.4, 9.8, .95, "madeira").c(-8.3, 4, -7.4, 8.4, 1, "aco").c(-5.6, 4.2, -3.6, 8.2, 1.05, "couro")
a.c(2, 5, 6.6, 5.4, .4, "latao").c(1.8, 5, 2.3, 7.8, .4, "latao").c(6.2, 5, 6.7, 7.8, .4, "latao").c(4, 5.8, 4.4, 7.8, .25, "aco").c(-.2, 10, .8, 11.6, .35, "claro", giro=1).c(8, 10.4, 8.8, 11.2, .7, "escuro").c(22.8, 10.4, 23.3, 11.3, .22, "laranja")
for i in range(4): a.c(-5.4 + i * 1.1, 6.2, -4.7 + i * 1.1, 8.1, .3, "latao", z0=1.2)
a.salvar(tela_de_fogo(.68, [0, 0, -1.8], .64, [1.5, 4.4, -1], .58, [-.3, .7, 0]))

a = Arma("metralhadora_pesada")
a.c(-1, 7, 11, 11, 1.7, "verde", "rebite").c(-1, 11, 10, 11.8, 1.2, "escuro", "ranhura").c(3, 8.6, 8, 10.4, 1.78, "furo").c(11, 7.4, 20, 10.6, 1.45, "escuro", "furos").c(20, 8.4, 26, 9.7, .6, "aco").c(26, 7.8, 28, 10.3, 1.05, "ferrugem", "ranhura").c(19.4, 7, 20.4, 11, 1.7, "ferrugem")
a.c(4, 11.8, 5, 14, .4, "aco").c(4, 13.6, 10, 14.3, .5, "couro").c(9, 11.8, 10, 14, .4, "aco")
a.c(3.4, 2.6, 9.4, 7.2, 2.1, "verde", "rebite", z0=1.4).c(3.2, 6.8, 9.6, 7.6, 2.3, "aco", z0=1.4)
for i in range(5): a.c(3.4 + i * 1.15, 7.6, 4.1 + i * 1.15, 9.2, .8, "latao", z0=2.1)
a.c(-.4, 2.6, 2, 7.2, 1, "fita", giro=-1, eixo=(1, 7.2)).c(-8, 7.4, -1, 8.4, .5, "aco").c(-8, 4.8, -1, 5.6, .5, "aco").c(-9, 4, -7.8, 9.8, 1.4, "couro")
a.c(16, 3, 16.8, 7.6, .4, "aco", giro=1, z0=1.4).c(16, 3, 16.8, 7.6, .4, "aco", giro=1, z0=-1.4).c(12.6, 7.3, 14, 10.7, 1.55, "amarelo", "faixa")
a.salvar(tela_de_fogo(.72, [0, .4, -1.6], .62, [1.6, 3.6, -1], .52, [-.4, .3, 0]))

a = Arma("pistola_de_pregos")
a.c(3, 8, 12, 11.4, 1.5, "amarelo", "rebite").c(3, 11.4, 9, 12.2, 1.1, "escuro", "ranhura").c(12, 7.6, 14, 11, 1.1, "escuro").c(14, 8.6, 16.4, 9.8, .5, "claro").c(16.4, 9, 16.5, 9.5, .25, "furo").c(1.6, 8.4, 3, 11, 1.2, "escuro", "furos")
a.c(3.2, 3, 6, 8.4, 1, "borracha", "ranhura", giro=-1, eixo=(4.6, 8.2)).c(2, 1, 7, 3, 1.4, "escuro", "rebite").c(11.4, 2, 13, 8, .7, "aco", "ranhura", giro=1, eixo=(12, 8))
a.c(5.4, 8.8, 9.4, 10.6, 1.56, "fita").c(6.6, 5.8, 9.2, 6.2, .35, "aco").c(7, 6.2, 7.5, 8, .3, "vermelho").c(6, 11.8, 7.6, 13, .5, "vermelho")
a.salvar(tela_de_fogo(.78, [0, -.4, -2], .7, [1.5, 4, -1], .9, [0, 0, 0]))


def besta(nome, arco, corpo, larg, extra):
    a = Arma(nome)
    a.c(-3, 7.8, 15, 9.4, .8, corpo, "ranhura").c(-6, 6.4, -2, 9, .95, corpo).c(-6.8, 5.8, -5.8, 9.4, 1.1, "couro").c(0, 4.4, 2.4, 8, .8, "couro", giro=-1, eixo=(1.4, 8))
    a.c(12.6, 7.4, 14.4, 9.8, 1.3, "ferrugem", "rebite")
    for k in (1, -1):
        for i in range(4): a.c(13.4 - i * .9, 8 - 0, 14.6 - i * .9, 9.2, larg / 8, arco, z0=k * (1 + larg / 8 + i * larg / 4))
        a.c(9.6, 7.8, 10.8, 9.5, .5, "claro", z0=k * (1.3 + larg))
        for i in range(4): a.c(9.6 - i * 1.6, 9.5, 10 - i * 1.6, 9.7, larg / 8 + .1, "fita", z0=k * (larg - i * larg / 4 + .5))
    a.c(3.6, 9.4, 4.8, 10.2, .5, "aco").c(4.6, 9.6, 17, 10, .2, "claro").c(17, 9.4, 18.2, 10.2, .4, "aco").c(3, 6, 5.4, 6.4, .3, "aco").c(4, 6.4, 4.4, 7.8, .22, "latao").c(12, 5.4, 15.6, 6, .3, "aco").c(15, 5.4, 15.6, 7.8, .3, "aco")
    extra(a); a.salvar(tela_de_fogo(.72, [0, .3, -1.6], .6, [1.5, 3.8, -1], .66, [0, 0, 0]))


besta("besta_de_sucata", "aco", "madeira", 6, lambda a: a.c(6, 7.6, 8, 9.6, .95, "fita").c(-1.6, 7.6, -.4, 9.5, .95, "pano"))
besta("besta_da_arapuca", "osso", "madeira_escura", 8, lambda a: a.c(6, 7.5, 9, 9.6, 1, "pelo").c(-5, 6, -3, 9.2, 1.1, "pelo").c(15, 7.6, 16.6, 9.6, 1.1, "osso").c(16.6, 8.6, 17.6, 9.1, .3, "osso", z0=.8).c(16.6, 8.6, 17.6, 9.1, .3, "osso", z0=-.8)
      .c(1, 9.4, 3.4, 12, .7, "escuro").c(.8, 10, 3.6, 11.6, .5, "verde").c(5, 4.6, 5.6, 7.8, .2, "osso").c(7, 5.2, 7.6, 7.8, .2, "osso").c(9, 4.4, 9.6, 7.8, .2, "osso").c(4.6, 9.6, 17, 10.1, .22, "vermelho", z0=.7))

# as dos reis
a = Arma("revolver_do_barao")
a.c(7.4, 9.4, 18.4, 11, .7, "latao", "rebite").c(18.4, 9.8, 18.5, 10.7, .36, "furo").c(8, 8.2, 16.6, 9.2, .5, "escuro").c(3, 11, 9, 11.7, .8, "latao").c(2.8, 7.4, 4.3, 11.2, 1, "latao", "rebite").c(7.1, 7.2, 8.2, 11.2, 1, "latao").c(17.4, 9.1, 18.2, 11.3, .9, "claro")
a.c(4.3, 7.8, 7.1, 10.9, 1.6, "claro", "ranhura").c(4.3, 8.4, 7.1, 10.3, 1.85, "latao", "ranhura").c(1.8, 2.6, 4.6, 8, 1, "osso", giro=-1, eixo=(4, 8)).c(1.6, 1.8, 4.8, 2.8, 1.2, "latao", giro=-1, eixo=(4, 8)).c(2.6, 4.6, 3.8, 5.8, 1.08, "vermelho", giro=-1, eixo=(4, 8))
a.c(1.7, 10.4, 2.8, 12.6, .4, "claro", giro=1).c(5, 5.4, 8, 5.8, .4, "latao").c(7.6, 5.4, 8, 7.2, .4, "latao").c(6, 5.8, 6.4, 7.2, .25, "aco").c(17.4, 11, 18, 12, .25, "vermelho").c(10, 11, 11, 11.5, .5, "latao").c(12, 11, 13, 11.5, .5, "latao").c(14, 11, 15, 11.5, .5, "latao")
a.salvar(tela_de_fogo(.82, [0, -.4, -2], .74, [1.5, 4, -1], .86, [-.6, 0, 0]))

a = Arma("lanca_chamas_da_fornalha")
a.c(0, 7.6, 12, 10.4, 1.2, "escuro", "rebite").c(12, 8.2, 22, 9.8, .8, "aco", "furos").c(22, 7.4, 26, 10.6, 1.4, "ferrugem", "ranhura").c(26, 8, 26.2, 10, 1, "laranja").c(23.4, 6.4, 25.4, 7.2, .4, "latao").c(25.4, 6.4, 26.6, 7.6, .35, "laranja")
a.c(-7, 7, 4, 10.6, 1.6, "vermelho", "faixa", z0=2.6).c(-7.8, 7.6, -7, 10, 1.1, "aco", z0=2.6).c(4, 7.6, 5, 10, 1.1, "aco", z0=2.6).c(-7, 7, 4, 10.6, 1.6, "ferrugem", "rebite", z0=-2.6).c(4, 7.6, 5, 10, 1.1, "aco", z0=-2.6)
a.c(4.8, 10, 12.6, 10.7, .35, "latao", z0=1.4).c(5, 6.6, 12, 7.4, .4, "borracha").c(-4, 10.6, 0, 12.4, .5, "aco").c(-3, 12.2, 8, 12.9, .5, "couro").c(7, 10.4, 8, 12.4, .4, "aco")
a.c(1, 2.8, 3.4, 7.8, 1, "couro", giro=-1, eixo=(2.4, 7.8)).c(13.4, 4, 15.4, 8.4, .8, "couro").c(3.8, 5.6, 6.4, 6, .35, "aco").c(4.6, 6, 5, 7.6, .25, "laranja").c(8.6, 10.4, 10.6, 12, .9, "claro").c(9, 10.8, 10.2, 11.8, .95, "amarelo")
a.salvar(tela_de_fogo(.74, [0, .2, -1.6], .6, [1.7, 3.6, -1], .52, [-.2, 0, 0]))

a = Arma("rifle_magnetico_do_lobo")
a.c(-1, 7.2, 10, 10.4, 1.3, "claro", "rebite").c(1, 8.4, 6, 9.8, 1.38, "lente").c(-1, 10.4, 10, 11, 1, "escuro", "ranhura").c(10, 9.8, 28, 10.8, .55, "claro").c(10, 7.4, 28, 8.4, .55, "claro").c(10, 8.7, 27.6, 9.5, .3, "lente")
for x in (12, 16, 20, 24): a.c(x, 6.9, x + 1.6, 11.3, 1.1, "escuro", "ranhura").c(x + .4, 8.2, x + 1.2, 10, 1.2, "lente")
a.c(28, 7, 29, 11.2, .9, "aco").c(2, 11.8, 11, 13.6, .9, "escuro").c(11, 11.5, 13, 13.9, 1.2, "aco").c(13, 12, 13.1, 13.4, .8, "vermelho").c(3, 11, 4.4, 12, .5, "aco").c(8.6, 11, 10, 12, .5, "aco")
a.c(4.6, 3.6, 8, 7.2, .9, "lente", "ranhura").c(4.4, 3, 8.2, 3.8, 1, "aco").c(.4, 2.8, 2.8, 7.4, .9, "borracha", giro=-1, eixo=(1.6, 7.4)).c(2.8, 5.4, 4.4, 5.8, .3, "aco")
a.c(-8, 5, -1, 8.8, 1, "claro", "rebite").c(-8.8, 4.6, -7.8, 9.4, 1.15, "pelo").c(-6, 4.8, -3.4, 9, 1.12, "pelo").c(-2.2, 6, -.6, 9.6, 1.2, "escuro").c(6, 6.6, 12, 7.2, .3, "lente", z0=1.1)
a.salvar(tela_de_fogo(.68, [0, 0, -1.6], .62, [1.5, 3.6, -1], .5, [-.6, .3, 0]))

a = Arma("injetor_do_professor")
a.c(2, 8, 11, 10.8, 1.1, "claro", "rebite").c(3.4, 10.8, 9.6, 13.4, 1.15, "verde_acido", "ranhura").c(2.8, 10.6, 3.6, 13.6, 1.35, "aco").c(9.4, 10.6, 10.2, 13.6, 1.35, "aco").c(11, 8.4, 15.6, 10.4, .75, "aco", "ranhura").c(15.6, 9, 20.6, 9.7, .28, "claro").c(20.6, 9.2, 22.4, 9.5, .14, "claro")
a.c(11.6, 10.4, 12.2, 11.4, .5, "vermelho").c(12, 7.2, 14.4, 8.2, .9, "verde_acido").c(-.6, 8.8, 2, 10, .5, "aco").c(-1.6, 8.2, -.6, 10.6, 1, "vermelho").c(2.6, 3, 5.2, 8.2, 1, "osso", giro=-1, eixo=(4, 8.2)).c(2.4, 4.4, 5.4, 5.6, 1.1, "vermelho", giro=-1, eixo=(4, 8.2))
a.c(5.6, 5.8, 8.6, 6.2, .35, "aco").c(8.2, 5.8, 8.6, 8, .35, "aco").c(6.4, 6.2, 6.8, 8, .25, "latao").c(9.8, 12, 13, 12.5, .25, "borracha").c(12.6, 10.4, 13.1, 12.5, .25, "borracha").c(5.6, 13.4, 7.4, 14.2, .5, "aco")
a.salvar(tela_de_fogo(.8, [0, -.4, -2], .72, [1.5, 3.8, -1], .78, [-.8, -.2, 0]))

# brancas
a = Arma("pe_de_cabra")
a.c(7.3, -2, 8.7, 17, .6, "vermelho").c(7.2, 1, 8.8, 5, .75, "fita").c(7.3, -3.4, 8.7, -2, .75, "claro").c(6.9, -4.2, 9.1, -3.2, .85, "claro").c(7.3, 16.6, 11, 18, .6, "vermelho").c(10.4, 14.6, 11.6, 17.6, .7, "claro", "fio").c(10.8, 13.6, 11.6, 14.8, .8, "claro")
a.salvar(tela_de_corte(.8, .54, .78, [-1, -1, 0]))
a = Arma("machado_de_incendio")
a.c(7.3, -4, 8.7, 18, .6, "madeira").c(7.1, -3, 8.9, 1, .75, "fita").c(7, 14, 9, 18.4, .9, "vermelho", "rebite").c(9, 14.4, 11, 18, .6, "vermelho").c(11, 13.6, 12.6, 18.8, .4, "claro", "fio sangue").c(12.6, 13, 13.4, 19.4, .22, "claro", "fio").c(4.8, 15.4, 7, 17, .5, "vermelho").c(3.6, 15.8, 4.8, 16.6, .3, "claro")
a.salvar(tela_de_corte(.8, .52, .74, [-1, -1, 0]))
a = Arma("marreta")
a.c(7.3, -5, 8.7, 15, .65, "madeira_escura").c(7.1, -4, 8.9, 1, .8, "couro").c(3, 14, 13, 18.6, 2.3, "escuro", "rebite").c(2.2, 14.4, 3, 18.2, 2, "claro").c(13, 14.4, 13.8, 18.2, 2, "claro", "sangue").c(6.6, 13.6, 9.4, 19, 2.5, "ferrugem")
a.salvar(tela_de_corte(.8, .5, .72, [-1, -1, 0]))
a = Arma("lanca_de_sucata")
a.c(7.4, -10, 8.6, 18, .55, "madeira").c(7.2, 0, 8.8, 4, .7, "pano").c(7, 16, 9, 19, .8, "fita").c(6.8, 19, 9.2, 24, .35, "claro", "fio").c(7.3, 24, 8.9, 26.4, .3, "claro", "fio").c(7.8, 26.4, 8.5, 28, .22, "claro").c(5.6, 18.6, 6.8, 20.4, .3, "ferrugem").c(9.2, 18.6, 10.4, 20.4, .3, "ferrugem").c(9, 12, 11.6, 16, .15, "vermelho").c(7.3, -11, 8.7, -10, .7, "aco")
a.salvar(tela_de_corte(.8, .46, .55, [-1, -1, 0]))
a = Arma("motosserra")
a.c(5, -2, 11, 5, 2, "laranja", "rebite").c(5.6, -1, 10.4, 3, 2.3, "escuro", "ranhura").c(6, 5, 10, 6.4, 1.6, "escuro").c(6.8, 6.4, 9.2, 21, .35, "claro", "furos").c(6.2, 6.4, 6.9, 20.6, .28, "escuro", "ranhura").c(9.1, 6.4, 9.8, 20.6, .28, "escuro", "ranhura").c(6.8, 21, 9.2, 21.7, .28, "escuro")
for i in range(7): a.c(5.8, 7.4 + i * 2, 6.3, 8 + i * 2, .22, "claro").c(9.7, 6.6 + i * 2, 10.2, 7.2 + i * 2, .22, "claro", "sangue")
a.c(6.4, -7, 9.6, -5.8, .7, "borracha").c(6.4, -6.4, 7.2, -2, .7, "borracha").c(8.8, -6.4, 9.6, -2, .7, "borracha").c(11, 1, 12.4, 5, .6, "borracha").c(3.4, 0, 5, 3, 1, "aco", "furos").c(10.6, -1.4, 11.8, .4, .7, "vermelho")
a.salvar(tela_de_corte(.8, .54, .7, [-1, 0, 0]))

# guerra
a = Arma("lanca_foguetes")
a.c(-8, 8, 18, 11.6, 1.8, "verde", "rebite").c(-9.6, 7.2, -8, 12.4, 2.6, "ferrugem", "ranhura").c(18, 7.6, 20, 12, 2.2, "aco", "rebite").c(20, 8.4, 20.1, 11.2, 1.4, "furo").c(-2, 7.7, 1, 11.9, 2.1, "fita").c(8, 7.7, 9.4, 11.9, 2.1, "amarelo", "faixa")
a.c(20, 9, 24, 10.6, .8, "vermelho", "rebite").c(24, 9.3, 26, 10.3, .5, "claro").c(26, 9.6, 27, 10, .2, "claro").c(3, 11.6, 9, 13.6, .7, "escuro", z0=-1).c(8.6, 11.8, 9.4, 13.4, .5, "lente", z0=-1)
a.c(1, 3, 3.4, 8, .9, "couro", giro=-1, eixo=(2.4, 8)).c(9, 3.6, 11, 8, .9, "madeira").c(3.4, 5.6, 6, 6, .35, "aco").c(4.2, 6, 4.6, 7.6, .25, "latao").c(-7, 5.2, -2.6, 8, 1.2, "couro").c(12, 11.6, 13, 13, .3, "aco").c(-6, 11.6, -4.6, 12.4, .5, "osso").c(14, 7.8, 15, 11.8, 2, "ferrugem", "rebite")
a.salvar(tela_de_fogo(.8, [0, 1.6, 1], .66, [1.6, 3.4, -1], .54, [-1.2, -.6, 0]))
a = Arma("foguete")
a.c(2, 7, 11, 10, 1.5, "verde", "rebite").c(8, 6.9, 9.2, 10.1, 1.6, "amarelo", "faixa").c(11, 6.6, 14, 10.4, 1.9, "vermelho", "rebite").c(14, 7.4, 16, 9.6, 1.1, "vermelho").c(16, 8, 17.4, 9, .5, "claro").c(0, 7.6, 2, 9.4, .9, "escuro", "ranhura")
a.c(0, 4.6, 3.4, 7, .25, "aco").c(0, 10, 3.4, 12.4, .25, "aco").c(0, 8.2, 3.4, 8.8, 3.8, "aco")
a.salvar(tela_de_fogo(.5, [0, 2, 0], .5, [1.5, 4, -1], .8, [-.6, -.6, 0]))
a = Arma("carga_de_demolicao")
for i, x in enumerate((3, 6.4, 9.8)): a.c(x, 4, x + 3, 12, 1.5, "vermelho", "ranhura", z0=-1.2).c(x, 4, x + 3, 12, 1.5, "vermelho", "ranhura", z0=1.8)
a.c(2.6, 6, 13.2, 7.4, 3.5, "fita").c(2.6, 9, 13.2, 10.4, 3.5, "fita").c(5, 6.4, 11, 10.8, 4.1, "escuro", "rebite").c(5.8, 8.4, 10.2, 10, 4.3, "verde_acido").c(6, 7, 7, 7.8, 4.4, "vermelho").c(8.6, 7, 9.6, 7.8, 4.4, "latao").c(4.4, 12, 5, 14, .3, "latao").c(5, 13.4, 10, 14, .3, "borracha").c(10, 10.8, 10.6, 14, .3, "borracha")
a.salvar(tela_de_fogo(.55, [0, 2, 0], .55, [1.5, 4, -1], .95, [0, 0, 0]))
# Perfurante: tubo de aço com ponta, para atravessar lata.
a = Arma("carga_perfurante")
a.c(3, 5, 12, 11, 6, "aco", "rebite").c(12, 6, 14, 10, 4, "latao").c(14, 7, 15.4, 9, 2, "latao").c(1.8, 5.6, 3, 10.4, 5, "escuro").c(4.4, 4.7, 5.8, 11.3, 6.6, "fita").c(9.4, 4.7, 10.8, 11.3, 6.6, "fita").c(6.2, 11, 9, 12.4, 3, "escuro", "rebite").c(6.8, 12.4, 7.4, 13.2, .6, "vermelho").c(6.3, 6.4, 8.9, 9.6, 6.3, "amarelo", "faixa")
a.salvar(tela_de_fogo(.55, [0, 2, 0], .55, [1.5, 4, -1], .95, [0, 0, 0]))
# Térmica: dois cilindros de gasolina presos a um prato que derrete aço.
a = Arma("coracao_do_colosso")
a.c(4.4, 3, 11.6, 11.6, 3, "carne_viva").c(3.4, 5, 12.6, 10, 2.4, "carne_viva").c(5.4, 1.4, 10, 3, 2, "carne_viva").c(5.6, 4.4, 9, 8, 3.5, "verde_acido").c(9.2, 7.4, 11, 9.6, 3.3, "verde_acido").c(4, 8.4, 5.6, 10, 3.1, "verde_acido")
a.c(4.6, 11.4, 6.8, 14.4, 1.1, "vermelho").c(8.4, 11.4, 11, 15.2, 1.3, "vermelho").c(11, 12.4, 13.4, 14, .8, "vermelho").c(2.6, 6.4, 13.4, 7.2, 3.2, "aco", "", 22.5).c(7.4, -.4, 8.4, 6, .5, "aco")
a.salvar(tela_de_fogo(.5, [0, 2.5, 0], .5, [1.5, 4, -1], .95, [0, 0, 0]))
a = Arma("punho_do_colosso")
a.c(7.1, -6, 8.9, 12, .9, "aco").c(6.9, -5, 9.1, 1, 1.1, "couro").c(6.9, 4, 9.1, 7, 1.1, "fita").c(7.2, -7.4, 8.8, -6, 1.3, "ferrugem")
a.c(2.4, 11, 13.6, 20.6, 4.2, "concreto").c(1.8, 13, 14.2, 15, 4.5, "ferrugem", "rebite").c(1.2, 12, 2.4, 19.6, 3.4, "aco", "sangue").c(5.6, 20.6, 10.4, 21.8, 2.6, "carne_viva").c(4.6, 15.6, 9.4, 19.4, 4.7, "carne_viva").c(5.8, 16.4, 8.4, 18.6, 5, "verde_acido")
for x, y in ((3.2, 20.4), (11.4, 20.4), (13.4, 17)): a.c(x, y, x + .8, y + 3, .4, "aco", "", 22.5)
a.c(.2, 16, 1.4, 16.8, .4, "aco").c(.4, 13.6, 1.4, 14.4, .4, "aco", z0=-2)
a.salvar(tela_de_corte(.95, .55, .66, [-1, -2, 0]))
a = Arma("carga_termica")
a.c(2.6, 3, 13.4, 13, 1.6, "escuro", "rebite", z0=-3).c(3.6, 4, 12.4, 12, .8, "laranja", "ranhura", z0=-3.8)
for x in (3.4, 8.6): a.c(x, 3.6, x + 4, 12.4, 3.6, "vermelho", "ranhura", z0=.6).c(x + .8, 12.4, x + 3.2, 13.4, 2, "latao", z0=.6)
a.c(2.8, 5, 13.2, 6.2, 4.4, "aco", z0=.4).c(2.8, 9.8, 13.2, 11, 4.4, "aco", z0=.4).c(6, 6.8, 10, 9.4, 1, "escuro", z0=3).c(6.6, 7.4, 9.4, 8.8, .5, "verde_acido", z0=3.7).c(4.6, 13.4, 11.4, 14, .6, "borracha", z0=.6)
a.salvar(tela_de_fogo(.55, [0, 2, 0], .55, [1.5, 4, -1], .95, [0, 0, 0]))
