package br.aquiaindacresce.gente;

import static br.aquiaindacresce.gente.MenuDeBotoes.botao;
import static br.aquiaindacresce.gente.MenuDeBotoes.produto;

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
import br.aquiaindacresce.poder.Oficina;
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
        MenuDeBotoes.respondeu(j, texto);
    }

    /** Armado mete mais medo. */
    private static int arma(ServerPlayer j) {
        return j.getMainHandItem().getItem() instanceof Arma a ? 10 + a.f.pente() / 3 : 0;
    }

    public static void abrir(ServerPlayer j, Sobrevivente s) {
        br.aquiaindacresce.poder.Caravana viagem = Caravanas.de(s);
        if (viagem != null) {
            Caravanas.abrir(j, s, viagem);
            return;
        }
        switch (s.papel) {
            case REI -> rei(j, s);
            case COMERCIANTE -> loja(j, s);
            case COBRADOR -> cobrador(j, s);
            case ANDARILHO -> {
                if (Enviado.de(s) != null) Enviado.abrir(j, s);
                else andarilho(j, s);
            }
            case ALIADO -> {
                if (j.getUUID().equals(s.senhor)) aliado(j, s);
                else if (j.getUUID().equals(s.emprestado)) MenuDeBotoes.abrir(j, s, s.nomeCurto(), "O chefe mandou obedecer você.", List.of(
                        botao(s.seguindo ? "Espere aqui" : "Me siga", p -> {
                            s.seguindo = !s.seguindo;
                            falar(p, s, s.seguindo ? "Atrás de você." : "Fico de olho.");
                        }),
                        botao("Pode voltar para o reino", p -> {
                            s.devolver();
                            falar(p, s, "Até a próxima.");
                        }),
                        botao("Seguir caminho", MenuDeBotoes::fechar)));
                else falar(j, s, "Não falo com quem não me dá ordens.");
            }
            case PRISIONEIRO -> {
                if (j.getUUID().equals(s.senhor)) prisioneiro(j, s);
                else falar(j, s, "Me tira daqui...");
            }
            case SOLDADO -> soldado(j, s);
            case ARMEIRO -> loja(j, s);
            case SERVO_LEAL -> ServoLeal.abrir(j, s);
            case MORADOR -> Moradores.conversa(j, s);
            case MEDICO -> {
                if (s.doAcampamento()) Acampados.abrir(j, s);
                else loja(j, s);
            }
            default -> Acampados.abrir(j, s);
        }
    }

    private static void soldado(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        Reino r = m.reinos.get(s.reino);
        if (r == null) return;
        boolean meu = r.dono.equals(j.getStringUUID());
        String frase = meu ? r.tensao > 50 ? "Às ordens... chefe." : "Às ordens." : m.fama(j.getStringUUID()).forca >= 50 ? "Já ouvi falar de você. Pode passar." : switch (r.id) {
            case "A" -> "Aqui tudo tem preço. Até o meu bom humor.";
            case "B" -> "Pisa devagar. Tem armadilha que nem eu lembro onde está.";
            case "C" -> "A Forja não para. Se atrapalhar, vira carvão.";
            case "D" -> "Identificado e registrado. Anda na linha.";
            case "N" -> "O Professor sempre precisa de gente nova. Para... estudos.";
            default -> "Anda na linha. Aqui quem manda é " + r.rei + ".";
        };
        br.aquiaindacresce.poder.Carreira patente = r == m.servindo(j.getStringUUID()) ? m.carreira(j.getStringUUID()) : null;
        if (patente != null && patente.cargo != br.aquiaindacresce.poder.Cargo.SERVO) frase = "Às ordens, " + patente.cargo.nome.toLowerCase().replace("do rei", "do Rei") + ".";
        if (j.getUUID().equals(s.senhor)) {
            MenuDeBotoes.abrir(j, s, s.nomeCurto(), frase, List.of(
                    botao(s.seguindo ? "Espere aqui" : "Me siga", p -> {
                        s.seguindo = !s.seguindo;
                        falar(p, s, s.seguindo ? "Atrás de você." : "Fico de olho.");
                    }),
                    botao(s.tropa ? "Pronto para a luta?" : "Pode voltar ao seu posto", p -> {
                        falar(p, s, s.tropa ? "Diga onde e quem." : "Sim, senhor.");
                        if (!s.tropa) s.voltarAoPosto();
                    }),
                    botao("Seguir caminho", MenuDeBotoes::fechar)));
            return;
        }
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), frase, List.of(
                botao("Como estão as coisas por aqui?", p -> falar(p, s, r.tensao > 55 ? "Baixa a voz. Tem gente querendo a cabeça de " + r.rei + "." : r.comida < 40 ? "Metade da ração. De novo." : "Comida tem. Bala também. É mais do que lá fora."), "Dá uma ideia da força deste reino"),
                botao("Onde ficam os mercadores?", p -> falar(p, s, ServoLeal.mercado(p, r)), "Eles brilham por um tempo e aparecem no mapa"),
                botao("Quem são os inimigos de vocês?", p -> {
                    String l = m.visiveis().stream().filter(o -> m.relacao(r.id, o.id) == -1).map(o -> o.nome).reduce((x, y) -> x + " e " + y).orElse("");
                    falar(p, s, l.isEmpty() ? "Hoje, ninguém. Amanhã a gente vê." : "Estamos em guerra com " + l + ".");
                }),
                botao("Seguir caminho", MenuDeBotoes::fechar)));
    }

    private static void rei(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        Reino r = m.reinos.get(s.reino);
        if (r == null) return;
        String id = j.getStringUUID(), eu = Mundo.chave(id);
        Fama f = m.fama(id);
        Reino casa = m.reinoDe(id);
        boolean jurado = casa != null && m.relacao(casa.id, r.id) == 1, serve = r.id.equals(m.servos.get(id));
        List<Botao> b = new ArrayList<>();
        b.add(botao(r.nome, null, "Rei: " + r.rei, "Regime: " + r.ideologia.nome, "Nível " + r.nivel + ": " + r.nomeDoNivel(), r.nomeDaEra() + (r.ramo == null ? "" : ". " + r.ramo.nome), "Soldados: " + r.forca + " de " + r.teto(), "Respeito por você: " + m.respeito(id, r.id), "Sua fama: " + f.titulo()));
        if (serve) b.add(botao("Meu serviço: " + m.carreira(id).cargo.nome, p -> Corte.abrir(p, s, r), "Missões, promoção e ordens"));
        b.add(botao("Oferecer tributo", p -> {
            if (m.respeito(id, r.id) >= 20) falar(p, s, "Ficha eu já tenho. Quer mais confiança? Mostre serviço.");
            else if (Bolso.contar(p, Armas.FICHA.get()) < 10) falar(p, s, "Dez fichas. Conta de novo.");
            else if (!m.agradar(id, r.id)) falar(p, s, "Já peguei o seu hoje. Volte amanhã.");
            else {
                Bolso.tirar(p, Armas.FICHA.get(), 10);
                m.confiar(id, r.id, 4);
                r.fichas += 10;
                falar(p, s, "Aceito. Isso compra tempo, não amizade.");
            }
        }, "Custa 10 fichas. Uma vez por dia", "Ajuda no começo. Acima de 20 de confiança, só serviço conta"));
        b.add(botao("Intimidar", p -> {
            if (m.seIntimida(r.id, id, arma(p))) {
                if (!m.agradar(id, r.id)) {
                    falar(p, s, "Você já levou o que queria hoje.");
                    return;
                }
                int leva = Math.min(r.fichas, 15);
                r.fichas -= leva;
                Bolso.dar(p, Armas.FICHA.get(), leva);
                if (m.respeito(id, r.id) < 20) m.confiar(id, r.id, 4);
                f.mudar(3, 2);
                falar(p, s, "Calma. Leva isso e vai embora.");
            } else {
                m.mudarRespeito(id, r.id, -60);
                falar(p, s, "Você? Me ameaçando na minha casa? Matem.");
            }
        }, "Funciona se ele tiver medo de você", "Se falhar, todos atacam"));
        if (casa != null && !jurado) {
            b.add(botao("Ajoelhe-se diante de " + casa.nome, p -> {
                String nao = m.recusaJoelho(casa, r);
                if (nao != null) falar(p, s, nao);
                else if (m.ajoelhar(r.id, casa.id)) {
                    f.mudar(8, 0);
                    falar(p, s, "Está bem. Meus homens são seus. Por enquanto.");
                    Poder.anunciar(p.server, r.nome + " se ajoelhou diante de " + casa.nome);
                }
            }, "Exige um reino do mesmo nível e o dobro de soldados", "O vassalo paga tributo todo dia e para de atacar você"));
            b.add(botao("Pôr o meu reino a seu serviço", p -> {
                if (m.seTrairam(r.id, eu) || !m.ajoelhar(casa.id, r.id)) falar(p, s, "Traidor não serve ninguém.");
                else {
                    falar(p, s, "Inteligente. O tributo sai todo dia. Se atrasar, eu mesmo busco.");
                    Poder.anunciar(p.server, casa.nome + " agora serve a " + r.nome);
                }
            }, "Vocês pagam tributo e " + r.nome + " para de atacar", "Os inimigos dele continuam sendo seus"));
        }
        if (!serve && casa == null) b.add(botao("Jurar servir", p -> {
            if (m.seTrairam(r.id, eu)) {
                falar(p, s, "Traidor não serve ninguém.");
                return;
            }
            Exercito.recuar(p, m, "Você trocou de lado. A tropa voltou para casa.");
            Exercito.dispensar(p);
            m.jurar(id, r.id);
            falar(p, s, "Então de joelhos. Começa como servo e recebe 3 fichas por dia. O resto você conquista.");
        }, m.servindo(id) == null ? "Do servo à Mão do Rei: cada cargo dá mais poder" : "Você abandona " + m.servindo(id).nome));
        b.add(botao(jurado || serve ? "Trair" : "Declarar guerra", p -> {
            if (jurado || serve) {
                m.trair(r.id, eu);
                if (serve) Exercito.recuar(p, m, "Você traiu quem mandava na tropa.");
                if (serve) m.deixar(id);
                f.mudar(4, 8);
            } else {
                m.guerrear(r.id, eu);
                f.mudar(4, 0);
            }
            Reino meu = m.reinoDe(id);
            if (meu != null) m.trair(r.id, meu.id);
            Poder.anunciar(p.server, p.getGameProfile().getName() + (jurado || serve ? " traiu " : " declarou guerra a ") + r.nome);
        }, jurado || serve ? "Não tem volta" : "Todos daqui vão atirar em você"));
        MenuDeBotoes.abrir(j, s, r.rei, jurado ? "Estamos sob a mesma bandeira. O que você quer?" : serve ? m.carreira(id).cargo.ordinal() < 2 ? "Ajoelhe e fale." : m.carreira(id).cargo.nome + ". Fale." : switch (r.id) {
            case "A" -> "Seja bem-vindo ao último lugar onde dinheiro vale alguma coisa. Compra, vende ou incomoda?";
            case "B" -> "A mata me contou que você vinha. Ela não disse se era para te dar comida ou te dar de comer.";
            case "C" -> "Fala rápido. O ferro esfria e eu perco a paciência.";
            case "D" -> "Você passou por treze miras até chegar nesta sala. Diga algo que valha a pena.";
            case "N" -> "Fascinante. Um espécime que veio andando. Dói quando respira? Vai doer.";
            default -> "Este trono é meu. Fale.";
        }, b);
    }

    private record Oferta(Item item, int quantos, int preco) {}

    static void loja(ServerPlayer j, Sobrevivente s) {
        Reino r = s.mundo().reinos.get(s.reino);
        String z = s.reino;
        List<Oferta> v = new ArrayList<>(List.of(new Oferta(Itens.AGUA_LIMPA.get(), 2, 3), new Oferta(Itens.RACAO.get(), 2, 4), new Oferta(Itens.BANDAGEM.get(), 2, 5), new Oferta(Armas.LEVE.get(), 6, 9)));
        if (s.papel == Papel.ARMEIRO) v = new ArrayList<>(List.of(new Oferta(Armas.LEVE.get(), 8, 11), new Oferta(Armas.PESADA.get(), 5, 15), new Oferta(Armas.CARTUCHO.get(), 5, 13), new Oferta(Items.ARROW, 8, 6), new Oferta(Armas.REVOLVER.get(), 1, 65),
                new Oferta(Armas.SERRADA.get(), 1, 70), new Oferta(Armas.CARABINA.get(), 1, 120), new Oferta(Armas.BESTA.get(), 1, 60), new Oferta(Armas.PREGADOR.get(), 1, 45), new Oferta(Armas.PESADONA.get(), 1, 230), new Oferta(Armas.GRANADA.get(), 1, 12),
                new Oferta(Armas.MOLOTOV.get(), 1, 8), new Oferta(Armas.MARRETA.get(), 1, 38), new Oferta(Armas.MOTOSSERRA.get(), 1, 110), new Oferta(Armas.PECA.get(), 1, 20)));
        else if (s.papel == Papel.MEDICO) v = new ArrayList<>(List.of(new Oferta(Itens.BANDAGEM.get(), 2, 4), new Oferta(Itens.IODO.get(), 2, 9), new Oferta(Itens.AGUA_LIMPA.get(), 2, 3), new Oferta(Itens.MASCARA.get(), 1, 38), new Oferta(Itens.FILTRO.get(), 2, 5)));
        else {
            if (r != null && r.id.length() == 1 && ServoLeal.confia(s.mundo(), j, r)) v.addAll(List.of(new Oferta(Armas.PECA.get(), 2, 34), new Oferta(Armas.GRANADA.get(), 2, 20), new Oferta(Armas.CARGA.get(), 1, 45), new Oferta(switch (z) { case "A" -> Armas.CARABINA.get(); case "B" -> Armas.BESTA.get(); case "C" -> Armas.PESADONA.get(); case "D" -> Armas.LANCA_FOGUETES.get(); default -> Armas.MOTOSSERRA.get(); }, 1, z.equals("B") ? 50 : z.equals("A") ? 100 : z.equals("N") ? 90 : 210)));
        switch (z) {
            case "A" -> v.addAll(List.of(new Oferta(Diversos.GALINHA.get(), 1, 30), new Oferta(Diversos.PORCO.get(), 1, 55), new Oferta(Diversos.OVELHA.get(), 1, 60), new Oferta(Diversos.VACA.get(), 1, 80), new Oferta(Armas.PISTOLA.get(), 1, 60)));
            case "B" -> v.addAll(List.of(new Oferta(Diversos.GALINHA.get(), 1, 35), new Oferta(Armas.PESADA.get(), 4, 14), new Oferta(Armas.PRECISAO.get(), 1, 150), new Oferta(Itens.IODO.get(), 2, 12)));
            case "C" -> v.addAll(List.of(new Oferta(Armas.CARTUCHO.get(), 5, 14), new Oferta(Armas.ESPINGARDA.get(), 1, 95), new Oferta(Armas.PECA.get(), 1, 22), new Oferta(Itens.CASACO.get(), 1, 35)));
            case "D" -> v.addAll(List.of(new Oferta(Armas.PESADA.get(), 6, 18), new Oferta(Armas.METRALHADORA.get(), 1, 120), new Oferta(Armas.FUZIL.get(), 1, 170), new Oferta(Diversos.ALGEMA.get(), 1, 12)));
            case "N" -> v.addAll(List.of(new Oferta(Itens.MASCARA.get(), 1, 40), new Oferta(Itens.IODO.get(), 3, 14), new Oferta(Armas.FACAO.get(), 1, 45), new Oferta(Diversos.ALGEMA.get(), 1, 10)));
            default -> v.addAll(List.of(new Oferta(Itens.RADIO.get(), 1, 30), new Oferta(Itens.MANUAL.get(), 1, 4), new Oferta(Armas.MOLOTOV.get(), 1, 9), new Oferta(Itens.CASACO.get(), 1, 30), new Oferta(Itens.MASCARA.get(), 1, 45), new Oferta(Armas.CARTUCHO.get(), 4, 12),
                    new Oferta(Items.ARROW, 6, 5), new Oferta(Armas.GASOLINA.get(), 4, 10), new Oferta(Armas.LANCA.get(), 1, 26), new Oferta(Diversos.ALGEMA.get(), 1, 12)));
        }
        }
        if (r != null && s.papel == Papel.COMERCIANTE) {
            v.add(new Oferta(Itens.RADIO.get(), 1, 34));
            Itens.Conjunto c = Corte.farda(z);
            {
                int[] preco = {40, 70, 58, 34};
                for (int i = 0; i < 4; i++) v.add(new Oferta(c.pecas().get(i).get(), 1, c.id().equals("cacador") ? preco[i] * 2 / 3 : c.id().equals("forja") ? preco[i] * 3 / 2 : preco[i]));
            }
            if (z.equals("C")) v.addAll(List.of(new Oferta(Armas.GASOLINA.get(), 6, 12), new Oferta(Armas.PREGADOR.get(), 1, 45)));
            if (z.equals("N")) v.addAll(List.of(new Oferta(Armas.DARDO.get(), 6, 14), new Oferta(Armas.MOTOSSERRA.get(), 1, 100)));
            if (z.equals("B")) v.addAll(List.of(new Oferta(Items.ARROW, 10, 6), new Oferta(Armas.BESTA.get(), 1, 55)));
        } else if (s.papel == Papel.ARMEIRO && r == null) for (var x : Itens.ESTRADA.pecas()) v.add(new Oferta(x.get(), 1, 26));
        List<Botao> b = new ArrayList<>();
        int desconto = Corte.desconto(j, r);
        b.add(desconto == 0 ? botao("Suas fichas: " + Bolso.contar(j, Armas.FICHA.get()), null) : botao("Suas fichas: " + Bolso.contar(j, Armas.FICHA.get()), null, "Desconto do seu cargo: " + desconto + "%"));
        if (desconto > 0) v.replaceAll(o -> new Oferta(o.item, o.quantos, Math.max(1, Math.round(o.preco * (100 - desconto) / 100F))));
        Mundo w = s.mundo();
        // Munição é contada: o mercador não esvazia a caixa por causa de um freguês.
        net.minecraft.nbt.CompoundTag gasto = br.aquiaindacresce.jogo.Fogueiras.dados(j);
        int lotes = gasto.getLong("DiaDaMunicao") == j.serverLevel().getDayTime() / 24000L ? gasto.getInt("Municao") : 0;
        for (Oferta o : v) {
            String qual = br.aquiaindacresce.guerra.Bancada.nome(o.item), nao = Oficina.recusaVenda(qual, r, w, j.getStringUUID());
            boolean bala = Oficina.municao(qual);
            int preco = bala ? o.preco * 2 : o.preco;
            if (nao == null && bala && lotes >= Oficina.LOTES_POR_DIA) nao = "Munição, por hoje, acabou";
            String recusa = nao;
            b.add(produto(o.item, o.quantos, new net.minecraft.world.item.ItemStack(o.item).getHoverName().getString() + (o.quantos > 1 ? " x" + o.quantos : ""), p -> {
                if (recusa != null) falar(p, s, recusa + ".");
                else if (!Bolso.tirar(p, Armas.FICHA.get(), preco)) falar(p, s, "Sem ficha, sem conversa.");
                else {
                    Bolso.dar(p, o.item, o.quantos);
                    if (r != null) r.fichas += preco;
                    if (bala) {
                        net.minecraft.nbt.CompoundTag t = br.aquiaindacresce.jogo.Fogueiras.dados(p);
                        t.putLong("DiaDaMunicao", p.serverLevel().getDayTime() / 24000L);
                        t.putInt("Municao", lotes + 1);
                    }
                }
                loja(p, s);
            }, recusa != null ? recusa : preco + " fichas" + (bala ? ". Restam " + (Oficina.LOTES_POR_DIA - lotes) + " hoje" : "")));
        }
        for (Oferta o : List.of(new Oferta(AquiAindaCresce.RETALHO.get(), 8, 2), new Oferta(Items.IRON_INGOT, 1, 2), new Oferta(Items.GOLD_INGOT, 1, 6), new Oferta(Items.DIAMOND, 1, 25)))
            if (Bolso.contar(j, o.item) >= o.quantos) b.add(produto(o.item, o.quantos, "Vender " + o.quantos + " " + new net.minecraft.world.item.ItemStack(o.item).getHoverName().getString(), p -> {
                if (Bolso.tirar(p, o.item, o.quantos)) Bolso.dar(p, Armas.FICHA.get(), o.preco);
                else falar(p, s, "Você não tem isso.");
                loja(p, s);
            }, "+" + o.preco + " fichas"));
        b.add(botao("Seguir caminho", MenuDeBotoes::fechar));
        MenuDeBotoes.abrir(j, s, r == null ? s.nomeCurto() : (s.papel == Papel.ARMEIRO ? "Armeiro de " : s.papel == Papel.MEDICO ? "Médico de " : "Comércio de ") + r.nome, s.papel == Papel.ARMEIRO ? "Tudo aqui atira. Quase tudo para o lado certo." : s.papel == Papel.MEDICO ? "Nada aqui está vencido. Quer dizer, está, mas funciona."
                : r == null ? "Rodo a ilha toda e ainda não morri. Olha a mercadoria." : "Ficha na mão, mercadoria na outra.", b);
    }

    private static void cobrador(ServerPlayer j, Sobrevivente s) {
        MenuDeBotoes.abrir(j, s, "Pedágio", "A ponte é da Alfândega. São " + Pedagio.PRECO + " fichas para atravessar, e eu não dou troco.", List.of(
                botao("Pagar " + Pedagio.PRECO + " fichas", p -> falar(p, s, Pedagio.pagar(p) ? "Passa. Vale até amanhã." : "Isso não paga nem o asfalto."), "Vale por um dia, nas duas pontes"),
                botao("Intimidar", p -> {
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
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), switch (Math.floorMod(s.jeito(), 4)) { case 0 -> "Não atira. Eu só estou andando."; case 1 -> "Faz três dias que não vejo ninguém que ainda fale."; case 2 -> "Se você tiver comida, eu tenho duas mãos e nenhuma pergunta."; default -> "Já fui professor de geografia. Agora nem o mapa é o mesmo."; }, List.of(
                botao("Recrutar com comida", p -> {
                    if (!Bolso.tirar(p, Itens.RACAO.get(), 3)) {
                        falar(p, s, "Três rações. Promessa não enche barriga.");
                        return;
                    }
                    s.virarAliado(p);
                    falar(p, s, "Enquanto tiver comida, estou com você.");
                }, "Custa 3 rações", "Alguém que obedece pela barriga"),
                botao("Recrutar pela força", p -> {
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
                botao("Perguntar novidades", p -> falar(p, s, boato(p, s)), "Todo mundo ouve alguma coisa")));
    }

    static String boato(ServerPlayer p, Sobrevivente s) {
        for (Ilha.Fogueira f : Ilha.FOGUEIRAS) if (!Fogueiras.conhece(p, f) && s.getRandom().nextInt(3) == 0)
            return "Tem uma fogueira que nunca apaga em " + f.nome() + ", " + f.zona().nome + ". Perto de " + f.x() + ", " + f.z() + ".";
        List<Reino> l = new ArrayList<>(s.mundo().visiveis());
        Reino r = l.get(s.getRandom().nextInt(l.size()));
        return r.nome + " tem uns " + r.forca + " soldados" + (r.tensao > 45 ? ", e metade quer a cabeça de " + r.rei + "." : r.comida < 30 ? " passando fome." : ".");
    }

    private static void aliado(ServerPlayer j, Sobrevivente s) {
        Reino casa = s.mundo().reinoDe(j.getStringUUID());
        int risco = s.lealdade.risco(casa == null ? br.aquiaindacresce.poder.Ideologia.COMERCIO : casa.ideologia);
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), risco > 40 ? "O que foi agora?" : s.lealdade.fome > 50 ? "Estou com fome, chefe. De verdade." : "Pode falar, chefe.", List.of(
                botao("Me siga", p -> {
                    s.seguindo = true;
                    s.clearRestriction();
                    falar(p, s, "Atrás de você.");
                }),
                botao(s.construtor ? "Ver as obras" : "Construir", p -> {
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
                botao("Guarde este lugar", p -> {
                    s.construtor = false;
                    s.seguindo = false;
                    s.restrictTo(s.blockPosition(), 6);
                    falar(p, s, "Ninguém passa.");
                }, "Fica a até 6 blocos daqui"),
                botao("Patrulhe a área", p -> {
                    s.construtor = s.seguindo = false;
                    s.restrictTo(s.blockPosition(), 28);
                    falar(p, s, "Vou dar uma volta.");
                }, "Circula por 28 blocos"),
                botao("Dar comida", p -> {
                    if (!Bolso.tirar(p, Itens.RACAO.get(), 1)) return;
                    s.lealdade.fome = Math.max(0, s.lealdade.fome - 50);
                    s.heal(8);
                    falar(p, s, "Já era hora.");
                }, "Custa 1 ração"),
                botao("Pôr na linha", p -> {
                    s.lealdade.medo = Math.min(100, s.lealdade.medo + 20);
                    s.lealdade.ambicao = Math.min(100, s.lealdade.ambicao + 6);
                    s.hurt(s.damageSources().generic(), 2);
                    s.mundo().fama(p.getStringUUID()).mudar(0, 1);
                    falar(p, s, "...entendido.");
                }, "Mais medo agora, mais rancor depois"),
                botao("Mandar embora", p -> {
                    Reino r = s.mundo().reinoDe(p.getStringUUID());
                    if (r != null) r.forca = Math.max(0, r.forca - 1);
                    s.soltar(Papel.ANDARILHO);
                }),
                botao("Treino: " + s.treino + "/10", null, "Deixe-o perto de um boneco de treino", "Para trocar a arma, clique nele com outra")));
    }

    private static void prisioneiro(ServerPlayer j, Sobrevivente s) {
        Mundo m = s.mundo();
        String id = j.getStringUUID();
        Reino dele = m.reinos.get(s.reino);
        List<Botao> b = new ArrayList<>();
        b.add(botao(s.seguindo ? "Deixar preso aqui" : "Levar comigo", p -> {
            s.seguindo = !s.seguindo;
            if (s.seguindo) s.clearRestriction();
            else s.restrictTo(s.blockPosition(), 2);
        }, "Precisa de grades de ferro por perto", "Preso no seu reino, ele trabalha: 6 de sucata por dia"));
        b.add(botao("Interrogar", p -> {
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
        if (dele != null) b.add(botao("Pedir resgate", p -> {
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
        b.add(botao("Recrutar", p -> {
            if (s.lealdade.medo + m.pesoDoMedo(id) / 2 < 60) falar(p, s, "Prefiro a cela.");
            else {
                s.virarAliado(p);
                s.lealdade.ambicao = Math.min(100, s.lealdade.ambicao + 15);
                falar(p, s, "Tudo bem. Me dá uma arma.");
            }
        }, "Depende do medo dele", "Ele não vai esquecer a cela"));
        b.add(botao("Soltar", p -> {
            if (dele != null) m.confiar(id, dele.id, 4);
            m.fama(id).mudar(-1, -5);
            s.soltar(Papel.ANDARILHO);
        }, "Menos crueldade, um pouco menos de medo"));
        b.add(botao("Executar", p -> {
            m.fama(id).mudar(3, 12);
            if (dele != null) m.mudarRespeito(id, dele.id, -30);
            s.hurt(s.damageSources().playerAttack(p), Float.MAX_VALUE);
        }, "Todos vão saber"));
        MenuDeBotoes.abrir(j, s, s.nomeCurto(), s.lealdade.medo > 60 ? "Não me bate. Eu faço o que você quiser." : "Quando eu sair daqui, você vai se arrepender.", b);
    }

    // ---------------------------------------------------------------- trono

    public static void trono(ServerPlayer j, Reino r) {
        Mundo m = br.aquiaindacresce.poder.Estado.de(j.server);
        String id = j.getStringUUID();
        List<Botao> b = new ArrayList<>();
        Fama f = m.fama(id);
        b.add(botao(r.nome, null, "Nível " + r.nivel + ": " + r.nomeDoNivel(), r.nomeDaEra() + (r.ramo == null ? "" : ". " + r.ramo.nome), "Soldados: " + r.forca + " de " + r.teto(), "Comida: " + r.comida, "Sucata: " + r.sucata, "Fichas: " + r.fichas,
                "Clima: " + (r.tensao > 60 ? "pesado demais" : r.tensao > 35 ? "tenso" : "calmo"), "Fama: " + f.titulo() + " (força " + f.forca + ", crueldade " + f.crueldade + ")", Enviado.medo(m, r), m.caminhoDaCoroa(r)));
        Reino manda = m.enviadoEm(r.id);
        if (manda != null) b.add(botao("Receber o enviado de " + manda.nome, p -> Enviado.receber(p, null, manda, r), "Veio se ajoelhar", "Espera por mais " + m.diasDoEnviado(manda.id) + (m.diasDoEnviado(manda.id) == 1 ? " dia" : " dias")));
        if (r.proximoNivel() != null) b.add(botao("Subir para " + r.proximoNivel(), p -> {
            if (m.faltaParaSubir(r).isEmpty() && r.subir()) {
                Poder.anunciar(p.server, r.nome + " cresceu. Agora é " + r.nomeDoNivel());
                p.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 0.8F);
                MenuDeBotoes.respondeu(p, "O reino cresceu. Agora cabem " + r.teto() + " soldados.");
            } else MenuDeBotoes.respondeu(p, "Ainda falta: " + m.faltaParaSubir(r) + ".");
            trono(p, r);
        }, m.faltaParaSubir(r).isEmpty() ? "Custa " + r.sucataParaSubir() + " de sucata e " + r.fichasParaSubir() + " fichas. Já dá" : "Falta " + m.faltaParaSubir(r)));
        b.add(botao("Comandar o exército", p -> Exercito.escolherAlvo(p, null, r, m, (x, o) -> m.recusaAtaque(id, r, o, r.novo() ? 0 : 6), x -> trono(x, r)), "Espiões, cerco e ataque contra quem está em guerra com você"));
        b.add(botao("Pesquisa", p -> Pesquisa.abrir(p, r, x -> trono(x, r)), r.situacaoDaPesquisa()));
        b.add(botao("Arsenal", p -> Arsenal.abrir(p, null, r, x -> trono(x, r)), "Armaduras: " + r.armaduras + ", armas: " + r.armas, "Carros: " + r.carros + ", canhões: " + r.defesas));
        if (!r.novo()) {
            int com = Exercito.escolta(j).size();
            b.add(botao(com > 0 ? "Dispensar a escolta" : "Chamar escolta", p -> {
                if (com > 0) Exercito.dispensar(p);
                else MenuDeBotoes.respondeu(p, Exercito.chamar(p, r, 8) + " guardas agora seguem você.");
                trono(p, r);
            }, com > 0 ? com + " guardas com você" : "Até 8 guardas seguem você"));
        }
        b.add(botao("Regime: " + r.ideologia.nome, p -> {
            r.ideologia = r.ideologia.proxima();
            r.tensao = Math.min(100, r.tensao + 8);
            trono(p, r);
        }, r.ideologia.descricao, "Clique para mudar. Toda mudança gera tensão"));
        b.add(botao("Guardar comida", p -> {
            int n = 0;
            while (n < 8 && Bolso.tirar(p, Itens.RACAO.get(), 1)) n++;
            int pao = 0;
            while (n + pao < 16 && Bolso.tirar(p, Items.BREAD, 1)) pao++;
            r.comida += n * 8 + pao * 5;
            trono(p, r);
        }, "Leva até 8 rações (8 cada) e pães (5 cada)", "Cada soldado come quase 1 por dia"));
        b.add(botao("Meu pessoal", p -> Suditos.abrir(p, r, x -> trono(x, r)), "Quem serve você: missões, confiança, cargo, soldados e permissões", Suditos.esperando(m, r) == 0 ? "Ninguém espera resposta" : "Esperando resposta: " + Suditos.esperando(m, r)));
        b.add(botao("Obras", p -> br.aquiaindacresce.obras.MenuDeObras.abrir(p, r), "Madeira: " + r.madeira + ", sucata: " + r.sucata + ", metal: " + r.metal, "Casas: " + r.casas + ", hortas: " + r.hortas));
        b.add(botao("Caravanas", p -> Caravanas.menu(p, r, x -> trono(x, r)), "Mandar o que sobra para as feiras e trazer o que falta", "Na estrada: " + m.caravanasDe(r.id).size() + " de " + Mundo.maximoDeCaravanas(r)));
        b.add(botao("Sacar fichas", p -> {
            int n = Math.min(r.fichas, 20);
            r.fichas -= n;
            Bolso.dar(p, Armas.FICHA.get(), n);
            trono(p, r);
        }, "Tira até 20 do cofre"));
        b.add(botao("Guardar fichas", p -> {
            int n = Math.min(20, Bolso.contar(p, Armas.FICHA.get()));
            Bolso.tirar(p, Armas.FICHA.get(), n);
            r.fichas += n;
            trono(p, r);
        }, "Põe até 20 no cofre", "Subir de nível custa fichas"));
        b.add(botao("Dar um banquete", p -> {
            if (r.comida >= 40) {
                r.comida -= 40;
                r.tensao = Math.max(0, r.tensao - 25);
            }
            trono(p, r);
        }, "Custa 40 de comida", "Acalma os ânimos"));
        if (Bolso.contar(j, Armas.CORACAO.get()) > 0) b.add(botao("Mostrar o coração ao povo", p -> {
            if (Bolso.tirar(p, Armas.CORACAO.get(), 1)) {
                r.tensao = 0;
                r.fichas += 150;
                f.mudar(12, 0);
                r.somarForca(4);
                Poder.anunciar(p.server, "O coração do Colosso está exposto em " + r.nome + ". Veio gente da ilha inteira ver");
                MenuDeBotoes.respondeu(p, "Ninguém cochicha mais. Chegaram 4 voluntários e 150 fichas de oferenda.");
            }
            trono(p, r);
        }, "Gasta o coração. A tensão some, a fama sobe e chega gente"));
        if (Bolso.contar(j, Diversos.SEMENTE.get()) > 0) b.add(botao("Plantar a semente viva", p -> {
            if (Bolso.tirar(p, Diversos.SEMENTE.get(), 1)) {
                r.comida += 400;
                Poder.anunciar(p.server, "Algo verde nasceu em " + r.nome);
            }
        }, "Aqui também vai crescer"));
        for (Reino o : m.visiveis()) {
            if (o == r || o.dono.equals(id)) continue;
            int rel = m.relacao(r.id, o.id);
            Reino senhor = m.senhorDe(r.id);
            if (rel == -1) b.add(botao("Exigir que " + o.nome + " se ajoelhe", p -> {
                String nao = m.recusaJoelho(r, o);
                if (nao == null && m.ajoelhar(o.id, r.id)) {
                    f.mudar(8, 0);
                    Poder.anunciar(p.server, o.nome + " se ajoelhou diante de " + r.nome);
                } else p.sendSystemMessage(Component.literal(o.rei + " mandou dizer: " + nao).withStyle(ChatFormatting.RED));
                trono(p, r);
            }, "Em guerra. " + (m.sabe(id, o.id) ? o.forca + " soldados" : "Ninguém sabe quantos são"), "Exige o mesmo nível e o dobro de soldados"));
            else b.add(botao("Romper com " + o.nome, p -> {
                f.mudar(4, 8);
                m.trair(o.id, Mundo.chave(id));
                m.guerrear(r.id, o.id);
                Poder.anunciar(p.server, r.nome + " traiu " + o.nome);
                trono(p, r);
            }, senhor == o ? "Hoje vocês servem a ele. Traição não tem volta" : senhor == null ? "Seu vassalo: paga tributo todo dia. Traição não tem volta" : "Servem ao mesmo senhor. Traição não tem volta"));
        }
        var vem = m.ataqueContra(r.id);
        if (vem != null) b.add(0, botao("Ataque de " + vem.getKey().nome, null, vem.getValue() == 1 ? "Chega ao nascer do próximo sol" : "Chega em " + vem.getValue() + " dias", "Soldados que vêm: até " + Poder.leva(vem.getKey()), "Vêm por dois lados e arrombam porta e barricada", "Se segurarem o trono, levam um terço do cofre", "Prepare muralha, canhões e gente armada"));
        if (vem != null || Defesa.sobAtaque(r)) b.add(1, botao("Tocar o sino", p -> {
            int q = Defesa.tocarSino(p.serverLevel(), r, p);
            MenuDeBotoes.respondeu(p, q == 0 ? "Ninguém ouviu. Você precisa de aliados no reino." : q + (q == 1 ? " aliado correu" : " aliados correram") + " para o trono.");
            trono(p, r);
        }, "Chama todos os aliados para defender o trono", "Quem estava construindo larga a obra"));
        MenuDeBotoes.abrir(j, "Trono", vem != null ? "Tem poeira na estrada. Eles estão vindo." : r.tensao > 60 ? "Ninguém olha nos seus olhos. Alguém aqui já decidiu alguma coisa." : r.tensao > 35 ? "Cochichos param quando você entra." : "Todos esperam a sua ordem.", b);
    }
}
