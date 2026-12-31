# Aqui Ainda Cresce 0.8.0 (Minecraft 1.21.1, NeoForge 21.1.268)

## Como testar
1. **Extraia o ZIP** (botão direito, "Extrair tudo"). Abrir de dentro do ZIP não funciona.
2. `JOGAR.bat` abre um Minecraft de teste com o mod. `COMPILAR.bat` gera o .jar em `build/libs`. Os dois procuram o Java 21 sozinhos e, se não houver, abrem a página de download.
   Se der erro, o Bloco de Notas abre com o `registro.txt`: mande esse arquivo.
   Se a pasta tiver espaço no nome, tudo roda numa cópia em `C:\aquiaindacresce`, e o .jar sai lá.
3. Crie um mundo novo com o tipo "Padrão". Enquanto o mod estiver instalado, todo mundo novo do tipo Padrão é a ilha. A seed não muda nada.

**Mundo da 0.7.0 continua valendo na 0.8.0.** Mundo da 0.6.0 fica com pedaços velhos e novos misturados.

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
- Botão direito atira. Agachado + botão direito recarrega. Acertar a cabeça causa mais dano.
- Granada e coquetel molotov: botão direito arremessa. Não abrem buraco no chão.
- A roupa de caçador esquenta; a de ossos barra um pouco da radiação; a da Forja é a mais forte.
- Tiro faz barulho e atrai infectados de até 38 blocos.
- Munição não tem receita: vem de corpos, saques, comércio ou da sua **Fábrica de Munição**.
- Fábrica: clique com pólvora, cobre e retalho para abastecer. Mão vazia pega a munição pronta. Agachado de mão vazia troca o tipo. Precisa de energia.

## Energia
- Gerador (carvão) fornece 8. Painel solar fornece 2, só de dia e sem chuva.
- Fábrica e torreta gastam 2. Holofote e cerca gastam 1. Se a rede gastar mais do que tem, tudo para.
- Ligue com cabos ou encoste as máquinas. A torreta usa munição leve.

## Poder
- **Fama:** força e crueldade abrem portas, porque todos respondem ao medo. Ela cai 1 por dia.
- **Falar com gente:** botão direito. Reis aceitam tributo, ameaça, aliança, juramento ou guerra. Andarilhos podem ser recrutados.
- **Tomar um reino:** mate o rei. O trono, os soldados e o cofre passam a ser seus.
- **Fundar um reino:** coloque um Trono longe dos outros. Clique nele para governar.
- **Traição:** quem trai uma aliança nunca mais se alia àquele reino.
- **Aliados:** precisam de comida e de medo. Os sinais de traição aparecem em cinza no chat.
- **Prisioneiros:** bata até se renderem, use a Algema e deixe perto de grades de ferro.
- **Treino:** deixe aliados perto de um Boneco de Treino.
- **Morreu:** o trono vai para quem matou você, ou para alguém de dentro.
- **Final:** cada rei morto deixa um pedaço de mapa. Junte quatro.
- **Teste rápido:** `/reino lista`, `/reino dia` (passa um dia de política), `/reino fama 80`, `/reino cargo 3` (0 a 5, para quem já serve).

## Servir um rei
Fale com um rei e escolha **Jurar servir**. Depois, **Meu serviço** abre a corte. Mérito vem de missão (8 a 16), doação (até 12 por dia), guerra e tempo de casa. Com o mérito na mão, peça a promoção.

| Cargo | Mérito | Fichas por dia | O que ganha |
|---|---|---|---|
| Servo | 0 | 3 | Passe livre |
| Soldado | 15 | 5 | Capacete e peitoral, 10% de desconto. Inimigo do reino passa a atacar você |
| Sargento | 40 | 8 | Calça e botas, escolta de 2 |
| Capitão | 80 | 12 | Arma do reino, escolta de 4, comanda ataques, sobe o nível do reino, ergue muralha e recruta |
| General | 140 | 16 | Escolta de 6, pede guerra, paz e aliança |
| Mão do Rei | 220 | 20 | Escolta de 8, muda o regime, usa o cofre e herda o trono se o rei morrer |

- **O rei pode dizer não:** falta de confiança, exército pequeno, cofre vazio ou uma ordem grande já dada hoje.
- **Atacar:** *Eu vou na frente* marca o alvo no mapa; a tropa se junta a você perto do inimigo, e derrubar o rei toma o reino. *Mandar o exército sem mim* resolve na hora.
- **Matou o rei inimigo você mesmo?** Escolha: entregar o trono ao seu rei ou ficar com ele.
- **Morrer** custa 10 de mérito. **Rei deposto:** o novo mantém você, um cargo abaixo. **Sair** não é traição, mas perde tudo.

## Subir o nível do reino
Vale para o seu (clique no trono) e para o do rei a quem você serve.

| Nível | Soldados | Sucata | Fichas | No reino que você fundou também precisa de |
|---|---|---|---|---|
| 1 Acampamento | 12 | | | |
| 2 Vila | 24 | 80 | 40 | 1 casa |
| 3 Fortaleza | 40 | 160 | 100 | 2 casas, 1 horta, muralha de madeira |
| 4 Cidade | 50 | 320 | 220 | 3 casas, 2 hortas, muralha de sucata |
| 5 Império | 60 | 600 | 450 | 4 casas, 3 hortas, muralha de metal |

Cada nível rende 12% a mais de comida, fichas e sucata, e a guarda atira melhor. Reino fundado leva 2 milicianos ao ataque por nível acima do primeiro. Os cinco reinos da ilha começam no nível 3; se você tomar um, os níveis 4 e 5 pedem 1 e 2 casas (e 1 horta no 5).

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
- Mão vazia + botão direito em alguém: aliança, tributo, juramento, guerra ou traição.
- Algema em jogador com menos de 35% da vida: ele vira prisioneiro por até 10 minutos, preso a 9 blocos de você. Pode ser solto, pagar resgate, ou escapar se você morrer ou sair.

## Onde mexer
- `mundo/Ilha.java`: formato da ilha, zonas, estradas, lugares e fogueiras.
- `mundo/Obras.java`: muralhas, casas, prédios, pontes e carros.
- `testes/Teste.java`: desenha o mapa e testa as travessias sem abrir o jogo.
- `corpo/Medidores.java`: velocidade da sede, do frio, da radiação e da cura.
- `poder/Mundo.java`: guerras, alianças, golpes e economia.
- `mundo/Lugares.java` e `mundo/Reinos.java`: acampamentos, ruínas e o desenho de cada reino.
- `gente/Populacao.java`: quem nasce em cada vaga e quanto tempo ela fica vazia.
- `gente/Missoes.java` e `gente/Socorro.java`: trabalhos e pedidos no rádio.
- `armas/Armas.java`: dano, alcance, pente e coice.
- `obras/Planta.java`: o desenho das construções. `obras/Construir.java`: a velocidade do trabalho.
