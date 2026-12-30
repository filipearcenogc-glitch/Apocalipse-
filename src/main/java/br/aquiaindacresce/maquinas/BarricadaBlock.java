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

/** Estacas de ferro: dá para atravessar, devagar e sangrando. Fere qualquer um, inclusive você. */
public final class BarricadaBlock extends Block {
    public static final MapCodec<BarricadaBlock> CODEC = simpleCodec(BarricadaBlock::new);

    public BarricadaBlock(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter n, BlockPos p, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState s, Level n, BlockPos p, Entity e) {
        if (!(e instanceof LivingEntity)) return;
        e.makeStuckInBlock(s, new Vec3(0.35, 0.6, 0.35));
        if (!n.isClientSide && (e.xOld != e.getX() || e.zOld != e.getZ())) e.hurt(n.damageSources().cactus(), 2);
    }
}
