package br.aquiaindacresce.guerra;

import br.aquiaindacresce.gente.Vigilancia;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Reinos;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Buracos na muralha dos reinos. Cada material pede uma carga à altura, e o reino conserta o estrago dias depois. */
public final class Brechas {
    private Brechas() {}

    /** O reino leva dois dias para começar o conserto. */
    private static final int CONSERTO = 48000;

    public static String vagaDaObra(String reino) {
        return "r:" + reino + ":obra";
    }

    /** Um estouro perto de uma muralha. Rompe -1 só machuca o portão. */
    public static void estouro(ServerLevel n, LivingEntity quem, Vec3 onde, int noPortao, int rompe) {
        Mundo m = Estado.de(n.getServer());
        for (Reino r : m.reinos.values()) {
            Ilha.Sitio s = r.novo() ? null : Reinos.sitio(r.x, r.z);
            if (s == null || Math.abs(Reinos.alemDoMuro(s, onde.x, onde.z)) > 7) continue;
            // Quem é de casa não derruba a própria casa sem querer.
            if (quem instanceof ServerPlayer j && m.daCasa(j.getStringUUID(), r.id) || quem instanceof br.aquiaindacresce.gente.Sobrevivente x && x.reino.equals(r.id) || quem instanceof Maquina q && q.reino.equals(r.id)) return;
            if (Vigilancia.ferirPortao(n, m, r, s, onde, noPortao)) return;
            if (rompe < 0) return;
            ServerPlayer j = quem instanceof ServerPlayer x ? x : null;
            if (rompe < r.muralhaPronta) {
                if (j != null) j.sendSystemMessage(Component.literal("A muralha de " + r.nome + " é de " + (r.muralhaPronta == 1 ? "sucata" : "metal") + " e nem rachou. Use uma carga " + (r.muralhaPronta == 1 ? "perfurante" : "térmica") + ".").withStyle(ChatFormatting.RED));
            } else {
                int q = abrir(n, m, r, s, BlockPos.containing(onde), 3 + (rompe > r.muralhaPronta ? 1 : 0));
                if (q > 0 && j != null) j.sendSystemMessage(Component.literal("Brecha aberta na muralha de " + r.nome + "! A tropa pode entrar por ela sem carros. Eles consertam em 2 dias.").withStyle(ChatFormatting.GOLD));
            }
            // Ninguém dorme com um barulho desses.
            if (j != null) Vigilancia.alarme(n, m, r, j);
            return;
        }
    }

    /** Abre um túnel que atravessa a muralha de lado a lado, na altura de uma pessoa. */
    public static int abrir(ServerLevel n, Mundo m, Reino r, Ilha.Sitio s, BlockPos centro, int raio) {
        double fx = centro.getX() - r.x, fz = centro.getZ() - r.z, f = Math.hypot(fx, fz);
        fx /= f;
        fz /= f;
        List<String> l = m.brechas.computeIfAbsent(r.id, k -> new ArrayList<>());
        int q = 0;
        for (BlockPos p : BlockPos.betweenClosed(centro.getX() - 11, r.y + 1, centro.getZ() - 11, centro.getX() + 11, Math.max(r.y + 1 + raio, centro.getY() + raio), centro.getZ() + 11)) {
            double dx = p.getX() - centro.getX(), dz = p.getZ() - centro.getZ(), lado = Math.abs(-dx * fz + dz * fx), alto = Math.max(0, p.getY() - Math.max(r.y + 2, centro.getY()));
            if (Math.hypot(lado, alto) > raio - 0.4 + n.getRandom().nextDouble() * 0.6 || Math.abs(Reinos.alemDoMuro(s, p.getX(), p.getZ())) > 6) continue;
            BlockState b = n.getBlockState(p);
            if (b.isAir() || b.hasBlockEntity() || b.getDestroySpeed(n, p) < 0 || !b.getFluidState().isEmpty()) continue;
            l.add(p.getX() + "|" + p.getY() + "|" + p.getZ() + "|" + BlockStateParser.serialize(b));
            n.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            if (q++ % 6 == 0) n.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 12, 0.5, 0.5, 0.5, 0.2);
        }
        if (q == 0) {
            if (l.isEmpty()) m.brechas.remove(r.id);
            return 0;
        }
        n.playSound(null, centro, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8, 0.5F);
        m.vagas.put(vagaDaObra(r.id), n.getGameTime() + CONSERTO);
        r.brecha = true;
        return q;
    }

    /** Conserta um pedaço por segundo, de baixo para cima, sem fechar ninguém dentro da parede. */
    public static void consertar(ServerLevel n, Mundo m, Reino r) {
        List<String> l = m.brechas.get(r.id);
        if (l == null || m.vagas.getOrDefault(vagaDaObra(r.id), 0L) > n.getGameTime()) return;
        for (int i = 0; i < 24 && !l.isEmpty(); i++) {
            String[] c = l.get(0).split("\\|", 4);
            BlockPos p = new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
            if (!n.isLoaded(p) || !n.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p).inflate(1.5)).isEmpty()) return;
            l.remove(0);
            try {
                if (n.getBlockState(p).canBeReplaced()) n.setBlock(p, BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), c[3], false).blockState(), 2);
            } catch (CommandSyntaxException e) {
                // Bloco que não existe mais no jogo: fica o buraco, mas o resto do muro volta.
                n.setBlock(p, br.aquiaindacresce.AquiAindaCresce.SUCATA.get().defaultBlockState(), 2);
            }
            if (i == 0) n.playSound(null, p, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5F, 0.8F);
        }
        if (!l.isEmpty()) return;
        m.brechas.remove(r.id);
        m.vagas.remove(vagaDaObra(r.id));
        r.brecha = false;
    }

    static boolean portao(BlockState b) {
        return b.is(Blocos.PORTAO.get());
    }
}
