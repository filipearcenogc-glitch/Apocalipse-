package br.aquiaindacresce.rede;

import br.aquiaindacresce.AquiAindaCresce;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** O que este jogador já descobriu da ilha, para o mapa e as fumaças. Tudo que não muda, o cliente já sabe. */
public record EstadoDoMapa(List<Integer> lugares, List<String> fogueiras, List<Integer> apagados, List<Reino> reinos, List<Ponto> pontos) implements CustomPacketPayload {
    /** relacao: 2 é seu, 1 aliado, 0 neutro, -1 inimigo. */
    public record Reino(String nome, String rei, int x, int z, int relacao) {
        static final StreamCodec<RegistryFriendlyByteBuf, Reino> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Reino::nome, ByteBufCodecs.STRING_UTF8, Reino::rei,
                ByteBufCodecs.VAR_INT, Reino::x, ByteBufCodecs.VAR_INT, Reino::z, ByteBufCodecs.VAR_INT, Reino::relacao, Reino::new);
    }

    /** Missão (0), pedido de socorro (1), mercador e casa guardada (2), ou batalha marcada (3). */
    public record Ponto(int tipo, String texto, int x, int y, int z) {
        static final StreamCodec<RegistryFriendlyByteBuf, Ponto> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Ponto::tipo, ByteBufCodecs.STRING_UTF8, Ponto::texto,
                ByteBufCodecs.VAR_INT, Ponto::x, ByteBufCodecs.VAR_INT, Ponto::y, ByteBufCodecs.VAR_INT, Ponto::z, Ponto::new);
    }

    public static final CustomPacketPayload.Type<EstadoDoMapa> TIPO = new CustomPacketPayload.Type<>(AquiAindaCresce.id("mapa"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EstadoDoMapa> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()), EstadoDoMapa::lugares,
            ByteBufCodecs.STRING_UTF8.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()), EstadoDoMapa::fogueiras,
            ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()), EstadoDoMapa::apagados,
            Reino.CODEC.apply(ByteBufCodecs.list()), EstadoDoMapa::reinos, Ponto.CODEC.apply(ByteBufCodecs.list()), EstadoDoMapa::pontos, EstadoDoMapa::new);

    public static volatile EstadoDoMapa atual;

    @Override
    public CustomPacketPayload.Type<EstadoDoMapa> type() {
        return TIPO;
    }
}
