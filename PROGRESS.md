# Progresso

## Estado: 0.16.0 "estradas"
Passou em 69 testes dentro do jogo, nos testes de regras, no cliente com fotos e num servidor NeoForge 21.1.268 limpo só com o `.jar`.
Mundos da 0.7.0 até a 0.15.0 continuam valendo.

## O que entrou na 0.16.0 (ideias 2 e 4 aprovadas pelo Filipe)
- **Caravanas**: caminho em `mundo/Estradas`, regras em `poder/Caravana` e `Mundo` (`enviar`, `andar`, `trocar`, `entregar`, `perder`), corpo em `gente/Carroca` e `gente/Caravanas`. Sem ninguém a 88 blocos, anda só na conta. Trocam com as vilas, porque ninguém é aliado de ninguém.
- O caminho de caravanas e Colosso desvia dos prédios dos reinos: `Estradas` tem cinco anéis em volta de cada reino e `Mundo.lotes()` diz o que está de pé.
- Corrigido da 0.15.0: em reino no alto, o sapador inimigo parava no pé do barranco e nunca acendia a carga.
- **Colosso**: regras em `poder/Colosso` e `Mundo` (`despertar`, `andarColosso`, `seguirAdiante`), corpo em `gente/Gigante`, rumo e cerco em `gente/Rastro`. Não atravessa muralha de pé (`Gigante.barrado`): abre brecha com `Brechas.estourar` e sai por ela.
- Jogador em modo espectador não conta como presença: a carroça e o Colosso somem para ele.
- Modelos em `ferramentas/maquinas.py` e `ferramentas/armas.py`. Nesse segundo, o giro é em passos de 22,5 graus.
- Comandos de teste: `/reino caravana <reino>`, `/reino emboscada`, `/reino colosso`.

## O que entrou na 0.15.0 (pedido do Filipe: guerra dos reis e reinos deles à vista)
- **Batalhas**: regras em `poder/Encontro` e `Mundo` (`batalha`, `campo`, `resolver`, `encerrar`), exércitos em `gente/Frente`. Um reino só tem uma batalha marcada por vez. Sem ninguém a 90 blocos, decide na conta às 12500 do dia.
- **Reinos dos reis**: desenhos em `obras/Marco` (tema por reino), colocação em `Crescimento.dosReis`. Usa `Reino.vila` do bit 16 em diante.
- **Muralhas**: `guerra/Brechas` vale para os cinco e para reino fundado (acha o muro comparando com a planta). `Mundo.estouros` guarda a brecha que ninguém viu abrir. Sapador em `Defesa.sapar`.
- **Produção**: `poder/Predio` (regras), `obras/Industria` (plantas, postos e gado; `TesteObra.industria` confere caminho a pé, cercado fechado, água e lavoura), `Reino.predios`, `Mundo.produzir`, operários em `Moradores`, gado em `Moradores.gado`, menu em `MenuDeObras.producao`. Reis: `Crescimento.erguer/campo/virgem` (fora do muro só em chão idêntico ao da ilha original). Jogador: `Crescimento.lote`, `ruas` e `contornos`. Nenhum bloco de ferro nas plantas: prédio barato não pode render metal na picareta.
- Comandos de teste: `/reino batalha <de> <contra>` onde você está, `/reino crescer <reino>`.

## O que entrou na 0.14.0 (ideias 2, 3, 4 e 5 aprovadas pelo Filipe)
- **Rival**: regras em `poder/Rival`, corpo em `gente/Rivalidade`. Um por jogador, em `Mundo.rivais`. Cicatrizes em `Sobrevivente.marcas` e `ModeloDeGente`.
- **Reino à vista**: desenhos em `obras/Vila`, colocação em `obras/Crescimento`. `Reino.vila` guarda o que já surgiu, para não voltar se for desmontado.
- **Noite de terror**: `Mundo.marcarNoite`, `gente/Terror`, `rede/Neblina`, `cliente/Nevoa`. A sirene sai de `ferramentas/musicas.py sirene`.
- **Coroa**: `Mundo.coroa` e `gente/Coroa`, três ondas em cima de `gente/Defesa`. Os Últimos Livres são o reino `VZ`, que só existe durante a guerra; listas para o jogador usam `Mundo.visiveis()`.
- Comandos de teste: `/reino rival`, `/reino terror`, `/reino nivel <1-5>`, `/reino dominar`.

## O que entrou na 0.13.0 (pedido do Filipe: reinos que já têm aliados vêm por medo da fama)
- **Enviados**: regras em `Mundo` (seção "medo": `teme`, `peso`, `aceitarEnviado`, `enviadoMorto`), gente e menu em `gente/Enviado`. A vaga `e:de:para` marca quem é enviado.

## O que entrou na 0.12.0 (pedido do Filipe: "Fazer as eras")
- **Eras e caminhos**: `poder/Ramo` (nomes, custo), `Reino.era/pesquisa/ramo/atraso`, `Mundo.pesquisar`. Menu do trono em `gente/Pesquisa`.
- **No mundo**: `Sobrevivente.acompanharEra` troca arma e armadura de quem já está de guarda; `Sobrevivente.marcar` põe veneno ou lentidão no golpe.
- **Exército não definha**: `Mundo.recrutar`. Na simulação, 27 soldados por reino no dia 0 e 30 no dia 50 (antes caía para 14).
- **Infiltrado**: queimar os desenhos e roubar a pesquisa.

## O que entrou na 0.11.2
- **Munição rara e material de guerra só por missão ou oficina**: `poder/Oficina` (nível de cada item), `guerra/Bancada` e `mixin/` (bancada e fabricador), `gente/Espolio` (pagamento das missões), baús sem arma pesada, carga, armadura de reino nem projeto.
- Fábrica de munição só dentro de reino de jogador, com produto e ritmo pelo nível. Lojas dos reis cobram cargo e contam munição por dia.

## O que entrou na 0.11.1
- Bater em gente da mesma casa não é traição; matar é. No rei, um golpe basta (`Sobrevivente.traicao`).

## O que entrou na 0.11.0 (pedidos do Filipe depois de jogar a 0.10.0)
- **Sem alianças**: ou serve, ou está em guerra. Vassalos em `Mundo.ajoelhar`. Cada jogador nasce longe dos outros (`mundo/Bercos`).
- **Mira**: botão direito mira, R recarrega, luneta nos rifles (`cliente/Mira`, `rede/Gatilho`).
- **Reinos armados**: `gente/Vigilancia` (vigias, carros na frente, portões, entrada desarmada, alarme, furtividade).
- **Itens de invasão**: `guerra/{Brechas,Gancho,Sabotagem}`; três cargas, uma para cada muralha.
- **Infiltrado**: `poder/Infiltrado` e as ordens em `gente/Exercito.dentro`.
- **Ataque ao reino do jogador**: `gente/Defesa` (duas colunas, sino, vitória com prêmio, saque se tomarem o trono).
- **Moradores com rotina** (`gente/Moradores`), **infectados** rastejador, sem um braço e brutamontes, **tabuletas** nos baús do servo e **muralha mínima**.

## O que entrou na 0.10.0 (pedidos do Filipe depois de jogar a 0.9.0)
- **Confiança mais lenta**: `Mundo.confiar` (teto por dia, rende menos no alto), `agradar` (tributo e ameaça uma vez por dia), promoção com mérito e confiança, duas missões de rei por dia.
- **Mercadores**: três por reino em `Populacao.servicos`, no mapa e com brilho. Bicho e bala perdida não os matam.
- **Terreno plano** ao fundar: `obras/Terreno` (regras) e `obras/Terraplanagem` (mundo). Compara cada bloco com o que o gerador faria para não tocar no que foi construído.
- **Jogador rei**: `poder/{Acesso,Permissao}` e `gente/Suditos`. Missão pedida, escolhida, cumprida e julgada pelo rei; soldados emprestados (`Sobrevivente.emprestado`); permissões por pessoa.
- **Servo leal**: `gente/ServoLeal` e `gente/Caixas`, que também tranca os baús dos reinos de jogador.

## O que entrou na 0.9.0 (pedidos do Filipe: conquistar e fundar exigem preparo)
- **Regras** em `poder/`: `Encomenda` (arsenal), `Feitos` (covis, missões, ruínas e projetos de cada jogador), `Campanha` (marcha, cerco, prazo), espiões e recusas em `Mundo.recusaAtaque` e `Mundo.faltaParaSubir`.
- **Máquinas** em `guerra/`: Carro de Guerra, Blindado e Canhão de Defesa. Modelos e texturas saem de `ferramentas/maquinas.py`, que também gera `cliente/Formas.java`.
- **Cerco no mundo**: `gente/Exercito.java` (olhar de perto, estandarte, tropa com carros) e `gente/Arsenal.java` (menu do trono).
- Canhão de pé protege o rei; quem mata sem reino à altura não fica com o trono.
- Armas novas: Lança-Foguetes e Carga de Demolição. Projetos em baús, chefes de covil e missões de rei.

## O que entrou na 0.8.0 (pedidos do Filipe)
- **Carreira de quem serve um rei**: `poder/{Cargo,Carreira,Ordem}.java` (regras) e `gente/Corte.java` (menus). As recusas do rei ficam em `Mundo.recusaOrdem`.
- **Ataques comandados**: `poder/Campanha.java` e `gente/Exercito.java` (escolta, tropa, vitória, recuo).
- **Nível do reino**, de 1 a 5, igual para reis e jogadores: `Reino.subir`, `faltaParaSubir`, `teto`, `porte`.
- Antes disso, o reino do jogador declarava guerra mas nunca conseguia atacar.

## O que entrou na 0.7.0 (pedidos do Filipe)
- **Reinos únicos** (`mundo/Reinos.java`), vilas e cidades refeitas e cerca de 700 lugares fixos (`mundo/Lugares.java`, `mundo/Navios.java`):
  acampamentos, covis, hospitais, bunkers, escolas, aviões caídos, navios tombados na costa.
- **Lugar fixo para nascer**: `gente/Populacao.java` trabalha com vagas; o estado delas fica em `Mundo.vagas`.
- **Menus próprios**: `gente/MenuDeBotoes.java` (servidor) e `cliente/TelaDeConversa.java`, por pacote. Nenhum menu usa mais a tela de baú.
- **Mapa (M)**, **fumaças**, **manual de receitas**: `cliente/TelaDoMapa`, `Fumacas`, `TelaDoManual`. O papel do mapa sai de `ferramentas/mapa.py`.
- **Missões** e **rádio com resgate ou emboscada**: `gente/Missoes.java`, `gente/Socorro.java`.
- **11 armas de fogo novas** (5 só dos reis), 5 brancas, 2 bombas e 6 conjuntos de armadura: `ferramentas/armas.py` e `ferramentas/roupas.py`.
- **Trilha original** composta por `ferramentas/musicas.py` (pede numpy e ffmpeg).

## Falta
- Jogar uma partida longa de verdade, com som e com mais de uma pessoa (os testes usam jogadores simulados).
- Equilíbrio fino: risco do infiltrado, visão dos vigias, tamanho dos ataques, ritmo da carreira, tamanho da tropa, força dos canhões e dos carros, raridade dos projetos, munição, vida dos brutamontes e preço da loja.
- Ouvir a trilha em caixa de som de verdade: aqui só deu para conferir que toca e troca na hora certa.

## O que existe
Ilha fixa com 5 zonas, 5 reinos, travessias, águas mortas e 9 fogueiras; vida, sede, frio e radiação; 17 armas de fogo, 8 brancas e 3 bombas; carros e canhões;
munição por missão, fábrica com energia ou comércio contado; infectados, cães e javalis; gangues com guerra, vassalagem, traição e golpe;
aliados com lealdade escondida; prisioneiros (NPC e jogador); obras feitas por aliados; pedágio; mapa e jardim final.

## Testes dentro do jogo
- `runGameTestServer`, `runGameTestServer2` e `runGameTestServer3` juntos: 51 testes, cerca de 3 minutos. `-Pso=nome` roda um só. Ficam em `src/teste` e não entram no `.jar`. Antes, criar `eula.txt` em `run/gametest`, `run/gametest2` e `run/gametest3` com `eula=true`.
- `xvfb-run -a -s "-screen 0 1280x720x24" bash ./gradlew runFotos`: cliente guiado por `run/fotos/roteiro.txt` (comandos em `Fotografo.java`).

## Testes fora do jogo
`javac -d /tmp/t src/main/java/br/aquiaindacresce/mundo/*.java src/main/java/br/aquiaindacresce/obras/{Projeto,Material,Obra,Planta,Terreno}.java src/main/java/br/aquiaindacresce/poder/{Acesso,Permissao,Ideologia,Reino,Fama,Lealdade,Cargo,Carreira,Campanha,Ordem,Encomenda,Feitos,Mundo}.java src/main/java/br/aquiaindacresce/corpo/Medidores.java testes/*.java`
e `java -cp /tmp/t Teste testes`, `TestePoder`, `TesteCorpo`, `TesteObra`, `Teste mapa mapa.png`.
