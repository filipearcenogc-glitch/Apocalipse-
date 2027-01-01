package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.poder.Caravana;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/** As carroças que andam pelas estradas. Com alguém por perto, são de verdade: dá para acompanhar, comprar, defender e assaltar. */
public final class Caravanas {
    private Caravanas() {}

    private static final int PERTO = 88, LONGE = 130, NA_FEIRA = 25, SEM_DEFESA = 10, ESPERA_POR_VOCE = 40;

    private static final class Companhia {
        double andou;
        int longe, lutas;
    }

    private static final class Viva {
        final Carroca carroca;
        Sobrevivente mercador;
        final List<Sobrevivente> guardas = new ArrayList<>(), inimigos = new ArrayList<>();
        final Map<UUID, Companhia> escolta = new HashMap<>();
        /** Quem já ergueu a mão contra ela. */
        final java.util.Set<UUID> culpados = new java.util.HashSet<>();
        int parada, semDefesa, luta, largada;
        double antes;

        Viva(Carroca c) {
            carroca = c;
        }
    }

    private static final Map<Caravana, Viva> VIVAS = new HashMap<>();

    public static void zerar() {
        VIVAS.clear();
    }

    /** A carroça desta caravana, se ela estiver à vista de alguém. */
    public static Carroca carroca(Caravana c) {
        Viva v = VIVAS.get(c);
        return v == null ? null : v.carroca;
    }

    public static List<Sobrevivente> guardas(Caravana c) {
        Viva v = VIVAS.get(c);
        return v == null ? List.of() : List.copyOf(v.guardas);
    }

    public static List<Sobrevivente> inimigos(Caravana c) {
        Viva v = VIVAS.get(c);
        return v == null ? List.of() : List.copyOf(v.inimigos);
    }

    public static Sobrevivente mercador(Caravana c) {
        Viva v = VIVAS.get(c);
        return v == null ? null : v.mercador;
    }

    // ---------------------------------------------------------------- um segundo

    static void segundo(ServerLevel n, Mundo m) {
        for (Caravana c : new ArrayList<>(m.caravanas)) {
            if (VIVAS.containsKey(c)) continue;
            double[] p = c.rota(m) == null ? null : c.onde(m);
            if (p != null && perto(n, p, PERTO) && surgir(n, m, c, p)) continue;
            m.andar(c, Caravana.PASSO, new Random(n.getRandom().nextLong())).forEach(x -> Poder.anunciar(n.getServer(), x.texto()));
        }
        for (Caravana c : new ArrayList<>(VIVAS.keySet())) viver(n, m, c, VIVAS.get(c));
    }

    private static boolean perto(ServerLevel n, double[] p, double d) {
        for (ServerPlayer j : n.players()) if (!j.isSpectator() && Math.hypot(j.getX() - p[0], j.getZ() - p[1]) < d) return true;
        return false;
    }

    private static boolean surgir(ServerLevel n, Mundo m, Caravana c, double[] p) {
        int x = Mth.floor(p[0]), z = Mth.floor(p[1]);
        if (!n.hasChunk(x >> 4, z >> 4) || !n.isPositionEntityTicking(new BlockPos(x, 64, z))) return false;
        Carroca k = Gentes.CARROCA.get().create(n);
        if (k == null) return false;
        k.viagem = c;
        double[] q = c.em(m, c.feito + 3);
        k.moveTo(p[0], Passos.chao(n, p[0], n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), p[1], 1, 12), p[1], (float) (Mth.atan2(q[1] - p[1], q[0] - p[0]) * Mth.RAD_TO_DEG) - 90, 0);
        k.yBodyRot = k.yHeadRot = k.getYRot();
        if (!n.addFreshEntity(k)) return false;
        Viva v = new Viva(k);
        v.antes = c.feito;
        Reino r = m.reinos.get(c.de);
        v.mercador = Populacao.criarEm(n, k.blockPosition(), Papel.COMERCIANTE, c.de, s -> s.tropa = true);
        if (v.mercador != null) v.mercador.startRiding(k, true);
        for (int i = 0; i < c.guardas; i++) {
            double[] l = lugar(k, i);
            BlockPos b = Populacao.achar(n, Mth.floor(l[0]), k.getBlockY(), Mth.floor(l[1]));
            Sobrevivente s = b == null ? null : Populacao.criarEm(n, b, Papel.SOLDADO, c.de, x0 -> {
                x0.tropa = true;
                x0.treino = r == null ? 2 : r.treino(Math.min(6, r.nivel * 2 - 1));
            });
            if (s == null) continue;
            s.equipar(r != null && !r.deJogador() && i < r.armaduras, r != null && !r.deJogador() && i < r.armas, 1);
            // O que ele veste não sai do arsenal: some com ele quando a estrada fica vazia.
            s.equipado = false;
            v.guardas.add(s);
        }
        VIVAS.put(c, v);
        return true;
    }

    /** O lugar de cada guarda em volta da carroça. */
    private static double[] lugar(Carroca k, int i) {
        var f = net.minecraft.world.phys.Vec3.directionFromRotation(0, k.getYRot());
        double[][] l = {{6, 1.6}, {-5, -1.6}, {1, 3.2}, {1, -3.2}, {7, -1.8}, {-5.5, 1.8}};
        double a = l[i % 6][0], b = l[i % 6][1];
        return new double[] {k.getX() + f.x * a - f.z * b, k.getZ() + f.z * a + f.x * b};
    }

    private static void viver(ServerLevel n, Mundo m, Caravana c, Viva v) {
        Carroca k = v.carroca;
        Reino r = m.reinos.get(c.de);
        if (r == null || !m.caravanas.contains(c) || k.isRemoved() || !k.isAlive()) {
            VIVAS.remove(c);
            recolher(n, v, false);
            return;
        }
        double[] aqui = {k.getX(), k.getZ()};
        if (!perto(n, aqui, LONGE) || !n.isPositionEntityTicking(k.blockPosition())) {
            VIVAS.remove(c);
            recolher(n, v, false);
            // Largada na estrada, alguém acha.
            if (v.largada > 0) falar(n, m.perder(c, "", "Saqueadores"));
            return;
        }
        v.guardas.removeIf(s -> !s.isAlive() || s.isRemoved() || s.papel != Papel.SOLDADO || s.rendido);
        v.inimigos.removeIf(s -> !s.isAlive() || s.isRemoved() || s.rendido || s.papel == Papel.PRISIONEIRO || s.papel == Papel.ALIADO);
        if (v.mercador != null && (!v.mercador.isAlive() || v.mercador.isRemoved() || v.mercador.getVehicle() != k)) v.mercador = null;
        c.guardas = v.guardas.size();
        acompanhar(n, m, c, v);
        if (v.mercador == null && v.inimigos.isEmpty()) {
            if (v.luta > 0) venceu(n, v);
            k.anda = false;
            if (v.guardas.isEmpty() && v.largada == 0) v.largada = 1;
            // Com guarda de pé, um deles sobe e toca a viagem.
            if (!v.guardas.isEmpty() && ++v.parada > 6) {
                v.parada = 0;
                Sobrevivente s = v.guardas.remove(0);
                s.setTarget(null);
                v.mercador = s;
                s.startRiding(k, true);
            }
            return;
        }
        if (c.emboscada >= 0 && c.feito >= c.emboscada - 12) {
            emboscar(n, m, c, v);
            c.emboscada = -1;
        }
        if (!v.inimigos.isEmpty()) {
            lutar(n, m, c, v);
            return;
        }
        if (v.luta > 0) venceu(n, v);
        double longe = c.rota(m).tamanho();
        if (c.feito >= longe && !c.trocou) {
            m.trocar(c);
            v.parada = NA_FEIRA;
            n.playSound(null, k.blockPosition(), SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 1.2F, 0.8F);
            chegou(n, m, c, v, "A carroça parou na feira de " + c.vila + ". Ela volta com " + c.quanto + " de " + c.carga.nome);
        }
        if (c.feito >= 2 * longe) {
            chegou(n, m, c, v, "A caravana chegou em casa");
            Mundo.Noticia x = m.entregar(c);
            if (x != null && r.deJogador()) falar(n, x);
            VIVAS.remove(c);
            recolher(n, v, true);
            return;
        }
        boolean perigo = !n.getEntitiesOfClass(Monster.class, k.getBoundingBox().inflate(11, 5, 11), b -> b.isAlive() && b.getTarget() != null).isEmpty();
        if (v.parada > 0) v.parada--;
        k.anda = v.parada == 0 && !perigo;
        for (int i = 0; i < v.guardas.size(); i++) {
            Sobrevivente s = v.guardas.get(i);
            if (s.getTarget() != null && s.getTarget().isAlive()) continue;
            double[] l = lugar(k, i);
            double d = Math.hypot(s.getX() - l[0], s.getZ() - l[1]);
            if (d > 28) {
                // Ficou preso para trás: alcança fora de vista.
                BlockPos b = Populacao.achar(n, Mth.floor(l[0]), k.getBlockY(), Mth.floor(l[1]));
                if (b != null) s.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            } else if (d > 1.5) s.getNavigation().moveTo(l[0], k.getY(), l[1], 1, d > 7 ? 1.2 : 0.62);
            s.restrictTo(BlockPos.containing(l[0], k.getY(), l[1]), 20);
        }
    }

    private static void falar(ServerLevel n, Mundo.Noticia x) {
        if (x != null) Poder.anunciar(n.getServer(), x.texto());
    }

    private static void recolher(ServerLevel n, Viva v, boolean fumaca) {
        List<Sobrevivente> l = new ArrayList<>(v.guardas);
        l.addAll(v.inimigos);
        if (v.mercador != null) l.add(v.mercador);
        for (Sobrevivente s : l) if (s.isAlive() && !s.isRemoved() && s.senhor == null) {
            if (fumaca) n.sendParticles(ParticleTypes.POOF, s.getX(), s.getY() + 1, s.getZ(), 8, 0.3, 0.6, 0.3, 0.02);
            s.discard();
        }
        if (v.carroca.isRemoved()) return;
        if (fumaca) n.sendParticles(ParticleTypes.POOF, v.carroca.getX(), v.carroca.getY() + 1, v.carroca.getZ(), 30, 1.2, 0.8, 1.2, 0.02);
        v.carroca.discard();
    }

    // ---------------------------------------------------------------- emboscada

    private static void emboscar(ServerLevel n, Mundo m, Caravana c, Viva v) {
        Reino o = m.reinos.get(c.mandante);
        double[] p = c.em(m, c.feito + 22), q = c.em(m, c.feito + 24);
        double dx = q[0] - p[0], dz = q[1] - p[1], d = Math.max(0.1, Math.hypot(dx, dz));
        for (int i = 0; i < c.bando; i++) {
            double lado = (i % 2 == 0 ? 1 : -1) * (7 + i), longe = i / 2 * 3;
            int x = Mth.floor(p[0] - dz / d * lado + dx / d * longe), z = Mth.floor(p[1] + dx / d * lado + dz / d * longe);
            if (!n.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos b = Populacao.achar(n, x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            Sobrevivente s = b == null ? null : Populacao.criarEm(n, b, o == null ? i == 0 && c.bando > 4 ? Papel.COLETOR : Papel.SAQUEADOR : Papel.SOLDADO, o == null ? "" : o.id, x0 -> x0.tropa = true);
            if (s != null) v.inimigos.add(s);
        }
        if (v.inimigos.isEmpty()) return;
        v.luta = v.semDefesa = 0;
        n.playSound(null, v.carroca.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 1.25F);
        for (ServerPlayer j : n.players()) if (j.distanceToSqr(v.carroca) < 70 * 70)
            j.displayClientMessage(Component.literal("Emboscada! " + m.nomeDoBando(c) + " querem a carroça").withStyle(ChatFormatting.RED), true);
    }

    private static void lutar(ServerLevel n, Mundo m, Caravana c, Viva v) {
        Carroca k = v.carroca;
        k.anda = false;
        v.luta++;
        for (Sobrevivente s : v.inimigos) {
            if (s.getTarget() != null && s.getTarget().isAlive()) continue;
            LivingEntity e = v.guardas.stream().min(Comparator.comparingDouble(s::distanceToSqr)).orElse(null);
            if (e != null) s.setTarget(e);
            else if (s.distanceToSqr(k) > 12) s.getNavigation().moveTo(k, 1.15);
            else {
                s.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                n.playSound(null, k.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 1, 0.7F);
            }
        }
        for (Sobrevivente s : v.guardas) if (s.getTarget() == null || !s.getTarget().isAlive()) v.inimigos.stream().min(Comparator.comparingDouble(s::distanceToSqr)).ifPresent(s::setTarget);
        boolean defendida = !v.guardas.isEmpty() || v.escolta.keySet().stream().anyMatch(u -> n.getPlayerByUUID(u) instanceof ServerPlayer j && j.isAlive() && j.distanceToSqr(k) < 40 * 40)
                || n.players().stream().anyMatch(j -> m.reinoDe(j.getStringUUID()) == m.reinos.get(c.de) && m.reinos.get(c.de) != null && j.isAlive() && j.distanceToSqr(k) < 40 * 40);
        boolean nela = v.inimigos.stream().anyMatch(s -> s.distanceToSqr(k) < 30);
        v.semDefesa = defendida || !nela ? 0 : v.semDefesa + 1;
        if (v.luta > 180) {
            // Ninguém cede: quem atacou desiste e some no mato.
            v.inimigos.forEach(Sobrevivente::discard);
            v.inimigos.clear();
        }
        if (v.semDefesa >= SEM_DEFESA) {
            falar(n, m.perder(c, c.mandante, m.nomeDoBando(c)));
            VIVAS.remove(c);
            recolher(n, v, true);
        }
    }

    private static void venceu(ServerLevel n, Viva v) {
        Carroca k = v.carroca;
        v.luta = 0;
        v.parada = 4;
        v.escolta.forEach((u, e) -> {
            if (!(n.getPlayerByUUID(u) instanceof ServerPlayer j) || j.distanceToSqr(k) > 50 * 50) return;
            e.lutas++;
            j.displayClientMessage(Component.literal("A estrada está limpa. A carroça segue").withStyle(ChatFormatting.GREEN), true);
        });
    }

    // ---------------------------------------------------------------- escolta

    private static void acompanhar(ServerLevel n, Mundo m, Caravana c, Viva v) {
        double passo = Math.max(0, c.feito - v.antes);
        v.antes = c.feito;
        v.escolta.entrySet().removeIf(x -> {
            if (!(n.getPlayerByUUID(x.getKey()) instanceof ServerPlayer j)) return true;
            Companhia e = x.getValue();
            if (j.isAlive() && j.distanceToSqr(v.carroca) < 48 * 48) {
                e.longe = 0;
                e.andou += passo;
                return false;
            }
            if (e.longe++ == 0) j.displayClientMessage(Component.literal("Você está se afastando da caravana").withStyle(ChatFormatting.YELLOW), true);
            if (e.longe < ESPERA_POR_VOCE) return false;
            j.sendSystemMessage(Component.literal("A caravana seguiu sem você. Quem larga a escolta não recebe.").withStyle(ChatFormatting.RED));
            return true;
        });
    }

    static int soldo(double andou, int lutas) {
        return (int) Math.min(60, andou / 70) + lutas * 12;
    }

    /** Fim de um trecho: paga quem veio junto. */
    private static void chegou(ServerLevel n, Mundo m, Caravana c, Viva v, String texto) {
        Reino r = m.reinos.get(c.de);
        v.escolta.forEach((u, e) -> {
            if (!(n.getPlayerByUUID(u) instanceof ServerPlayer j)) return;
            String id = j.getStringUUID();
            int paga = Math.min(soldo(e.andou, e.lutas), Math.max(4, r.fichas));
            j.sendSystemMessage(Component.literal(texto + ".").withStyle(ChatFormatting.GRAY));
            if (e.andou < 60 && e.lutas == 0) return;
            r.fichas = Math.max(0, r.fichas - paga);
            Bolso.dar(j, Armas.FICHA.get(), paga);
            m.confiar(id, r.id, 3 + e.lutas * 3);
            m.fama(id).mudar(1 + e.lutas * 2, 0);
            if (m.servindo(id) == r) m.merecer(id, 3 + e.lutas * 3);
            j.sendSystemMessage(Component.literal(r.rei + " pagou a escolta: " + paga + " fichas" + (e.lutas > 0 ? ", e soube da emboscada." : ".")).withStyle(ChatFormatting.GOLD));
            e.andou = 0;
            e.lutas = 0;
        });
    }

    // ---------------------------------------------------------------- conversa

    private static Caravana de(Carroca k) {
        return k == null ? null : k.viagem;
    }

    /** A caravana que este homem conduz ou guarda, ou nulo. */
    static Caravana de(Sobrevivente s) {
        for (Map.Entry<Caravana, Viva> e : VIVAS.entrySet()) if (e.getValue().mercador == s) return e.getKey();
        return null;
    }

    /** Clicou na carroça. */
    static void mexer(ServerPlayer j, Carroca k) {
        Caravana c = de(k);
        Viva v = VIVAS.get(c);
        if (v == null) return;
        if (v.mercador != null) abrir(j, v.mercador, c);
        else if (!v.guardas.isEmpty() || !v.inimigos.isEmpty()) j.displayClientMessage(Component.literal("Ainda tem gente armada em volta da carga").withStyle(ChatFormatting.YELLOW), true);
        else pegar(j, c, v);
    }

    static String carga(Caravana c) {
        return c.quanto + " de " + c.carga.nome;
    }

    static void abrir(ServerPlayer j, Sobrevivente s, Caravana c) {
        Mundo m = Estado.de(j.server);
        Viva v = VIVAS.get(c);
        Reino r = m.reinos.get(c.de);
        if (v == null || r == null) return;
        // Para para conversar: andando, ela levaria a conversa embora.
        v.parada = Math.max(v.parada, 12);
        v.carroca.anda = false;
        String id = j.getStringUUID();
        boolean minha = r.dono.equals(id), casa = m.daCasa(id, r.id), hostil = m.hostil(r.id, id);
        int falta = (int) ((c.trocou ? 2 : 1) * c.rota(m).tamanho() - c.feito);
        List<Botao> b = new ArrayList<>();
        b.add(botao("Caravana de " + r.nome, null, "Leva " + carga(c), c.trocou ? "Voltando para casa" : "Indo para a feira de " + c.vila, "Faltam " + falta + " blocos de estrada", "Guardas: " + v.guardas.size()));
        if (!hostil && !v.escolta.containsKey(j.getUUID())) b.add(botao(minha ? "Vou junto" : "Oferecer escolta", p -> {
            v.escolta.put(p.getUUID(), new Companhia());
            Dialogos.falar(p, s, minha ? "Com o senhor do lado, ninguém chega perto." : "Fechado. Fique perto da carroça e olhe o mato. Pago quando chegar.");
        }, minha ? "A carga só passa se alguém a defender" : "Paga cerca de " + soldo(falta, 0) + " fichas na chegada, mais 12 por emboscada", "Afastar-se demais encerra o trato"));
        if (!minha && !hostil && c.carga != Caravana.Carga.FICHAS) {
            int lote = 16, preco = switch (c.carga) { case COMIDA -> 6; case SUCATA -> 8; default -> 19; };
            Item i = item(c.carga);
            int q = itens(c.carga, lote);
            if (c.quanto >= lote) b.add(MenuDeBotoes.produto(i, q, "Comprar da carga: " + new net.minecraft.world.item.ItemStack(i).getHoverName().getString() + " x" + q, p -> {
                if (c.quanto < lote) Dialogos.falar(p, s, "Acabou o que dava para vender.");
                else if (!Bolso.tirar(p, Armas.FICHA.get(), preco)) Dialogos.falar(p, s, "Sem ficha, a lona não abre.");
                else {
                    c.quanto -= lote;
                    r.fichas += preco;
                    Bolso.dar(p, i, q);
                }
                abrir(p, s, c);
            }, preco + " fichas. Mais barato que no balcão"));
        }
        if (!minha && !hostil) b.add(botao("Ver o que mais tem aí", p -> Dialogos.loja(p, s), "As mercadorias de sempre de " + r.nome));
        if (!casa) b.add(botao("Isto é um assalto", p -> assaltar(p, s, c), "Sem guardas, ou com medo de você, ele entrega tudo", r.nome + " não vai esquecer", "Aumenta a sua crueldade"));
        b.add(botao("Seguir caminho", p -> {
            if (!c.trocou || c.feito > c.rota(m).tamanho() + 1) v.parada = 0;
            MenuDeBotoes.fechar(p);
        }));
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), hostil ? "Por favor. Eu só dirijo a carroça." : minha ? "Tudo na lona, senhor. Nada caiu até aqui." : !v.inimigos.isEmpty() ? "Agora não! Atira neles!" : "Não para no meio da estrada. Parado, a gente é alvo.", b);
    }

    private static void assaltar(ServerPlayer j, Sobrevivente s, Caravana c) {
        Mundo m = Estado.de(j.server);
        Viva v = VIVAS.get(c);
        if (v == null || m.daCasa(j.getStringUUID(), c.de)) return;
        int arma = j.getMainHandItem().isEmpty() ? 0 : 25;
        crime(j, c, v, 60);
        boolean medo = v.guardas.isEmpty() ? arma > 0 : m.pesoDoMedo(j.getStringUUID()) + arma > 45 + v.guardas.size() * 12;
        if (!medo) {
            Dialogos.falar(j, s, v.guardas.isEmpty() ? "Assalto de mão vazia? Sai da estrada." : "Guardas! Ladrão!");
            return;
        }
        for (Sobrevivente g : v.guardas) {
            g.rendido = true;
            g.setTarget(null);
        }
        Dialogos.falar(j, s, "Leva. Leva tudo. Só me deixa vivo.");
        pegar(j, c, v);
    }

    /** Primeira agressão: o reino fica sabendo e os guardas partem para cima. */
    private static void crime(ServerPlayer j, Caravana c, Viva v, int peso) {
        Mundo m = Estado.de(j.server);
        if (v.culpados.add(j.getUUID())) {
            v.escolta.remove(j.getUUID());
            m.mudarRespeito(j.getStringUUID(), c.de, -peso);
        }
        for (Sobrevivente g : v.guardas) {
            g.setLastHurtByMob(j);
            g.setTarget(j);
        }
    }

    /** Quem é da casa não quebra a própria carroça. Nos outros, a pancada vale como declaração de guerra. */
    static boolean podeBater(ServerPlayer j, Carroca k) {
        Caravana c = de(k);
        Viva v = VIVAS.get(c);
        if (v == null) return false;
        if (Estado.de(j.server).daCasa(j.getStringUUID(), c.de)) return false;
        crime(j, c, v, 25);
        return true;
    }

    private static Item item(Caravana.Carga c) {
        return switch (c) { case COMIDA -> Itens.RACAO.get(); case SUCATA -> AquiAindaCresce.RETALHO.get(); case METAL -> Items.IRON_INGOT; case FICHAS -> Armas.FICHA.get(); };
    }

    /** Quantos itens valem tanto de depósito. */
    private static int itens(Caravana.Carga c, int q) {
        return Math.max(1, switch (c) { case COMIDA -> q / 8; case METAL -> q / 4; default -> q; });
    }

    private static void pegar(ServerPlayer j, Caravana c, Viva v) {
        Mundo m = Estado.de(j.server);
        if (!m.caravanas.contains(c)) return;
        Reino r = m.reinos.get(c.de);
        String id = j.getStringUUID();
        if (r != null && m.daCasa(id, r.id)) {
            // A própria carga, sem quem a leve: o dono a manda para casa de volta.
            v.largada = 0;
            v.mercador = Populacao.criarEm(j.serverLevel(), v.carroca.blockPosition(), Papel.COMERCIANTE, c.de, s -> s.tropa = true);
            if (v.mercador != null) v.mercador.startRiding(v.carroca, true);
            j.displayClientMessage(Component.literal("Você pôs outro na carroça. Ela segue viagem").withStyle(ChatFormatting.GREEN), true);
            return;
        }
        m.caravanas.remove(c);
        Bolso.dar(j, item(c.carga), itens(c.carga, c.quanto));
        boolean culpado = v.culpados.contains(j.getUUID());
        m.fama(id).mudar(culpado ? 4 : 1, culpado ? 5 : 0);
        Reino meu = m.servindo(id);
        if (culpado && r != null && meu != null && m.relacao(meu.id, r.id) == -1) m.merecer(id, 8);
        j.sendSystemMessage(Component.literal("Carga tomada: " + carga(c) + ".").withStyle(ChatFormatting.GOLD));
        if (r != null) Poder.anunciar(j.server, culpado ? j.getGameProfile().getName() + " assaltou a caravana de " + r.nome + " na estrada de " + c.vila : "A caravana de " + r.nome + " foi achada vazia na estrada de " + c.vila);
        j.serverLevel().playSound(null, v.carroca.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1, 0.7F);
    }

    /** A carroça veio abaixo: o que ela levava fica no chão. */
    static void quebrou(Carroca k, ServerPlayer quem, boolean colosso) {
        Caravana c = de(k);
        Mundo m = Estado.de(k.getServer());
        if (c == null || !m.caravanas.remove(c)) return;
        int q = itens(c.carga, c.quanto) * 2 / 3;
        while (q > 0) {
            var s = new net.minecraft.world.item.ItemStack(item(c.carga), Math.min(q, 64));
            q -= s.getCount();
            k.spawnAtLocation(s);
        }
        Reino r = m.reinos.get(c.de);
        if (r == null) return;
        if (quem != null) m.fama(quem.getStringUUID()).mudar(3, 4);
        Poder.anunciar(k.getServer(), (quem == null ? colosso ? "O Colosso esmagou a carroça" : "A carroça" : quem.getGameProfile().getName() + " destruiu a carroça") + " de " + r.nome + (quem == null && !colosso ? " foi destruída" : "") + " na estrada de " + c.vila);
    }

    // ---------------------------------------------------------------- mapa

    public static void pontos(ServerPlayer j, Mundo m, List<EstadoDoMapa.Ponto> l) {
        for (Caravana c : m.caravanas) {
            Reino r = m.reinos.get(c.de);
            if (r == null || c.rota(m) == null) continue;
            double[] p = c.onde(m);
            boolean casa = m.daCasa(j.getStringUUID(), r.id);
            if (!casa && Math.hypot(p[0] - j.getX(), p[1] - j.getZ()) > 1100) continue;
            // Anda de 12 em 12 blocos no mapa: não precisa avisar o cliente a cada passo.
            int x = (int) Math.round(p[0] / 12) * 12, z = (int) Math.round(p[1] / 12) * 12;
            l.add(new EstadoDoMapa.Ponto(4, "Caravana de " + r.nome + (casa ? ", com " + carga(c) : "") + (c.trocou ? ", voltando de " : ", indo para ") + c.vila, x, Ilha.altura(x, z), z));
        }
    }

    // ---------------------------------------------------------------- trono

    static void menu(ServerPlayer j, Reino r, Consumer<ServerPlayer> voltar) {
        Mundo m = Estado.de(j.server);
        List<Botao> b = new ArrayList<>();
        List<Caravana> minhas = m.caravanasDe(r.id);
        int cabem = Mundo.maximoDeCaravanas(r);
        b.add(botao("Na estrada: " + minhas.size() + " de " + cabem, null, minhas.isEmpty() ? new String[] {"Nenhuma carroça fora", "Mais carroças nos níveis 2 e 4"}
                : minhas.stream().map(c -> carga(c) + (c.trocou ? ", voltando de " : ", indo para ") + c.vila + " (" + (int) (c.feito * 50 / c.rota(m).tamanho()) + "%)").toArray(String[]::new)));
        b.add(botao("Depósito", null, "Comida: " + r.comida, "Sucata: " + r.sucata, "Metal: " + r.metal, "Fichas: " + r.fichas));
        if (minhas.size() < cabem) for (String v : m.feiras()) {
            double d = m.caminho(r, v);
            if (d >= 0) b.add(botao("Para " + v, p -> levar(p, r, v, voltar), (int) d + " blocos de estrada", "A feira paga " + (int) Math.round((Caravana.agio(d) - 1) * 100) + "% a mais pela carga", "Volta em cerca de " + Math.max(1, (int) Math.round(2 * d / Caravana.PASSO / 60)) + " minutos"));
        }
        b.add(botao("Voltar", voltar::accept));
        MenuDeBotoes.abrir(j, "Caravanas", "Mande o que sobra, busque o que falta. Quanto mais longe, melhor o preço e pior a estrada.", b);
    }

    private static void levar(ServerPlayer j, Reino r, String vila, Consumer<ServerPlayer> voltar) {
        List<Botao> b = new ArrayList<>();
        for (Caravana.Carga c : Caravana.Carga.values()) for (int q : new int[] {Caravana.CABE, Caravana.CABE / 2})
            if (c.tem(r) >= q) b.add(MenuDeBotoes.produto(item(c), 1, "Levar " + q + " de " + c.nome, p -> trazer(p, r, vila, c, q, voltar), "Há " + c.tem(r) + " no depósito"));
        if (b.isEmpty()) b.add(botao("Depósito vazio", null, "Junte pelo menos " + Caravana.CABE / 2 + " de alguma coisa"));
        b.add(botao("Voltar", p -> menu(p, r, voltar)));
        MenuDeBotoes.abrir(j, "O que vai na carroça?", "Destino: " + vila + ".", b);
    }

    private static void trazer(ServerPlayer j, Reino r, String vila, Caravana.Carga leva, int q, Consumer<ServerPlayer> voltar) {
        double d = Estado.de(j.server).caminho(r, vila);
        List<Botao> b = new ArrayList<>();
        for (Caravana.Carga c : Caravana.Carga.values()) if (c != leva)
            b.add(MenuDeBotoes.produto(item(c), 1, "Trazer " + Caravana.rende(leva, q, c, d) + " de " + c.nome, p -> guardar(p, r, vila, leva, q, c, voltar), "Em troca de " + q + " de " + leva.nome));
        b.add(botao("Voltar", p -> levar(p, r, vila, voltar)));
        MenuDeBotoes.abrir(j, "O que ela traz?", "A feira de " + vila + " troca de tudo.", b);
    }

    private static void guardar(ServerPlayer j, Reino r, String vila, Caravana.Carga leva, int q, Caravana.Carga quer, Consumer<ServerPlayer> voltar) {
        List<Botao> b = new ArrayList<>();
        for (int g = 0; g <= Caravana.MAX_GUARDAS; g += 2) {
            int k = g;
            b.add(botao(g == 0 ? "Sem guardas" : g + " guardas", p -> {
                Mundo m = Estado.de(p.server);
                String nao = !r.dono.equals(p.getStringUUID()) ? "Este reino não é mais seu" : m.recusaCaravana(r, vila, leva, q, quer, k);
                if (nao == null) m.enviar(r, vila, leva, q, quer, k, new Random(p.getRandom().nextLong()));
                MenuDeBotoes.respondeu(p, nao != null ? nao + "." : "A carroça saiu para " + vila + ". Ela aparece no seu mapa (M). Vá junto se quiser ter certeza de que volta.");
                menu(p, r, voltar);
            }, g == 0 ? "De graça. Se alguém esperar na estrada, a carga some" : g * Caravana.PRECO_DO_GUARDA + " fichas do cofre"));
        }
        b.add(botao("Voltar", p -> trazer(p, r, vila, leva, q, voltar)));
        MenuDeBotoes.abrir(j, "Quem vai com ela?", "Bandido conta as armas antes de sair do mato.", b);
    }
}
