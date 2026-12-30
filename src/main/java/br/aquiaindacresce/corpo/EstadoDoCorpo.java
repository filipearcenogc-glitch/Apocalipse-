package br.aquiaindacresce.corpo;

import br.aquiaindacresce.AquiAindaCresce;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Mensagem do servidor para a tela do jogador. */
public record EstadoDoCorpo(float sede, float calor, float radiacao) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<EstadoDoCorpo> TIPO = new CustomPacketPayload.Type<>(AquiAindaCresce.id("corpo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EstadoDoCorpo> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, EstadoDoCorpo::sede,
            ByteBufCodecs.FLOAT, EstadoDoCorpo::calor,
            ByteBufCodecs.FLOAT, EstadoDoCorpo::radiacao,
            EstadoDoCorpo::new);

    /** Último estado recebido neste cliente. Nulo quando o jogador não está na ilha. */
    public static volatile EstadoDoCorpo atual;

    @Override
    public CustomPacketPayload.Type<EstadoDoCorpo> type() {
        return TIPO;
    }
}
