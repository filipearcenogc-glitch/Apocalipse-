"""Armaduras (ícone e textura vestida) e itens soltos. Uso: python3 ferramentas/roupas.py"""
import json, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from tintas import pintar, MAT

BASE = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/aqui_ainda_cresce")
MAT.update({"farda": ((78, 86, 58), 9, 26), "lona": ((132, 104, 64), 9, 22), "carvao": ((46, 42, 42), 10, 38), "brasa": ((232, 110, 30), 16, 40), "azul": ((58, 74, 96), 8, 26)})
# base, detalhe, reforço, enfeite
CONJ = {"estrada": ("couro", "borracha", "ferrugem", "claro"), "cacador": ("lona", "pelo", "madeira_escura", "osso"), "alfandega": ("azul", "latao", "couro", "latao"),
        "ossos": ("couro", "osso", "osso", "vermelho"), "militar": ("farda", "escuro", "verde", "pano"), "forja": ("carvao", "brasa", "aco", "brasa")}
FORMA = {
    "capacete": ["................", "................", "................", "....bbbbbbbb....", "...bbbbbbbbbb...", "..bbbbddddbbbb..", "..bbbbddddbbbb..", "..rrrrrrrrrrrr..", "..rbbbbbbbbbbr..", "..bb..e..e..bb..", "..bb........bb..", "..rr........rr..", "................", "................", "................", "................"],
    "peitoral": ["................", "..rrr......rrr..", ".rrrrb....brrrr.", ".rrrbbb..bbbrrr.", ".bb.bbbbbbbb.bb.", ".bb.bddddddb.bb.", ".bb.bddeeddb.bb.", "....bddeeddb....", "....bddddddb....", "....bbbbbbbb....", "....rrrrrrrr....", "....bbbddbbb....", "....bbbbbbbb....", "................", "................", "................"],
    "perneiras": ["................", "................", "...rrrrrrrrrr...", "...rrreeeerrr...", "...bbbbbbbbbb...", "...bbbbbbbbbb...", "...bbbb..bbbb...", "...bddb..bddb...", "...bddb..bddb...", "...bbbb..bbbb...", "...bbbb..bbbb...", "...bbbb..bbbb...", "...rrrr..rrrr...", "................", "................", "................"],
    "botas": ["................", "................", "................", "................", "................", "..rrrr....rrrr..", "..bbbb....bbbb..", "..beeb....beeb..", "..bbbb....bbbb..", "..bbbb....bbbb..", ".bbbbb....bbbbb.", ".ddddb....bdddd.", ".rrrrr....rrrrr.", "................", "................", "................"]}


def modelo(nome): json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"aqui_ainda_cresce:item/{nome}"}}, open(f"{BASE}/models/item/{nome}.json", "w"), indent=2)


def icone(nome, linhas, cores, r):
    """Contorno escuro, luz de cima à esquerda."""
    h, w = len(linhas), len(linhas[0]); a = np.zeros((h, w, 4)); t = lambda x, y: 0 <= x < w and 0 <= y < h and linhas[y][x] != "."
    for y in range(h):
        for x in range(w):
            k = linhas[y][x]
            if k == ".": continue
            c = np.array(cores[k], float) + r.normal(0, 7)
            mesmo = lambda i, j: t(i, j) and linhas[j][i] == k
            if not mesmo(x, y - 1) or not mesmo(x - 1, y): c = c * 1.18 + 10
            if not mesmo(x, y + 1) or not mesmo(x + 1, y): c *= .74
            if not t(x + 1, y) or not t(x, y + 1) or not t(x - 1, y) or not t(x, y - 1): c *= .72
            a[y, x] = (*c.clip(0, 255), 255)
    Image.fromarray(a.astype(np.uint8)).save(f"{BASE}/textures/item/{nome}.png"); modelo(nome)


def faces(u, v, w, h, d): return {"cima": (u + d, v, w, d), "baixo": (u + d + w, v, w, d), "direita": (u, v + d, d, h), "frente": (u + d, v + d, w, h), "esquerda": (u + d + w, v + d, d, h), "costas": (u + 2 * d + w, v + d, w, h)}


def vestida(id, m, r):
    base, det, ref, enf = m; E = 2
    def caixa(im, c, mat, so=None, extra="", y0=0, y1=1):
        for l, (x, y, w, h) in faces(*c).items():
            if so and l not in so: continue
            H = h * E; p = pintar(w * E, H, mat, r, extra); a, b = (int(H * y0), int(H * y1)) if l not in ("cima", "baixo") else (0, H)
            z = im[y * E:(y + h) * E, x * E:(x + w) * E]; z[a:b, :, :3], z[a:b, :, 3] = p[a:b], 255
    def mancha(im, c, l, mat, x, y, w, h, extra=""):
        u, v, _, _ = faces(*c)[l]; z = im[v * E + y:v * E + y + h, u * E + x:u * E + x + w]; z[..., :3], z[..., 3] = pintar(w, h, mat, r, extra), 255
    CAB, ELMO, TR, BR, PE = (0, 0, 8, 8, 8), (32, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)
    LAD = ("direita", "frente", "esquerda", "costas")
    a = np.zeros((64, 128, 4)); b = np.zeros((64, 128, 4))
    # capacete: aba de cima inteira, rosto aberto
    caixa(a, CAB, base, ("cima", "direita", "costas", "esquerda"), "rebite", 0, .8); caixa(a, CAB, base, ("frente",), "", 0, .4)
    for l in LAD: mancha(a, CAB, l, ref, 0, 5, 16, 2)
    if id == "estrada": mancha(a, CAB, "frente", "lente", 2, 4, 5, 3); mancha(a, CAB, "frente", "lente", 9, 4, 5, 3); mancha(a, CAB, "cima", "ferrugem", 7, 0, 2, 16, "ranhura")
    if id == "cacador": caixa(a, ELMO, "pelo", ("cima", "direita", "costas", "esquerda"), "", 0, .55); mancha(a, CAB, "frente", "pelo", 0, 0, 16, 5)
    if id == "alfandega": mancha(a, CAB, "frente", "latao", 6, 0, 4, 5, "rebite"); mancha(a, CAB, "frente", "escuro", 0, 5, 16, 3)
    if id == "ossos":
        caixa(a, CAB, "osso", ("frente",), "", 0, 1); z = a[16:32, 16:32]
        for x in (2, 9): z[5:10, x:x + 5] = 0
        z[10:12, 7:9, :3] = 30; z[13:, 1::3, :3] = 40; caixa(a, ELMO, "osso", ("cima",)); mancha(a, CAB, "cima", "vermelho", 7, 0, 2, 16)
    if id == "militar": caixa(a, ELMO, "farda", ("cima",) + LAD, "", 0, .42); mancha(a, ELMO, "frente", "lente", 3, 1, 10, 4); mancha(a, CAB, "direita", "escuro", 6, 6, 5, 6)
    if id == "forja":
        caixa(a, CAB, "aco", ("frente",), "rebite", 0, 1); mancha(a, CAB, "frente", "brasa", 2, 6, 12, 3); a[22:25, 16 + 7:16 + 9, :3] = 40
        for y in (11, 13): mancha(a, CAB, "frente", "furo", 4, y, 8, 1)
    # peito e braços
    caixa(a, TR, base, None, "rebite"); mancha(a, TR, "frente", det, 2, 3, 12, 10, "rebite" if det != "pelo" else ""); mancha(a, TR, "costas", det, 3, 4, 10, 9)
    mancha(a, TR, "frente", enf, 6, 5, 4, 4)
    for l in LAD: mancha(a, TR, l, ref, 0, 19, faces(*TR)[l][2] * 2, 3, "ranhura")
    if id == "ossos":
        for y in (4, 7, 10, 13): mancha(a, TR, "frente", base, 2, y + 1, 12, 1)
        mancha(a, TR, "frente", "osso", 7, 3, 2, 14)
    if id == "militar":
        for x in (1, 6, 11): mancha(a, TR, "frente", "pano", x, 13, 4, 5, "rebite")
    if id == "alfandega":
        for y in range(3, 18, 4): mancha(a, TR, "frente", "latao", 7, y, 2, 2)
    if id == "forja": mancha(a, TR, "frente", "aco", 3, 4, 10, 8, "rebite"); mancha(a, TR, "frente", "brasa", 5, 7, 6, 2)
    caixa(a, BR, ref, ("cima",) + LAD, "rebite" if ref != "osso" else "ranhura", 0, .38); caixa(a, BR, base, LAD, "", .38, .5)
    for l in LAD: mancha(a, BR, l, det, 0, 7, 8, 2)
    if id in ("forja", "militar", "alfandega"): caixa(a, BR, base, LAD, "ranhura", .6, .95)
    # botas
    caixa(a, PE, base, LAD + ("baixo",), "", .62, 1)
    for l in LAD: mancha(a, PE, l, ref, 0, 15, 8, 2); mancha(a, PE, l, "borracha", 0, 22, 8, 2)
    mancha(a, PE, "frente", enf, 2, 18, 4, 2)
    # calça
    caixa(b, PE, base, ("cima",) + LAD, "", 0, .78); caixa(b, TR, base, LAD, "", .7, 1)
    for l in LAD: mancha(b, TR, l, ref, 0, 17, faces(*TR)[l][2] * 2, 3, "rebite")
    mancha(b, TR, "frente", enf, 6, 17, 4, 3); mancha(b, PE, "frente", det, 1, 8, 6, 6, "rebite" if det != "pelo" else ""); mancha(b, PE, "direita", ref, 1, 2, 6, 5)
    os.makedirs(f"{BASE}/textures/models/armor", exist_ok=True)
    for i, im in ((1, a), (2, b)): Image.fromarray(im.clip(0, 255).astype(np.uint8)).save(f"{BASE}/textures/models/armor/{id}_layer_{i}.png")


SOLTOS = {
    "granada": ("""................|.......eee......|......aa..e.....|......aa..e.....|.....aaaa.e.....|....gggggge.....|...gghggggg.....|...ghggGggg.....|...ggGggGgg.....|...gGggGggg.....|...gggGgggg.....|...ggGggGgg.....|....gggggg......|.....gggg.......|................|................""", dict(e=(170, 170, 160), a=(120, 116, 108), g=(74, 88, 50), G=(48, 58, 34), h=(116, 132, 84))),
    "coquetel_molotov": ("""........f.......|.......ffo......|......foof......|.......pp.......|.......pp.......|.......vv.......|.......vv.......|......vvvv......|.....vlvvvv.....|.....vllllv.....|.....vllllv.....|.....tttttt.....|.....tttttt.....|.....vllllv.....|......vvvv......|................""", dict(f=(236, 120, 30), o=(250, 210, 90), p=(200, 190, 164), v=(62, 104, 62), l=(190, 132, 50), t=(186, 176, 146))),
    "galao_de_gasolina": ("""................|...........aa...|....rrrr...aa...|...rr..rr.aa....|...rrrrrrrrr....|..rrrrrrrrrrr...|..rRrrrrrrrRr...|..rrRrrrrrRrr...|..rrrRrrrRrrr...|..rrrryyyrrrr...|..rrrRyyyRrrr...|..rrRrrrrrRrr...|..rRrrrrrrrRr...|..rrrrrrrrrrr...|................|................""", dict(a=(70, 68, 66), r=(156, 44, 32), R=(104, 26, 20), y=(206, 164, 60))),
    "dardo_toxico": ("""................|.............c..|............c...|...........c....|..........cc....|.........vv.....|........vvv.....|.......vvv......|......vvv.......|.....avv........|....aa..........|..rra...........|..rrr...........|.rrrr...........|..rr............|................""", dict(c=(206, 210, 214), v=(132, 204, 54), a=(120, 122, 124), r=(178, 40, 34))),
    "gancho_de_escalada": ("""................|..a....a....a...|..aa...a...aa...|...aa..a..aa....|....aa.a.aa.....|.....aaaaa......|......aaa.......|.......a........|......ccc.......|.....c.c.cc.....|....c..c...c....|....c..cc..c....|....cc...c.c....|.....cc.cc.c....|......ccc..cc...|................""", dict(a=(136, 140, 146), c=(168, 142, 96))),
    "kit_de_sabotagem": ("""................|....a.....a.....|....aa...aa.....|.....aa.aa......|......aaa.......|......aka.......|.....rr.rr......|....rr...rr.....|....r..f..r.f...|...bbbbbbbbbbb..|...bpbbbbbbpbb..|...bbbbyybbbbb..|...bbbbyybbbbb..|...bbbbbbbbbbb..|...bbbbbbbbbbb..|................""", dict(a=(150, 154, 160), k=(50, 50, 54), r=(156, 44, 32), f=(200, 160, 60), b=(84, 70, 48), p=(120, 104, 74), y=(186, 142, 62))),
    "radio_de_mao": ("""..........a.....|..........a.....|..........a.....|..........a.....|....kk....a.....|...bbbbbbbbb....|...bllllllbb....|...bllllllob....|...bbbbbbbbb....|...bgbgbgbrb....|...bbbbbbbbb....|...bgbgbgbbb....|...bttttttbb....|...bgbgbgbbb....|...bbbbbbbbb....|................""", dict(a=(150, 150, 146), k=(150, 116, 50), b=(70, 76, 58), l=(140, 184, 92), o=(214, 110, 36), g=(26, 26, 24), r=(200, 50, 36), t=(176, 164, 130))),
    "manual_do_sobrevivente": ("""................|...bbbbbbbbbb...|..bbbbbbbbbbbp..|..bbyyyyyyybbp..|..bbbbbbbbbbbp..|..bbbbbyybbbbp..|..bbbbyyyybbbp..|..bbbyybyyybbp..|..bbbbbybbbbbp..|..bbbbbybbbbbp..|..bbbbyyybbbbp..|..ttbbbbbbbttp..|..ttbbbbbbbttp..|..bpppppppppp...|...bbbbbbbbbb...|................""", dict(b=(112, 52, 36), y=(206, 160, 70), p=(206, 194, 160), t=(170, 160, 130))),
    "encomenda_perdida": ("""................|................|......cc.cc.....|.....c..c..c....|..ppppppcppppp..|..ppppppcppppp..|..ppppppcppppp..|..cccccccccccc..|..ppprppcppppp..|..pprrrpcppppp..|..ppprppcppppp..|..ppppppcppPPp..|..ppppppcppPPp..|..pppppppppppp..|................|................""", dict(c=(206, 190, 150), p=(134, 96, 58), P=(90, 24, 18), r=(190, 40, 30)))}

def coroa():
    """A Coroa da Ilha: aro de ouro com pontas de sucata e pedras vermelhas."""
    r = np.random.default_rng(7); a = np.zeros((64, 128, 4)); OURO, ESC, PEDRA = (236, 184, 58), (150, 98, 24), (196, 34, 30)
    for l, (x, y, w, h) in faces(32, 0, 8, 8, 8).items():
        if l in ("cima", "baixo"): continue
        z = a[y * 2:(y + h) * 2, x * 2:(x + w) * 2]
        for i in range(w * 2):
            topo = (0, 2, 3, 1)[i % 4] if i % 8 < 4 else (1, 3, 2, 0)[i % 4]
            for k in range(topo, 7): z[k, i] = (*(np.array(ESC if k == 6 or k == topo and i % 2 else OURO) + r.normal(0, 9)).clip(0, 255), 255)
        for i in range(3, w * 2, 5): z[4:6, i:i + 2] = (*PEDRA, 255)
    im = Image.fromarray(a.astype(np.uint8)); im.save(f"{BASE}/textures/models/armor/coroa_layer_1.png"); Image.fromarray(np.zeros((64, 128, 4), np.uint8)).save(f"{BASE}/textures/models/armor/coroa_layer_2.png")
    icone("coroa_da_ilha", ["................", "................", ".......oo.......", "..o....oo....o..", "..oo..oooo..oo..", "..ooo.oooo.ooo..", "..oooooooooooo..", "..oooooooooooo..", "..orroorrooroo..".replace("roroo", "rroo"), "..orroorroorro..", "..oooooooooooo..", "..eeeeeeeeeeee..", "................", "................", "................", "................"], {"o": OURO, "e": ESC, "r": PEDRA}, r)


if __name__ == "__main__":
    coroa()
    for id, m in CONJ.items():
        r = np.random.default_rng(sum(map(ord, id))); vestida(id, m, r)
        cor = dict(zip("bdre", (MAT[k][0] for k in m)))
        for n, f in FORMA.items():
            f = list(f)
            if n == "capacete":
                if id == "ossos": f[8:12] = ["..rddddddddddr..", "..dd..dddd..dd..", "...dddddddddd...", "...d.d.dd.d.d..."]
                if id == "forja": f[8:12] = ["..rrrrrrrrrrrr..", "..reeeerreeeer..", "..rrrrrrrrrrrr..", "...rrrrrrrrrr..."]
                if id == "cacador": f[3:6] = ["...ddddddddddd..", "..ddddddddddddd.", ".dddddddddddddd."]
                if id == "estrada": f[1:3] = [".......rr.......", "......rrrr......"]
                if id == "militar": f[5:7] = ["..bbeeeeeeeebb..", "..bbeeeeeeeebb.."]
            icone(f"{n}_{id}", f, cor, r)
    for n, (t, c) in SOLTOS.items(): icone(n, t.split("|"), c, np.random.default_rng(len(n)))
