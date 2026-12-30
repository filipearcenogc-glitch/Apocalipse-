# Progresso

## Estado: 0.6.0, NUNCA COMPILADO contra o Minecraft real
Escrito num ambiente sem acesso aos servidores do NeoForge/Mojang. Os tipos foram conferidos só com classes de imitação.

## Próximos passos, em ordem
1. `bash ./gradlew compileJava` (a primeira vez sem `--offline`) e corrigir os erros.
2. Servidor: `run/eula.txt` com `eula=true`, depois `bash ./gradlew runServer`. No console:
   `forceload add 1990 430 2010 450`, `forceload add -8 -350 8 -330`, `forceload add -750 -40 -730 -20`, `reino lista`, `reino dia`,
   `summon aqui_ainda_cresce:sobrevivente 2000 80 470`, `summon aqui_ainda_cresce:infectado 2000 80 475`,
   `summon aqui_ainda_cresce:cao_radioativo 2000 80 478`, `summon aqui_ainda_cresce:javali_mutante 2000 80 480`.
3. Cliente com `xvfb-run -a -s "-screen 0 1280x720x24" bash ./gradlew runClient`. Antes, criar `run/options.txt` com
   `onboardAccessibility:false`, senão o jogo fica parado na tela de acessibilidade. Tirar fotos do painel, dos mobs, das armas na mão, dos menus e dos reinos.
4. Jogar o ciclo: recrutar, fundar reino, encomendar muralha, abastecer, matar um rei, tomar o trono, ser traído.
5. Gerar o `.jar` (`bash ./gradlew build`) e mandar para o Filipe.

## O que existe
Ilha fixa com 5 zonas, 5 reinos, travessias, águas mortas e 9 fogueiras; vida, sede, frio e radiação; 5 armas de fogo e 3 brancas;
munição só por saque, comércio ou fábrica com energia; infectados, cães e javalis; gangues com guerra, aliança, traição e golpe;
aliados com lealdade escondida; prisioneiros (NPC e jogador); obras feitas por aliados; pedágio; mapa e jardim final.

## Conferir com atenção
- `cliente/PainelDoCorpo.java` (posição das barras), `Desenhos.java` (pose da arma) e o `display` dos modelos de arma.
- `obras/Construir.java`: o construtor alcança o topo da muralha sem travar?
- `gente/MenuDeBotoes.java`: abrir um menu de dentro de outro.
- Tempo de geração de chunk (cerca de 2 ms fora do jogo).

## Testes fora do jogo
`javac -d /tmp/t src/main/java/br/aquiaindacresce/mundo/*.java src/main/java/br/aquiaindacresce/obras/{Projeto,Material,Obra,Planta}.java src/main/java/br/aquiaindacresce/poder/{Ideologia,Reino,Fama,Lealdade,Mundo}.java src/main/java/br/aquiaindacresce/corpo/Medidores.java testes/*.java`
e `java -cp /tmp/t Teste testes`, `TestePoder`, `TesteCorpo`, `TesteObra`, `Teste mapa mapa.png`.
