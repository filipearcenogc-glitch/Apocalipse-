package br.aquiaindacresce.gente;

import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** As duas pontes são da Alfândega. Quem cruza o meio sem pagar vira alvo. */
public final class Pedagio {
    private Pedagio() {}

    public static final int PRECO = 5;
    private static final String PAGO = "PedagioPagoAte";

    public static boolean pagar(ServerPlayer j) {
        if (!Bolso.tirar(j, Armas.FICHA.get(), PRECO)) return false;
        Estado.de(j.server).reinos.get("A").fichas += PRECO;
        liberar(j);
        return true;
    }

    public static void liberar(ServerPlayer j) {
        Fogueiras.dados(j).putLong(PAGO, j.serverLevel().getGameTime() + 24000);
    }

    static void vigiar(ServerPlayer j) {
        if (j.isCreative() || j.isSpectator() || !Ilha.naPonte(j.getX(), j.getZ())) return;
        for (Ilha.Passagem g : Ilha.PASSAGENS) {
            if (!g.ponte()) continue;
            boolean ns = g.z1() - g.z0() > g.x1() - g.x0();
            double meio = Math.abs(ns ? j.getZ() - (g.z0() + g.z1()) / 2.0 : j.getX() - (g.x0() + g.x1()) / 2.0), lado = Math.abs(ns ? j.getX() - (g.x0() + g.x1()) / 2.0 : j.getZ() - (g.z0() + g.z1()) / 2.0);
            if (lado > 12 || meio > 24 || Fogueiras.dados(j).getLong(PAGO) > j.serverLevel().getGameTime()) continue;
            Mundo m = Estado.de(j.server);
            Reino a = m.reinos.get("A");
            String id = j.getStringUUID();
            if (a.dono.equals(id) || m.relacao("A", Mundo.chave(id)) == 1 || "A".equals(m.servos.get(id)) || m.hostil("A", id)) return;
            if (j.serverLevel().getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(40), s -> s.papel == Papel.COBRADOR).isEmpty()) return;
            if (meio > 3) j.displayClientMessage(Component.literal("Pedágio à frente: fale com um cobrador ou volte").withStyle(ChatFormatting.YELLOW), true);
            else {
                m.mudarRespeito(id, "A", -40);
                j.sendSystemMessage(Component.literal("Cobrador: ").withStyle(ChatFormatting.GOLD).append(Component.literal("Ele furou o pedágio! Atirem!").withStyle(ChatFormatting.RED)));
            }
        }
    }
}
