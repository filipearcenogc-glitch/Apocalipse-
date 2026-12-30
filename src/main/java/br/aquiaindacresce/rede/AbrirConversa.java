package br.aquiaindacresce.rede;

import br.aquiaindacresce.AquiAindaCresce;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** O servidor manda o cliente mostrar uma conversa: quem fala, o que diz e o que se pode responder. Sem opções, fecha a tela. */
public record AbrirConversa(int id, int quem, String titulo, String frase, List<String> dados, List<Opcao> opcoes) implements CustomPacketPayload {
    public record Opcao(String texto, String detalhe, ItemStack icone) {
        static final StreamCodec<RegistryFriendlyByteBuf, Opcao> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Opcao::texto, ByteBufCodecs.STRING_UTF8, Opcao::detalhe,
                ItemStack.OPTIONAL_STREAM_CODEC, Opcao::icone, Opcao::new);
    }

    public static final CustomPacketPayload.Type<AbrirConversa> TIPO = new CustomPacketPayload.Type<>(AquiAindaCresce.id("conversa"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbrirConversa> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AbrirConversa::id, ByteBufCodecs.VAR_INT, AbrirConversa::quem, ByteBufCodecs.STRING_UTF8, AbrirConversa::titulo, ByteBufCodecs.STRING_UTF8, AbrirConversa::frase,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), AbrirConversa::dados, Opcao.CODEC.apply(ByteBufCodecs.list()), AbrirConversa::opcoes, AbrirConversa::new);

    @Override
    public CustomPacketPayload.Type<AbrirConversa> type() {
        return TIPO;
    }
}
