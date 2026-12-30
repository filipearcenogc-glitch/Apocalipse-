package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.jogo.Mapas;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Pedidos de ajuda no rádio. Metade é gente de verdade; a outra metade é gente esperando você chegar. */
public final class Socorro {
    private Socorro() {}

    private static final String CHAVE = "Socorro", PROXIMO = "SocorroProximo";
    private static final int ESPERA = 6000, DURA = 14000;

    private static final String[][] VERDADE = {
        {"Alguém? Aqui é a Rosa... eu e meu irmão estamos presos em %s. Tem coisa batendo na porta.", "São uns quatro. A gente não tem mais bala. Meu irmão levou uma mordida no braço... vem armado, por favor."},
        {"Socorro! Meu carro parou em %s e eles me acharam! Eu estou em cima de alguma coisa, não dá pra descer!", "Não vem sozinho sem arma, eles correm. Se não puder vir, fala logo, que eu tento a sorte."},
        {"Tem alguém nessa frequência? Eu era enfermeiro. Estou em %s, com a perna quebrada. Escuto eles andando.", "Cuidado com o lado de trás, foi por lá que eles entraram. E traz água se tiver."},
        {"Aqui é o Dário... se alguém me ouvir... %s. Está cheio deles lá fora. Não aguento outra noite.", "Eu tenho um mapa com uns lugares marcados. É seu se você me tirar daqui."}};
    private static final String[][] MENTIRA = {
        {"Moço... me ajuda... eu tô com frio... %s... vem rápido...", "Não precisa trazer arma, não. Aqui é tranquilo. É só vir."},
        {"Olá, amigo! Aqui em %s tem comida pra todo mundo. A gente só precisa de uma mãozinha.", "Quantos vocês são? Vem sozinho que é mais fácil de esconder."},
        {"Socorro. Criança ferida em %s. Venha logo. Socorro. Criança ferida em...", "(A voz repete a mesma frase, no mesmo tom. No fundo, alguém ri baixo.)"},
        {"Tô ferida em %s, sozinha, sem ninguém. Traz remédio, traz comida, traz o que tiver.", "Como eu achei o rádio? Ah... tava aqui. O que você tem de bom aí com você?"}};

    static CompoundTag dados(ServerPlayer j) {
        CompoundTag d = Fogueiras.dados(j);
        if (!d.contains(CHAVE)) return null;
        CompoundTag t = d.getCompound(CHAVE);
        return t.getInt("Lugar") < Lugares.TODOS.size() ? t : null;
    }

    private static Lugares.Lugar lugar(CompoundTag t) {
        return Lugares.TODOS.get(t.getInt("Lugar"));
    }

    /** Falso quando não há de onde chamar. */
    public static boolean chamar(ServerPlayer j, Boolean falso) {
        List<Lugares.Lugar> l = Lugares.aoRedor(j.getX(), j.getZ(), 330).stream().filter(x -> x.tipo().ruina() && x.tipo() != Lugares.Tipo.BUNKER && Math.hypot(x.x() - j.getX(), x.z() - j.getZ()) > 70).toList();
        if (l.isEmpty()) return false;
        CompoundTag t = new CompoundTag();
        var a = j.getRandom();
        t.putInt("Lugar", l.get(a.nextInt(l.size())).id());
        t.putBoolean("Falso", falso != null ? falso : a.nextInt(100) < 48);
        t.putInt("Fala", a.nextInt(4));
        t.putLong("Ate", j.serverLevel().getGameTime() + DURA);
        Fogueiras.dados(j).put(CHAVE, t);
        return true;
    }

    /** Clique no rádio. */
    public static void abrir(ServerPlayer j) {
        CompoundTag t = dados(j);
        long agora = j.serverLevel().getGameTime();
        List<MenuDeBotoes.Botao> b = new ArrayList<>();
        if (t == null) {
            boolean cedo = agora < Fogueiras.dados(j).getLong(PROXIMO);
            b.add(botao("Procurar um sinal", p -> {
                Fogueiras.dados(p).putLong(PROXIMO, agora + 2400);
                chiar(p, 1);
                if (cedo || p.getRandom().nextInt(4) == 0 || !chamar(p, null)) MenuDeBotoes.abrir(p, "Rádio de mão", "Só chiado. Tente mais tarde, ou de outro lugar.", List.of(botao("Desligar", MenuDeBotoes::fechar)));
                else abrir(p);
            }, "Alguém pode estar pedindo ajuda por perto"));
            b.add(botao("Desligar", MenuDeBotoes::fechar));
            MenuDeBotoes.abrir(j, "Rádio de mão", "Chiado... O botão gira solto entre as frequências.", b);
            return;
        }
        Lugares.Lugar l = lugar(t);
        String[] fala = (t.getBoolean("Falso") ? MENTIRA : VERDADE)[t.getInt("Fala")];
        boolean vai = t.getInt("Fase") > 0;
        if (!vai) b.add(botao("Aguenta firme, estou indo", p -> {
            t.putInt("Fase", 1);
            Mapas.conhecer(p, l);
            p.displayClientMessage(Component.literal("Siga a fumaça vermelha até " + l.nome()).withStyle(ChatFormatting.RED), true);
        }, "Marca " + l.nome() + " no mapa"));
        if (!t.getBoolean("Perguntou")) b.add(botao("Quem é você? O que aconteceu?", p -> {
            t.putBoolean("Perguntou", true);
            chiar(p, 1.2F);
            abrir(p);
        }, "Escute bem a resposta"));
        b.add(botao("Desligar sem responder", p -> {
            Fogueiras.dados(p).remove(CHAVE);
            Fogueiras.dados(p).putLong(PROXIMO, agora + ESPERA);
        }, "Você nunca vai saber"));
        MenuDeBotoes.abrir(j, "Voz no rádio", t.getBoolean("Perguntou") ? fala[1] : String.format(fala[0], l.nome()), b);
    }

    static void chiar(ServerPlayer j, float tom) {
        j.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8F, 0.5F);
        j.playNotifySound(SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, tom + 0.6F);
    }

    static void segundo(ServerPlayer j) {
        ServerLevel n = j.serverLevel();
        CompoundTag d = Fogueiras.dados(j), t = dados(j);
        long agora = n.getGameTime();
        if (t == null) {
            if (!d.contains(PROXIMO)) d.putLong(PROXIMO, agora + 2400);
            if (agora < d.getLong(PROXIMO) || n.getRandom().nextInt(150) != 0 || j.isCreative() || j.getInventory().countItem(Itens.RADIO.get()) == 0 || !chamar(j, null)) return;
            chiar(j, 1);
            j.sendSystemMessage(Component.literal("Seu rádio chiou: ").withStyle(ChatFormatting.RED).append(Component.literal("alguém está pedindo ajuda. Use o rádio para ouvir.").withStyle(ChatFormatting.GRAY)));
            return;
        }
        if (agora > t.getLong("Ate")) {
            if (t.getInt("Fase") == 1) j.sendSystemMessage(Component.literal("O rádio ficou mudo. Você demorou demais.").withStyle(ChatFormatting.DARK_GRAY));
            encerrar(j);
            return;
        }
        Lugares.Lugar l = lugar(t);
        double longe = Math.hypot(j.getX() - l.x(), j.getZ() - l.z());
        if (t.getInt("Fase") != 1 || longe > (t.getBoolean("Falso") ? 46 : 60)) return;
        if (chegou(n, j, l, t.getBoolean("Falso"))) encerrar(j);
    }

    private static void encerrar(ServerPlayer j) {
        Fogueiras.dados(j).remove(CHAVE);
        Fogueiras.dados(j).putLong(PROXIMO, j.serverLevel().getGameTime() + ESPERA);
    }

    static boolean chegou(ServerLevel n, ServerPlayer j, Lugares.Lugar l, boolean falso) {
        Lugares.Vaga v = Lugares.vagas(l).get(0);
        BlockPos b = Populacao.achar(n, v.x(), l.y() + 1, v.z());
        if (b == null) b = Populacao.achar(n, v.x(), Ilha.altura(v.x(), v.z()) + 1, v.z());
        if (b == null) return false;
        if (falso) {
            n.setBlock(b, Blocos.RADIO.get().defaultBlockState(), 3);
            for (int i = 0; i < 4; i++) {
                double a = i * 1.57 + 0.6;
                BlockPos q = Populacao.achar(n, b.getX() + (int) (Math.cos(a) * 12), b.getY(), b.getZ() + (int) (Math.sin(a) * 12));
                if (q != null) Populacao.criarEm(n, q, Papel.COLETOR, "").restrictTo(b, 14);
            }
            return true;
        }
        Sobrevivente s = Populacao.criarEm(n, b, Papel.PERDIDO, "");
        if (s == null) return false;
        s.restrictTo(b, 3);
        s.setGlowingTag(true);
        for (int i = 0; i < 5; i++) {
            double a = i * 1.257 + 0.3;
            BlockPos q = Populacao.achar(n, b.getX() + (int) (Math.cos(a) * 11), b.getY(), b.getZ() + (int) (Math.sin(a) * 11));
            Infectado z = q == null ? null : Gentes.INFECTADO.get().create(n);
            if (z == null) continue;
            z.moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, 0, 0);
            z.preparar(i == 0 ? 1 : 0);
            z.setPersistenceRequired();
            n.addFreshEntity(z);
            z.setTarget(i % 2 == 0 ? j : s);
        }
        s.setHealth(s.getMaxHealth());
        return true;
    }

    /** O resgatado fala. */
    static void resgatado(ServerPlayer j, Sobrevivente s) {
        Mundo m = Estado.de(j.server);
        boolean cercado = !j.serverLevel().getEntitiesOfClass(Infectado.class, s.getBoundingBox().inflate(14)).isEmpty();
        if (cercado) {
            MenuDeBotoes.abrir(j, s, s.nomeCurto(), "Você veio mesmo! Cuidado, ainda tem deles aqui!", List.of(botao("Fique abaixado", MenuDeBotoes::fechar)));
            return;
        }
        Runnable fama = () -> {
            m.fama(j.getStringUUID()).mudar(3, -4);
            s.setGlowingTag(false);
        };
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), "Acabou? Acabou mesmo? Eu já tinha me despedido de todo mundo. O que você quer de mim?", List.of(
                botao("Venha comigo", p -> {
                    fama.run();
                    s.virarAliado(p);
                    s.lealdade.medo = 40;
                    s.lealdade.ambicao = 5;
                    Dialogos.falar(p, s, "Você me tirou de lá. Eu vou aonde você for.");
                }, "Vira aliado, e dos fiéis"),
                botao("Me conte o que você sabe", p -> {
                    fama.run();
                    List<Lugares.Lugar> v = Mapas.revelar(p, 800, 6);
                    Dialogos.falar(p, s, "Andei por aí antes de ficar presa. Marquei " + v.size() + " lugares no seu mapa. Se cuida.");
                    s.soltar(Papel.ANDARILHO);
                }, "Marca vários lugares no mapa"),
                botao("Passe tudo o que tem", p -> {
                    m.fama(p.getStringUUID()).mudar(2, 8);
                    s.setGlowingTag(false);
                    br.aquiaindacresce.armas.Bolso.dar(p, br.aquiaindacresce.armas.Armas.FICHA.get(), 14 + p.getRandom().nextInt(12));
                    Dialogos.falar(p, s, "Então foi pra isso que você veio...");
                    s.soltar(Papel.ANDARILHO);
                }, "Fichas agora, fama de cruel depois")));
    }

    public static void pontos(ServerPlayer j, List<EstadoDoMapa.Ponto> l) {
        CompoundTag t = dados(j);
        if (t == null || t.getInt("Fase") != 1) return;
        Lugares.Lugar q = lugar(t);
        l.add(new EstadoDoMapa.Ponto(1, "Pedido de socorro em " + q.nome(), q.x(), q.y(), q.z()));
    }

    /** A torre de rádio ouve longe: marca tudo em volta e quase sempre acha um pedido. */
    public static void torre(ServerPlayer j, Lugares.Lugar l) {
        MenuDeBotoes.abrir(j, l.nome(), "Os painéis ainda acendem. Lá em cima, a antena geme com o vento.", List.of(
                botao("Escutar a região", p -> {
                    int v = Mapas.revelar(p, 700, 20).size();
                    chiar(p, 1);
                    MenuDeBotoes.abrir(p, l.nome(), v == 0 ? "Nada de novo. Você já conhece tudo daqui." : "Vozes, ruído, coordenadas. " + v + " lugares novos no seu mapa.", List.of(botao("Certo", MenuDeBotoes::fechar)));
                }, "Marca no mapa os lugares em volta"),
                botao("Procurar pedidos de ajuda", p -> {
                    long agora = p.serverLevel().getGameTime();
                    if (dados(p) == null && (agora < Fogueiras.dados(p).getLong("TorreDepois") || !chamar(p, null))) MenuDeBotoes.abrir(p, l.nome(), "Só chiado. Volte amanhã.", List.of(botao("Certo", MenuDeBotoes::fechar)));
                    else {
                        Fogueiras.dados(p).putLong("TorreDepois", agora + 12000);
                        abrir(p);
                    }
                }),
                botao("Sair", MenuDeBotoes::fechar)));
    }
}
