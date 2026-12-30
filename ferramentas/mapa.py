"""Transforma a vista de cima da ilha no mapa de papel do jogo.
Uso: java -cp <classes dos testes> Teste mapa mapa.png && python3 ferramentas/mapa.py mapa.png"""
import os, sys
import numpy as np
from PIL import Image, ImageFilter

im = Image.open(sys.argv[1]).convert("RGB").resize((1024, 788), Image.LANCZOS)
a = np.asarray(im).astype(float) / 255
r = np.random.default_rng(7)
# O mar é a cor mais comum da imagem.
mar = np.asarray(Image.open(sys.argv[1]).convert("RGB"))[3, 3] / 255
agua = np.clip(1 - np.abs(a - mar).sum(2) * 7, 0, 1)
agua = np.asarray(Image.fromarray((agua * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.2))) / 255.
# O segredo da ilha não aparece no mapa: o que é pequeno e cercado de mar vira mar.
largo = np.asarray(Image.fromarray((agua * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(16))) / 255.
agua = np.where(largo > .8, 1, agua)
# O Jardim fica em (-740, -30): cobre com o chão vizinho.
jx, jy = round((-740 + 3100) / 6300 * 1024), round((-30 + 2450) / 4848 * 788)
a[jy - 9:jy + 9, jx - 9:jx + 9] = a[jy + 14:jy + 32, jx - 9:jx + 9]
agua[jy - 9:jy + 9, jx - 9:jx + 9] = 0
ruido = np.asarray(Image.fromarray((r.random((99, 128)) * 255).astype(np.uint8)).resize((1024, 788), Image.BICUBIC)) / 255.
fino = r.normal(0, .025, (788, 1024))
cinza = a.mean(2, keepdims=True)
terra = (a * .45 + cinza * .55) * np.array([1.08, .96, .78]) * .85 + .12
fundo = np.array([.15, .19, .15]) + ruido[..., None] * .05
borda = np.asarray(Image.fromarray((agua * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(5))) / 255.
costa = np.clip(1 - abs(borda - .5) * 2, 0, 1)[..., None]
s = terra * (1 - agua[..., None]) + (fundo + costa * .13) * agua[..., None]
s = s * (1 - .25 * costa * (1 - agua[..., None])) + (ruido - .5)[..., None] * .07 + fino[..., None]
# Dobras do papel.
for x in (256, 512, 768): s[:, x - 1:x + 1] *= .86; s[:, x + 1:x + 3] *= 1.05
for y in (263, 525): s[y - 1:y + 1] *= .86; s[y + 1:y + 3] *= 1.05
s = np.vstack([s, np.zeros((1024 - 788, 1024, 3))])
o = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/aqui_ainda_cresce/textures/gui/mapa.png")
Image.fromarray((np.clip(s, 0, 1) * 255).astype(np.uint8)).save(o, optimize=True)
print(os.path.getsize(o) // 1024, "KB")
