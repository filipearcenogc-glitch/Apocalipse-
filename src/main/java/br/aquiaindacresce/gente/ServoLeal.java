package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** O servo leal do reino: recebe quem chega e guarda o que a pessoa trouxe, em ordem, na casa dela. */
public final class ServoLeal {
    private ServoLeal() {}

    /** Reino em que cada um já foi recebido desta vez. */
    private static final Map<UUID, String> RECEBIDOS = new HashMap<>();

    static boolean confia(Mundo m, ServerPlayer j, Reino r) {
        return m.servoAtende(j.getStringUUID(), r);
    }

    private static String chave(ServerPlayer j, Reino r) {
        return j.getStringUUID() + "|" + r.id;
    }

    static BlockPos casa(Mundo m, ServerPlayer j, Reino r) {
        int[] p = m.moradias.get(chave(j, r));
        return p == null ? null : new BlockPos(p[0], p[1], p[2]);
    }

    // ---------------------------------------------------------------- chegada

    static void segundo(ServerPlayer j, Mundo m) {
        Reino r = m.em(j.getX(), j.getZ());
        if (r == null || j.isSpectator()) {
            // Só conta como nova visita depois de sair de verdade.
            Reino antes = m.reinos.get(RECEBIDOS.getOrDefault(j.getUUID(), ""));
            if (antes == null || Math.hypot(j.getX() - antes.x, j.getZ() - antes.z) > antes.raio + 25) RECEBIDOS.remove(j.getUUID());
            return;
        }
        if (r.id.equals(RECEBIDOS.get(j.getUUID())) || !confia(m, j, r)) return;
        Sobrevivente s = achar(j, r);
        if (s == null || s.seguindo) return;
        RECEBIDOS.put(j.getUUID(), r.id);
        s.receber(j);
        boolean rei = r.dono.equals(j.getStringUUID());
        Dialogos.falar(j, s, (rei ? "Majestade, bem-vindo de volta." : "Quem tem a confiança de " + r.rei + " tem a minha.")
                + (casa(m, j, r) == null ? " Escolha uma casa aqui e eu guardo tudo que você trouxer." : " Quer que eu guarde o que você trouxe?"));
    }

    public static void esquecer(ServerPlayer j) {
        RECEBIDOS.remove(j.getUUID());
    }

    private static Sobrevivente achar(ServerPlayer j, Reino r) {
        List<Sobrevivente> l = gente(j.serverLevel(), r).stream().filter(s -> s.papel == Papel.SERVO_LEAL).toList();
        return l.isEmpty() ? null : l.get(0);
    }

    private static List<Sobrevivente> gente(ServerLevel n, Reino r) {
        return n.getEntitiesOfClass(Sobrevivente.class, new net.minecraft.world.phys.AABB(r.x, r.y, r.z, r.x, r.y, r.z).inflate(r.raio + 30), s -> s.isAlive() && s.reino.equals(r.id) && s.atende());
    }

    // ---------------------------------------------------------------- mercado

    /** Faz os mercadores brilharem e diz onde estão. */
    static String mercado(ServerPlayer j, Reino r) {
        List<Sobrevivente> l = gente(j.serverLevel(), r).stream().filter(s -> s.papel != Papel.SERVO_LEAL).sorted(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(j))).toList();
        if (l.isEmpty()) return r.novo() && r.deJogador() && r.nivel < 2 ? "Mercador nenhum para num acampamento. Suba o reino para Vila." : "Hoje não tem nenhum. Eles costumam voltar logo.";
        List<String> t = new ArrayList<>();
        for (Sobrevivente s : l) {
            s.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 30, 0, false, false));
            t.add(s.papel.nome.toLowerCase() + " a " + (int) s.distanceTo(j) + " passos " + rumo(s.getX() - j.getX(), s.getZ() - j.getZ()));
        }
        return "Tem " + String.join(", ", t) + ". Siga o brilho.";
    }

    static String rumo(double dx, double dz) {
        String[] r = {"a leste", "a sudeste", "ao sul", "a sudoeste", "a oeste", "a noroeste", "ao norte", "a nordeste"};
        return r[Math.floorMod(Math.round((float) (Math.atan2(dz, dx) / (Math.PI / 4))), 8)];
    }

    /** Mercadores do reino em que a pessoa está e as casas que ela tem. */
    public static void pontos(ServerPlayer j, Mundo m, List<EstadoDoMapa.Ponto> l) {
        for (Reino r : m.reinos.values()) {
            BlockPos c = casa(m, j, r);
            if (c != null) l.add(new EstadoDoMapa.Ponto(2, "Sua casa em " + r.nome, c.getX(), c.getY(), c.getZ()));
        }
        Reino r = m.em(j.getX(), j.getZ());
        if (r == null) return;
        for (Sobrevivente s : gente(j.serverLevel(), r)) {
            BlockPos b = s.hasRestriction() ? s.getRestrictCenter() : s.blockPosition();
            l.add(new EstadoDoMapa.Ponto(2, s.papel.nome + " de " + r.nome, b.getX(), b.getY(), b.getZ()));
        }
    }

    // ---------------------------------------------------------------- conversa

    static void abrir(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        Reino r = m.reinos.get(s.reino);
        if (r == null) return;
        if (!confia(m, j, r)) {
            MenuDeBotoes.abrir(j, s, s.nomeCurto(), "Eu sirvo a " + r.rei + " e a quem " + r.rei + " confia. Você ainda não.", List.of(
                    botao("Sua confiança: " + m.respeito(j.getStringUUID(), r.id) + " de " + Mundo.DE_CONFIANCA, null, "Faça missões e sirva ao rei para subir"),
                    botao("Onde ficam os mercadores?", p -> Dialogos.falar(p, s, mercado(p, r)), "Eles brilham por um tempo e aparecem no mapa"),
                    botao("Seguir caminho", MenuDeBotoes::fechar)));
            return;
        }
        BlockPos casa = casa(m, j, r);
        boolean comigo = s.seguindo && j.getUUID().equals(s.senhor);
        List<Botao> b = new ArrayList<>();
        List<String> dados = new ArrayList<>();
        dados.add(casa == null ? "Você ainda não tem casa aqui" : "Sua casa: " + casa.getX() + ", " + casa.getZ());
        if (casa != null) for (var e : Caixas.resumo(j, casa).entrySet()) dados.add(e.getKey().nome + ": " + e.getValue());
        b.add(botao("Servo de " + r.nome, null, dados.toArray(String[]::new)));
        if (comigo) b.add(botao("Minha casa é aqui", p -> {
            if (!r.contem(p.getBlockX(), p.getBlockZ())) {
                Dialogos.falar(p, s, "Isto já é fora do reino. Não consigo vigiar.");
                return;
            }
            int caixas = Caixas.montar(p, p.blockPosition());
            if (caixas == 0) {
                Dialogos.falar(p, s, "Aqui não cabe um baú. Escolha um canto com chão livre.");
                return;
            }
            m.moradias.put(chave(p, r), new int[] {p.getBlockX(), p.getBlockY(), p.getBlockZ()});
            s.voltarAoPosto();
            Dialogos.falar(p, s, "Deixei " + caixas + " baús. O nome de cada um aparece ao abrir, e só você abre. Me chame sempre que chegar.");
        }, "Fique de pé dentro da casa que você escolheu", "Ele põe um baú para cada tipo de coisa"));
        else if (casa != null) {
            b.add(botao("Guarde o que eu trouxe", p -> guardar(p, s, m, r), "Leva tudo da mochila e separa por tipo", "A barra de baixo e a roupa ficam com você"));
            b.add(botao("Traga uma coisa para mim", p -> trazer(p, s, m, r), "Ele esvazia um dos seus baús na sua mochila"));
        }
        if (!comigo) b.add(botao(casa == null ? "Escolher a minha casa" : "Mudar de casa", p -> {
            if (s.seguindo) {
                Dialogos.falar(p, s, "Estou ajudando outra pessoa. Já volto.");
                return;
            }
            s.escoltar(p);
            Dialogos.falar(p, s, "Vá na frente. Entre na casa que você quer e fale comigo lá dentro.");
        }, casa == null ? "Ele segue você até a casa" : "Os baús de antes continuam onde estão"));
        else b.add(botao("Deixa para depois", p -> {
            s.voltarAoPosto();
            Dialogos.falar(p, s, "Estarei perto do trono.");
        }));
        b.add(botao("Onde ficam os mercadores?", p -> Dialogos.falar(p, s, mercado(p, r)), "Eles brilham por um tempo e aparecem no mapa"));
        b.add(botao("Seguir caminho", MenuDeBotoes::fechar));
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), comigo ? "É aqui que você vai morar?" : casa == null ? "Uma casa sua e baús com ordem. É só escolher onde." : "O que é seu está seguro. O que posso fazer?", b);
    }

    private static void guardar(ServerPlayer p, Sobrevivente s, Mundo m, Reino r) {
        BlockPos casa = casa(m, p, r);
        if (casa == null) return;
        Caixas.Resultado q = Caixas.guardar(p, casa);
        if (q.guardados() > 0) p.playNotifySound(SoundEvents.CHEST_CLOSE, SoundSource.NEUTRAL, 0.7F, 0.9F);
        Dialogos.falar(p, s, q.caixas() == 0 ? "Não achei nenhum baú seu, nem lugar para outro. Escolha a casa de novo."
                : q.guardados() == 0 && q.sobrou() == 0 ? "Você não trouxe nada na mochila."
                : q.sobrou() > 0 ? "Guardei " + q.guardados() + " coisas. " + q.sobrou() + " não couberam: a casa está cheia."
                : "Guardei " + q.guardados() + " coisas, cada uma no seu baú.");
        s.getNavigation().moveTo(casa.getX() + 0.5, casa.getY(), casa.getZ() + 0.5, 1.1);
    }

    private static void trazer(ServerPlayer j, Sobrevivente s, Mundo m, Reino r) {
        BlockPos casa = casa(m, j, r);
        if (casa == null) return;
        List<Botao> b = new ArrayList<>();
        for (var e : Caixas.resumo(j, casa).entrySet()) if (e.getValue() > 0) b.add(botao(e.getKey().nome, p -> {
            int q = Caixas.buscar(p, casa, e.getKey());
            Dialogos.falar(p, s, q == 0 ? "Sua mochila está cheia." : "Aqui está: " + q + " coisas.");
            trazer(p, s, m, r);
        }, e.getValue() + " guardados. Traz o que couber na mochila"));
        b.add(botao("Voltar", p -> abrir(p, s)));
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), b.size() == 1 ? "Os baús estão vazios." : "O que você quer de lá?", b);
    }
}
