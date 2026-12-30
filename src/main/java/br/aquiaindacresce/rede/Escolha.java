package br.aquiaindacresce.rede;

import br.aquiaindacresce.AquiAindaCresce;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** O jogador clicou numa opção da conversa. Opção -1 é ir embora. */
public record Escolha(int conversa, int opcao) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Escolha> TIPO = new CustomPacketPayload.Type<>(AquiAindaCresce.id("escolha"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Escolha> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Escolha::conversa, ByteBufCodecs.VAR_INT, Escolha::opcao, Escolha::new);

    @Override
    public CustomPacketPayload.Type<Escolha> type() {
        return TIPO;
    }
}
