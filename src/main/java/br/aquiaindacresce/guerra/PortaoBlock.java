package br.aquiaindacresce.guerra;

import br.aquiaindacresce.gente.Vigilancia;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Um pedaço do portão fechado de um reino. Quem o põe e tira é a guarda. */
public final class PortaoBlock extends Block {
    /** 0 madeira, 1 sucata, 2 metal: acompanha a muralha. */
    public static final IntegerProperty FEITIO = IntegerProperty.create("feitio", 0, 2);

    public PortaoBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(FEITIO, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FEITIO);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level n, BlockPos p, Player j, BlockHitResult onde) {
        if (j instanceof ServerPlayer x) Vigilancia.bateu(x, p);
        return InteractionResult.sidedSuccess(n.isClientSide);
    }
}
