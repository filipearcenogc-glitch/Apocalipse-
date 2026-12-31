package br.aquiaindacresce.maquinas;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bolso;
import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** O miolo de todas as máquinas. */
public final class MaquinaBE extends BlockEntity {
    private static final int CHEIO = 512;

    private UUID dono;
    /** Gerador: segundos de combustível. Torreta: balas. */
    private int carga;
    private int polvora, cobre, sucata, saida, receita, progresso;
    private boolean energia;
    /** Nível do reino de jogador onde a fábrica está; zero fora de um. */
    private int reino;

    public MaquinaBE(BlockPos p, BlockState s) {
        super(Blocos.MAQUINA.get(), p, s);
    }

    private Tipo tipo() {
        return ((MaquinaBlock) getBlockState().getBlock()).tipo;
    }

    public void dono(UUID u) {
        dono = u;
        setChanged();
    }

    private Item produto() {
        return switch (receita) { case 0 -> Armas.LEVE.get(); case 1 -> Armas.PESADA.get(); default -> Armas.CARTUCHO.get(); };
    }

    private int medirReino(ServerLevel n) {
        br.aquiaindacresce.poder.Reino r = Estado.de(n.getServer()).em(worldPosition.getX(), worldPosition.getZ());
        return r != null && r.deJogador() ? r.nivel : 0;
    }

    private int pede() {
        return br.aquiaindacresce.poder.Oficina.nivel(br.aquiaindacresce.guerra.Bancada.nome(produto()));
    }

    private int rende() {
        return switch (receita) { case 0 -> 10; case 1 -> 6; default -> 4; };
    }

    public static void tique(Level nivel, BlockPos p, BlockState s, MaquinaBE m) {
        ServerLevel n = (ServerLevel) nivel;
        long t = n.getGameTime() + p.asLong();
        if (Math.floorMod(t, 20) == 0) m.segundo(n, p, s);
        if (!m.energia) return;
        if (m.tipo() == Tipo.TORRETA && Math.floorMod(t, 8) == 0) m.atirar(n, p);
        if (m.tipo() == Tipo.CERCA && Math.floorMod(t, 10) == 0)
            for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(0.35), m::inimigo)) {
                e.hurt(n.damageSources().lightningBolt(), 4);
                n.playSound(null, p, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4F, 2);
                n.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 0.8, e.getZ(), 8, 0.3, 0.4, 0.3, 0.1);
            }
        if (m.tipo() == Tipo.FABRICA && m.reino >= m.pede() && m.polvora > 0 && m.cobre > 0 && m.sucata > 0 && m.saida + m.rende() <= CHEIO && ++m.progresso >= br.aquiaindacresce.poder.Oficina.lote(m.reino)) {
            m.progresso = 0;
            m.polvora--;
            m.cobre--;
            m.sucata--;
            m.saida += m.rende();
            n.playSound(null, p, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.4F, 1.3F);
            m.setChanged();
        }
    }

    private void segundo(ServerLevel n, BlockPos p, BlockState s) {
        boolean liga;
        switch (tipo()) {
            case GERADOR -> {
                liga = carga > 0;
                if (liga) {
                    carga--;
                    setChanged();
                    n.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0.01);
                    if (carga % 3 == 0) n.playSound(null, p, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.12F, 0.6F);
                }
            }
            case SOLAR -> liga = n.isDay() && !n.isRaining() && n.canSeeSky(p.above());
            default -> {
                // Conferir a rede inteira custa caro; a cada 2 segundos basta.
                if (Math.floorMod(n.getGameTime() / 20 + p.asLong(), 2) == 0) {
                    energia = Energia.medir(n, p).basta();
                    if (tipo() == Tipo.FABRICA) reino = medirReino(n);
                }
                liga = energia;
            }
        }
        if (s.getValue(BlockStateProperties.LIT) != liga) n.setBlock(p, s.setValue(BlockStateProperties.LIT, liga), 3);
    }

    /** Dono, aliados dele e soldados do reino dele nunca são alvo. */
    private boolean inimigo(LivingEntity e) {
        if (!e.isAlive()) return false;
        if (e instanceof Monster) return true;
        if (dono == null) return false;
        Mundo m = Estado.de(((ServerLevel) level).getServer());
        String id = dono.toString();
        if (e instanceof Player j) return !j.isCreative() && !j.isSpectator() && !j.getUUID().equals(dono) && m.relacao(Mundo.chave(id), Mundo.chave(j.getStringUUID())) == -1;
        if (!(e instanceof Sobrevivente s) || s.rendido || s.papel == Papel.PRISIONEIRO) return false;
        if (s.traidor || s.papel.bandido()) return true;
        if (s.papel == Papel.ALIADO) return s.senhor != null && m.relacao(Mundo.chave(id), Mundo.chave(s.senhor.toString())) == -1;
        return s.papel.deReino() && m.hostil(s.reino, id);
    }

    private void atirar(ServerLevel n, BlockPos p) {
        if (carga <= 0) return;
        Vec3 cano = new Vec3(p.getX() + 0.5, p.getY() + 1.15, p.getZ() + 0.5);
        LivingEntity alvo = null;
        double perto = 24 * 24;
        for (LivingEntity e : n.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(24, 12, 24), this::inimigo)) {
            double d = e.distanceToSqr(cano);
            if (d < perto && n.clip(new ClipContext(cano, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS) {
                perto = d;
                alvo = e;
            }
        }
        if (alvo == null) return;
        carga--;
        setChanged();
        alvo.invulnerableTime = 0;
        alvo.hurt(n.damageSources().source(Arma.BALA), 5);
        n.sendParticles(ParticleTypes.SMALL_FLAME, cano.x, cano.y, cano.z, 3, 0.05, 0.05, 0.05, 0.02);
        n.playSound(null, p, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.BLOCKS, 1.4F, 1.9F);
    }

    // ---------------------------------------------------------------- mãos

    private static void avisar(ServerPlayer j, String t, ChatFormatting c) {
        j.displayClientMessage(Component.literal(t).withStyle(c), true);
    }

    public void usar(ServerPlayer j) {
        ServerLevel n = j.serverLevel();
        ItemStack mao = j.getMainHandItem();
        switch (tipo()) {
            case GERADOR -> {
                int vale = mao.is(Items.COAL) || mao.is(Items.CHARCOAL) ? 120 : mao.is(Items.COAL_BLOCK) ? 1100 : 0;
                if (vale > 0) {
                    int q = j.isShiftKeyDown() ? mao.getCount() : 1;
                    mao.shrink(q);
                    carga += vale * q;
                }
                Energia.Rede r = Energia.medir(n, worldPosition);
                avisar(j, "Combustível: " + carga / 60 + " min " + carga % 60 + " s | Rede: " + r.gasta() + "/" + r.fornece(), carga > 0 ? ChatFormatting.GREEN : ChatFormatting.RED);
            }
            case FABRICA -> {
                int q = j.isShiftKeyDown() ? mao.getCount() : 1;
                if (mao.is(Items.GUNPOWDER)) {
                    polvora += q;
                    mao.shrink(q);
                } else if (mao.is(Items.COPPER_INGOT)) {
                    cobre += q;
                    mao.shrink(q);
                } else if (mao.is(AquiAindaCresce.RETALHO.get())) {
                    sucata += q;
                    mao.shrink(q);
                } else if (mao.isEmpty() && j.isShiftKeyDown() && saida == 0) {
                    receita = (receita + 1) % 3;
                    progresso = 0;
                } else if (saida > 0) {
                    Bolso.dar(j, produto(), saida);
                    saida = 0;
                }
                reino = medirReino(n);
                boolean sabe = reino >= pede();
                avisar(j, (energia ? "" : "SEM ENERGIA | ") + (sabe ? "" : reino == 0 ? "SÓ TRABALHA DENTRO DO SEU REINO | " : "PEDE " + br.aquiaindacresce.poder.Reino.nomeDoNivel(pede()).toUpperCase() + " | ") + "Faz: " + new ItemStack(produto()).getHoverName().getString() + " | Pólvora " + polvora + ", cobre " + cobre + ", sucata " + sucata + " | Pronta: " + saida,
                        energia && sabe ? ChatFormatting.WHITE : ChatFormatting.RED);
            }
            case TORRETA -> {
                if (mao.is(Armas.LEVE.get())) {
                    carga += mao.getCount();
                    mao.shrink(mao.getCount());
                }
                avisar(j, (energia ? "" : "SEM ENERGIA | ") + "Balas: " + carga, energia && carga > 0 ? ChatFormatting.GREEN : ChatFormatting.RED);
            }
            case SOLAR -> avisar(j, getBlockState().getValue(BlockStateProperties.LIT) ? "Gerando 2 de energia" : "Sem sol", ChatFormatting.WHITE);
            default -> {
                Energia.Rede r = Energia.medir(n, worldPosition);
                avisar(j, "Rede: usa " + r.gasta() + ", tem " + r.fornece(), r.basta() ? ChatFormatting.GREEN : ChatFormatting.RED);
            }
        }
        setChanged();
    }

    /** Ao quebrar, devolve o que estava dentro. */
    void derramar() {
        cair(Items.GUNPOWDER, polvora);
        cair(Items.COPPER_INGOT, cobre);
        cair(AquiAindaCresce.RETALHO.get(), sucata);
        cair(produto(), saida);
        if (tipo() == Tipo.TORRETA) cair(Armas.LEVE.get(), carga);
    }

    private void cair(Item i, int q) {
        while (q > 0) {
            int k = Math.min(64, q);
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), new ItemStack(i, k));
            q -= k;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (dono != null) t.putUUID("Dono", dono);
        t.putIntArray("Dados", new int[] {carga, polvora, cobre, sucata, saida, receita, progresso});
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        dono = t.hasUUID("Dono") ? t.getUUID("Dono") : null;
        int[] d = t.getIntArray("Dados");
        if (d.length < 7) return;
        carga = d[0];
        polvora = d[1];
        cobre = d[2];
        sucata = d[3];
        saida = d[4];
        receita = d[5];
        progresso = d[6];
    }
}
