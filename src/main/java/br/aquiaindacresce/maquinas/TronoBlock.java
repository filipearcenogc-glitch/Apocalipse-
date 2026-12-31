package br.aquiaindacresce.maquinas;

import br.aquiaindacresce.gente.Dialogos;
import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Poder;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Zona;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Colocar um trono funda um reino. Clicar no seu abre o governo. */
public final class TronoBlock extends Block {
    public static final MapCodec<TronoBlock> CODEC = simpleCodec(TronoBlock::new);
    private static final VoxelShape FORMA = Shapes.or(Block.box(1, 0, 1, 15, 8, 15), Block.box(1, 8, 1, 15, 16, 4));

    public TronoBlock(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter n, BlockPos p, CollisionContext c) {
        return FORMA;
    }

    @Override
    public void setPlacedBy(Level nivel, BlockPos p, BlockState s, LivingEntity quem, ItemStack item) {
        if (!(quem instanceof ServerPlayer j) || !(nivel instanceof ServerLevel n)) return;
        Mundo m = Estado.de(n.getServer());
        String id = j.getStringUUID(), erro = null;
        if (!Fogueiras.naIlha(n)) erro = "Só na ilha";
        else if (m.reinoDe(id) != null) erro = "Você já tem um trono";
        else if (Ilha.zona(p.getX(), p.getZ()) == Zona.MAR) erro = "Ninguém reina sobre águas mortas";
        // Reino não se compra na bancada: quem funda precisa ter nome na ilha e gente que o siga.
        if (erro == null && !j.hasInfiniteMaterials()) {
            String falta = m.feitos(id).falta(1);
            int gente = aliados(n, j);
            if (gente < 3) falta += (falta.isEmpty() ? "" : ", ") + "ter " + (3 - gente) + (gente == 2 ? " aliado" : " aliados") + " a mais por perto";
            if (!falta.isEmpty()) {
                erro = "Ninguém segue um desconhecido";
                j.sendSystemMessage(Component.literal("Para fundar um reino falta: " + falta + ".").withStyle(ChatFormatting.YELLOW));
            }
        }
        Reino r = erro == null ? m.fundar(id, p.getX(), p.getY(), p.getZ()) : null;
        if (r == null) {
            j.displayClientMessage(Component.literal(erro != null ? erro : "Perto demais de outro reino").withStyle(ChatFormatting.RED), true);
            n.destroyBlock(p, !j.hasInfiniteMaterials());
            return;
        }
        // Quem já seguia o fundador vira a primeira força do reino.
        r.forca = aliados(n, j);
        Poder.anunciar(j.server, j.getGameProfile().getName() + " fundou um reino em " + Ilha.zona(p.getX(), p.getZ()).nome);
        j.sendSystemMessage(Component.literal(br.aquiaindacresce.obras.Terraplanagem.marcar(r)).withStyle(ChatFormatting.YELLOW));
    }

    private static int aliados(ServerLevel n, ServerPlayer j) {
        return n.getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(80), x -> x.papel == Papel.ALIADO && !x.traidor && j.getUUID().equals(x.senhor)).size();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level n, BlockPos p, Player jogador, BlockHitResult alvo) {
        if (jogador instanceof ServerPlayer j) {
            Reino r = Estado.de(j.server).em(p.getX(), p.getZ());
            if (r == null) j.displayClientMessage(Component.literal("Um trono sem reino"), true);
            else if (r.dono.equals(j.getStringUUID())) Dialogos.trono(j, r);
            else if (r.deJogador() && r == Estado.de(j.server).servindo(j.getStringUUID())) br.aquiaindacresce.gente.Corte.abrir(j, null, r);
            else j.displayClientMessage(Component.literal("Este trono é de " + r.rei + ". Só há um jeito de sentar nele.").withStyle(ChatFormatting.RED), true);
        }
        return InteractionResult.sidedSuccess(n.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level n, BlockPos p, BlockState novo, boolean movido) {
        super.onRemove(s, n, p, novo, movido);
        if (s.is(novo.getBlock()) || !(n instanceof ServerLevel sl)) return;
        Mundo m = Estado.de(sl.getServer());
        Reino r = m.em(p.getX(), p.getZ());
        if (r == null || !r.novo() || r.x != p.getX() || r.y != p.getY() || r.z != p.getZ()) return;
        m.apagar(r.id);
        Poder.anunciar(sl.getServer(), r.nome + " deixou de existir");
    }
}
