package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.poder.Fama;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** O que cada pessoa tem a dizer. Aqui se responde a força e medo, não a pena. */
public final class Dialogos {
    private Dialogos() {}

    static void falar(ServerPlayer j, Sobrevivente s, String texto) {
        j.sendSystemMessage(Component.literal(s.nomeCurto() + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(texto).withStyle(ChatFormatting.WHITE)));
    }

    /** Armado mete mais medo. */
    private static int arma(ServerPlayer j) {
        return j.getMainHandItem().getItem() instanceof Arma a ? 10 + a.f.pente() / 3 : 0;
    }

    public static void abrir(ServerPlayer j, Sobrevivente s) {
        switch (s.papel) {
            case REI -> rei(j, s);
            case COMERCIANTE -> loja(j, s);
            case COBRADOR -> cobrador(j, s);
            case ANDARILHO -> andarilho(j, s);
            case ALIADO -> {
                if (j.getUUID().equals(s.senhor)) aliado(j, s);
                else falar(j, s, "Não falo com quem não me dá ordens.");
            }
            case PRISIONEIRO -> {
                if (j.getUUID().equals(s.senhor)) prisioneiro(j, s);
                else falar(j, s, "Me tira daqui...");
            }
            case SOLDADO -> soldado(j, s);
            default -> { }
        }
    }

    private static void soldado(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        Reino r = m.reinos.get(s.reino);
        if (r == null) return;
        if (r.dono.equals(j.getStringUUID())) falar(j, s, r.tensao > 50 ? "Às ordens... chefe." : "Às ordens.");
        else if (m.fama(j.getStringUUID()).forca >= 50) falar(j, s, "Já ouvi falar de você. Pode passar.");
        else falar(j, s, "Anda na linha. Aqui quem manda é " + r.rei + ".");
    }

    private static void rei(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        Reino r = m.reinos.get(s.reino);
        if (r == null) return;
        String id = j.getStringUUID(), eu = Mundo.chave(id);
        Fama f = m.fama(id);
        boolean aliado = m.relacao(r.id, eu) == 1, serve = r.id.equals(m.servos.get(id));
        List<Botao> b = new ArrayList<>();
        b.add(botao(Items.PAPER, 1, r.nome, null, "Rei: " + r.rei, "Regime: " + r.ideologia.nome, "Soldados: " + r.forca, "Respeito por você: " + m.respeito(id, r.id), "Sua fama: " + f.titulo()));
        b.add(botao(Armas.FICHA.get(), 10, "Oferecer tributo", p -> {
            if (!Bolso.tirar(p, Armas.FICHA.get(), 10)) falar(p, s, "Dez fichas. Conta de novo.");
            else {
                m.mudarRespeito(id, r.id, 12);
                r.fichas += 10;
                falar(p, s, "Aceito. Isso compra tempo, não amizade.");
            }
        }, "Custa 10 fichas", "Aumenta o respeito"));
        b.add(botao(Items.IRON_SWORD, 1, "Intimidar", p -> {
            if (m.seIntimida(r.id, id, arma(p))) {
                int leva = Math.min(r.fichas, 15);
                r.fichas -= leva;
                Bolso.dar(p, Armas.FICHA.get(), leva);
                m.mudarRespeito(id, r.id, 20);
                f.mudar(3, 2);
                falar(p, s, "Calma. Leva isso e vai embora.");
            } else {
                m.mudarRespeito(id, r.id, -60);
                falar(p, s, "Você? Me ameaçando na minha casa? Matem.");
            }
        }, "Funciona se ele tiver medo de você", "Se falhar, todos atacam"));
        if (!aliado) b.add(botao(Items.WHITE_BANNER, 1, "Propor aliança", p -> {
            String nao = m.recusaAlianca(r.id, id);
            if (nao != null) falar(p, s, nao);
            else {
                m.aliar(r.id, eu);
                Reino meu = m.reinoDe(id);
                if (meu != null) m.aliar(r.id, meu.id);
                Poder.anunciar(p.server, p.getGameProfile().getName() + " e " + r.nome + " firmaram aliança");
            }
        }, "Exige força ou respeito", "Quem trai nunca mais se alia"));
        if (!serve && !aliado && m.reinoDe(id) == null) b.add(botao(Items.LEATHER_HELMET, 1, "Jurar servir", p -> {
            if (m.seTrairam(r.id, eu)) {
                falar(p, s, "Traidor não serve ninguém.");
                return;
            }
            m.servos.put(id, r.id);
            m.mudarRespeito(id, r.id, 15);
            falar(p, s, "Então de joelhos. Você recebe 3 fichas por dia e chega perto quando eu chamar.");
        }, "Você entra e sai livre, e recebe por dia", "Um servo sempre está perto do trono..."));
        b.add(botao(Items.TNT, 1, aliado || serve ? "Trair" : "Declarar guerra", p -> {
            if (aliado || serve) {
                m.trair(r.id, eu);
                m.servos.remove(id);
                f.mudar(4, 8);
            } else {
                m.guerrear(r.id, eu);
                f.mudar(4, 0);
            }
            Reino meu = m.reinoDe(id);
            if (meu != null) m.trair(r.id, meu.id);
            Poder.anunciar(p.server, p.getGameProfile().getName() + (aliado || serve ? " traiu " : " declarou guerra a ") + r.nome);
        }, aliado || serve ? "Não tem volta" : "Todos daqui vão atirar em você"));
        MenuDeBotoes.abrir(j, r.rei, b);
    }

    private record Oferta(Item item, int quantos, int preco) {}

    private static void loja(ServerPlayer j, Sobrevivente s) {
        Reino r = s.mundo().reinos.get(s.reino);
        String z = s.reino;
        List<Oferta> v = new ArrayList<>(List.of(new Oferta(Itens.AGUA_LIMPA.get(), 2, 3), new Oferta(Itens.RACAO.get(), 2, 4), new Oferta(Itens.BANDAGEM.get(), 2, 5), new Oferta(Armas.LEVE.get(), 6, 9)));
        switch (z) {
            case "A" -> v.addAll(List.of(new Oferta(Diversos.GALINHA.get(), 1, 30), new Oferta(Diversos.PORCO.get(), 1, 55), new Oferta(Diversos.OVELHA.get(), 1, 60), new Oferta(Diversos.VACA.get(), 1, 80), new Oferta(Armas.PISTOLA.get(), 1, 60)));
            case "B" -> v.addAll(List.of(new Oferta(Diversos.GALINHA.get(), 1, 35), new Oferta(Armas.PESADA.get(), 4, 14), new Oferta(Armas.PRECISAO.get(), 1, 150), new Oferta(Itens.IODO.get(), 2, 12)));
            case "C" -> v.addAll(List.of(new Oferta(Armas.CARTUCHO.get(), 5, 14), new Oferta(Armas.ESPINGARDA.get(), 1, 95), new Oferta(Armas.PECA.get(), 1, 22), new Oferta(Itens.CASACO.get(), 1, 35)));
            case "D" -> v.addAll(List.of(new Oferta(Armas.PESADA.get(), 6, 18), new Oferta(Armas.METRALHADORA.get(), 1, 120), new Oferta(Armas.FUZIL.get(), 1, 170), new Oferta(Diversos.ALGEMA.get(), 1, 12)));
            default -> v.addAll(List.of(new Oferta(Itens.MASCARA.get(), 1, 40), new Oferta(Itens.IODO.get(), 3, 14), new Oferta(Armas.FACAO.get(), 1, 45), new Oferta(Diversos.ALGEMA.get(), 1, 10)));
        }
        List<Botao> b = new ArrayList<>();
        for (Oferta o : v) b.add(botao(o.item, o.quantos, new net.minecraft.world.item.ItemStack(o.item).getHoverName().getString() + " x" + o.quantos, p -> {
            if (!Bolso.tirar(p, Armas.FICHA.get(), o.preco)) falar(p, s, "Sem ficha, sem conversa.");
            else {
                Bolso.dar(p, o.item, o.quantos);
                if (r != null) r.fichas += o.preco;
            }
            loja(p, s);
        }, "Preço: " + o.preco + " fichas", "Você tem " + Bolso.contar(j, Armas.FICHA.get())));
        for (Oferta o : List.of(new Oferta(AquiAindaCresce.RETALHO.get(), 8, 2), new Oferta(Items.IRON_INGOT, 1, 2), new Oferta(Items.GOLD_INGOT, 1, 6), new Oferta(Items.DIAMOND, 1, 25)))
            b.add(botao(o.item, o.quantos, "Vender " + o.quantos, p -> {
                if (Bolso.tirar(p, o.item, o.quantos)) Bolso.dar(p, Armas.FICHA.get(), o.preco);
                else falar(p, s, "Você não tem isso.");
                loja(p, s);
            }, "Ganha " + o.preco + " fichas", "Você tem " + Bolso.contar(j, o.item)));
        MenuDeBotoes.abrir(j, "Comércio de " + (r == null ? s.nomeCurto() : r.nome), b);
    }

    private static void cobrador(ServerPlayer j, Sobrevivente s) {
        MenuDeBotoes.abrir(j, "Pedágio", List.of(
                botao(Armas.FICHA.get(), Pedagio.PRECO, "Pagar " + Pedagio.PRECO + " fichas", p -> falar(p, s, Pedagio.pagar(p) ? "Passa. Vale até amanhã." : "Isso não paga nem o asfalto."), "Vale por um dia, nas duas pontes"),
                botao(Items.IRON_SWORD, 1, "Intimidar", p -> {
                    Mundo m = s.mundo();
                    if (m.seIntimida(s.reino, p.getStringUUID(), arma(p) + 15)) {
                        Pedagio.liberar(p);
                        falar(p, s, "Tá, tá... passa logo.");
                    } else {
                        m.mudarRespeito(p.getStringUUID(), s.reino, -30);
                        falar(p, s, "Resposta errada.");
                    }
                }, "De graça, se ele tiver medo")));
    }

    private static void andarilho(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        String id = j.getStringUUID();
        MenuDeBotoes.abrir(j, s.nomeCurto(), List.of(
                botao(Itens.RACAO.get(), 3, "Recrutar com comida", p -> {
                    if (!Bolso.tirar(p, Itens.RACAO.get(), 3)) {
                        falar(p, s, "Três rações. Promessa não enche barriga.");
                        return;
                    }
                    s.virarAliado(p);
                    falar(p, s, "Enquanto tiver comida, estou com você.");
                }, "Custa 3 rações", "Alguém que obedece pela barriga"),
                botao(Items.IRON_SWORD, 1, "Recrutar pela força", p -> {
                    if (m.pesoDoMedo(id) + arma(p) < 30) {
                        falar(p, s, "Você não me assusta.");
                        return;
                    }
                    s.virarAliado(p);
                    s.lealdade.medo = Math.min(100, s.lealdade.medo + 30);
                    s.lealdade.ambicao = Math.min(100, s.lealdade.ambicao + 12);
                    m.fama(id).mudar(1, 2);
                    falar(p, s, "Não precisa atirar. Eu vou.");
                }, "Precisa de fama ou de uma arma na mão", "Mais medo, e mais motivo para trair"),
                botao(Items.PAPER, 1, "Perguntar novidades", p -> falar(p, s, boato(p, s)), "Todo mundo ouve alguma coisa")));
    }

    private static String boato(ServerPlayer p, Sobrevivente s) {
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (!Fogueiras.conhece(p, f) && s.getRandom().nextInt(3) == 0)
            return "Tem uma fogueira que nunca apaga em " + f.nome() + ", " + f.zona().nome + ". Perto de " + f.x() + ", " + f.z() + ".";
        List<Reino> l = new ArrayList<>(s.mundo().reinos.values());
        Reino r = l.get(s.getRandom().nextInt(l.size()));
        return r.nome + " tem uns " + r.forca + " soldados" + (r.tensao > 45 ? ", e metade quer a cabeça de " + r.rei + "." : r.comida < 30 ? " passando fome." : ".");
    }

    private static void aliado(ServerPlayer j, Sobrevivente s) {
        MenuDeBotoes.abrir(j, s.nomeCurto(), List.of(
                botao(Items.LEAD, 1, "Me siga", p -> {
                    s.seguindo = true;
                    s.clearRestriction();
                    falar(p, s, "Atrás de você.");
                }),
                botao(Items.BRICKS, 1, s.construtor ? "Ver as obras" : "Construir", p -> {
                    Reino r = s.mundo().reinoDe(p.getStringUUID());
                    if (r == null) {
                        falar(p, s, "Construir o quê? Você nem tem um trono. Funda um reino primeiro.");
                        return;
                    }
                    s.construtor = true;
                    s.seguindo = false;
                    s.clearRestriction();
                    falar(p, s, "Traz o material que eu levanto.");
                    br.aquiaindacresce.obras.MenuDeObras.abrir(p, r);
                }, "Muralha, torre, casa, horta, prisão e treino", "Ele trabalha enquanto houver material", "Experiência: " + s.oficio + "/10"),
                botao(Items.SHIELD, 1, "Guarde este lugar", p -> {
                    s.construtor = false;
                    s.seguindo = false;
                    s.restrictTo(s.blockPosition(), 6);
                    falar(p, s, "Ninguém passa.");
                }, "Fica a até 6 blocos daqui"),
                botao(Items.COMPASS, 1, "Patrulhe a área", p -> {
                    s.construtor = s.seguindo = false;
                    s.restrictTo(s.blockPosition(), 28);
                    falar(p, s, "Vou dar uma volta.");
                }, "Circula por 28 blocos"),
                botao(Itens.RACAO.get(), 1, "Dar comida", p -> {
                    if (!Bolso.tirar(p, Itens.RACAO.get(), 1)) return;
                    s.lealdade.fome = Math.max(0, s.lealdade.fome - 50);
                    s.heal(8);
                    falar(p, s, "Já era hora.");
                }, "Custa 1 ração"),
                botao(Items.IRON_SWORD, 1, "Pôr na linha", p -> {
                    s.lealdade.medo = Math.min(100, s.lealdade.medo + 20);
                    s.lealdade.ambicao = Math.min(100, s.lealdade.ambicao + 6);
                    s.hurt(s.damageSources().generic(), 2);
                    s.mundo().fama(p.getStringUUID()).mudar(0, 1);
                    falar(p, s, "...entendido.");
                }, "Mais medo agora, mais rancor depois"),
                botao(Items.BARRIER, 1, "Mandar embora", p -> {
                    Reino r = s.mundo().reinoDe(p.getStringUUID());
                    if (r != null) r.forca = Math.max(0, r.forca - 1);
                    s.soltar(Papel.ANDARILHO);
                }),
                botao(Items.PAPER, 1, "Treino: " + s.treino + "/10", null, "Deixe-o perto de um boneco de treino", "Para trocar a arma, clique nele com outra")));
    }

    private static void prisioneiro(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        String id = j.getStringUUID();
        Reino dele = m.reinos.get(s.reino);
        List<Botao> b = new ArrayList<>();
        b.add(botao(Items.CHAIN, 1, s.seguindo ? "Deixar preso aqui" : "Levar comigo", p -> {
            s.seguindo = !s.seguindo;
            if (s.seguindo) s.clearRestriction();
            else s.restrictTo(s.blockPosition(), 2);
        }, "Precisa de grades de ferro por perto", "Preso no seu reino, ele trabalha: 6 de sucata por dia"));
        b.add(botao(Items.PAPER, 1, "Interrogar", p -> {
            if (s.lealdade.medo + m.pesoDoMedo(id) < 55) {
                s.lealdade.medo = Math.min(100, s.lealdade.medo + 6);
                falar(p, s, "Não vou falar nada.");
                return;
            }
            for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (!Fogueiras.conhece(p, f) && (dele == null || f.zona().name().startsWith(s.reino))) {
                falar(p, s, "Tá bom! Tem uma fogueira em " + f.nome() + ", perto de " + f.x() + ", " + f.z() + ".");
                return;
            }
            falar(p, s, dele == null ? boato(p, s) : dele.nome + " tem " + dele.forca + " soldados e " + dele.fichas + " fichas no cofre. É tudo que eu sei!");
        }, "Só fala se tiver medo"));
        if (dele != null) b.add(botao(Armas.FICHA.get(), 15, "Pedir resgate", p -> {
            int paga = Math.min(dele.fichas, 15 + s.getRandom().nextInt(16));
            if (m.relacao(dele.id, Mundo.chave(id)) == -1 && s.getRandom().nextInt(2) == 0 || paga < 5) {
                falar(p, s, "Ninguém vai pagar por mim...");
                return;
            }
            dele.fichas -= paga;
            Bolso.dar(p, Armas.FICHA.get(), paga);
            p.sendSystemMessage(Component.literal(dele.nome + " pagou " + paga + " fichas"));
            s.discard();
        }, dele.nome + " pode pagar"));
        b.add(botao(Items.IRON_HELMET, 1, "Recrutar", p -> {
            if (s.lealdade.medo + m.pesoDoMedo(id) / 2 < 60) falar(p, s, "Prefiro a cela.");
            else {
                s.virarAliado(p);
                s.lealdade.ambicao = Math.min(100, s.lealdade.ambicao + 15);
                falar(p, s, "Tudo bem. Me dá uma arma.");
            }
        }, "Depende do medo dele", "Ele não vai esquecer a cela"));
        b.add(botao(Items.OAK_DOOR, 1, "Soltar", p -> {
            if (dele != null) m.mudarRespeito(id, dele.id, 10);
            m.fama(id).mudar(-1, -5);
            s.soltar(Papel.ANDARILHO);
        }, "Menos crueldade, um pouco menos de medo"));
        b.add(botao(Items.IRON_AXE, 1, "Executar", p -> {
            m.fama(id).mudar(3, 12);
            if (dele != null) m.mudarRespeito(id, dele.id, -30);
            s.hurt(s.damageSources().playerAttack(p), Float.MAX_VALUE);
        }, "Todos vão saber"));
        MenuDeBotoes.abrir(j, s.nomeCurto(), b);
    }

    // ---------------------------------------------------------------- trono

    public static void trono(ServerPlayer j, Reino r) {
        Mundo m = br.aquiaindacresce.poder.Estado.de(j.server);
        String id = j.getStringUUID();
        List<Botao> b = new ArrayList<>();
        Fama f = m.fama(id);
        b.add(botao(Items.PAPER, 1, r.nome, null, "Soldados: " + r.forca, "Comida: " + r.comida, "Sucata: " + r.sucata, "Fichas: " + r.fichas,
                "Clima: " + (r.tensao > 60 ? "pesado demais" : r.tensao > 35 ? "tenso" : "calmo"), "Fama: " + f.titulo() + " (força " + f.forca + ", crueldade " + f.crueldade + ")"));
        b.add(botao(Items.WRITABLE_BOOK, 1, "Regime: " + r.ideologia.nome, p -> {
            r.ideologia = r.ideologia.proxima();
            r.tensao = Math.min(100, r.tensao + 8);
            trono(p, r);
        }, r.ideologia.descricao, "Clique para mudar. Toda mudança gera tensão"));
        b.add(botao(Itens.RACAO.get(), 4, "Guardar comida", p -> {
            int n = 0;
            while (n < 8 && Bolso.tirar(p, Itens.RACAO.get(), 1)) n++;
            int pao = 0;
            while (n + pao < 16 && Bolso.tirar(p, Items.BREAD, 1)) pao++;
            r.comida += n * 8 + pao * 5;
            trono(p, r);
        }, "Leva até 8 rações (8 cada) e pães (5 cada)", "Cada soldado come quase 1 por dia"));
        b.add(botao(Items.BRICKS, 1, "Obras", p -> br.aquiaindacresce.obras.MenuDeObras.abrir(p, r), "Madeira: " + r.madeira + ", sucata: " + r.sucata + ", metal: " + r.metal, "Casas: " + r.casas + ", hortas: " + r.hortas));
        b.add(botao(Armas.FICHA.get(), 10, "Sacar fichas", p -> {
            int n = Math.min(r.fichas, 20);
            r.fichas -= n;
            Bolso.dar(p, Armas.FICHA.get(), n);
            trono(p, r);
        }, "Tira até 20 do cofre"));
        b.add(botao(Items.BREAD, 1, "Dar um banquete", p -> {
            if (r.comida >= 40) {
                r.comida -= 40;
                r.tensao = Math.max(0, r.tensao - 25);
            }
            trono(p, r);
        }, "Custa 40 de comida", "Acalma os ânimos"));
        if (Bolso.contar(j, Diversos.SEMENTE.get()) > 0) b.add(botao(Diversos.SEMENTE.get(), 1, "Plantar a semente viva", p -> {
            if (Bolso.tirar(p, Diversos.SEMENTE.get(), 1)) {
                r.comida += 400;
                Poder.anunciar(p.server, "Algo verde nasceu em " + r.nome);
            }
        }, "Aqui também vai crescer"));
        while (b.size() < 9) b.add(botao(Items.GRAY_STAINED_GLASS_PANE, 1, " ", null));
        for (Reino o : m.reinos.values()) {
            if (o == r || o.dono.equals(id)) continue;
            int rel = m.relacao(r.id, o.id);
            boolean traiu = m.seTrairam(r.id, o.id) || m.seTrairam(o.id, Mundo.chave(id));
            b.add(botao(rel == 1 ? Items.GREEN_BANNER : rel == -1 ? Items.RED_BANNER : Items.WHITE_BANNER, 1, o.nome, p -> {
                if (rel == -1) return;
                String eu = Mundo.chave(id);
                if (rel == 1) f.mudar(4, 8);
                if (rel == 1) m.trair(o.id, eu);
                else m.guerrear(o.id, eu);
                m.guerrear(r.id, o.id);
                Poder.anunciar(p.server, r.nome + (rel == 1 ? " traiu " : " declarou guerra a ") + o.nome);
            }, "Rei: " + o.rei, o.ideologia.nome + ", " + o.forca + " soldados", rel == 1 ? "Aliado" : rel == -1 ? "Em guerra" : "Neutro", traiu ? "Houve traição: aliança nunca mais" : rel == -1 ? "" : rel == 1 ? "Clique para trair" : "Clique para declarar guerra"));
        }
        MenuDeBotoes.abrir(j, "Trono", b.subList(0, Math.min(27, b.size())));
    }
}
