package br.aquiaindacresce.rede;

import br.aquiaindacresce.AquiAindaCresce;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Quem dirige um carro de guerra está com o dedo no gatilho. */
public record Gatilho() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Gatilho> TIPO = new CustomPacketPayload.Type<>(AquiAindaCresce.id("gatilho"));
    public static final StreamCodec<ByteBuf, Gatilho> CODEC = StreamCodec.unit(new Gatilho());

    @Override
    public CustomPacketPayload.Type<Gatilho> type() {
        return TIPO;
    }
}
