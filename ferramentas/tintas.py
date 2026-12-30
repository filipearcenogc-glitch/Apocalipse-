"""Materiais pintados, usados pelas armas e pelo pessoal."""
import math
import numpy as np

MAT = {  # cor, contraste, brilho da quina
    "aco": ((74, 78, 84), 9, 52), "escuro": ((38, 40, 44), 6, 34), "claro": ((142, 146, 150), 12, 60),
    "ferrugem": ((112, 66, 40), 20, 34), "madeira": ((116, 74, 42), 9, 34), "madeira_escura": ((78, 48, 30), 8, 28),
    "fita": ((150, 142, 120), 8, 18), "couro": ((66, 44, 32), 7, 22), "pano": ((112, 96, 66), 10, 14), "verde": ((74, 84, 54), 8, 26),
    "vermelho": ((150, 40, 30), 12, 34), "latao": ((186, 142, 62), 12, 56), "amarelo": ((196, 152, 40), 12, 34),
    "lente": ((58, 150, 176), 8, 60), "furo": ((14, 14, 16), 3, 6), "osso": ((206, 196, 168), 8, 24), "laranja": ((206, 100, 36), 10, 40),
    "verde_acido": ((124, 190, 50), 14, 50), "borracha": ((34, 33, 34), 6, 20), "pelo": ((122, 116, 108), 24, 12)}


def pintar(w, h, mat, r, extra):
    cor, ruido, quina = MAT[mat]
    a = np.zeros((h, w, 3), float) + cor
    a += r.normal(0, ruido * 0.55, (h, w, 1))
    a += (np.linspace(ruido, -ruido, h)[:, None, None])
    if mat.startswith("madeira"):
        for y in range(h):
            if r.random() < .5: a[y] -= r.integers(6, 20)
        if w > 8 and h > 4: a[h // 2 - 1:h // 2 + 1, w // 3:w // 3 + 3] -= 26
    if mat in ("aco", "escuro", "claro", "verde", "amarelo", "vermelho") and w * h > 24:
        for _ in range(max(1, w * h // 70)):  # riscos e pontos de ferrugem
            x, y = r.integers(0, w), r.integers(0, h)
            if r.random() < .5: a[y, x:x + r.integers(2, 6)] += 30
            else: a[y:y + 2, x:x + r.integers(1, 4)] = np.array((118, 70, 42)) + r.normal(0, 8, 3)
    if mat in ("fita", "couro", "pano"):
        for x in range(w):
            for y in range(h):
                if (x + y * (1 if mat != "pano" else 2)) % 5 == 0: a[y, x] -= 26
    if w > 2 and h > 2:
        a[0] += quina; a[:, 0] += quina * .45; a[-1] -= quina * .55; a[:, -1] -= quina * .35
    if "ranhura" in extra:
        for x in range(1, w - 1, 3): a[1:-1, x] -= 34
    if "sulco" in extra:
        for x in range(w): a[(x // 2 % 2)::3, x] -= 16
    if "furos" in extra:
        for x in range(3, w - 3, 5): a[h // 2 - 1:h // 2 + 1, x:x + 2] = (12, 12, 14)
    if "rebite" in extra and w > 6 and h > 4:
        for x, y in ((2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)): a[y, x] = (176, 172, 160); a[min(h - 1, y + 1), x] -= 30
    if "faixa" in extra:
        for x in range(w):
            for y in range(h):
                if (x + y) % 8 < 4: a[y, x] = np.array((198, 152, 36)) + r.normal(0, 9)
    if "dentes" in extra:
        for x in range(0, w): a[-1 - (x % 3 == 0):, x] = (210, 212, 214)
    if "fio" in extra: a[:, -max(1, w // 4):] = np.array((196, 200, 204)) + r.normal(0, 7, (h, max(1, w // 4), 1))
    if "sangue" in extra:
        for x in range(w):
            c = int(abs(math.sin(x * 1.7)) * h * .3 + r.integers(0, 3))
            a[:c, x] = a[:c, x] * .35 + np.array((96, 14, 12)) * .65
    if mat == "pelo":
        for x in range(w): a[:, x] += r.normal(0, 16); a[r.integers(0, h):, x] -= 14
    return a.clip(0, 255)
