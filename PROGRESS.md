# Progresso

## Estado: 0.6.0 compilado, testado no jogo e entregue
Passou em 26 testes dentro do jogo (na ilha real), nos testes de regras, no cliente com fotos, no servidor (salva e reabre)
e num servidor NeoForge 21.1.268 limpo só com o `.jar`. Fotos em `fotos/`.

## O que foi corrigido nesta etapa
- Agachar e clicar numa máquina agora carrega a pilha inteira.
- Obra parava sem avisar quando alguém ficava em cima do próximo bloco: agora avisa o jogador e ergue os outros.
- Bala de soldado ou aliado não fere mais companheiro nem o chefe.
- Aliado não pisoteia mais a horta.
- O jardim era marrom como o Núcleo; tem bioma próprio e ficou verde.
- Jogador aponta a arma de fogo para onde olha (3ª pessoa); correndo, leva abaixada.

## Pedidos do Filipe nesta etapa
- **Pessoal estilo Mad Max**: 32 rostos/roupas e 5 reis, com peças 3D (pneu, moicano, óculos, máscara, chifre, capa...).
  Corpos em `gente/Fisico.java`: normal, sem braço, braço de metal, perna de metal, magrelo e brutamontes (muda vida, dano e passo).
- **Armas em 3D**: as 5 de fogo e as 3 brancas.
- Para mudar a aparência: editar e rodar `python3 ferramentas/gente.py` ou `python3 ferramentas/armas.py` (pede numpy e pillow).
  `cliente/Pecas.java` é gerado: não editar à mão.

## Falta
- Jogar uma partida longa de verdade, com som e com mais de uma pessoa (os testes usam jogadores simulados).
- Equilíbrio fino: munição, vida dos brutamontes e preço da loja.
- Infectados ainda não têm variação de corpo (sem braço etc.) além dos três tipos.

## O que existe
Ilha fixa com 5 zonas, 5 reinos, travessias, águas mortas e 9 fogueiras; vida, sede, frio e radiação; 5 armas de fogo e 3 brancas;
munição só por saque, comércio ou fábrica com energia; infectados, cães e javalis; gangues com guerra, aliança, traição e golpe;
aliados com lealdade escondida; prisioneiros (NPC e jogador); obras feitas por aliados; pedágio; mapa e jardim final.

## Testes dentro do jogo
- `bash ./gradlew runGameTestServer`: 26 testes, cerca de 2 minutos. Ficam em `src/teste` e não entram no `.jar`. Antes, criar `run/gametest/eula.txt` com `eula=true`.
- `xvfb-run -a -s "-screen 0 1280x720x24" bash ./gradlew runFotos`: cliente guiado por `run/fotos/roteiro.txt` (comandos em `Fotografo.java`).

## Testes fora do jogo
`javac -d /tmp/t src/main/java/br/aquiaindacresce/mundo/*.java src/main/java/br/aquiaindacresce/obras/{Projeto,Material,Obra,Planta}.java src/main/java/br/aquiaindacresce/poder/{Ideologia,Reino,Fama,Lealdade,Mundo}.java src/main/java/br/aquiaindacresce/corpo/Medidores.java testes/*.java`
e `java -cp /tmp/t Teste testes`, `TestePoder`, `TesteCorpo`, `TesteObra`, `Teste mapa mapa.png`.
