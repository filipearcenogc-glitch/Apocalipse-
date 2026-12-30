# Tarefa: fazer o Aqui Ainda Cresce funcionar e entregar o .jar

O código está todo escrito (0.6.0), mas nunca foi compilado nem aberto no Minecraft. Siga as etapas até o fim e só pare
se precisar de uma decisão do Filipe. Leia antes `CLAUDE.md`, `PROGRESS.md` e `LEIA-ME.md`.

## A ideia
Mundo pós-apocalíptico numa ilha fixa, igual em todo mundo novo, sem depender de seed. Ninguém é herói. As pessoas respondem
a força e medo, não a amizade. Trair uma aliança não tem volta.
- Zona A: rural, Os Cobradores. Zona B: floresta e rios, Os Caçadores.
- Zonas C e D: neve e cidade, Os Fornalhas contra Os Lobos, em guerra.
- Núcleo: cratera da bomba, Os Carniceiros. Só se entra pelo Portão das Cinzas.
- Entre as zonas há pedágio, cidade inimiga ou rio mortal.
- Sem mobs comuns: só infectados e animais radioativos. Animais de fazenda são raros e quase sempre comprados.
- Munição é rara; à vontade só com fábrica própria e energia.
- Sem proteção offline: decisão do Filipe.

## Etapa 1: compilar
`bash ./gradlew compileJava` (a primeira vez sem `--offline`), corrigir tudo, depois `bash ./gradlew build`.

## Etapa 2: servidor
Comandos no `PROGRESS.md`. Confirmar: ilha gerada, nenhum crash, nenhum erro de receita, saque, bioma ou textura no log, e o
mundo salva e abre de novo.

## Etapa 3: jogo, com fotos
- Painel de vida, calor, fome, sede e radiação.
- Os 5 reinos, uma cidade, uma vila, a cratera, uma ponte e o jardim.
- Sobreviventes, infectados, cão e javali.
- Cada arma na mão, em 1ª e 3ª pessoa.
- Menus: fogueiras, rei, loja, trono e obras.
Corrigir o que estiver torto, invisível ou com textura roxa.

## Etapa 4: mecânicas (GameTests onde der)
- Sede, frio, radiação, cura, casaco, máscara e água fervida.
- Fogueira só leva às descobertas, e nunca em combate.
- Armas atiram, recarregam e gastam munição. Fábrica, torreta e cerca só com energia.
- Pedágio cobra, e quem fura vira alvo.
- Recrutar, dar ordens, treinar, prender e soltar.
- Fundar reino com o Trono; matar um rei e tomar o trono dele.
- Guerra, aliança e traição, com aliança negada depois da traição.
- Aliado trai o jogador; jogador morto perde o reino.
- Entre jogadores: aliança, tributo, guerra e algema.
- Obras: aliado constrói muralha, torre, casa, horta, prisão e campo de treino, gasta o material, para e avisa quando acaba, e
  continua quando recebe mais.
- Quatro pedaços de mapa formam o mapa que leva ao jardim.

## Entrega
1. O `.jar` final, pronto para a pasta `mods`.
2. As fotos principais.
3. Lista curta: o que funciona, o que foi corrigido e o que falta.
4. `PROGRESS.md` atualizado e tudo enviado para este repositório.
