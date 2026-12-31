package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.poder.Campanha;
import br.aquiaindacresce.poder.Infiltrado;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/** Soldados sob o comando de um jogador: a escolta de quem serve e a tropa de um ataque. */
public final class Exercito {
    private Exercito() {}

    private static void avisar(ServerPlayer j, String t, ChatFormatting cor) {
        j.sendSystemMessage(Component.literal(t).withStyle(cor));
    }

    // ---------------------------------------------------------------- escolta

    public static List<Sobrevivente> escolta(ServerPlayer j) {
        return meus(j, false);
    }

    public static List<Sobrevivente> tropa(ServerPlayer j) {
        return meus(j, true);
    }

    private static List<Sobrevivente> meus(ServerPlayer j, boolean tropa) {
        List<Sobrevivente> l = new ArrayList<>();
        for (Entity e : j.serverLevel().getAllEntities())
            if (e instanceof Sobrevivente s && s.isAlive() && (s.papel == Papel.SOLDADO && s.tropa == tropa && j.getUUID().equals(s.senhor) || !tropa && s.papel == Papel.ALIADO && j.getUUID().equals(s.emprestado))) l.add(s);
        return l;
    }

    /** Chama os guardas mais próximos até completar o limite. Devolve quantos vieram. */
    static int chamar(ServerPlayer j, Reino r, int limite) {
        int falta = limite - escolta(j).size();
        if (falta <= 0) return 0;
        // Reino fundado não tem guarnição: quem vai são os aliados do rei.
        if (r.novo() && r.deJogador()) {
            List<Sobrevivente> a = j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(r.raio + 20),
                    s -> s.papel == Papel.ALIADO && s.senhor != null && s.senhor.toString().equals(r.dono) && s.emprestado == null && !s.construtor && !s.traidor && !s.seguindo).stream()
                    .sorted(Comparator.comparingDouble(s -> s.distanceToSqr(j))).limit(falta).toList();
            a.forEach(s -> s.emprestar(j));
            return a.size();
        }
        List<Sobrevivente> l = j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(r.raio + 20),
                s -> s.papel == Papel.SOLDADO && s.reino.equals(r.id) && s.senhor == null && !s.rendido && !s.tropa).stream()
                .sorted(Comparator.comparingDouble(s -> s.distanceToSqr(j))).limit(falta).toList();
        for (Sobrevivente s : l) s.escoltar(j);
        return l.size();
    }

    static void dispensar(ServerPlayer j) {
        for (Sobrevivente s : escolta(j)) if (s.emprestado != null) s.devolver(); else s.voltarAoPosto();
    }

    // ---------------------------------------------------------------- campanha

    /** Os inimigos que este reino pode atacar hoje, em botões. */
    static void escolherAlvo(ServerPlayer j, Sobrevivente rei, Reino de, Mundo m, java.util.function.BiFunction<ServerPlayer, Reino, String> recusa, java.util.function.Consumer<ServerPlayer> voltar) {
        List<MenuDeBotoes.Botao> b = new ArrayList<>();
        b.add(botao(de.nome, null, "Soldados: " + de.forca + " de " + de.teto(), "Nível " + de.nivel + ": " + de.nomeDoNivel()));
        String id = j.getStringUUID();
        for (Reino o : m.reinos.values()) if (o != de && m.relacao(de.id, o.id) == -1) b.add(botao(o.nome, p -> inimigo(p, rei, de, o, m, recusa, voltar),
                m.sabe(id, o.id) ? o.relatorio() : "Ninguém sabe quantos são. Nível " + o.nivel + ": " + o.nomeDoNivel()));
        boolean paz = b.size() == 1;
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, rei, "Sala de guerra", paz ? "Não estamos em guerra com ninguém. Por enquanto." : "Quem a gente enterra primeiro?", b);
    }

    /** Tudo que se pode fazer contra um inimigo: espiar, observar, conferir o preparo e marchar. */
    private static void inimigo(ServerPlayer j, Sobrevivente rei, Reino de, Reino alvo, Mundo m, java.util.function.BiFunction<ServerPlayer, Reino, String> recusa, java.util.function.Consumer<ServerPlayer> voltar) {
        String id = j.getStringUUID();
        java.util.function.Consumer<ServerPlayer> aqui = p -> inimigo(p, rei, de, alvo, m, recusa, voltar);
        boolean sabe = m.sabe(id, alvo.id);
        List<MenuDeBotoes.Botao> b = new ArrayList<>();
        String falta = de.faltaParaAtacar(alvo);
        List<String> l = new ArrayList<>(List.of("Rei: " + alvo.rei, "Nível " + alvo.nivel + ": " + alvo.nomeDoNivel(), "Onde: " + alvo.x + ", " + alvo.z, sabe ? alvo.relatorio() : "Força: ninguém sabe"));
        l.add(falta.isEmpty() ? "Nosso arsenal está pronto" : "Ainda falta: " + falta);
        b.add(botao(alvo.nome, null, l.toArray(String[]::new)));
        String nao = recusa.apply(j, alvo);
        b.add(botao("Marchar contra " + alvo.nome, p -> {
            String agora = recusa.apply(p, alvo);
            if (agora != null) {
                dizer(p, rei, agora);
                aqui.accept(p);
            } else jeito(p, rei, de, alvo, m, voltar);
        }, nao != null ? nao : "Tudo pronto. A marcha leva " + de.comidaDaMarcha() + " de comida"));
        String semEspiao = m.recusaEspiao(id, de);
        b.add(botao("Mandar um espião", p -> {
            String agora = m.recusaEspiao(id, de);
            if (agora == null) m.espiar(id, de, alvo);
            dizer(p, rei, agora != null ? agora : "Foi hoje à noite. Se voltar, volta amanhã.");
            aqui.accept(p);
        }, semEspiao != null ? semEspiao : "Custa " + Mundo.CUSTO_DO_ESPIAO + " fichas do cofre. Ele pode ser pego, e aí eles reforçam a guarda"));
        b.add(botao("Vou ver de perto", p -> {
            avisar(p, "Chegue a menos de " + (alvo.raio + 40) + " blocos de " + alvo.nome + " (" + alvo.x + ", " + alvo.z + ") e observe por " + OLHAR + " segundos sem ser visto.", ChatFormatting.AQUA);
            MenuDeBotoes.fechar(p);
        }, "De graça. Observe o castelo por " + OLHAR + " segundos sem ser visto"));
        if (!alvo.novo()) {
            b.add(botao("Gente nossa lá dentro", p -> dentro(p, rei, de, alvo, m, aqui), m.infiltrados.containsKey(id) && m.infiltrados.get(id).alvo.equals(alvo.id)
                    ? "Influência " + m.infiltrados.get(id).influencia + ", suspeita " + m.infiltrados.get(id).suspeita : "Infiltrar alguém para abrir portão, estragar canhão e, com paciência, tomar o trono sem batalha"));
            b.add(botao("Na calada da noite", p -> conselho(p, rei, alvo.nome, "Você, uma faca e o escuro.", aqui, "De noite os portões fecham e o rei dorme", "Agachado no escuro só veem você de perto; pelas costas, quase nunca",
                    "Gancho de escalada sobe o muro. Kit de sabotagem abre portão e estraga canhão", "Lâmina pelas costas mata sem barulho. Tiro acorda todo mundo; besta, não", "Se virem você: alarme, portões fechados e reforço"), "Entrar sem ser visto. Se virem você, o reino inteiro acorda"));
            b.add(botao("Derrubar a muralha", p -> conselho(p, rei, alvo.nome, "Pedra, lata ou aço, tudo cai.", aqui, "A muralha de lá é de " + alvo.nomeDaMuralha(), "Madeira: carga de demolição", "Sucata: carga perfurante", "Metal: carga térmica",
                    "Com uma brecha aberta a tropa marcha sem precisar de carros", "Eles levam 2 dias para começar o conserto"), alvo.brecha ? "Já há uma brecha aberta!" : "Precisa de carga " + (alvo.muralha == 0 ? "de demolição" : alvo.muralha == 1 ? "perfurante" : "térmica")));
        }
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, rei, alvo.nome, sabe ? "Agora a gente sabe com quem está lidando." : "Primeiro os olhos. Depois as botas.", b);
    }

    private static void conselho(ServerPlayer j, Sobrevivente rei, String titulo, String fala, java.util.function.Consumer<ServerPlayer> voltar, String... linhas) {
        MenuDeBotoes.abrir(j, rei, titulo, fala, List.of(botao("Como se faz", null, linhas), botao("Voltar", voltar::accept)));
    }

    /** Ordens para quem está infiltrado. */
    private static void dentro(ServerPlayer j, Sobrevivente rei, Reino de, Reino alvo, Mundo m, java.util.function.Consumer<ServerPlayer> voltar) {
        String id = j.getStringUUID();
        java.util.function.Consumer<ServerPlayer> aqui = p -> dentro(p, rei, de, alvo, m, voltar);
        Infiltrado i = m.infiltrados.get(id);
        List<MenuDeBotoes.Botao> b = new ArrayList<>();
        if (i == null || !i.alvo.equals(alvo.id)) {
            String nao = m.recusaInfiltrar(id, de, alvo);
            b.add(botao("Infiltrar alguém", p -> {
                String agora = m.recusaInfiltrar(id, de, alvo);
                dizer(p, rei, agora != null ? agora : m.infiltrar(id, de, alvo, new Random(p.getRandom().nextLong())).nome + " parte esta noite, com roupa de refugiado.");
                aqui.accept(p);
            }, nao != null ? nao : "Custa " + Infiltrado.CUSTO + " fichas do cofre. Manda notícias todo dia"));
            b.add(botao("Voltar", voltar::accept));
            MenuDeBotoes.abrir(j, rei, alvo.nome, "Reino nenhum cai só por fora.", b);
            return;
        }
        b.add(botao(i.nome, null, "Influência: " + i.influencia + " de 100", "Suspeita: " + i.suspeita + " de 100", "Chance de ser descoberto hoje: " + i.risco(alvo) + "%", "Agora: " + i.modo.nome));
        for (Infiltrado.Modo x : Infiltrado.Modo.values()) if (x != i.modo) b.add(botao(x.nome, p -> {
            i.modo = x;
            aqui.accept(p);
        }, x.efeito));
        b.add(servico(aqui, m, id, "Destrancar o portão", Infiltrado.PARA_PORTAO, "Esta noite os portões não fecham", p -> {
            m.destrancar(id);
            dizer(p, rei, "Hoje à noite o portão de " + alvo.nome + " fica só encostado.");
            aqui.accept(p);
        }));
        b.add(servico(aqui, m, id, "Estragar um canhão", Infiltrado.PARA_CANHAO, "Um canhão fora de combate por um dia e meio", p -> {
            String v = m.estragarCanhao(id, p.level().getGameTime());
            if (v != null) Vigilancia.tirarCanhao(p.serverLevel(), v);
            dizer(p, rei, v == null ? "Não há mais nenhum canhão de pé lá." : "Areia na culatra. Restam " + m.canhoes(alvo, p.level().getGameTime()) + " canhões de pé.");
            aqui.accept(p);
        }));
        if (alvo.ramo != null) {
            b.add(servico(aqui, m, id, "Queimar os desenhos", Infiltrado.PARA_SABOTAR, "Perdem o que juntaram para a próxima era e param por " + Mundo.DIAS_DE_ATRASO + " dias. " + alvo.situacaoDaPesquisa(), p -> {
                m.sabotarPesquisa(id);
                Poder.anunciar(p.server, "Fogo na oficina de " + alvo.nome + ". Os desenhos viraram cinza");
                dizer(p, rei, "Queimou bem. Eles vão levar dias para achar onde pararam.");
                aqui.accept(p);
            }));
            String nao = m.recusaRoubo(id);
            b.add(botao("Roubar a pesquisa", p -> {
                String agora = m.recusaRoubo(id);
                if (agora != null) MenuDeBotoes.respondeu(p, agora);
                else {
                    int q = m.roubarPesquisa(id);
                    if (de.avancar()) Pesquisa.anunciar(p.server, de);
                    dizer(p, rei, "Os desenhos chegaram costurados num casaco. Valem " + q + " pontos para nós.");
                }
                aqui.accept(p);
            }, nao != null ? nao : alvo.era > de.era ? "Eles estão na frente: rende muito" : "Eles não estão na frente: rende pouco"));
        }
        b.add(servico(aqui, m, id, "Virar a guarda contra o rei", Infiltrado.PARA_GOLPE, "Chance de dar certo: " + i.chanceDoGolpe(alvo) + "%. Se falhar, " + i.nome + " morre", p -> {
            Mundo.Noticia x = m.golpeDeDentro(id, new Random(p.getRandom().nextLong()));
            Poder.anunciar(p.server, x.texto());
            acalmar(p, alvo, List.of());
            MenuDeBotoes.fechar(p);
        }));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, rei, alvo.nome, i.suspeita > 50 ? "Estão olhando torto para " + i.nome + "." : i.nome + " come na mesa deles.", b);
    }

    private static MenuDeBotoes.Botao servico(java.util.function.Consumer<ServerPlayer> aqui, Mundo m, String id, String nome, int precisa, String efeito, java.util.function.Consumer<ServerPlayer> faz) {
        String nao = m.recusaServico(id, precisa);
        return botao(nome, p -> {
            String agora = m.recusaServico(id, precisa);
            if (agora == null) faz.accept(p);
            else {
                MenuDeBotoes.respondeu(p, agora);
                aqui.accept(p);
            }
        }, nao != null ? nao : efeito);
    }

    // ---------------------------------------------------------------- olheiro

    private static final int OLHAR = 40;
    private static final Map<UUID, int[]> OLHANDO = new java.util.HashMap<>();

    /** Quem fica perto de um castelo inimigo sem ser visto acaba sabendo de tudo. */
    static void olhar(ServerPlayer j, Mundo m) {
        String id = j.getStringUUID();
        Reino meu = m.reinoDe(id), senhor = m.servindo(id), alvo = null;
        if (meu == null && senhor == null || j.isSpectator() || !j.isAlive()) return;
        for (Reino r : m.reinos.values()) if (Math.hypot(j.getX() - r.x, j.getZ() - r.z) < r.raio + 40 && !m.sabe(id, r.id) && (meu != null && m.relacao(meu.id, r.id) == -1 || senhor != null && m.relacao(senhor.id, r.id) == -1)) alvo = r;
        if (alvo == null) {
            OLHANDO.remove(j.getUUID());
            return;
        }
        String reino = alvo.id;
        int[] v = OLHANDO.computeIfAbsent(j.getUUID(), k -> new int[1]);
        boolean visto = !j.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, j.getBoundingBox().inflate(50), e -> e.getTarget() == j
                && (e instanceof Sobrevivente s && s.reino.equals(reino) || e instanceof br.aquiaindacresce.guerra.Maquina q && q.reino.equals(reino))).isEmpty();
        v[0] = visto ? Math.max(0, v[0] - 4) : v[0] + 1;
        j.displayClientMessage(Component.literal(visto ? "Viram você! Suma daqui e tente de novo" : "Observando " + alvo.nome + ": " + v[0] * 100 / OLHAR + "%").withStyle(visto ? ChatFormatting.RED : ChatFormatting.AQUA), true);
        if (v[0] < OLHAR) return;
        OLHANDO.remove(j.getUUID());
        m.observou(id, alvo.id);
        avisar(j, alvo.nome + ": " + alvo.relatorio() + ". Vale por " + Mundo.DIAS_DE_NOTICIA + " dias.", ChatFormatting.AQUA);
    }

    // ---------------------------------------------------------------- cerco

    private static void jeito(ServerPlayer j, Sobrevivente rei, Reino de, Reino alvo, Mundo m, java.util.function.Consumer<ServerPlayer> voltar) {
        String id = j.getStringUUID();
        List<MenuDeBotoes.Botao> b = new ArrayList<>();
        b.add(botao(alvo.nome, null, "Rei: " + alvo.rei, "Soldados: " + alvo.forca, "Onde: " + alvo.x + ", " + alvo.z));
        b.add(botao("Eu vou na frente", p -> {
            m.marchar(id, de, alvo);
            Poder.anunciar(p.server, de.nome + " marcha contra " + alvo.nome + ". " + p.getGameProfile().getName() + " vai na frente");
            Arsenal.dar(p, br.aquiaindacresce.maquinas.Blocos.ESTANDARTE.get().asItem());
            avisar(p, "Finque o estandarte de cerco perto de " + alvo.nome + " (" + alvo.x + ", " + alvo.z + "), fora dos muros. A tropa leva um dia para chegar até ele. Você tem " + Campanha.PRAZO + " dias.", ChatFormatting.GOLD);
            MenuDeBotoes.fechar(p);
        }, de.tropa() + " soldados e " + Math.min(4, de.carros) + " de força em carros. Arme o cerco, segure um dia e mande avançar"));
        // Reino fundado por jogador não tem exército sem ele: os aliados andam com quem os recrutou.
        if (!(de.novo() && de.deJogador())) b.add(botao("Mandar o exército sem mim", p -> {
            List<Mundo.Noticia> n = new ArrayList<>();
            String era = alvo.nome;
            Mundo.Combate c = m.mandar(id, de, alvo, new Random(p.getRandom().nextLong()), n);
            for (Mundo.Noticia x : n) Poder.anunciar(p.server, x.texto());
            avisar(p, resultado(c, era), c.venceu() ? ChatFormatting.GREEN : ChatFormatting.RED);
            voltar.accept(p);
        }, "Resolve na hora. Enfraquece o inimigo e saqueia o cofre, mas quase nunca toma o trono"));
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, rei, "Ataque", "Nós temos " + de.forca + ", eles têm " + alvo.forca + ". Como vai ser?", b);
    }

    static String resultado(Mundo.Combate c, String alvo) {
        return (c.tomou() ? "O trono de " + alvo + " caiu." : c.venceu() ? "Vitória contra " + alvo + "." : "Derrota diante de " + alvo + ".") + " Perdemos " + c.perdas() + " soldados, eles perderam " + c.baixas() + ".";
    }

    private static void dizer(ServerPlayer j, Sobrevivente rei, String t) {
        if (rei != null) Dialogos.falar(j, rei, t);
        else {
            avisar(j, t, ChatFormatting.YELLOW);
            MenuDeBotoes.respondeu(j, t);
        }
    }

    static void segundo(ServerLevel n, Mundo m) {
        for (Map.Entry<String, Campanha> e : new ArrayList<>(m.campanhas.entrySet())) {
            Campanha c = e.getValue();
            Reino de = m.reinos.get(c.atacante), alvo = m.reinos.get(c.defensor);
            ServerPlayer j = n.getServer().getPlayerList().getPlayer(UUID.fromString(e.getKey()));
            if (de == null || alvo == null || m.relacao(de.id, alvo.id) != -1 || alvo.deJogador()) {
                m.campanhas.remove(e.getKey());
                if (j != null) avisar(j, "O ataque foi cancelado. A guerra acabou.", ChatFormatting.YELLOW);
                continue;
            }
            if (j == null) {
                if (c.emCampo) {
                    m.campanhas.remove(e.getKey());
                    for (Entity x : n.getAllEntities()) if (x instanceof Sobrevivente s && s.tropa && e.getKey().equals(String.valueOf(s.senhor)) || x instanceof br.aquiaindacresce.guerra.Carro q && q.tropa && e.getKey().equals(String.valueOf(q.senhor))) x.discard();
                }
                continue;
            }
            if (j.level() != n || !j.isAlive()) continue;
            double d = Math.hypot(j.getX() - alvo.x, j.getZ() - alvo.z);
            if (!c.emCampo) {
                if (c.armado()) vigiarCerco(n, m, j, c, alvo);
            } else if (d > alvo.raio + 190) recuar(j, m, "Você deixou o campo de batalha. A tropa voltou para casa.");
            else if (de.tropa() > 0 && tropa(j).isEmpty()) recuar(j, m, "A tropa inteira caiu. O ataque fracassou.");
        }
    }

    /** Sem estandarte não há cerco. */
    private static void vigiarCerco(ServerLevel n, Mundo m, ServerPlayer j, Campanha c, Reino alvo) {
        BlockPos b = new BlockPos(c.x, c.y, c.z);
        if (!n.isLoaded(b) || n.getBlockState(b).is(br.aquiaindacresce.maquinas.Blocos.ESTANDARTE.get())) return;
        c.desarmar();
        avisar(j, "O estandarte caiu. O cerco a " + alvo.nome + " acabou até você fincar outro.", ChatFormatting.RED);
    }

    private static Campanha minha(ServerPlayer j, Mundo m) {
        return m.campanhas.get(j.getStringUUID());
    }

    /** O comandante fincou o estandarte. Devolve false quando não vale ali. */
    public static boolean armarCerco(ServerPlayer j, BlockPos b) {
        Mundo m = Estado.de(j.server);
        Campanha c = minha(j, m);
        Reino alvo = c == null ? null : m.reinos.get(c.defensor);
        String erro = null;
        if (alvo == null) erro = "Você não está comandando nenhum ataque";
        else if (c.armado()) erro = "O cerco já está armado em " + c.x + ", " + c.z;
        else {
            double d = Math.hypot(b.getX() - alvo.x, b.getZ() - alvo.z);
            if (d < alvo.raio + 12) erro = "Perto demais dos muros. Afaste uns " + (int) (alvo.raio + 13 - d) + " blocos";
            else if (d > alvo.raio + 90) erro = "Longe demais de " + alvo.nome + ". Chegue uns " + (int) (d - alvo.raio - 89) + " blocos";
            else if (!j.serverLevel().canSeeSky(b)) erro = "A tropa precisa ver o estandarte. Finque a céu aberto";
        }
        if (erro != null) {
            j.displayClientMessage(Component.literal(erro).withStyle(ChatFormatting.RED), true);
            return false;
        }
        c.armar(b.getX(), b.getY(), b.getZ(), m.ultimoDia);
        ServerLevel n = j.serverLevel();
        n.playSound(null, b, SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 40, 0.9F);
        Poder.anunciar(j.server, m.reinos.get(c.atacante).nome + " cercou " + alvo.nome);
        avisar(j, "Cerco armado. A tropa chega amanhã. Cada dia de cerco enfraquece " + alvo.nome + ". Eles vão tentar derrubar você antes disso.", ChatFormatting.GOLD);
        patrulha(n, j, b, alvo);
        return true;
    }

    /** De dentro dos muros sai gente para acabar com o cerco. */
    private static void patrulha(ServerLevel n, ServerPlayer j, BlockPos b, Reino alvo) {
        double a = Math.atan2(alvo.z - b.getZ(), alvo.x - b.getX());
        for (int i = 0; i < 3 + alvo.nivel; i++) {
            double k = a + (i - 3) * 0.12;
            int x = b.getX() + (int) (Math.cos(k) * 34), z = b.getZ() + (int) (Math.sin(k) * 34);
            Sobrevivente s = Populacao.criar(n, x, z, Papel.SOLDADO, alvo.id);
            if (s == null) continue;
            s.equipar(i < 2 && alvo.armaduras > 0, i < 2 && alvo.armas > 0);
            s.restrictTo(b, 14);
            s.setTarget(j);
        }
    }

    /** Clique no estandarte. */
    public static void acampamento(ServerPlayer j, BlockPos b) {
        Mundo m = Estado.de(j.server);
        Campanha c = minha(j, m);
        if (c == null || !c.armado() || c.x != b.getX() || c.y != b.getY() || c.z != b.getZ()) {
            j.displayClientMessage(Component.literal("Um estandarte de guerra sem guerra"), true);
            return;
        }
        Reino de = m.reinos.get(c.atacante), alvo = m.reinos.get(c.defensor);
        boolean chegou = m.ultimoDia >= c.saida;
        List<MenuDeBotoes.Botao> l = new ArrayList<>();
        l.add(botao("Cerco a " + alvo.nome, null, chegou ? "A tropa está pronta" : "A tropa chega amanhã", "Eles: " + alvo.relatorio(), "Nós: " + de.tropa() + " soldados, " + de.carros + (de.carros == 1 ? " carro" : " carros"),
                "Canhões de pé: " + m.canhoes(alvo, j.level().getGameTime()), "A tropa espera mais " + Math.max(0, c.prazo - m.ultimoDia) + " dias"));
        if (!c.emCampo) l.add(botao("Avançar!", p -> {
            if (m.ultimoDia < c.saida) {
                MenuDeBotoes.respondeu(p, "A tropa ainda está na estrada. Segure a posição até amanhã.");
                acampamento(p, b);
                return;
            }
            MenuDeBotoes.fechar(p);
            if (minha(p, m) == c && !c.emCampo) reunir(p.serverLevel(), m, p, c, de, alvo, b);
        }, chegou ? "Derrube os canhões, depois o rei" : "Só quando a tropa chegar"));
        if (!c.emCampo) l.add(botao("Esperar mais", MenuDeBotoes::fechar, "Cada dia cercados eles perdem " + Campanha.FOME + " soldados e comem o que têm"));
        l.add(botao("Levantar o cerco", p -> {
            if (c.emCampo) recuar(p, m, "Você mandou recuar.");
            else m.campanhas.remove(p.getStringUUID());
            p.serverLevel().destroyBlock(b, false);
            MenuDeBotoes.fechar(p);
        }, "Desiste do ataque. A comida da marcha não volta"));
        MenuDeBotoes.abrir(j, "Acampamento de cerco", chegou ? "Os homens olham para os muros e depois para você." : "Fogo baixo, olho aberto. Eles sabem que você está aqui.", l);
    }

    private static void reunir(ServerLevel n, Mundo m, ServerPlayer j, Campanha c, Reino de, Reino alvo, BlockPos campo) {
        int quer = de.tropa() + de.mercenarios(), vieram = 0;
        for (int i = 0; i < quer * 3 && vieram < quer; i++) {
            double a = i * 2.39996, r = 3 + i * 0.5;
            BlockPos b = Populacao.achar(n, campo.getX() + (int) Math.round(Math.cos(a) * r), campo.getY(), campo.getZ() + (int) Math.round(Math.sin(a) * r));
            Sobrevivente x = b == null ? null : Populacao.criarEm(n, b, Papel.SOLDADO, de.id, s -> {
                s.treino = de.treino(1 + (de.nivel - 1) * 2);
                s.tropa = true;
                s.senhor = j.getUUID();
                s.seguindo = true;
            });
            if (x == null) continue;
            boolean aluguel = vieram >= de.tropa();
            x.equipar(aluguel || vieram < de.armaduras, aluguel || vieram < de.armas);
            // O que o mercenário traz é dele: morrendo, o arsenal não perde nada.
            if (aluguel) x.equipado = false;
            vieram++;
        }
        if (vieram == 0 && quer > 0) {
            avisar(j, "A tropa não coube aqui. Finque o estandarte num lugar mais aberto.", ChatFormatting.RED);
            return;
        }
        int forca = Math.min(4, de.carros), carros = 0;
        for (int i = 0; forca > 0 && i < 4; i++) {
            boolean pesado = forca >= 2 && (de.nivel >= 3 || de.blindado()) && carros == 0;
            BlockPos b = Populacao.praca(n, campo.getX() + (i % 2 == 0 ? 8 : -8), campo.getY(), campo.getZ() + (i < 2 ? 8 : -8), pesado ? 3 : 2);
            br.aquiaindacresce.guerra.Carro q = b == null ? null : (pesado ? br.aquiaindacresce.guerra.Guerra.BLINDADO : br.aquiaindacresce.guerra.Guerra.CARRO).get().create(n);
            if (q == null) continue;
            q.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, j.getYRot(), 0);
            q.reino = de.id;
            q.senhor = j.getUUID();
            q.tropa = q.seguindo = true;
            q.abastecer(br.aquiaindacresce.guerra.Carro.CHEIO);
            n.addFreshEntity(q);
            Populacao.tripular(n, q, de, j);
            forca -= pesado ? 2 : 1;
            carros++;
        }
        c.emCampo = true;
        n.playSound(null, j.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 40, 1.1F);
        avisar(j, vieram + " soldados" + (carros > 0 ? " e " + carros + (carros == 1 ? " carro" : " carros") : "") + " de " + de.nome + " seguem você. Clique num carro para assumir o volante. Derrube os canhões e depois " + alvo.rei + ".", ChatFormatting.GOLD);
    }

    /** A batalha acabou: carros da tropa vão embora com ela. */
    private static void recolher(ServerPlayer j) {
        for (Entity e : List.copyOf(com.google.common.collect.Lists.newArrayList(j.serverLevel().getAllEntities()))) if (e instanceof br.aquiaindacresce.guerra.Carro q && q.tropa && j.getUUID().equals(q.senhor)) {
            q.ejectPassengers();
            q.discard();
        }
        for (Sobrevivente s : tropa(j)) s.discard();
    }

    static void recuar(ServerPlayer j, Mundo m, String motivo) {
        Campanha c = m.campanhas.get(j.getStringUUID());
        if (c == null) return;
        m.campanhas.remove(j.getStringUUID());
        if (!c.emCampo) return;
        recolher(j);
        avisar(j, motivo, ChatFormatting.RED);
        if (c.atacante.equals(m.servos.get(j.getStringUUID()))) {
            m.merecer(j.getStringUUID(), -6);
            m.mudarRespeito(j.getStringUUID(), c.atacante, -8);
        }
    }

    /** Alguém da tropa derrubou o rei inimigo. O trono vai para o rei a quem a tropa obedece. */
    static void reiCaiu(ServerPlayer j, Mundo m, Reino caido) {
        Campanha c = m.campanhas.get(j.getStringUUID());
        Reino de = c == null ? null : m.reinos.get(c.atacante);
        if (de == null || !c.defensor.equals(caido.id)) return;
        List<Sobrevivente> t = tropa(j);
        Poder.anunciar(j.server, m.tomarPor(de, caido, new Random(j.getRandom().nextLong())).texto());
        m.campanhas.remove(j.getStringUUID());
        m.merecer(j.getStringUUID(), 45);
        m.mudarRespeito(j.getStringUUID(), de.id, 15);
        m.fama(j.getStringUUID()).mudar(8, 0);
        avisar(j, "Vitória. " + de.rei + " vai saber quem comandou isto.", ChatFormatting.GOLD);
        acalmar(j, caido, t);
    }

    /** A guerra ali acabou: ninguém mais tem por que atirar. */
    static void acalmar(ServerPlayer j, Reino r, List<Sobrevivente> tropa) {
        for (Sobrevivente s : tropa) s.seguindo = false;
        for (Entity e : j.serverLevel().getAllEntities()) if (e instanceof br.aquiaindacresce.guerra.Carro q && q.tropa && j.getUUID().equals(q.senhor)) q.seguindo = false;
        for (Sobrevivente s : j.serverLevel().getEntitiesOfClass(Sobrevivente.class, new AABB(r.x, r.y, r.z, r.x, r.y, r.z).inflate(r.raio + 80), x -> x.getTarget() != null)) {
            s.setLastHurtByMob(null);
            if (!s.inimigo(s.getTarget())) s.setTarget(null);
        }
    }

    /** Quem serve e derrubou um rei com as próprias mãos escolhe o que fazer com o trono. */
    static void escolherTrono(ServerPlayer j, Mundo m, Reino tomado) {
        Reino senhor = m.servindo(j.getStringUUID());
        if (senhor == null || senhor == tomado) return;
        MenuDeBotoes.abrir(j, "O trono está vazio", "O rei caiu pelas suas mãos. " + senhor.rei + " espera que " + tomado.nome + " seja dele.", List.of(
                botao("Entregar a " + senhor.rei, p -> entregar(p, m, tomado), "Muito mérito e respeito"),
                botao("Ficar com o trono", MenuDeBotoes::fechar, "Você reina aqui e continua servindo a " + senhor.nome)));
    }

    static void entregar(ServerPlayer p, Mundo m, Reino tomado) {
        if (m.servindo(p.getStringUUID()) == null || !tomado.dono.equals(p.getStringUUID())) return;
        Poder.anunciar(p.server, m.entregar(p.getStringUUID(), tomado, new Random(p.getRandom().nextLong())).texto());
        MenuDeBotoes.fechar(p);
    }

    /** Vira o dia: ataque sem comandante sai sem ele. */
    static void dia(MinecraftServer sv, Mundo m) {
        for (Map.Entry<String, Campanha> e : new ArrayList<>(m.campanhas.entrySet())) {
            Campanha c = e.getValue();
            Reino de = m.reinos.get(c.atacante), alvo = m.reinos.get(c.defensor);
            if (c.emCampo || c.prazo > m.ultimoDia || de == null || alvo == null) continue;
            m.campanhas.remove(e.getKey());
            if (m.relacao(de.id, alvo.id) != -1 || alvo.deJogador()) continue;
            ServerPlayer j = sv.getPlayerList().getPlayer(UUID.fromString(e.getKey()));
            if (de.novo() && de.deJogador()) {
                if (j != null) avisar(j, "O prazo do ataque a " + alvo.nome + " passou.", ChatFormatting.YELLOW);
                continue;
            }
            List<Mundo.Noticia> n = new ArrayList<>();
            String era = alvo.nome;
            Mundo.Combate k = m.atacar(e.getKey(), de, alvo, new Random(sv.overworld().getRandom().nextLong()), n);
            for (Mundo.Noticia x : n) Poder.anunciar(sv, x.texto());
            if (j != null) avisar(j, "O exército cansou de esperar e atacou sem você. " + resultado(k, era), k.venceu() ? ChatFormatting.GREEN : ChatFormatting.RED);
        }
    }

    public static void pontos(ServerPlayer j, Mundo m, List<EstadoDoMapa.Ponto> l) {
        Campanha c = m.campanhas.get(j.getStringUUID());
        Reino alvo = c == null ? null : m.reinos.get(c.defensor);
        if (alvo != null) l.add(c.armado() ? new EstadoDoMapa.Ponto(0, "Cerco a " + alvo.nome, c.x, c.y, c.z) : new EstadoDoMapa.Ponto(0, "Atacar " + alvo.nome, alvo.x, alvo.y, alvo.z));
    }
}
