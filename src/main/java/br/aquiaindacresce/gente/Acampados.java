package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.Dialogos.falar;
import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.corpo.Corpo;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.jogo.Mapas;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.poder.Mundo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Conversas de quem mora fora dos reinos. */
final class Acampados {
    private Acampados() {}

    static void abrir(ServerPlayer j, Sobrevivente s) {
        switch (s.papel) {
            case LIDER -> lider(j, s);
            case MEDICO -> medico(j, s);
            case DESERTOR -> desertor(j, s);
            case REFEM -> refem(j, s);
            case PERDIDO -> Socorro.resgatado(j, s);
            default -> MenuDeBotoes.abrir(j, s, s.nomeCurto(), s.papel == Papel.CACADOR ? "Fala baixo. Eles escutam melhor que javali." : "Mantém a mão longe da arma e a gente se entende.",
                    List.of(botao("O que tem por aqui?", p -> vizinhanca(p, s), "Marca um lugar no mapa"), botao("Ouviu alguma novidade?", p -> falar(p, s, Dialogos.boato(p, s))), botao("Seguir caminho", MenuDeBotoes::fechar)));
        }
    }

    private static void vizinhanca(ServerPlayer j, Sobrevivente s) {
        List<Lugares.Lugar> l = Mapas.revelar(j, 420, 1);
        if (l.isEmpty()) {
            falar(j, s, "Você já conhece isto aqui melhor do que eu.");
            return;
        }
        Lugares.Lugar q = l.get(0);
        falar(j, s, q.nome() + ", " + rumo(j, q) + ". " + (q.tipo().bandido() ? "Fumaça preta. Não chegue perto sem munição." : q.tipo().amigo() ? "Gente que ainda conversa antes de atirar." : "Ainda deve ter o que pegar, se você aguentar o que mora lá."));
    }

    static String rumo(ServerPlayer j, Lugares.Lugar l) {
        double dx = l.x() - j.getX(), dz = l.z() - j.getZ();
        String[] r = {"a leste", "a sudeste", "ao sul", "a sudoeste", "a oeste", "a noroeste", "ao norte", "a nordeste"};
        return Math.round(Math.hypot(dx, dz) / 10) * 10 + " passos " + r[Math.floorMod(Math.round((float) (Math.atan2(dz, dx) / (Math.PI / 4))), 8)];
    }

    private static final String[][] LIDERES = {
        {"Perdemos a casa, o carro e metade da família. O fogo a gente não deixa apagar.", "Se veio roubar, não sobrou nada. Se veio ajudar, senta aí.", "As crianças não dormem mais. Você também não parece dormir."},
        {"Aqui a gente come o que caça e enterra o que perde.", "Essa mata alimenta quem respeita e engole quem grita.", "Vi suas pegadas ontem. Você pisa pesado demais."},
        {"Largamos a farda do Lobo Velho. Ele nunca perdoa. Nem a gente.", "Eu dei ordens que não esqueço. Agora só dou ordem pra café.", "Nome, intenção e quantas balas você tem. Nessa ordem."}};

    private static void lider(ServerPlayer j, Sobrevivente s) {
        Lugares.Lugar l = s.lugar();
        if (l == null) return;
        int grupo = l.tipo() == Lugares.Tipo.CACADORES ? 1 : l.tipo() == Lugares.Tipo.DESERTORES ? 2 : 0;
        Mundo m = s.mundo();
        boolean amigo = m.respeito(j.getStringUUID(), s.reino) >= 25;
        Missoes.Missao minha = Missoes.atual(j);
        List<Botao> b = new ArrayList<>();
        b.add(botao(l.nome(), null, amigo ? "Aqui você é de casa" : "Eles ainda não te conhecem", minha == null ? "Sem trabalho no momento" : "Trabalho: " + Missoes.resumo(m, minha)));
        if (minha != null && minha.rei().isEmpty() && minha.de() == l.id()) {
            if (Missoes.pronta(j, minha)) b.add(botao("Está feito. Quero meu pagamento", p -> falar(p, s, Missoes.receber(p, minha)), "Recebe " + minha.premio() + " fichas"));
            b.add(botao("Não vou conseguir", p -> {
                Missoes.guardar(p, null);
                falar(p, s, "Eu imaginei. Todo mundo desiste.");
            }, "Abandona o trabalho"));
        } else b.add(botao("Precisa de ajuda com alguma coisa?", p -> {
            Missoes.Missao q = Missoes.proposta(p.serverLevel(), l);
            MenuDeBotoes.abrir(p, s, s.nomeCurto(), Missoes.pedido(q), List.of(
                    botao("Pode deixar comigo", x -> {
                        Missoes.aceitar(x, q);
                        falar(x, s, "Então vai, antes que escureça.");
                    }, minha == null ? "Marca no mapa" : "Larga o trabalho atual"),
                    botao("Agora não", x -> falar(x, s, "Ninguém nunca pode."))));
        }, "Eles pagam em fichas"));
        b.add(botao("O que tem por aqui?", p -> vizinhanca(p, s), "Marca um lugar no mapa"));
        long dia = j.serverLevel().getDayTime() / 24000L;
        String descanso = "Descanso" + l.id();
        b.add(botao("Posso me sentar perto do fogo?", p -> {
            if (Fogueiras.dados(p).getLong(descanso) == dia + 1) {
                falar(p, s, "Você já descansou hoje. O fogo é de todos.");
                return;
            }
            Fogueiras.dados(p).putLong(descanso, dia + 1);
            p.heal(amigo ? 20 : 10);
            Corpo.de(p).calor = 100;
            Corpo.de(p).beber(6);
            Corpo.enviar(p);
            falar(p, s, "Senta. Tem chá de casca, que é o que tem.");
        }, "Cura, esquenta e mata a sede. Uma vez por dia"));
        b.add(botao("Seguir caminho", MenuDeBotoes::fechar));
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), LIDERES[grupo][Math.floorMod(l.id() + (int) dia, 3)], b);
    }

    private static void medico(ServerPlayer j, Sobrevivente s) {
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), j.getHealth() < j.getMaxHealth() * 0.5 ? "Meu Deus, senta. Isso está infeccionado." : "Atendo todo mundo. Soldado, ladrão, tanto faz: todos sangram igual.", List.of(
                botao("Costure meus ferimentos", p -> {
                    if (!Bolso.tirar(p, Armas.FICHA.get(), 6)) falar(p, s, "São 6 fichas. Linha e agulha não nascem em árvore.");
                    else {
                        p.setHealth(p.getMaxHealth());
                        p.removeAllEffects();
                        falar(p, s, "Pronto. Tenta não abrir de novo hoje.");
                    }
                }, "6 fichas. Cura tudo"),
                botao("Limpe a radiação", p -> {
                    if (!Bolso.tirar(p, Armas.FICHA.get(), 10)) falar(p, s, "São 10 fichas. O soro é difícil de achar.");
                    else {
                        Corpo.de(p).irradiar(-70);
                        Corpo.enviar(p);
                        falar(p, s, "Vai arder. Arder é bom.");
                    }
                }, "10 fichas. Tira 70 de radiação"),
                botao("Ver os remédios", p -> Dialogos.loja(p, s)),
                botao("Seguir caminho", MenuDeBotoes::fechar)));
    }

    private static void desertor(ServerPlayer j, Sobrevivente s) {
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), "Eu atiro bem, como pouco e não faço pergunta. Mas de graça já servi demais.", List.of(
                botao("Contratar", p -> {
                    if (!Bolso.tirar(p, Armas.FICHA.get(), 45)) {
                        falar(p, s, "Quarenta e cinco. Conta as suas e volta.");
                        return;
                    }
                    s.virarAliado(p);
                    s.treino = Math.max(s.treino, 4);
                    falar(p, s, "Fechado. Quem é o primeiro?");
                }, "45 fichas. Já vem armado e treinado"),
                botao("O que tem por aqui?", p -> vizinhanca(p, s), "Marca um lugar no mapa"),
                botao("Seguir caminho", MenuDeBotoes::fechar)));
    }

    private static void refem(ServerPlayer j, Sobrevivente s) {
        boolean vigiado = !j.serverLevel().getEntitiesOfClass(Sobrevivente.class, s.getBoundingBox().inflate(26), x -> x.papel.bandido() && x.isAlive() && !x.rendido).isEmpty();
        if (vigiado) {
            MenuDeBotoes.abrir(j, s, s.nomeCurto(), "Shhh! Eles vão te ouvir! Se me soltar agora, morremos os dois.", List.of(botao("Eu volto para te buscar", MenuDeBotoes::fechar)));
            return;
        }
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), "Você matou todos? Então abre isso, por favor. Faz nove dias.", List.of(
                botao("Venha comigo", p -> {
                    abrirGaiola(s);
                    s.virarAliado(p);
                    s.lealdade.medo = 40;
                    s.lealdade.ambicao = 5;
                    s.mundo().fama(p.getStringUUID()).mudar(3, -3);
                    falar(p, s, "Me dá uma arma. Tenho contas a acertar.");
                }, "Vira aliado, e dos fiéis"),
                botao("Você está livre. Vá embora", p -> {
                    abrirGaiola(s);
                    s.mundo().fama(p.getStringUUID()).mudar(4, -6);
                    List<Lugares.Lugar> v = Mapas.revelar(p, 700, 5);
                    Bolso.dar(p, Armas.FICHA.get(), 10);
                    s.soltar(Papel.ANDARILHO);
                    falar(p, s, "Escondi isto deles o tempo todo. Pega. E marquei " + v.size() + " lugares no seu mapa.");
                }, "Menos crueldade, fichas e lugares no mapa"),
                botao("Deixar na gaiola", MenuDeBotoes::fechar)));
    }

    private static void abrirGaiola(Sobrevivente s) {
        BlockPos c = s.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-3, -1, -3), c.offset(3, 3, 3))) if (s.level().getBlockState(q).is(Blocks.IRON_BARS)) s.level().destroyBlock(q, false);
    }
}
