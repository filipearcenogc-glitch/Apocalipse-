package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.jogo.Mapas;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.mundo.Ruido;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.rede.EstadoDoMapa;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Trabalhos pedidos por quem chefia um acampamento. Um de cada vez. */
public final class Missoes {
    private Missoes() {}

    private static final String CHAVE = "Missao";
    /** ENTREGAR leva material, LIMPAR derruba um chefe de bando, BUSCAR traz a encomenda de uma ruína. */
    public enum Tipo { ENTREGAR, LIMPAR, BUSCAR }

    public record Missao(Tipo tipo, int de, int alvo, String item, int quantos, int premio, boolean feita, boolean posta, String rei) {
        /** Quanto vale diante do rei que mandou. Vazio em rei é trabalho de acampamento. */
        public int merito() {
            return switch (tipo) { case ENTREGAR -> 8; case BUSCAR -> 12; case LIMPAR -> 16; };
        }

        Missao pagando(int fichas) {
            return new Missao(tipo, de, alvo, item, quantos, fichas, feita, posta, rei);
        }

        public Lugares.Lugar lugar() {
            return Lugares.TODOS.get(alvo);
        }

        Item oItem() {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        }

        private Missao com(boolean feita, boolean posta) {
            return new Missao(tipo, de, alvo, item, quantos, premio, feita, posta, rei);
        }
    }

    public static Missao atual(ServerPlayer j) {
        CompoundTag d = Fogueiras.dados(j);
        if (!d.contains(CHAVE)) return null;
        CompoundTag t = d.getCompound(CHAVE);
        int de = t.getInt("De"), alvo = t.getInt("Alvo");
        if (de >= Lugares.TODOS.size() || alvo >= Lugares.TODOS.size()) return null;
        String rei = t.getString("Rei");
        // Missão de rei só vale para quem ainda serve a ele.
        if (!rei.isEmpty() && (Estado.de(j.server).servindo(j.getStringUUID()) == null || !Estado.de(j.server).servindo(j.getStringUUID()).id.equals(rei))) return null;
        return new Missao(Tipo.valueOf(t.getString("Tipo")), de, alvo, t.getString("Item"), t.getInt("Quantos"), t.getInt("Premio"), t.getBoolean("Feita"), t.getBoolean("Posta"), t.getString("Rei"));
    }

    static void guardar(ServerPlayer j, Missao m) {
        CompoundTag d = Fogueiras.dados(j);
        if (m == null) {
            d.remove(CHAVE);
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putString("Tipo", m.tipo.name());
        t.putInt("De", m.de);
        t.putInt("Alvo", m.alvo);
        t.putString("Item", m.item);
        t.putInt("Quantos", m.quantos);
        t.putInt("Premio", m.premio);
        t.putBoolean("Feita", m.feita);
        t.putBoolean("Posta", m.posta);
        t.putString("Rei", m.rei);
        d.put(CHAVE, t);
    }

    /** O trabalho do dia neste acampamento. Perguntar de novo não muda a resposta. */
    public static Missao proposta(ServerLevel n, Lugares.Lugar l) {
        return sortear(n, Estado.de(n.getServer()), Ruido.hash(l.id(), (int) (n.getDayTime() / 24000L), 410) >>> 1, l.id(), l.x(), l.z(), 520, "");
    }

    /** O rei sempre tem outra coisa para mandar: cada mérito ganho muda o pedido. */
    static Missao propostaDoRei(ServerLevel n, Mundo m, br.aquiaindacresce.poder.Reino r, String quem) {
        return sortear(n, m, Ruido.hash(r.id.hashCode() + m.carreira(quem).merito * 31, (int) (n.getDayTime() / 24000L), 411) >>> 1, 0, r.x, r.z, 900, r.id);
    }

    private static Missao sortear(ServerLevel n, Mundo m, int h, int de, int ox, int oz, int alcance, String rei) {
        Lugares.Lugar covil = perto(ox, oz, alcance, h >>> 8, x -> x.tipo().bandido() && !Populacao.limpo(n, m, x)), ruina = perto(ox, oz, alcance, h >>> 12, x -> x.tipo().ruina());
        int longe = 0;
        Tipo t = switch (h % 5) { case 0, 1 -> Tipo.ENTREGAR; case 2, 3 -> covil == null ? Tipo.ENTREGAR : Tipo.LIMPAR; default -> ruina == null ? Tipo.ENTREGAR : Tipo.BUSCAR; };
        if (t == Tipo.LIMPAR) longe = (int) Math.hypot(covil.x() - ox, covil.z() - oz);
        if (t == Tipo.BUSCAR) longe = (int) Math.hypot(ruina.x() - ox, ruina.z() - oz);
        if (t == Tipo.LIMPAR) return new Missao(t, de, covil.id(), "", 0, 30 + longe / 25, false, false, rei);
        if (t == Tipo.BUSCAR) return new Missao(t, de, ruina.id(), id(Itens.ENCOMENDA.get()), 1, 16 + longe / 20, false, false, rei);
        Item[] pede = {AquiAindaCresce.RETALHO.get(), Itens.TRAPO.get(), Itens.AGUA_LIMPA.get(), Itens.RACAO.get(), Armas.LEVE.get(), Itens.BANDAGEM.get()};
        int[] quanto = {16, 8, 4, 4, 10, 3}, paga = {12, 12, 14, 16, 20, 16};
        int k = (h >>> 5) % pede.length;
        return new Missao(t, de, de, id(pede[k]), quanto[k], paga[k], false, false, rei);
    }

    private static String id(Item i) {
        return BuiltInRegistries.ITEM.getKey(i).toString();
    }

    private static Lugares.Lugar perto(int ox, int oz, int alcance, int sorte, java.util.function.Predicate<Lugares.Lugar> qual) {
        List<Lugares.Lugar> v = Lugares.aoRedor(ox, oz, alcance).stream().filter(x -> x.zona() == br.aquiaindacresce.mundo.Ilha.zona(ox, oz) && qual.test(x))
                .sorted(java.util.Comparator.comparingDouble(x -> Math.hypot(x.x() - ox, x.z() - oz))).limit(3).toList();
        return v.isEmpty() ? null : v.get(sorte % v.size());
    }

    /** Os lugares mais próximos do reino que servem para um trabalho destes. */
    static List<Lugares.Lugar> alvos(ServerLevel n, br.aquiaindacresce.poder.Reino r, Tipo t) {
        Mundo m = Estado.de(n.getServer());
        return Lugares.aoRedor(r.x, r.z, 1400).stream().filter(x -> t == Tipo.LIMPAR ? x.tipo().bandido() && !Populacao.limpo(n, m, x) : x.tipo().ruina())
                .sorted(java.util.Comparator.comparingDouble(x -> Math.hypot(x.x() - r.x, x.z() - r.z))).limit(5).toList();
    }

    /** O pedido, na boca de quem pede. */
    static String pedido(Missao m) {
        if (!m.rei.isEmpty()) return switch (m.tipo) {
            case ENTREGAR -> "O depósito está sem " + new ItemStack(m.oItem()).getHoverName().getString().toLowerCase() + ". Quero " + m.quantos + ". De onde vem não é problema meu.";
            case LIMPAR -> "Tem um bando mijando no meu quintal: " + m.lugar().nome() + ". Siga a fumaça preta e traga a notícia de que o chefe deles morreu.";
            case BUSCAR -> "Um mensageiro meu caiu em " + m.lugar().nome() + " com uma encomenda. Ninguém mais precisa saber. Traga lacrada.";
        };
        return switch (m.tipo) {
            case ENTREGAR -> "Estamos sem " + new ItemStack(m.oItem()).getHoverName().getString().toLowerCase() + ". Me traz " + m.quantos + " e eu te pago " + m.premio + " fichas.";
            case LIMPAR -> "Tem um bando nos matando aos poucos: " + m.lugar().nome() + ". Siga a fumaça preta e derrube o chefe deles. Pago " + m.premio + " fichas.";
            case BUSCAR -> "Um dos nossos morreu em " + m.lugar().nome() + " com uma encomenda nas costas. Traz de volta. Pago " + m.premio + " fichas.";
        };
    }

    static String resumo(Mundo w, Missao m) {
        String casa = m.rei.isEmpty() ? Lugares.TODOS.get(m.de).nome() : w.reinos.get(m.rei).nome;
        return switch (m.tipo) {
            case ENTREGAR -> "Levar " + m.quantos + " x " + new ItemStack(m.oItem()).getHoverName().getString() + " para " + casa;
            case LIMPAR -> m.feita ? "Voltar a " + casa + " para receber" : "Derrubar o chefe em " + m.lugar().nome();
            case BUSCAR -> m.posta ? "Levar a encomenda para " + casa : "Achar a encomenda em " + m.lugar().nome();
        };
    }

    static void aceitar(ServerPlayer j, Missao m) {
        guardar(j, m);
        if (m.rei.isEmpty() || m.tipo != Tipo.ENTREGAR) Mapas.conhecer(j, m.lugar());
        j.displayClientMessage(Component.literal(resumo(Estado.de(j.server), m) + "  (veja no mapa: M)").withStyle(ChatFormatting.GOLD), true);
    }

    static boolean pronta(ServerPlayer j, Missao m) {
        return m.tipo == Tipo.LIMPAR ? m.feita : Bolso.contar(j, m.oItem()) >= m.quantos;
    }

    /** Paga e encerra. Devolve o que a pessoa diz. */
    static String receber(ServerPlayer j, Missao m) {
        if (m.tipo != Tipo.LIMPAR && !Bolso.tirar(j, m.oItem(), m.quantos)) return "Falta coisa aqui. Volta quando tiver tudo.";
        guardar(j, null);
        Mundo w = Estado.de(j.server);
        br.aquiaindacresce.poder.Reino pagador = m.rei.isEmpty() ? null : w.reinos.get(m.rei);
        // Rei jogador paga do próprio cofre, e só com o que tem.
        int paga = pagador != null && pagador.deJogador() ? Math.min(m.premio, pagador.fichas) : m.premio;
        if (pagador != null && pagador.deJogador()) pagador.fichas -= paga;
        Bolso.dar(j, Armas.FICHA.get(), paga);
        w.feitos(j.getStringUUID()).missoes++;
        if (!m.rei.isEmpty()) {
            br.aquiaindacresce.poder.Reino r = w.reinos.get(m.rei);
            w.merecer(j.getStringUUID(), m.merito());
            if (r.deJogador()) {
                // Aqui quem diz se o serviço valeu confiança é o próprio rei.
                w.acesso(j.getStringUUID(), r.id).provas++;
                Suditos.avisar(Suditos.online(j.server, r.dono), j.getGameProfile().getName() + " cumpriu a missão. Clique nele com a mão vazia, ou use o trono, para dizer se ele está preparado para ter mais confiança.", ChatFormatting.GOLD);
            } else w.confiar(j.getStringUUID(), m.rei, 4);
            if (m.tipo == Tipo.LIMPAR) w.fama(j.getStringUUID()).mudar(4, 0);
            if (m.tipo == Tipo.ENTREGAR) {
                if (m.oItem() == Itens.RACAO.get() || m.oItem() == Itens.AGUA_LIMPA.get()) r.comida += m.quantos * 6;
                else if (m.oItem() == net.minecraft.world.item.Items.OAK_LOG) r.madeira += m.quantos * 4;
                else if (m.oItem() == net.minecraft.world.item.Items.IRON_INGOT) r.metal += m.quantos * 4;
                else if (m.oItem() == AquiAindaCresce.RETALHO.get()) r.sucata += m.quantos;
                else r.sucata += 12;
            }
            j.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 0.8F);
            // Serviço perigoso às vezes rende um desenho da oficina do rei.
            if (m.tipo != Tipo.ENTREGAR && j.getRandom().nextInt(3) == 0) {
                ItemStack p = new ItemStack(br.aquiaindacresce.guerra.Projeto.de(br.aquiaindacresce.poder.Encomenda.values()[j.getRandom().nextInt(4)]));
                String nome = p.getHoverName().getString().toLowerCase();
                if (!j.getInventory().add(p)) j.drop(p, false);
                return "Feito e bem feito. Toma, isto estava na mesa do armeiro: " + nome + ".";
            }
            return "Feito e bem feito. Isso vai para a sua conta.";
        }
        w.mudarRespeito(j.getStringUUID(), "L" + m.de, 10);
        w.fama(j.getStringUUID()).mudar(m.tipo == Tipo.LIMPAR ? 4 : 1, -1);
        j.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 0.8F);
        String mais = "";
        if (j.getRandom().nextInt(3) == 0) {
            ItemStack[] l = {new ItemStack(Armas.PECA.get(), 2), new ItemStack(Armas.MOLOTOV.get(), 2), new ItemStack(Itens.RADIO.get()), new ItemStack(Itens.IODO.get(), 2),
                new ItemStack(Itens.ESTRADA.pecas().get(j.getRandom().nextInt(4)).get()), new ItemStack(Armas.GRANADA.get(), 2)};
            ItemStack p = l[j.getRandom().nextInt(l.length)];
            mais = " E leva isto: " + p.getHoverName().getString().toLowerCase() + ".";
            if (!j.getInventory().add(p)) j.drop(p, false);
        }
        List<Lugares.Lugar> v = Mapas.revelar(j, 600, 2);
        return "Você cumpre o que promete. Coisa rara." + mais + (v.isEmpty() ? "" : " Marquei " + v.get(0).nome() + " no seu mapa.");
    }

    /** O chefe de um covil caiu. */
    static void covilCaiu(Sobrevivente s, ServerPlayer quem) {
        if (quem == null) return;
        Lugares.Lugar l = s.lugar();
        Estado.de(quem.server).fama(quem.getStringUUID()).mudar(5, 0);
        Estado.de(quem.server).feitos(quem.getStringUUID()).covis++;
        quem.sendSystemMessage(Component.literal(l.nome() + " caiu. A fumaça preta vai sumir por uns dias.").withStyle(ChatFormatting.GOLD));
        for (ServerPlayer j : quem.serverLevel().players()) {
            Missao m = atual(j);
            if (m != null && m.tipo == Tipo.LIMPAR && m.alvo == l.id() && !m.feita && j.distanceToSqr(s) < 160 * 160) {
                guardar(j, m.com(true, false));
                j.displayClientMessage(Component.literal(resumo(Estado.de(j.server), atual(j))).withStyle(ChatFormatting.GREEN), true);
            }
        }
    }

    static void segundo(ServerPlayer j) {
        Missao m = atual(j);
        if (m == null || m.tipo != Tipo.BUSCAR || m.posta || Math.hypot(j.getX() - m.lugar().x(), j.getZ() - m.lugar().z()) > 34) return;
        Lugares.Vaga v = Lugares.vagas(m.lugar()).get(0);
        ServerLevel n = j.serverLevel();
        BlockPos b = Populacao.achar(n, v.x(), v.y() != Integer.MIN_VALUE ? v.y() : br.aquiaindacresce.mundo.Ilha.altura(v.x(), v.z()) + 1, v.z());
        if (b == null) return;
        ItemEntity e = new ItemEntity(n, b.getX() + 0.5, b.getY() + 0.3, b.getZ() + 0.5, new ItemStack(Itens.ENCOMENDA.get()), 0, 0, 0);
        e.setUnlimitedLifetime();
        e.setGlowingTag(true);
        e.setTarget(j.getUUID());
        n.addFreshEntity(e);
        guardar(j, m.com(false, true));
        j.displayClientMessage(Component.literal("A encomenda está aqui. Ela brilha.").withStyle(ChatFormatting.GOLD), true);
    }

    public static void pontos(ServerPlayer j, List<EstadoDoMapa.Ponto> l) {
        Missao m = atual(j);
        if (m == null) return;
        Mundo w = Estado.de(j.server);
        if (!m.rei.isEmpty() && (m.feita || m.posta || m.tipo == Tipo.ENTREGAR)) {
            br.aquiaindacresce.poder.Reino r = w.reinos.get(m.rei);
            l.add(new EstadoDoMapa.Ponto(0, resumo(w, m), r.x, r.y, r.z));
            return;
        }
        Lugares.Lugar q = m.feita || m.posta ? Lugares.TODOS.get(m.de) : m.lugar();
        l.add(new EstadoDoMapa.Ponto(0, resumo(w, m), q.x(), q.y(), q.z()));
    }
}
