package br.aquiaindacresce.maquinas;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vergalhão em pé numa chapa. Machuca qualquer um que pise, e é a única coisa que prende o pé do Colosso. */
public final class ArmadilhaBlock extends Block {
    public static final MapCodec<ArmadilhaBlock> CODEC = simpleCodec(ArmadilhaBlock::new);
    private static final VoxelShape CHAPA = Block.box(0, 0, 0, 16, 1, 16), FORMA = Shapes.or(CHAPA, Block.box(2, 1, 2, 14, 10, 14));

    public ArmadilhaBlock(Properties p) {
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
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter n, BlockPos p, CollisionContext c) {
        return CHAPA;
    }

    @Override
    protected void entityInside(BlockState s, Level n, BlockPos p, Entity e) {
        if (!(e instanceof LivingEntity)) return;
        e.makeStuckInBlock(s, new Vec3(0.3, 0.5, 0.3));
        if (!n.isClientSide && (e.xOld != e.getX() || e.zOld != e.getZ())) e.hurt(n.damageSources().cactus(), 5);
    }
}
