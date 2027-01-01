package br.aquiaindacresce.rede;

import br.aquiaindacresce.AquiAindaCresce;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** O servidor diz se é noite de terror. */
public record Neblina(boolean densa) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Neblina> TIPO = new CustomPacketPayload.Type<>(AquiAindaCresce.id("neblina"));
    public static final StreamCodec<ByteBuf, Neblina> CODEC = ByteBufCodecs.BOOL.map(Neblina::new, Neblina::densa);
    /** O último aviso que o cliente recebeu. */
    public static volatile boolean atual;

    @Override
    public CustomPacketPayload.Type<Neblina> type() {
        return TIPO;
    }
}
