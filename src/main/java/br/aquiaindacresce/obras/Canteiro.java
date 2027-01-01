package br.aquiaindacresce.obras;

import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.mundo.Bloco;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** O trabalho em si: cada construtor assenta um bloco por vez e gasta o que está guardado no reino. */
public final class Canteiro {
    private Canteiro() {}

    public static final int FILA = 6;
    private static final Map<Obra, List<Planta.Peca>> PLANTAS = new WeakHashMap<>();

    private static final Map<Obra, Map<BlockPos, Bloco>> ANTIGAS = new WeakHashMap<>();

    public static List<Planta.Peca> planta(Obra o) {
        return PLANTAS.computeIfAbsent(o, Planta::desenhar);
    }

    /** O próximo bloco que ainda falta, pulando o que já está lá. Nulo quando a obra acabou ou o lugar não está carregado. */
    public static Planta.Peca proxima(ServerLevel n, Obra o) {
        List<Planta.Peca> p = planta(o);
        for (int i = 0; i < 400 && o.feito < p.size(); i++) {
            Planta.Peca q = p.get(o.feito);
            BlockPos b = new BlockPos(q.x(), q.y(), q.z());
            if (!n.isLoaded(b)) return null;
            if (precisa(n, o, b, q) || troca(n, o, b, q)) return q;
            o.feito++;
        }
        return null;
    }

    public static boolean pronta(Obra o) {
        return o.feito >= planta(o).size();
    }

    /** Prédio que cresce: o que era do tamanho anterior dá lugar ao novo. Caixa com coisa dentro fica. */
    private static boolean troca(ServerLevel n, Obra o, BlockPos b, Planta.Peca q) {
        if (o.projeto.predio == null || o.nivel == 0) return false;
        BlockState s = n.getBlockState(b);
        if (s.isAir() || s.is(GeradorDaIlha.estado(q.bloco()).getBlock()) || n.getBlockEntity(b) instanceof net.minecraft.world.Container c && !c.isEmpty()) return false;
        Bloco era = ANTIGAS.computeIfAbsent(o, k -> {
            Obra a = new Obra(k.reino, k.projeto, k.nivel - 1, 0, k.x, k.y, k.z);
            a.plano = k.plano;
            Map<BlockPos, Bloco> l = new java.util.HashMap<>();
            for (Planta.Peca p : Planta.desenhar(a)) if (!p.abrir()) l.put(new BlockPos(p.x(), p.y(), p.z()), p.bloco());
            return l;
        }).get(b);
        return era != null && s.is(GeradorDaIlha.estado(era).getBlock());
    }

    /** Nunca derruba o que o jogador construiu. Só troca mato, árvore e muralha mais fraca. */
    private static boolean precisa(ServerLevel n, Obra o, BlockPos b, Planta.Peca q) {
        BlockState s = n.getBlockState(b), quero = GeradorDaIlha.estado(q.bloco());
        if (s.is(quero.getBlock())) return false;
        boolean mato = s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS);
        // Prédio grande corta o barranco; a mina desce no chão. Só terra e pedra do lugar.
        boolean cava = o.projeto.predio != null && (o.nivel == 0 || b.getY() <= o.y) && natural(s);
        if (q.abrir()) return !s.isAir() && (mato || cava) && s.getFluidState().isEmpty();
        boolean chao = s.is(BlockTags.DIRT) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.GRAVEL) || s.is(Blocks.SAND) || s.is(Blocks.STONE) || s.is(GeradorDaIlha.estado(Bloco.CINZA).getBlock());
        boolean parede = q.bloco() == Bloco.SUCATA || q.bloco() == Bloco.CHAPA || q.bloco() == Bloco.FERRO_BLOCO;
        boolean velha = parede && (s.is(GeradorDaIlha.estado(Bloco.SUCATA).getBlock()) || s.is(GeradorDaIlha.estado(Bloco.CHAPA).getBlock())
                || s.is(GeradorDaIlha.estado(Bloco.TABUA).getBlock()));
        return mato || chao || velha || cava;
    }

    /** Chão da ilha como ele nasceu: terra, pedra e minério. */
    public static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.CLAY) || s.is(Blocks.SMOOTH_BASALT)
                || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.COPPER_ORES) || s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.REDSTONE_ORES) || s.is(BlockTags.DIAMOND_ORES)
                || s.is(GeradorDaIlha.estado(Bloco.CINZA).getBlock());
    }

    /** O bloco já ligado aos vizinhos: cerca emendada, vidro e degrau de canto. */
    public static BlockState ligado(ServerLevel n, BlockPos b, BlockState s) {
        BlockState l = net.minecraft.world.level.block.Block.updateFromNeighbourShapes(s, n, b);
        return l.is(s.getBlock()) ? l : s;
    }

    /** Devolve false quando faltou material. */
    public static boolean assentar(ServerLevel n, Mundo m, Reino r, Obra o, Planta.Peca q, Sobrevivente quem) {
        BlockPos b = new BlockPos(q.x(), q.y(), q.z());
        // Ninguém é enterrado: jogador é avisado e a obra espera; bicho e gente parada sobem no bloco novo.
        List<LivingEntity> naFrente = q.abrir() ? List.of() : n.getEntitiesOfClass(LivingEntity.class, new AABB(b), e -> e != quem && e.isAlive() && !e.isSpectator());
        for (LivingEntity e : naFrente) if (e instanceof ServerPlayer j) {
            j.displayClientMessage(Component.literal("Você está em cima da obra: saia da frente").withStyle(ChatFormatting.YELLOW), true);
            return true;
        }
        if (!q.abrir() && o.pagos % Planta.porUnidade(o) == 0 && !r.gastar(o.material(), 1)) return false;
        if (q.abrir()) n.destroyBlock(b, n.getBlockState(b).is(BlockTags.LOGS));
        else {
            o.pagos++;
            BlockState s = ligado(n, b, GeradorDaIlha.estado(q.bloco()));
            n.setBlock(b, s, 3);
            n.playSound(null, b, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8F, 0.9F);
            for (LivingEntity e : naFrente) e.teleportTo(e.getX(), b.getY() + 1, e.getZ());
            if (quem.getBoundingBox().intersects(new AABB(b))) quem.teleportTo(quem.getX(), b.getY() + 1, quem.getZ());
        }
        quem.swing(InteractionHand.MAIN_HAND);
        o.feito++;
        return true;
    }

    /** O que muda no reino quando a obra termina. */
    public static void entregar(Mundo m, Reino r, Obra o, ServerPlayer dono) {
        m.obras.remove(o);
        switch (o.projeto) {
            case MURALHA -> r.muralha = r.muralhaPronta = Math.max(r.muralha, o.nivel + 1);
            case CASA -> r.casas++;
            case HORTA -> r.hortas++;
            case FABRICA, FAZENDA, MINA, OFICINA, QUARTEL -> {
                int[] v = r.predios.put(o.projeto.predio, new int[] {o.nivel + 1, o.x, o.y, o.z});
                // Mudou de lugar: a rua até ele é outra.
                if (v == null || v[1] != o.x || v[3] != o.z) r.vila &= ~Crescimento.rua(o.projeto.predio);
            }
            default -> { }
        }
        if (dono != null) dono.sendSystemMessage(Component.literal("Obra pronta: " + o.nome()).withStyle(ChatFormatting.GREEN));
    }
}
