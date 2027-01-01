# Aqui Ainda Cresce 0.16.0 (Minecraft 1.21.1, NeoForge 21.1.268)

## Como testar
1. **Extraia o ZIP** (botão direito, "Extrair tudo"). Abrir de dentro do ZIP não funciona.
2. `JOGAR.bat` abre um Minecraft de teste com o mod. `COMPILAR.bat` gera o .jar em `build/libs`. Os dois procuram o Java 21 sozinhos e, se não houver, abrem a página de download.
   Se der erro, o Bloco de Notas abre com o `registro.txt`: mande esse arquivo.
   Se a pasta tiver espaço no nome, tudo roda numa cópia em `C:\aquiaindacresce`, e o .jar sai lá.
3. Crie um mundo novo com o tipo "Padrão". Enquanto o mod estiver instalado, todo mundo novo do tipo Padrão é a ilha. A seed não muda nada.

**Mundos da 0.7.0 até a 0.15.0 continuam valendo na 0.16.0.** Quem já tinha reino fica com ele, e quem servia um rei fica com o cargo. Para aplainar um reino antigo: trono, **Obras**, **Aplainar o terreno**. Mundo da 0.6.0 fica com pedaços velhos e novos misturados.

## Coordenadas úteis (modo criativo)
| Lugar | Comando |
|---|---|
| Alfândega, reino da Zona A | `/tp 2000 90 520` |
| Toca Verde, reino da Zona B | `/tp -2000 100 820` |
| Forja, reino da Zona C | `/tp -1400 110 -1570` |
| Covil, reino da Zona D | `/tp 1400 110 -1570` |
| Portão das Cinzas | `/tp 0 100 -1010` |
| Cratera | `/tp 0 110 -340` |
| Ossário, reino do Núcleo | `/tp 0 100 180` |
| Pedágio do Norte | `/tp 1910 80 -640` |

## O mundo vivo
- **M** abre o mapa: reinos, cidades, fogueiras e os lugares que você já achou. Roda do mouse aproxima, arrastar move.
- **Fumaça no horizonte:** branca é acampamento, preta é bandido ou destroço em chamas, cinza é reino ou oficina, vermelha é o pedido de socorro que você aceitou.
- **Acampamentos:** fale com o líder para pegar trabalho (levar material, buscar encomenda, derrubar um chefe de bando). Médico cura, armeiro vende arma, desertor pode ser contratado.
- **Covis de bandido:** morto o chefe, ficam vazios por três dias. Há um refém na gaiola.
- **Rádio de Mão:** chia quando alguém pede ajuda; clique para ouvir. Pergunte antes de ir: metade é gente de verdade, metade é emboscada.
- **Torre de rádio:** o rádio velho dela marca no mapa tudo em volta.
- **Manual do Sobrevivente:** vem no começo do jogo e mostra todas as receitas, com busca.
- **Lugar fixo:** cada pessoa, infectado e bicho nasce sempre no mesmo ponto. Quem morre deixa o lugar vazio por um tempo, e quem ocupa depois é outra pessoa.
- **Reis:** cada um tem uma arma só dele, sem receita. Mate o rei para ficar com ela.
- **Música:** seis faixas próprias para estrada, noite, luta, reino e fogueira.

## Sobrevivência
- **Vida:** não se cura sozinha com a barriga cheia. Precisa de comida, água, calor, pouca radiação e estar fora de luta. Perto do fogo cura 3 vezes mais rápido.
- **Sede:** acaba em 25 minutos parado e bem mais rápido correndo. Água de rio pode estar suja; ferva na fogueira ou na fornalha, ou use um filtro.
- **Frio:** o casaco sozinho aguenta as noites de A e B. A neve de C e D gela até de dia, e à noite pede o conjunto completo ou fogo.
- **Radiação:** só sobe no Núcleo, na cratera, perto de resíduos e nas águas mortas. Cada 25% tira um coração da vida máxima. A máscara barra 80%, e o iodo limpa o corpo.
- **Teste rápido:** `/corpo sede 3`, `/corpo calor 10`, `/corpo radiacao 80` (precisa de permissão de administrador).

## Armas e munição
- Botão esquerdo atira, segurar o direito mira e **R** recarrega. Mirar fecha o tiro; correr ou atirar da cintura abre. Rifles têm luneta. Acertar a cabeça causa mais dano.
- Granada e coquetel molotov: botão direito arremessa. Não abrem buraco no chão.
- A roupa de caçador esquenta; a de ossos barra um pouco da radiação; a da Forja é a mais forte.
- Tiro faz barulho e atrai infectados de até 38 blocos.
- **Munição é rara.** No chão sobra uma bala ou outra. De verdade, ela vem de **missão** e da sua **Fábrica de Munição**. Mercador vende no máximo 2 lotes por dia, contando todas as lojas.
- **Material de guerra não sai de baú.** Vem de missão ou da oficina do seu reino, que aprende conforme ele sobe:

| Nível do reino | A bancada, dentro do seu reino, e a fábrica passam a fazer |
|---|---|
| 1 Acampamento | munição leve, submetralhadora, granada, gancho, kit de sabotagem |
| 2 Vila | cartucho, espingarda, carga de demolição, carro de guerra, armaduras da Alfândega, dos Caçadores e de Ossos |
| 3 Fortaleza | munição pesada, carabina, fuzil, carga perfurante, canhão, armaduras Militar e da Forja |
| 4 Cidade | foguete, lança-foguetes, rifle de precisão, metralhadora pesada, carga térmica, blindado |

- Vale para o dono e para quem serve a ele. O manual mostra o nível que cada receita pede. Pistola, revólver, cano serrado, besta, facas e coquetel molotov se fazem em qualquer lugar.
- **Reis da ilha** só vendem essas coisas a quem serve a eles: níveis 1 e 2 a partir de Soldado, 3 de Sargento, 4 de Capitão.
- **Missões:** buscar encomenda paga munição; derrubar covil paga o dobro e mais uma peça de guerra ou um projeto que falta a você. Servindo um rei, o que vem melhora com o cargo. Entregar material paga só fichas.
- Fábrica: só trabalha dentro de um reino de jogador, e mais rápido a cada nível (12 segundos por carga no Acampamento, 4 no Império). Clique com pólvora, cobre e retalho para abastecer. Mão vazia pega a munição pronta. Agachado de mão vazia troca o tipo. Precisa de energia.

## Energia
- Gerador (carvão) fornece 8. Painel solar fornece 2, só de dia e sem chuva.
- Fábrica e torreta gastam 2. Holofote e cerca gastam 1. Se a rede gastar mais do que tem, tudo para.
- Ligue com cabos ou encoste as máquinas. A torreta usa munição leve.
- Um carvão dura 2 minutos no gerador; um bloco de carvão, 18. Agachado, põe a pilha inteira.
- Clique em qualquer máquina para ver quanto a rede usa e quanto tem.

## Poder
- **Fama:** força e crueldade abrem portas, porque todos respondem ao medo. Ela cai 1 por dia.
- **Falar com gente:** botão direito. Reis aceitam tributo, ameaça, juramento, joelhos ou guerra. Andarilhos podem ser recrutados.
- **Tomar um reino:** exige um cerco. Veja *Tomar um reino*, abaixo.
- **Fundar um reino:** só para quem já provou o que vale: 2 covis derrubados, 3 missões, 5 ruínas exploradas e 3 aliados por perto. Aí coloque um Trono longe dos outros. Veja *Terreno do reino*, abaixo.
- **Ninguém é aliado de ninguém:** ou um serve ao outro, ou estão em guerra. Um reino pode se ajoelhar (paga tributo todo dia e para de atacar) se o outro tiver o mesmo nível e o dobro de soldados.
- **Cada um no seu canto:** em mundo com vários jogadores, cada um acorda longe dos outros.
- **Traição:** bater em gente do seu lado não é traição; **matar** é. No **rei**, um golpe já basta. Quem trai nunca mais tem outra chance com aquele reino.
- **Aliados:** precisam de comida e de medo. Os sinais de traição aparecem em cinza no chat.
- **Prisioneiros:** bata até se renderem, use a Algema e deixe perto de grades de ferro.
- **Treino:** deixe aliados perto de um Boneco de Treino.
- **Morreu:** o trono vai para quem matou você, ou para alguém de dentro.
- **Final:** cada rei morto deixa um pedaço de mapa. Junte quatro.
- **Teste rápido:** `/reino lista`, `/reino dia` (passa um dia de política), `/reino fama 80`, `/reino cargo 3` (0 a 5, para quem já serve), `/reino veterano` (conta como quem já fez todas as missões, covis e ruínas).

## Servir um rei
Fale com um rei e escolha **Jurar servir**. Depois, **Meu serviço** abre a corte. Subir pede **mérito** e **confiança**, e as duas levam dias.

- **Mérito:** missão (8 a 16, até 2 por dia), doação (até 6 por dia), guerra e tempo de casa.
- **Confiança:** missão e doação. No máximo 8 por dia, metade acima de 30 e um terço acima de 60. Tributo vale 4, uma vez por dia, e só até 20.

| Cargo | Mérito | Confiança | Fichas por dia | O que ganha |
|---|---|---|---|---|
| Servo | 0 | 0 | 3 | Passe livre |
| Soldado | 20 | 8 | 5 | Capacete e peitoral, 10% de desconto. Inimigo do reino passa a atacar você |
| Sargento | 60 | 20 | 8 | Calça e botas, escolta de 2 |
| Capitão | 130 | 35 | 12 | Arma do reino, escolta de 4, comanda ataques, sobe o nível do reino, ergue muralha e recruta |
| General | 220 | 50 | 16 | Escolta de 6, rompe com outros reinos e exige que se ajoelhem |
| Mão do Rei | 340 | 70 | 20 | Escolta de 8, muda o regime, usa o cofre e herda o trono se o rei morrer |

- **O rei pode dizer não:** falta de confiança, exército pequeno, cofre vazio ou uma ordem grande já dada hoje.
- **Atacar:** *Eu vou na frente* começa o cerco. *Mandar o exército sem mim* resolve na hora, enfraquece o inimigo e saqueia, mas não toma o trono.
- **Matou o rei inimigo você mesmo?** Escolha: entregar o trono ao seu rei ou ficar com ele.
- **Morrer** custa 10 de mérito. **Rei deposto:** o novo mantém você, um cargo abaixo. **Sair** não é traição, mas perde tudo.

## Mercadores e servo leal
- **Mercadores:** todo reino da ilha tem comerciante, armeiro e médico, na praça em frente ao trono. O nome aparece sobre a cabeça, eles aparecem no mapa (M) quando você está no reino, e qualquer soldado responde *Onde ficam os mercadores?* fazendo-os brilhar. Com 25 de confiança, o comerciante abre um estoque especial.
- **No reino que você fundou:** o comerciante chega na Vila, o armeiro na Fortaleza e o médico na Cidade.
- **Servo leal:** fica ao lado do trono e atende o rei e quem tem 25 de confiança. Nunca trai. Quando você chega, ele vem oferecer ajuda.
  1. Escolha **Escolher a minha casa**, leve-o até lá e diga **Minha casa é aqui**. Ele põe seis baús, cada um com uma tabuleta na frente: armas, munição, roupas, comida e remédio, material, fichas e diversos.
  2. **Guarde o que eu trouxe** leva a mochila e separa tudo. A barra de baixo e o que você veste ficam.
  3. **Traga uma coisa para mim** faz o caminho inverso. Só você abre os seus baús, a não ser que haja guerra.

## Você como rei de outro jogador
1. Ele clica em você de mão vazia e escolhe **Jurar servir**. Você clica nele e aceita.
2. Ele pede uma missão. Você recebe o aviso, clica nele (**Cuidar deste servo**) ou no trono (**Meu pessoal**) e escolhe o trabalho e o pagamento, que sai do seu cofre.
3. Ele cumpre e entrega. Você julga: **Está preparado** sobe a confiança dele; **Ainda não** deixa como está.
4. Com mérito e confiança, você decide a promoção.

Para cada pessoa você também escolhe **quantos soldados** ela leva (0 a 12) e libera ou nega: **baús do reino, arsenal, melhorias, cofre, ataques e política**. Dá para rebaixar e expulsar. Quem não foi liberado não abre nem quebra baú no seu reino; inimigo em guerra consegue saquear.

## Terreno do reino
Ao colocar o trono, uma área de até 81 x 81 blocos fica limpa e plana, na altura do trono, em uns 12 segundos.

- **Não invade** reino, vila, cidade, acampamento, ruína, covil, fogueira, ponte nem água. Se houver algo perto, a área encolhe e o jogo diz por quê.
- **O que você já construiu fica**, com o chão em volta. Árvores, morros, buracos e lagoas somem.
- A muralha acompanha o tamanho da área plana, com no mínimo 21 x 21. Lugar apertado demais (menos de 25 x 25) não é aplainado, e o jogo avisa.

## Entrar num reino
Os cinco reinos têm **vigias armados na muralha**, **carros na frente** e **portões que fecham de noite** (das 19h às 5h) ou com o alarme. Quanto mais rico o reino, mais gente e mais ferro.

- **De mãos limpas** você entra em paz, mesmo sendo de outro reino. Guarde as armas na mochila, fora da barra de baixo.
- **Armado sem ser da casa:** você tem 12 segundos para guardar. Depois toca o alarme e é guerra.

## Três jeitos de derrubar um reino
Em **Comandar o exército**, escolha o alvo. Lá aparecem os três.

**1. De fora: abrir brecha.** Encoste a carga no muro. Cada muralha pede a sua:

| Muralha | Precisa de |
|---|---|
| Madeira | Carga de Demolição |
| Sucata | Carga Perfurante |
| Metal | Carga Térmica |

Com uma brecha aberta, a tropa marcha sem precisar de carro para romper o muro. Eles começam a consertar depois de 2 dias.

**2. De noite: furtivo.** Agachado, no escuro e pelas costas, quase não veem você. Correr e atirar entregam na hora.
- **Gancho de Escalada** sobe o muro. **Kit de Sabotagem** abre portão e estraga canhão (3,5 segundos parado).
- Lâmina pelas costas, agachado, mata com um golpe.
- De noite o rei dorme. Morto dormindo, nem canhão o protege.
- Se virem você, toca o alarme: o rei acorda, os portões fecham e vem reforço.

**3. Por dentro: infiltrado.** Custa 60 fichas e só dá depois de espiar. Todo dia ele ganha influência e levanta suspeita. Você escolhe se ele fica quieto, faz amigos ou compra guardas (rápido e perigoso).
- 25 de influência destranca o portão por uma noite, 45 estraga um canhão, 80 vira a guarda contra o rei.
- Se for descoberto, ele morre e o reino sabe quem mandou.

## Quando atacam o seu reino
- O rádio avisa dois dias antes. O trono mostra quem vem e quantos são.
- Eles chegam por **dois lados**, arrombam porta e barricada, e trazem carro se o seu reino já for Fortaleza.
- **Tocar o sino**, no trono, chama todos os aliados para perto.
- Derrubou quatro em cada cinco: o resto foge e deixa fichas e sucata.
- Se segurarem o trono por 25 segundos sem você por perto, levam um terço do cofre.

## O povo
Cada casa erguida traz **dois moradores** (até 10). De dia cuidam da horta, no fim da tarde ficam em volta da fogueira, de noite vão para casa. Os cinco reinos também têm os seus.

## Tomar um reino
Vale para o seu reino (clique no trono) e para quem é Capitão ou mais de um rei.

1. **Encher o arsenal.** Cada soldado da tropa precisa de armadura e arma pesada; para romper o muro, 1 carro de guerra e mais 1 por grau da muralha; e comida para a marcha. Guarde o que saquear em **Arsenal**, ou mande fazer: aí é preciso saber o projeto.
2. **Ter o nível.** O seu reino precisa ter no mínimo o nível do alvo.
3. **Descobrir a força deles.** Mande um **espião** (25 fichas; pode ser pego, e aí eles se reforçam) ou vá **ver de perto**: 40 segundos perto do castelo sem ser visto. Vale por 6 dias.
4. **Marchar e armar o cerco.** Você recebe um Estandarte. Finque fora dos muros, a céu aberto. Eles mandam patrulha contra você.
5. **Segurar um dia.** A tropa chega no dia seguinte. Cada dia de cerco tira 2 soldados deles, e o prazo é de 6 dias.
6. **Avançar!** no estandarte chama a tropa e os carros. Derrube os **canhões de defesa**: enquanto houver um de pé, o rei não morre. Depois, o rei.

Matou o rei sem ter um reino à altura? Você leva o saque e o mapa, mas outro rei assume. Os reinos da ilha também se armam com o tempo.

**Projetos** (armaduras, armas, carro, canhão): só como pagamento de quem derruba um covil a pedido de alguém. Botão direito aprende. Também são pedidos na bancada e não se gastam.

**Máquinas:**
- **Carro de Guerra** e **Blindado:** galão abastece, botão direito entra. W, A, S e D dirigem, botão esquerdo atira (munição pesada no carro, foguete no blindado). Atropela. Chapa conserta; agachado de mão vazia, desmonta.
- **Canhão de Defesa:** fique perto do seu trono e coloque no chão. Bala só arranha; use foguete, carga de demolição ou blindado.

## Subir o nível do reino
Vale para o seu (clique no trono) e para o do rei a quem você serve.

| Nível | Soldados | Sucata | Fichas | No reino que você fundou também precisa de |
|---|---|---|---|---|
| 1 Acampamento | 12 | | | |
| 2 Vila | 24 | 80 | 40 | 1 casa |
| 3 Fortaleza | 40 | 160 | 100 | 2 casas, 1 horta, muralha de madeira |
| 4 Cidade | 50 | 320 | 220 | 3 casas, 2 hortas, muralha de sucata |
| 5 Império | 60 | 600 | 450 | 4 casas, 3 hortas, muralha de metal |

No reino que é seu, subir também cobra o que **você** já fez na ilha:

| Para virar | Covis | Missões | Ruínas |
|---|---|---|---|
| Fundar (Acampamento) | 2 | 3 | 5 |
| Vila | 3 | 6 | 8 |
| Fortaleza | 5 | 10 | 12 |
| Cidade | 8 | 15 | 16 |
| Império | 12 | 20 | 20 |

O nível também limita carros (0, 1, 3, 5, 7) e canhões (1, 2, 4, 5, 6).

Cada nível rende 12% a mais de comida, fichas e sucata, e a guarda atira melhor. Reino fundado leva 5, 8, 11 e 14 soldados ao ataque, da Vila ao Império. Os cinco reinos da ilha começam no nível 3; se você tomar um, os níveis 4 e 5 pedem 1 e 2 casas (e 1 horta no 5).

## Quando a ilha tem medo de você

Rei temido não precisa exigir joelhos: eles mandam um **enviado** ao seu trono.

- **Quando vem**: o seu reino é Fortaleza ou maior, a sua fama é 50 ou mais, você não serve a ninguém e a sua força de guerra (soldados, armas, era, carros e metade da dos vassalos) passa a deles em 30%. Quanto mais fama, mais gente vem. Crueldade alta também apressa.
- **Vem o bloco inteiro**: quem já servia àquele rei se ajoelha junto.
- Ele espera 3 dias diante do trono, sem arma. Também dá para receber pelo menu do trono, que mostra quantos reis têm medo de você.
- **Aceitar**: presente na hora e tributo todo dia. **Exigir o dobro**: só com fama 75 ou o dobro da força; senão ele vai embora. **Mandar embora**: passam 6 dias sem tentar de novo.
- **Matar o enviado** mancha o seu nome e traz um ataque deles.
- **Medo não é lealdade**: se a sua fama cair abaixo de 30, ou o seu exército ficar menor que o deles, eles podem voltar para a guerra. Quem traiu você nunca manda enviado.

## Seu rival

Com fama 20, um caçador com nome começa a perguntar por você nas estradas.

- **Ele avisa antes**: "Alguém está seguindo você". Segundos depois chega por trás, com o bando. Nunca ataca dentro de um reino.
- **Quase morto, ele foge na fumaça** e volta dias depois, mais forte e com a marca do que você usou: bala, fogo, explosão, lâmina, queda ou infectado. Essa mesma coisa passa a machucá-lo menos, e ele comenta a última luta.
- Escapa três vezes. **Na quarta ele morre**: fama +15, fichas, peças e a arma dele. Dias depois vem o irmão.
- Se ele matar você, cresce e sai contando por aí.

## Noites de terror

A primeira vem entre o 5º e o 10º dia, e depois a cada 7 a 12 dias. O rádio avisa na véspera e na manhã do dia.

- À noite toca a sirene, a neblina fecha e a horda vem em levas que engrossam com as horas. Ninguém consegue dormir.
- **Eles seguem luz e barulho.** Tiro chama de 64 blocos; luz, de 40. Agachado no escuro, só quem esbarra em você acha você.
- Dentro de um muro eles não surgem. Batem na porta, mas não quebram nada.
- De pé até o sol nascer: fama +5.

## O reino cresce à vista

O reino que você fundou muda de cara a cada nível: barracas e fogo (1), lampiões (2), oficina com fumaça e bancas (3), estátua sua (4), bandeiras e praça cheia (5). Só ocupa chão natural vazio. O que você construiu não é tocado, e o que você desmontar não volta. Muito piso ou pouca área plana deixa sem lugar para as coisas surgirem.

## Os reis crescem e lutam de verdade
**Reinos dos reis.** Cada um ergue coisas novas dentro dos muros, com os materiais da sua terra, e ganha mais moradores:

| Quando | O que aparece |
|---|---|
| Era do Terror | Torre negra, vista por cima do muro |
| Nível 4 | Estátua do rei e mais uma banca |
| Nível 5 | Bandeiras, fogo grande na praça e outra banca |

Nada que um jogador construiu sai do lugar: eles só usam chão vazio. Em mundo antigo, aparece quando você chega perto.

**Batalhas.** O rádio avisa um dia antes quem marcha contra quem e onde. O mapa (M) mostra duas lâminas cruzadas. No dia, de manhã até o fim da tarde:
- Chegue a menos de 90 blocos e a batalha começa, com soldados e carros dos dois lados. De longe você ouve os canhões.
- **Só olhar:** ninguém mexe com você, a não ser quem já era seu inimigo.
- **Escolher um lado:** derrube 2 ou mais do outro. Se o seu lado vencer: fichas, 20 de respeito e fama. Se perder, 10 de respeito.
- Bater nos dois lados não agrada ninguém.
- Quem perde foge, e os mortos fazem falta ao reino. Se sobrar pouca gente, ele perde o trono.
- Cada lado tem reservas que entram em levas. Dura alguns minutos.
- Se ninguém aparecer, o resultado sai no rádio no fim da tarde.

## Muralha: quebrar e consertar
Vale para todo mundo, não só para você.
- **Um rei contra outro:** quem vence a batalha vai até o muro com cargas. A brecha fica lá, aberta, e dá para entrar por ela. Eles consertam em 2 dias.
- **Contra você:** no meio do ataque, um soldado brilhando corre até o seu muro com a carga. Derrube-o antes do estouro. Eles trazem três cargas. Cada reino só abre a muralha que sabe abrir: Vila a de madeira, Fortaleza a de sucata, Cidade a de metal.
- **Consertar:** trono, **Obras**, **Consertar a muralha**. Gasta o material do depósito. Ou faça você mesmo: material na mão (tronco ou tábua, sucata ou retalho, ferro ou chapa) e botão direito na beira do buraco. Agachado, o bloco é posto do jeito comum.
- Debaixo de ataque ninguém conserta pelo menu, mas a sua mão conserta.
- No muro cai só o que é do muro. Baú ou parede que você encostou nele fica.

## Produção: a sua cidade
Trono, **Obras**, **Produção**. Cinco prédios grandes, cada um com três tamanhos e gente trabalhando de dia (2, 3 e 4 pessoas).

| Prédio | Lote | O que tem | Por dia, no tamanho 1, 2 e 3 |
|---|---|---|---|
| Fazenda | 27 x 21 | Celeiro, pasto, chiqueiro, galinheiro, lavoura irrigada, silo; depois catavento e estufa | 20, 40, 60 de comida |
| Fábrica de sucata | 21 x 17 | Galpão com fornos, moedor, esteira e pátio de carros; depois prensa, ímã e mais chaminés | 12, 24, 36 de sucata |
| Mina | 17 x 17 | Cava em degraus, túnel, guincho e trilho; depois galerias, baias e britador | 5, 10, 15 de metal |
| Oficina | 19 x 15 | Forja, carro em montagem, bancada de armas; depois tanque, blindado e painéis | até 1, 2, 3 armaduras ou armas; no 3, às vezes um carro |
| Quartel | 21 x 17 | Alojamento com camas, bonecos, linha de tiro, pista; depois torres e mirante | aliados treinam até 4, 7, 10; guarda +1, +2, +3; recrutas já treinados |

- **Gado de verdade:** vacas, ovelhas, porcos e galinhas, mais a cada tamanho. Dá para ordenhar, tosar e abater. O que morre é reposto no dia seguinte.
- **Onde construir:** "Escolham o lugar por mim" acha o espaço livre mais perto do trono. "Construir aqui" põe o prédio em volta de você, com a entrada para o sul. "Ver o tamanho no chão" só marca o lote. Durante a obra, o contorno brilha.
- Cabem os cinco na área aplainada de 81 x 81. Se não couber, o povo procura um campo por perto.
- Cada prédio pronto ganha rua com lampiões até o trono.
- Tamanho 1 pede reino **Vila**, tamanho 2 **Fortaleza**, tamanho 3 **Cidade**.
- A oficina gasta 4 de metal por armadura, 12 de sucata por arma e 60 de metal por carro. Sem comida, ninguém produz.
- **Aumentar** fica no mesmo lugar: troca o que era do tamanho antigo e não mexe no que você pôs. Baú com coisa dentro fica.
- **Os reis também têm os cinco**, com os materiais da terra de cada um: a fazenda e a mina ficam fora dos muros. Crescem com o nível e a era, e o exército deles cresce junto. Matar o gado deles custa 4 de respeito por bicho.

## Caravanas
- Carroças andam de verdade pelas estradas, com condutor, guardas e carga tirada do depósito do reino. Aparecem no mapa (M) quando passam perto; as suas aparecem sempre.
- **Mandar a sua:** trono, **Caravanas**. Escolha a vila, a carga, o que trazer e os guardas. Vila longe paga mais. Uma carroça por vez no começo, duas no nível 2 e três no nível 4.
- **Escoltar:** fale com o condutor. Paga pelo caminho andado, mais 12 fichas por emboscada. Afastar-se demais encerra o trato.
- **Comprar da carga:** comida, sucata e ferro mais baratos que na loja, até acabar o que há na carroça.
- **Assaltar:** sem guardas, ou com medo de você, o condutor entrega tudo. O reino não esquece.
- **Emboscadas:** bandidos e reis inimigos atacam as carroças, inclusive as suas. Ir junto é o jeito mais seguro de a carga voltar.

## O Colosso
- Depois do dia 12, quando alguém da ilha já tem fama, sai da cratera um infectado de nove blocos de altura. Ele vai de reino em reino, e o mapa mostra onde está.
- O chão treme e os passos se ouvem de longe. O rádio avisa quando ele chega perto de um reino, e o seu também serve de alvo.
- Ele derruba um pedaço da muralha, entra pelo buraco, pisa em quem achar e leva parte da comida e da sucata. Depois segue para o próximo.
- **Como derrubar:** bala quase não fura; explosivo sim. As costas, onde estão os tumores acesos, são o ponto fraco.
- **Armadilha de Vergalhão:** ponha na estrada, no caminho dele. Presa no pé, ela o põe de joelhos por 12 segundos, e tudo dói o dobro.
- **Prêmio:** fama, respeito, fichas e o **Coração do Colosso** para quem mais feriu. Com ele se faz o **Punho do Colosso**, ou se mostra ao povo no trono: a tensão some e chega gente.
- Outro nasce tempos depois, mais forte.

## A coroa da ilha

- Com **4 dos 5 grandes reinos** sob a sua bandeira e o reino no nível 4, os que não se ajoelharam se juntam e marcham contra você em 2 dias. O menu do trono mostra quanto falta.
- São **três levas**. Quem serve a você manda soldados para ajudar. Na última, o seu rival vem junto.
- **Segurou o trono**: você vira **Senhor da Ilha**, com a Coroa da Ilha, estátua de ouro e tributo diário de todos. O jogo continua, e a coroa dura enquanto você tiver trono.
- **Tomaram o trono**: metade dos vassalos larga você, mas o reino continua seu. Dá para tentar de novo 10 dias depois.

## As eras

O nível diz o tamanho do reino; a era diz a qualidade. São cinco: **Sucata, Pólvora, Aço, Máquinas e Terror**. Os reis da ilha pesquisam sozinhos e levam de sete a doze dias de jogo em cada uma. O rádio avisa quando alguém passa.

| Caminho | De quem | O que dá |
|---|---|---|
| Mercenários | Alfândega | Mais fichas por dia; da Era do Aço em diante, gente a mais na tropa comandada |
| Emboscada | Toca Verde | Tiro que atrasa; da Era das Máquinas em diante, ataque com um só dia de aviso |
| Blindados | Forja | Um carro a mais na Era do Aço e outro na do Terror; blindado desde a do Aço |
| Artilharia | Covil | Um canhão a mais na Era do Aço e outro na do Terror, todos mais resistentes; rifles |
| Veneno | Ossário | Tiro que envenena; da Era das Máquinas em diante, contamina e traz infectados no ataque |

- **Para todos**: a cada era a colheita rende mais, a tropa briga melhor e as armas mudam. Do Aço em diante todos têm elmo; das Máquinas em diante a armadura brilha.
- **No seu reino**: trono, **Pesquisa**. Escolha um caminho (não dá para trocar) e pague a oficina: 30 de sucata e 15 fichas, até duas vezes por dia. A era nunca passa do nível do reino.
- **Servindo um rei**: leve Peças de Arma em **Contribuir**; duas valem 5 pontos de pesquisa.
- **Para atrapalhar**: com um infiltrado, **Queimar os desenhos** (influência 35) zera o que juntaram e para a oficina por 4 dias. **Roubar a pesquisa** (influência 60) traz os desenhos para o seu lado, e rende mais se eles estiverem na frente.
- Reino da ilha nunca passa da Era das Máquinas sem virar Cidade. Quem ataca um reino de jogador ainda pequeno não traz o melhor do arsenal.
- Teste (modo criativo): `/reino era C 4` muda a era da Forja. Letras: A Alfândega, B Toca Verde, C Forja, D Covil, N Ossário.

## Obras
1. Coloque um Trono e recrute andarilhos.
2. Fale com um aliado e escolha **Construir** (ou clique no trono e em **Obras**).
3. Escolha a obra. Muralha tem três tamanhos e três materiais; as outras ficam onde você está de pé.
4. Clique em **Entregar material**. Tronco e barra de ferro valem 4; cada unidade paga 4 blocos.
5. Fique por perto: eles só trabalham na área carregada. Mais gente e mais experiência aceleram.

- Sem material, eles param e avisam. Para melhorar a muralha, encomende o mesmo tamanho em outro material.
- Eles tiram mato e árvores do caminho, **inclusive troncos que você colocou**. Outros blocos seus ficam.
- Casa acalma o povo e atrai andarilhos. Horta rende 14 de comida por dia.

## Entre jogadores
- Mão vazia + botão direito em alguém: tributo, juramento, guerra ou traição. Quem serve um jogador: veja *Você como rei de outro jogador*.
- Algema em jogador com menos de 35% da vida: ele vira prisioneiro por até 10 minutos, preso a 9 blocos de você. Pode ser solto, pagar resgate, ou escapar se você morrer ou sair.

## Onde mexer
- `mundo/Ilha.java`: formato da ilha, zonas, estradas, lugares e fogueiras.
- `mundo/Obras.java`: muralhas, casas, prédios, pontes e carros.
- `testes/Teste.java`: desenha o mapa e testa as travessias sem abrir o jogo.
- `corpo/Medidores.java`: velocidade da sede, do frio, da radiação e da cura.
- `poder/Mundo.java`: guerras, vassalos, golpes e economia.
- `mundo/Lugares.java` e `mundo/Reinos.java`: acampamentos, ruínas e o desenho de cada reino.
- `gente/Populacao.java`: quem nasce em cada vaga e quanto tempo ela fica vazia.
- `poder/Encomenda.java`, `poder/Feitos.java` e `poder/Campanha.java`: preço do arsenal, o que cada nível exige e as regras do cerco.
- `guerra/`: carros, canhões, projetos e estandarte. `gente/Exercito.java`: o cerco no mundo.
- `gente/Missoes.java` e `gente/Socorro.java`: trabalhos e pedidos no rádio.
- `poder/Oficina.java`: o que cada nível de reino fabrica e a quem se vende. `gente/Espolio.java`: o que a missão paga.
- `armas/Armas.java`: dano, alcance, pente e coice.
- `gente/Vigilancia.java`: vigias, portões, alarme e furtividade. `guerra/{Brechas,Gancho,Sabotagem}.java`: como entrar.
- `poder/Infiltrado.java`: riscos e preços de quem está lá dentro. `gente/Defesa.java`: o ataque ao seu reino.
- `gente/Moradores.java`: a rotina do povo.
- `gente/Suditos.java`: o que o rei jogador decide. `gente/ServoLeal.java` e `gente/Caixas.java`: o servo e os baús.
- `obras/Terreno.java` e `obras/Terraplanagem.java`: até onde vai a área plana e como ela é feita.
- `obras/Planta.java`: o desenho das construções. `obras/Construir.java`: a velocidade do trabalho.
