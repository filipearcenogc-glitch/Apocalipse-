package br.aquiaindacresce.guerra;

import br.aquiaindacresce.gente.Exercito;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.shapes.VoxelShape;

/** Estandarte de cerco: fincado diante do inimigo, chama a tropa. Clicado, manda avançar. */
public final class EstandarteBlock extends Block {
    private static final VoxelShape FORMA = Block.box(4, 0, 4, 12, 32, 12), BATIDA = Block.box(6, 0, 6, 10, 24, 10);

    public EstandarteBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter n, BlockPos p, CollisionContext c) {
        return FORMA;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter n, BlockPos p, CollisionContext c) {
        return BATIDA;
    }

    @Override
    public void setPlacedBy(Level nivel, BlockPos p, BlockState s, LivingEntity quem, ItemStack item) {
        if (quem instanceof ServerPlayer j && nivel instanceof ServerLevel n && !Exercito.armarCerco(j, p)) n.destroyBlock(p, !j.hasInfiniteMaterials());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level n, BlockPos p, Player quem, BlockHitResult onde) {
        if (quem instanceof ServerPlayer j) Exercito.acampamento(j, p);
        return InteractionResult.sidedSuccess(n.isClientSide);
    }
}
