package br.aquiaindacresce.gente;

import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.poder.Mundo;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;

/** O último pedaço de terra viva. */
public final class Jardim {
    private Jardim() {}

    public static boolean dentro(double x, double z) {
        return Math.hypot(x - Ilha.JARDIM_X, z - Ilha.JARDIM_Z) < Ilha.JARDIM_RAIO;
    }

    static void vigiar(ServerPlayer j, Mundo m) {
        if (!dentro(j.getX(), j.getZ()) || j.isSpectator() || !Fogueiras.marcarUmaVez(j, "AchouOJardim")) return;
        j.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("O último lugar vivo da ilha é seu. Por enquanto.").withStyle(ChatFormatting.WHITE)));
        j.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Aqui ainda cresce").withStyle(ChatFormatting.GREEN)));
        Bolso.dar(j, Diversos.SEMENTE.get(), 2);
        m.fama(j.getStringUUID()).mudar(15, 0);
        Poder.anunciar(j.server, j.getGameProfile().getName() + " encontrou o lugar onde ainda cresce");
    }
}
