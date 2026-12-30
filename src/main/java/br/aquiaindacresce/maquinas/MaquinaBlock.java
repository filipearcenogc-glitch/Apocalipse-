package br.aquiaindacresce.maquinas;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Bloco ligado à rede elétrica. LIT quer dizer funcionando. */
public final class MaquinaBlock extends BaseEntityBlock {
    public final Tipo tipo;

    public MaquinaBlock(Tipo tipo, Properties p) {
        super(p);
        this.tipo = tipo;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(p -> new MaquinaBlock(tipo, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BlockStateProperties.LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return new MaquinaBE(p, s);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level n, BlockState s, BlockEntityType<T> t) {
        return n.isClientSide ? null : createTickerHelper(t, Blocos.MAQUINA.get(), MaquinaBE::tique);
    }

    @Override
    public void setPlacedBy(Level n, BlockPos p, BlockState s, LivingEntity quem, ItemStack item) {
        if (quem instanceof Player j && n.getBlockEntity(p) instanceof MaquinaBE m) m.dono(j.getUUID());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level n, BlockPos p, Player j, BlockHitResult alvo) {
        if (j instanceof ServerPlayer sp && n.getBlockEntity(p) instanceof MaquinaBE m) m.usar(sp);
        return InteractionResult.sidedSuccess(n.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level n, BlockPos p, BlockState novo, boolean movido) {
        if (!s.is(novo.getBlock()) && n.getBlockEntity(p) instanceof MaquinaBE m) m.derramar();
        super.onRemove(s, n, p, novo, movido);
    }
}
