package br.aquiaindacresce.maquinas;

import br.aquiaindacresce.AquiAindaCresce;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A isca dos Coletores. */
public final class RadioBlock extends Block {
    public static final MapCodec<RadioBlock> CODEC = simpleCodec(RadioBlock::new);
    private static final VoxelShape FORMA = Block.box(3, 0, 5, 13, 8, 11);

    public RadioBlock(Properties p) {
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
    protected InteractionResult useWithoutItem(BlockState s, Level n, BlockPos p, Player j, BlockHitResult alvo) {
        br.aquiaindacresce.mundo.Lugares.Lugar l = br.aquiaindacresce.mundo.Lugares.em(p.getX(), p.getZ());
        if (l != null && l.tipo() == br.aquiaindacresce.mundo.Lugares.Tipo.TORRE && br.aquiaindacresce.jogo.Fogueiras.naIlha(n) && j instanceof net.minecraft.server.level.ServerPlayer s2) {
            br.aquiaindacresce.gente.Socorro.torre(s2, l);
            return InteractionResult.CONSUME;
        }
        if (!n.isClientSide) {
            n.removeBlock(p, false);
            n.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1, 0.6F);
            Block.popResource(n, p, new ItemStack(AquiAindaCresce.RETALHO.get(), 3));
        }
        return InteractionResult.sidedSuccess(n.isClientSide);
    }

    @Override
    public void animateTick(BlockState s, Level n, BlockPos p, RandomSource r) {
        if (r.nextInt(12) != 0) return;
        n.playLocalSound(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.VILLAGER_HURT, SoundSource.BLOCKS, 0.8F, 1.9F, false);
        n.addParticle(ParticleTypes.NOTE, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 0.2, 0, 0);
    }
}
