package br.aquiaindacresce.jogo;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.corpo.Corpo;
import br.aquiaindacresce.corpo.Medidores;
import br.aquiaindacresce.gente.Poder;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /corpo sede|calor|radiacao valor: para testar sem esperar. Só para quem tem permissão. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Comandos {
    private Comandos() {}

    @SubscribeEvent
    public static void registrar(RegisterCommandsEvent e) {
        var raiz = Commands.literal("corpo").requires(f -> f.hasPermission(2));
        for (String nome : new String[] {"sede", "calor", "radiacao"}) {
            int max = nome.equals("sede") ? (int) Medidores.MAX_SEDE : 100;
            raiz.then(Commands.literal(nome).then(Commands.argument("valor", IntegerArgumentType.integer(0, max)).executes(c -> {
                ServerPlayer j = c.getSource().getPlayerOrException();
                int v = IntegerArgumentType.getInteger(c, "valor");
                Medidores m = Corpo.de(j);
                switch (nome) {
                    case "sede" -> m.sede = v;
                    case "calor" -> m.calor = v;
                    default -> m.radiacao = v;
                }
                Corpo.enviar(j);
                c.getSource().sendSuccess(() -> Component.literal(nome + " = " + v), false);
                return 1;
            })));
        }
        e.getDispatcher().register(raiz);
        e.getDispatcher().register(Commands.literal("reino").requires(f -> f.hasPermission(2))
                .then(Commands.literal("lista").executes(c -> {
                    for (Reino r : Estado.de(c.getSource().getServer()).visiveis())
                        c.getSource().sendSuccess(() -> Component.literal(r.nome + " | " + r.rei + " | " + r.ideologia.nome + " | soldados " + r.forca + " | comida " + r.comida + " | " + r.x + ", " + r.z), false);
                    return 1;
                }))
                .then(Commands.literal("era").then(Commands.argument("reino", com.mojang.brigadier.arguments.StringArgumentType.word()).then(Commands.argument("era", IntegerArgumentType.integer(0, br.aquiaindacresce.poder.Ramo.ULTIMA)).executes(c -> {
                    Reino r = Estado.de(c.getSource().getServer()).reinos.get(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "reino"));
                    if (r == null) return 0;
                    r.era = IntegerArgumentType.getInteger(c, "era");
                    r.pesquisa = 0;
                    c.getSource().sendSuccess(() -> Component.literal(r.nome + ": " + r.nomeDaEra()), false);
                    return 1;
                }))))
                .then(Commands.literal("dia").executes(c -> {
                    Poder.passarDia(c.getSource().getServer(), Estado.de(c.getSource().getServer()));
                    return 1;
                }))
                .then(Commands.literal("cargo").then(Commands.argument("degrau", IntegerArgumentType.integer(0, 5)).executes(c -> {
                    var k = Estado.de(c.getSource().getServer()).carreira(c.getSource().getPlayerOrException().getStringUUID());
                    if (k == null) return 0;
                    k.cargo = br.aquiaindacresce.poder.Cargo.values()[IntegerArgumentType.getInteger(c, "degrau")];
                    k.merito = Math.max(k.merito, k.cargo.merito);
                    c.getSource().sendSuccess(() -> Component.literal("Cargo = " + k.cargo.nome), false);
                    return 1;
                })))
                .then(Commands.literal("batalha").then(Commands.argument("de", com.mojang.brigadier.arguments.StringArgumentType.word()).then(Commands.argument("contra", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    Mundo m = Estado.de(c.getSource().getServer());
                    var p = c.getSource().getPosition();
                    String a = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "de"), b = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "contra");
                    if (!m.reinos.containsKey(a) || !m.reinos.containsKey(b) || m.relacao(a, b) != -1) return 0;
                    m.encontros.add(new br.aquiaindacresce.poder.Encontro(a, b, (int) p.x, (int) p.z, 0));
                    return 1;
                }))))
                .then(Commands.literal("colosso").executes(c -> {
                    Mundo m = Estado.de(c.getSource().getServer());
                    var p = c.getSource().getPosition();
                    if (m.colosso == null) m.soltarColosso(new java.util.Random());
                    if (br.aquiaindacresce.gente.Rastro.corpo() != null) br.aquiaindacresce.gente.Rastro.corpo().discard();
                    br.aquiaindacresce.gente.Rastro.zerar();
                    Reino r = m.em(p.x, p.z);
                    m.colosso.rumar(r == null ? m.colosso.alvo : r.id, p.x + 60, p.z);
                    return 1;
                }))
                .then(Commands.literal("caravana").then(Commands.argument("reino", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    Mundo m = Estado.de(c.getSource().getServer());
                    Reino r = m.reinos.get(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "reino"));
                    if (r == null) return 0;
                    r.comida = Math.max(r.comida, 100);
                    String perto = m.feiras().stream().filter(v -> m.caminho(r, v) >= 0).min(java.util.Comparator.comparingDouble(v -> m.caminho(r, v))).orElse("");
                    var k = m.enviar(r, perto, br.aquiaindacresce.poder.Caravana.Carga.COMIDA, 60, br.aquiaindacresce.poder.Caravana.Carga.SUCATA, 4, new java.util.Random());
                    c.getSource().sendSuccess(() -> Component.literal(k == null ? "Não saiu" : "Saiu para " + k.vila), false);
                    return k == null ? 0 : 1;
                })))
                .then(Commands.literal("emboscada").executes(c -> {
                    Estado.de(c.getSource().getServer()).caravanas.forEach(k -> {
                        k.emboscada = k.feito;
                        k.bando = 4;
                    });
                    return 1;
                }))
                .then(Commands.literal("rival").executes(c -> {
                    ServerPlayer j = c.getSource().getPlayerOrException();
                    Mundo m = Estado.de(j.server);
                    m.fama(j.getStringUUID()).mudar(br.aquiaindacresce.poder.Rival.FAMA, 0);
                    m.novoRival(j.getStringUUID(), new java.util.Random());
                    br.aquiaindacresce.gente.Rivalidade.comecar(j);
                    return 1;
                }))
                .then(Commands.literal("terror").executes(c -> {
                    Mundo m = Estado.de(c.getSource().getServer());
                    m.noiteDeTerror = m.ultimoDia;
                    c.getSource().sendSuccess(() -> Component.literal("A próxima noite é de terror"), false);
                    return 1;
                }))
                .then(Commands.literal("nivel").then(Commands.argument("nivel", IntegerArgumentType.integer(1, 5)).executes(c -> {
                    Reino r = Estado.de(c.getSource().getServer()).reinoDe(c.getSource().getPlayerOrException().getStringUUID());
                    if (r == null) return 0;
                    r.nivel = IntegerArgumentType.getInteger(c, "nivel");
                    return 1;
                })))
                .then(Commands.literal("crescer").then(Commands.argument("reino", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    Reino r = Estado.de(c.getSource().getServer()).reinos.get(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "reino"));
                    if (r == null) return 0;
                    r.nivel = 5;
                    r.era = br.aquiaindacresce.poder.Ramo.ULTIMA;
                    br.aquiaindacresce.obras.Crescimento.zerar();
                    // Reino de jogador espera ordem do dono; aqui a ordem é esta.
                    if (r.deJogador()) for (var k : br.aquiaindacresce.poder.Predio.values()) while (r.tamanho(k) < 3 && br.aquiaindacresce.obras.Crescimento.erguer(c.getSource().getServer().overworld(), r, k)) { }
                    return 1;
                })))
                .then(Commands.literal("dominar").executes(c -> {
                    Mundo m = Estado.de(c.getSource().getServer());
                    Reino r = m.reinoDe(c.getSource().getPlayerOrException().getStringUUID());
                    if (r == null) return 0;
                    for (String g : new String[] {"A", "B", "C", "D"}) m.ajoelhar(g, r.id);
                    return 1;
                }))
                .then(Commands.literal("veterano").executes(c -> {
                    var f = Estado.de(c.getSource().getServer()).feitos(c.getSource().getPlayerOrException().getStringUUID());
                    f.covis = f.missoes = 99;
                    for (int i = 0; i < 20; i++) f.ruinas.add(i);
                    f.projetos.addAll(java.util.List.of(br.aquiaindacresce.poder.Encomenda.values()));
                    c.getSource().sendSuccess(() -> Component.literal("Já fez de tudo nesta ilha"), false);
                    return 1;
                }))
                .then(Commands.literal("fama").then(Commands.argument("forca", IntegerArgumentType.integer(0, 100)).executes(c -> {
                    int v = IntegerArgumentType.getInteger(c, "forca");
                    Estado.de(c.getSource().getServer()).fama(c.getSource().getPlayerOrException().getStringUUID()).forca = v;
                    c.getSource().sendSuccess(() -> Component.literal("Fama = " + v), false);
                    return 1;
                }))));
    }
}
