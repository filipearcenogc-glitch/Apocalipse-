package br.aquiaindacresce.jogo;

import br.aquiaindacresce.mundo.Ilha;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FogueiraMundialBlock extends Block {
    public static final MapCodec<FogueiraMundialBlock> CODEC = simpleCodec(FogueiraMundialBlock::new);
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 7, 16);

    public FogueiraMundialBlock(BlockBehaviour.Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jogador, BlockHitResult alvo) {
        if (nivel.isClientSide || !(jogador instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        Ilha.Fogueira aqui = Fogueiras.em(nivel, pos);
        if (aqui == null) {
            sp.displayClientMessage(Component.translatable("fogueira.aqui_ainda_cresce.solta"), true);
            return InteractionResult.CONSUME;
        }
        if (Fogueiras.descobrir(sp, aqui)) {
            nivel.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.7F);
            sp.sendSystemMessage(Component.translatable("fogueira.aqui_ainda_cresce.descoberta", aqui.nome()));
        }
        MenuDasFogueiras.abrir(sp, aqui, pos);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState estado, Level nivel, BlockPos pos, RandomSource r) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        for (int i = 0; i < 2; i++)
            nivel.addParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, x + (r.nextDouble() - 0.5) * 0.5, y + r.nextDouble(), z + (r.nextDouble() - 0.5) * 0.5, 0, 0.07, 0);
        if (r.nextInt(5) == 0) nivel.addParticle(ParticleTypes.LAVA, x, y, z, r.nextFloat() / 2, 5.0E-5, r.nextFloat() / 2);
        if (r.nextInt(10) == 0) nivel.playLocalSound(x, y, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F + r.nextFloat(), r.nextFloat() * 0.7F + 0.6F, false);
    }
}
