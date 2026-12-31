package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.gente.MenuDeBotoes.Botao;
import br.aquiaindacresce.poder.Cargo;
import br.aquiaindacresce.poder.Carreira;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Ordem;
import br.aquiaindacresce.poder.Permissao;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O que um servo faz diante do rei: trabalhar, subir de cargo e dar ordens com a permissão dele. */
public final class Corte {
    private Corte() {}

    /** @param s o rei da ilha; nulo quando o rei é um jogador e a conversa é pelo trono dele. */
    public static void abrir(ServerPlayer j, Sobrevivente s, Reino r) {
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        Carreira c = m.carreira(id);
        if (c == null || !c.reino.equals(r.id)) {
            MenuDeBotoes.fechar(j);
            return;
        }
        Cargo k = c.cargo, p = k.proximo();
        boolean jogador = r.deJogador();
        int homens = jogador ? m.acesso(id, r.id).soldados : k.escolta;
        String falta = m.faltaParaCargo(id);
        List<Botao> b = new ArrayList<>();
        b.add(botao(k.nome, null, p == null ? "Mérito: " + c.merito : "Mérito: " + c.merito + " de " + p.merito, "Recebe " + k.salario + " fichas por dia", p == null ? "Confiança: " + m.respeito(id, r.id) : "Confiança: " + m.respeito(id, r.id) + " de " + p.confianca,
                "Missões que ainda cabem hoje: " + m.missoesHoje(id)));
        b.add(botao(r.nome, null, "Nível " + r.nivel + ": " + r.nomeDoNivel(), "Soldados: " + r.forca + " de " + r.teto()));
        Reino meu = m.reinoDe(id);
        if (meu != null && meu != r) b.add(botao("Entregar " + meu.nome, x -> Exercito.entregar(x, m, meu), "O trono que você tomou passa para " + r.rei + ". Muito mérito"));
        missao(j, s, r, m, b);
        if (p != null) b.add(botao("Pedir promoção a " + p.nome, x -> {
            if (r.deJogador()) {
                dizer(x, s, r, Suditos.pedir(x, r, true));
                abrir(x, s, r);
                return;
            }
            Cargo novo = m.promover(id);
            if (novo == null) dizer(x, s, r, "Ainda não. Falta " + m.faltaParaCargo(id) + ". Trabalhe.");
            else {
                premiar(x, r, novo);
                dizer(x, s, r, switch (novo) {
                    case SOLDADO -> "De pé, soldado. Veste a farda e não me envergonha.";
                    case SARGENTO -> "Sargento. Dois homens agora morrem se você errar.";
                    case CAPITAO -> "Capitão. Quando houver guerra, é você quem leva a tropa.";
                    case GENERAL -> "General. Traga nomes: quem é amigo, quem é inimigo. Eu escuto.";
                    default -> "Minha mão. O que você disser, fui eu que disse. E quando eu cair, senta aqui.";
                });
            }
            abrir(x, s, r);
        }, falta.isEmpty() ? "Você já fez por merecer" : "Falta " + falta));
        b.add(botao("Contribuir com o reino", x -> contribuir(x, s, r), "Enche o cofre e rende até " + Carreira.DOACAO_POR_DIA + " de mérito por dia"));
        if (jogador || k.ordinal() < Ordem.ATAQUE.cargo.ordinal()) b.add(botao("Arsenal", x -> Arsenal.abrir(x, s, r, y -> abrir(y, s, r)), "Guarde aqui as armaduras e armas que você achar. Vale mérito" + (jogador && m.pode(id, r, Permissao.ARSENAL) ? ". A oficina também atende você" : "")));
        if (homens > 0) {
            int tem = Exercito.escolta(j).size();
            b.add(botao(tem > 0 ? "Dispensar a escolta" : "Pedir escolta", x -> {
                if (tem > 0) Exercito.dispensar(x);
                int n = tem > 0 ? 0 : Exercito.chamar(x, r, homens);
                dizer(x, s, r, tem > 0 ? "De volta aos postos." : n == 0 ? "Não há guarda livre por perto." : n + (n == 1 ? " homem vai" : " homens vão") + " com você. Traga de volta inteiros.");
                abrir(x, s, r);
            }, tem > 0 ? tem + " soldados com você" : "Até " + homens + " soldados seguem você"));
        }
        if (jogador ? m.pode(id, r, Permissao.ATAQUE) : k.ordinal() >= Ordem.ATAQUE.cargo.ordinal()) b.add(botao("Comandar o exército", x -> Exercito.escolherAlvo(x, s, r, m, (y, o) -> m.recusaOrdem(Ordem.ATAQUE, id, o), y -> abrir(y, s, r)), "Ataca um reino inimigo, com a permissão de " + r.rei));
        if (!jogador && k.ordinal() >= Ordem.ATAQUE.cargo.ordinal()) b.add(botao("Arsenal", x -> Arsenal.abrir(x, s, r, y -> abrir(y, s, r)), "Armaduras: " + r.armaduras + ", armas: " + r.armas + ", carros: " + r.carros, "Guardar o que você achou e mandar a oficina trabalhar"));
        if (jogador ? m.pode(id, r, Permissao.OBRAS) : k.ordinal() >= Ordem.ATAQUE.cargo.ordinal()) b.add(botao("Melhorar o reino", x -> melhorar(x, s, r), "Subir de nível, erguer muralha e recrutar"));
        if (jogador ? m.pode(id, r, Permissao.POLITICA) : k.ordinal() >= Ordem.GUERRA.cargo.ordinal()) b.add(botao("Aconselhar guerra ou paz", x -> politica(x, s, r), "Escolhe amigos e inimigos do reino"));
        if (jogador ? m.pode(id, r, Permissao.POLITICA) : k == Cargo.MAO) b.add(botao("Mudar o regime", x -> {
                String nao = m.recusaOrdem(Ordem.REGIME, id, null);
                if (nao == null) {
                    m.ordenou(id, r);
                    r.ideologia = r.ideologia.proxima();
                    r.tensao = Math.min(100, r.tensao + 8);
                    Poder.anunciar(x.server, r.nome + " agora vive sob " + r.ideologia.nome);
                }
                dizer(x, s, r, nao != null ? nao : r.ideologia.nome + ". " + r.ideologia.descricao);
                abrir(x, s, r);
            }, "Hoje: " + r.ideologia.nome + ". " + r.ideologia.descricao));
        if (jogador ? m.pode(id, r, Permissao.COFRE) : k == Cargo.MAO) b.add(botao("Usar o cofre", x -> {
                String nao = m.recusaOrdem(Ordem.COFRE, id, null);
                Carreira e = m.carreira(id);
                int q = Math.min(40, r.fichas);
                if (nao == null && e.diaCofre == m.ultimoDia) nao = "Você já meteu a mão no cofre hoje.";
                if (nao == null) {
                    e.diaCofre = m.ultimoDia;
                    r.fichas -= q;
                    Bolso.dar(x, Armas.FICHA.get(), q);
                }
                dizer(x, s, r, nao != null ? nao : q + " fichas. Gaste como se fossem minhas.");
                abrir(x, s, r);
            }, "Até 40 fichas por dia. O cofre tem " + r.fichas));
        if (!jogador) b.add(botao("Onde ficam os mercadores?", x -> dizer(x, s, r, ServoLeal.mercado(x, r)), "Eles brilham por um tempo e aparecem no mapa"));
        b.add(botao("O que cada cargo pode fazer?", x -> cargos(x, s, r), "Do servo à Mão do Rei"));
        b.add(botao("Deixar o serviço", x -> MenuDeBotoes.abrir(x, s, r.rei, "Quer ir embora? Vai. Mas o que você construiu aqui fica.", List.of(
                botao("Vou embora", y -> {
                    Exercito.dispensar(y);
                    Exercito.recuar(y, m, "Você largou o comando. A tropa voltou para casa.");
                    m.deixar(id);
                    dizer(y, s, r, "Então some da minha frente.");
                }, "Perde o cargo, o mérito e 30 de respeito. Não é traição"),
                botao("Pensei melhor", y -> abrir(y, s, r)))), "Sem traição, mas perde tudo que conquistou"));
        b.add(botao("Seguir caminho", MenuDeBotoes::fechar));
        MenuDeBotoes.abrir(j, s, s == null ? "Corte de " + r.nome : r.rei, switch (k) {
            case SERVO -> "Ajoelhe e fale.";
            case SOLDADO -> "Soldado. O que foi?";
            case SARGENTO -> "Sargento. Seja breve.";
            case CAPITAO -> "Capitão. Relatório.";
            case GENERAL -> "General. Senta. Vamos falar de quem morre.";
            case MAO -> "Minha mão direita. O que este reino precisa hoje?";
        }, b);
    }

    private static void dizer(ServerPlayer j, Sobrevivente s, Reino r, String t) {
        if (s != null) {
            Dialogos.falar(j, s, t);
            return;
        }
        j.sendSystemMessage(Component.literal(r.nome + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(t).withStyle(ChatFormatting.WHITE)));
        MenuDeBotoes.respondeu(j, t);
    }

    // ---------------------------------------------------------------- trabalho

    private static void missao(ServerPlayer j, Sobrevivente s, Reino r, Mundo m, List<Botao> b) {
        Missoes.Missao minha = Missoes.atual(j);
        if (minha != null && minha.rei().equals(r.id)) {
            boolean pronta = Missoes.pronta(j, minha);
            b.add(botao(pronta ? "Missão cumprida" : "Sobre a minha missão", x -> {
                dizer(x, s, r, pronta ? Missoes.receber(x, minha) : Missoes.pedido(minha));
                abrir(x, s, r);
            }, pronta ? "+" + minha.merito() + " de mérito e " + minha.premio() + " fichas" : Missoes.resumo(m, minha)));
            b.add(botao("Não vou conseguir", x -> {
                Missoes.guardar(x, null);
                m.merecer(x.getStringUUID(), -3);
                dizer(x, s, r, "Então por que você ainda está aqui?");
                abrir(x, s, r);
            }, "Abandona a missão. Perde 3 de mérito"));
            return;
        }
        if (r.deJogador()) {
            if (Suditos.enviada(j, r) != null) b.add(botao("Ver a missão de " + r.rei, x -> Suditos.oferta(x, r, y -> abrir(y, s, r)), "Ele escolheu este trabalho para você"));
            else b.add(botao(m.acesso(j.getStringUUID(), r.id).querMissao ? "Missão já pedida" : "Pedir uma missão", x -> {
                dizer(x, s, r, Suditos.pedir(x, r, false));
                abrir(x, s, r);
            }, r.rei + " escolhe o trabalho e o pagamento", "Depois ele diz se confia mais em você"));
            return;
        }
        b.add(botao("Pedir uma missão", x -> {
            if (m.missoesHoje(x.getStringUUID()) <= 0) {
                dizer(x, s, r, "Por hoje chega. Volte amanhã. Confiança não se ganha numa tarde.");
                abrir(x, s, r);
                return;
            }
            Missoes.Missao q = Missoes.propostaDoRei(x.serverLevel(), m, r, x.getStringUUID());
            MenuDeBotoes.abrir(x, s, s == null ? r.nome : r.rei, Missoes.pedido(q), List.of(
                    botao("Considere feito", y -> {
                        m.pegouMissao(y.getStringUUID());
                        Missoes.aceitar(y, q);
                        dizer(y, s, r, "Não volte de mãos vazias.");
                        abrir(y, s, r);
                    }, "+" + q.merito() + " de mérito e " + q.premio() + " fichas" + (minha == null ? "" : ". Larga o trabalho atual")),
                    botao("Agora não", y -> abrir(y, s, r))));
        }, "O jeito mais rápido de ganhar mérito", m.missoesHoje(j.getStringUUID()) == 0 ? "Volte amanhã" : "Até " + Carreira.MISSOES_POR_DIA + " por dia"));
    }

    private record Doacao(Item item, int quantos, String vira, int merito, java.util.function.Consumer<Reino> efeito) {}

    private static void contribuir(ServerPlayer j, Sobrevivente s, Reino r) {
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        Carreira c = m.carreira(id);
        if (c == null) return;
        int hoje = c.diaDoado == m.ultimoDia ? c.doado : 0;
        List<Botao> b = new ArrayList<>();
        b.add(botao("Cofre de " + r.nome, null, "Comida: " + r.comida, "Sucata: " + r.sucata, "Fichas: " + r.fichas, "Mérito por doação hoje: " + hoje + " de " + Carreira.DOACAO_POR_DIA));
        for (Doacao d : List.of(new Doacao(Itens.RACAO.get(), 4, "+32 de comida", 4, x -> x.comida += 32), new Doacao(Items.BREAD, 8, "+40 de comida", 3, x -> x.comida += 40),
                new Doacao(AquiAindaCresce.RETALHO.get(), 16, "+16 de sucata", 3, x -> x.sucata += 16), new Doacao(Items.IRON_INGOT, 6, "+24 de sucata", 4, x -> x.sucata += 24),
                new Doacao(Armas.FICHA.get(), 20, "+20 fichas", 5, x -> x.fichas += 20)))
            b.add(botao(d.quantos + " x " + new ItemStack(d.item).getHoverName().getString(), x -> {
                if (!Bolso.tirar(x, d.item, d.quantos)) dizer(x, s, r, "Você não tem isso tudo.");
                else {
                    d.efeito.accept(r);
                    int g = m.contribuir(id, d.merito);
                    if (g > 0 && !r.deJogador()) m.confiar(id, r.id, 1);
                    dizer(x, s, r, g == 0 ? "O reino agradece. Mas mérito, hoje, só com serviço." : "Anotado. Mais " + g + " de mérito.");
                }
                contribuir(x, s, r);
            }, d.vira + " no cofre e " + d.merito + " de mérito. Você tem " + Bolso.contar(j, d.item)));
        b.add(botao("Voltar", x -> abrir(x, s, r)));
        MenuDeBotoes.abrir(j, s, s == null ? r.nome : r.rei, "Reino se levanta com as mãos cheias. O que você trouxe?", b);
    }

    // ---------------------------------------------------------------- ordens

    private static void ordem(ServerPlayer j, Sobrevivente s, Reino r, Ordem o, Reino alvo, java.util.function.Supplier<String> feito) {
        String nao = Estado.de(j.server).recusaOrdem(o, j.getStringUUID(), alvo);
        dizer(j, s, r, nao != null ? nao : feito.get());
    }

    private static void melhorar(ServerPlayer j, Sobrevivente s, Reino r) {
        List<Botao> b = new ArrayList<>();
        b.add(botao("Nível " + r.nivel + ": " + r.nomeDoNivel(), null, "Soldados: " + r.forca + " de " + r.teto(), "Comida: " + r.comida, "Sucata: " + r.sucata, "Fichas: " + r.fichas));
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        if (r.proximoNivel() != null) b.add(botao("Subir para " + r.proximoNivel(), x -> {
            ordem(x, s, r, Ordem.EVOLUIR, null, () -> {
                r.subir();
                m.merecer(id, 20);
                Poder.anunciar(x.server, r.nome + " cresceu. Agora é " + r.nomeDoNivel() + ", obra de " + x.getGameProfile().getName());
                return "Olha para isto. Nós fizemos isto.";
            });
            melhorar(x, s, r);
        }, "Pede " + r.sucataParaSubir() + " de sucata e " + r.fichasParaSubir() + " fichas" + (m.faltaParaSubir(r).isEmpty() ? ". Já dá" : ". Falta " + m.faltaParaSubir(r)) + ". Vale 20 de mérito"));
        if (!r.novo() && r.muralha < 2) b.add(botao("Muralha de " + (r.muralha == 0 ? "sucata" : "metal"), x -> {
            ordem(x, s, r, Ordem.MURALHA, null, () -> {
                r.sucata -= Mundo.CUSTO_MURALHA;
                r.muralha++;
                m.merecer(id, 10);
                return "Que venham bater a cabeça nela.";
            });
            melhorar(x, s, r);
        }, "Custa " + Mundo.CUSTO_MURALHA + " de sucata. Vale 10 de mérito"));
        b.add(botao("Recrutar 3 soldados", x -> {
            ordem(x, s, r, Ordem.RECRUTAR, null, () -> {
                r.comida -= 30;
                r.fichas -= 20;
                r.somarForca(3);
                return "Mais três bocas. Que saibam atirar.";
            });
            melhorar(x, s, r);
        }, "Custa 30 de comida e 20 fichas do cofre"));
        b.add(botao("Voltar", x -> abrir(x, s, r)));
        MenuDeBotoes.abrir(j, s, "Melhorar o reino", "Quanto maior o reino, mais soldados cabem, mais o cofre rende e melhor a guarda atira.", b);
    }

    private static void politica(ServerPlayer j, Sobrevivente s, Reino r) {
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        List<Botao> b = new ArrayList<>();
        for (Reino o : m.reinos.values()) {
            if (o == r || o.dono.equals(id)) continue;
            int rel = m.relacao(r.id, o.id);
            if (rel == -1) b.add(botao("Paz com " + o.nome, x -> {
                ordem(x, s, r, Ordem.PAZ, o, () -> {
                    m.ordenou(id, r);
                    m.paz(r.id, o.id);
                    Poder.anunciar(x.server, r.nome + " e " + o.nome + " baixaram as armas");
                    return "Paz. Até alguém ficar forte demais.";
                });
                politica(x, s, r);
            }, "Em guerra. " + o.forca + " soldados"));
            else {
                if (rel == 0) b.add(botao("Aliança com " + o.nome, x -> {
                    ordem(x, s, r, Ordem.ALIANCA, o, () -> {
                        m.ordenou(id, r);
                        m.aliar(r.id, o.id);
                        Poder.anunciar(x.server, r.nome + " e " + o.nome + " firmaram aliança");
                        return "Aperte a mão deles. E conte os dedos depois.";
                    });
                    politica(x, s, r);
                }, o.rei + ". " + o.forca + " soldados"));
                b.add(botao((rel == 1 ? "Trair " : "Guerra contra ") + o.nome, x -> {
                    ordem(x, s, r, Ordem.GUERRA, o, () -> {
                        m.ordenou(id, r);
                        boolean traiu = m.guerrear(r.id, o.id);
                        Poder.anunciar(x.server, r.nome + (traiu ? " traiu " : " declarou guerra a ") + o.nome);
                        return "Então é guerra. Prepara a tropa.";
                    });
                    politica(x, s, r);
                }, rel == 1 ? "Hoje são aliados. Aliança quebrada não volta" : o.rei + ". " + o.forca + " soldados"));
            }
        }
        b.add(botao("Voltar", x -> abrir(x, s, r)));
        MenuDeBotoes.abrir(j, s, "Guerra ou paz", "Temos " + r.forca + " soldados. Fale um nome e o que fazer com ele.", b);
    }

    private static void cargos(ServerPlayer j, Sobrevivente s, Reino r) {
        Carreira c = Estado.de(j.server).carreira(j.getStringUUID());
        List<Botao> b = new ArrayList<>();
        for (Cargo k : Cargo.values()) b.add(botao(k.nome + (c != null && k == c.cargo ? " (você)" : ""), x -> cargos(x, s, r), k.poder));
        b.add(botao("Voltar", x -> abrir(x, s, r)));
        MenuDeBotoes.abrir(j, s, "Os cargos", "Mérito vem de missão, doação e guerra. Cada cargo soma tudo que os de baixo já podiam.", b);
    }

    // ---------------------------------------------------------------- promoção

    static Itens.Conjunto farda(String reino) {
        String q = switch (reino) { case "A" -> "alfandega"; case "B" -> "cacador"; case "C" -> "forja"; case "D" -> "militar"; default -> "ossos"; };
        for (Itens.Conjunto c : Itens.CONJUNTOS) if (c.id().equals(q)) return c;
        throw new IllegalStateException(q);
    }

    static void premiar(ServerPlayer j, Reino r, Cargo c) {
        List<ItemStack> l = new ArrayList<>();
        switch (c) {
            case SOLDADO -> {
                l.add(new ItemStack(farda(r.id).pecas().get(0).get()));
                l.add(new ItemStack(farda(r.id).pecas().get(1).get()));
            }
            case SARGENTO -> {
                l.add(new ItemStack(farda(r.id).pecas().get(2).get()));
                l.add(new ItemStack(farda(r.id).pecas().get(3).get()));
            }
            case CAPITAO -> {
                l.add(new ItemStack(switch (r.id) { case "A" -> Armas.CARABINA.get(); case "B" -> Armas.PRECISAO.get(); case "C" -> Armas.ESPINGARDA.get(); case "D" -> Armas.FUZIL.get(); default -> Armas.MOTOSSERRA.get(); }));
                l.add(new ItemStack(Armas.GRANADA.get(), 3));
            }
            case GENERAL -> l.add(new ItemStack(Armas.FICHA.get(), 60));
            case MAO -> l.add(new ItemStack(Armas.FICHA.get(), 64));
            default -> { }
        }
        for (ItemStack i : l) if (!j.getInventory().add(i)) j.drop(i, false);
        j.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 0.8F);
        Poder.anunciar(j.server, j.getGameProfile().getName() + " agora é " + c.nome + " de " + r.nome);
        j.sendSystemMessage(Component.literal(c.poder + ".").withStyle(ChatFormatting.GREEN));
    }

    /** Pagamento do dia. Rei jogador paga do próprio cofre. */
    static void pagar(ServerPlayer j, Mundo m) {
        Carreira c = m.carreira(j.getStringUUID());
        if (c == null) return;
        Reino r = m.reinos.get(c.reino);
        int q = c.cargo.salario;
        if (r.deJogador()) {
            q = Math.min(q, r.fichas);
            r.fichas -= q;
        }
        Bolso.dar(j, Armas.FICHA.get(), q);
        m.merecer(j.getStringUUID(), 1);
    }

    /** Desconto, em por cento, na loja deste reino. */
    static int desconto(ServerPlayer j, Reino r) {
        Carreira c = Estado.de(j.server).carreira(j.getStringUUID());
        return r == null || c == null || !c.reino.equals(r.id) ? 0 : c.cargo.desconto;
    }
}
