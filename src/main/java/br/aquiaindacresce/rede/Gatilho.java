package br.aquiaindacresce.rede;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.guerra.Carro;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** O dedo no gatilho, do carro ou da arma na mão. Ou a mão no pente, quando é para recarregar. */
public record Gatilho(boolean recarregar) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Gatilho> TIPO = new CustomPacketPayload.Type<>(AquiAindaCresce.id("gatilho"));
    public static final StreamCodec<ByteBuf, Gatilho> CODEC = ByteBufCodecs.BOOL.map(Gatilho::new, Gatilho::recarregar);

    @Override
    public CustomPacketPayload.Type<Gatilho> type() {
        return TIPO;
    }

    public void puxar(ServerPlayer j) {
        if (j.getVehicle() instanceof Carro c && c.getFirstPassenger() == j) {
            if (!recarregar) c.gatilho(j);
        } else if (j.getMainHandItem().getItem() instanceof Arma a) {
            if (recarregar) a.encher(j);
            else a.gatilho(j.level(), j);
        }
    }
}
