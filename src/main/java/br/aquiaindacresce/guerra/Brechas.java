package br.aquiaindacresce.guerra;

import br.aquiaindacresce.gente.Vigilancia;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Reinos;
import br.aquiaindacresce.geracao.GeradorDaIlha;
import br.aquiaindacresce.obras.Material;
import br.aquiaindacresce.obras.Obra;
import br.aquiaindacresce.obras.Planta;
import br.aquiaindacresce.obras.Projeto;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Buracos na muralha dos reinos. Cada material pede uma carga à altura, e o reino conserta o estrago dias depois. */
@net.neoforged.fml.common.EventBusSubscriber(modid = br.aquiaindacresce.AquiAindaCresce.ID)
public final class Brechas {
    private Brechas() {}

    /** O reino leva dois dias para começar o conserto. */
    private static final int CONSERTO = 48000;

    public static String vagaDaObra(String reino) {
        return "r:" + reino + ":obra";
    }

    /** O muro de um reino: o anel de um dos cinco, ou a planta que o construtor seguiu num reino fundado. */
    private record Muro(Reino r, Ilha.Sitio sitio, int tamanho, Map<BlockPos, Block> blocos) {
        double alem(double x, double z) {
            return sitio != null ? Reinos.alemDoMuro(sitio, x, z) : Math.max(Math.abs(x - r.x - 0.5), Math.abs(z - r.z - 0.5)) - tamanho;
        }
    }

    private static Muro muro(ServerLevel n, Reino r) {
        if (!r.novo()) {
            Ilha.Sitio s = Reinos.sitio(r.x, r.z);
            return s == null ? null : new Muro(r, s, 0, null);
        }
        if (r.grau() < 0) return null;
        // O tamanho não fica anotado: vale a planta que mais se parece com o que está de pé.
        Muro melhor = null;
        double nota = 0.4;
        for (int t : new TreeSet<>(List.of(16, 26, 38, Math.max(10, Math.min(38, r.plano - 2))))) for (int plano = 0; plano < (r.plano > 0 ? 2 : 1); plano++) {
            Obra o = new Obra(r.id, Projeto.MURALHA, Math.min(2, r.grau()), t, r.x, r.y, r.z);
            o.plano = plano == 1;
            Map<BlockPos, Block> l = new HashMap<>();
            int de = 0, todos = 0;
            for (Planta.Peca p : Planta.desenhar(o)) if (!p.abrir()) {
                BlockPos b = new BlockPos(p.x(), p.y(), p.z());
                if (!n.isLoaded(b)) continue;
                Block q = GeradorDaIlha.estado(p.bloco()).getBlock();
                todos++;
                if (!n.getBlockState(b).is(q)) continue;
                de++;
                l.put(b, q);
            }
            if (todos < 200 || de / (double) todos <= nota) continue;
            nota = de / (double) todos;
            melhor = new Muro(r, null, t, l);
        }
        return melhor;
    }

    /** Distância do trono ao muro de pé num reino fundado; 0 quando não há. */
    public static int tamanho(ServerLevel n, Reino r) {
        for (Obra o : br.aquiaindacresce.poder.Estado.de(n.getServer()).obras) if (o.reino.equals(r.id) && o.projeto == Projeto.MURALHA) return o.tamanho;
        Muro w = r.novo() ? muro(n, r) : null;
        return w == null ? 0 : w.tamanho;
    }

    /** O pé do muro na direção dada, longe dos portões. Nulo quando não há muro. */
    public static BlockPos ponto(ServerLevel n, Reino r, double rumo) {
        Muro w = muro(n, r);
        if (w == null) return null;
        if (w.sitio != null) {
            List<int[]> portoes = Reinos.entradas(w.sitio);
            for (int k = 0; k < 30; k++) {
                double a = rumo + ((k & 1) == 0 ? 1 : -1) * ((k + 1) / 2) * 0.1, d = 0;
                while (Reinos.alemDoMuro(w.sitio, r.x + Math.cos(a) * d, r.z + Math.sin(a) * d) < 0) d += 0.5;
                int x = (int) Math.round(r.x + Math.cos(a) * d), z = (int) Math.round(r.z + Math.sin(a) * d);
                if (portoes.stream().allMatch(p -> Math.hypot(p[0] - x, p[1] - z) > 13)) return new BlockPos(x, r.y + 2, z);
            }
            return null;
        }
        double lx = r.x + Math.cos(rumo) * w.tamanho * 1.2, lz = r.z + Math.sin(rumo) * w.tamanho * 1.2;
        BlockPos melhor = null;
        double nota = Double.MAX_VALUE;
        for (BlockPos p : w.blocos.keySet()) {
            int ax = Math.abs(p.getX() - r.x), az = Math.abs(p.getZ() - r.z), lado = Math.min(ax, az);
            if (Math.max(ax, az) != w.tamanho || lado < 5 || lado > w.tamanho - 6) continue;
            // Entre os mais próximos, o mais baixo da coluna.
            double d = Math.hypot(p.getX() - lx, p.getZ() - lz) * 100 + p.getY();
            if (d < nota) {
                nota = d;
                melhor = p;
            }
        }
        return melhor == null ? null : melhor.above();
    }

    /** Um estouro perto de uma muralha. Rompe -1 só machuca o portão. */
    public static void estouro(ServerLevel n, LivingEntity quem, Vec3 onde, int noPortao, int rompe) {
        Mundo m = Estado.de(n.getServer());
        for (Reino r : m.reinos.values()) {
            if (Math.hypot(onde.x - r.x, onde.z - r.z) > r.raio + 60 || r.novo() && rompe < 0) continue;
            Muro w = muro(n, r);
            if (w == null || Math.abs(w.alem(onde.x, onde.z)) > 7) continue;
            // Quem é de casa não derruba a própria casa sem querer.
            if (quem instanceof ServerPlayer j && m.daCasa(j.getStringUUID(), r.id) || quem instanceof br.aquiaindacresce.gente.Sobrevivente x && x.reino.equals(r.id) || quem instanceof Maquina q && q.reino.equals(r.id)) return;
            if (w.sitio != null && Vigilancia.ferirPortao(n, m, r, w.sitio, onde, noPortao)) return;
            if (rompe < 0) return;
            ServerPlayer j = quem instanceof ServerPlayer x ? x : null;
            if (rompe < r.grau()) {
                if (j != null) j.sendSystemMessage(Component.literal("A muralha de " + r.nome + " é de " + (r.grau() == 1 ? "sucata" : "metal") + " e nem rachou. Use uma carga " + (r.grau() == 1 ? "perfurante" : "térmica") + ".").withStyle(ChatFormatting.RED));
            } else {
                int q = abrir(n, m, w, BlockPos.containing(onde), 3 + (rompe > r.grau() ? 1 : 0), true);
                if (q > 0 && j != null) j.sendSystemMessage(Component.literal("Brecha aberta na muralha de " + r.nome + "! A tropa pode entrar por ela sem carros." + (r.deJogador() ? "" : " Eles consertam em 2 dias.")).withStyle(ChatFormatting.GOLD));
            }
            // Ninguém dorme com um barulho desses.
            if (j != null) Vigilancia.alarme(n, m, r, j);
            return;
        }
    }

    /** Estoura o muro naquele ponto, com a carga que este reino tiver. Devolve quantos blocos caíram. */
    public static int estourar(ServerLevel n, Mundo m, Reino r, BlockPos onde, boolean barulho) {
        Muro w = muro(n, r);
        return w == null ? 0 : abrir(n, m, w, onde, 3, barulho);
    }

    /** O que outro reino estourou enquanto ninguém olhava aparece quando alguém chega. */
    public static void pendente(ServerLevel n, Mundo m, Reino r, boolean barulho) {
        String e = m.estouros.get(r.id);
        if (e == null) return;
        Reino de = m.reinos.get(e.split("\\|")[0]);
        BlockPos b = ponto(n, r, de == null ? 1 : Math.atan2(de.z - r.z, de.x - r.x));
        if (b != null && !(n.isLoaded(b.offset(-12, 0, -12)) && n.isLoaded(b.offset(12, 0, 12)) && n.isLoaded(b.offset(-12, 0, 12)) && n.isLoaded(b.offset(12, 0, -12)))) return;
        m.estouros.remove(r.id);
        if (b == null || estourar(n, m, r, b, barulho) == 0) r.brecha = m.brechas.containsKey(r.id);
    }

    /** Abre um túnel que atravessa a muralha de lado a lado, na altura de uma pessoa. */
    private static int abrir(ServerLevel n, Mundo m, Muro w, BlockPos centro, int raio, boolean barulho) {
        Reino r = w.r;
        double fx = centro.getX() - r.x, fz = centro.getZ() - r.z, f = Math.hypot(fx, fz);
        if (w.sitio == null) {
            // Muro reto: o túnel também.
            boolean x = Math.abs(fx) > Math.abs(fz);
            fx = x ? f : 0;
            fz = x ? 0 : f;
        }
        fx /= f;
        fz /= f;
        int base = w.sitio != null ? r.y + 1 : centro.getY() - 2;
        List<String> l = m.brechas.computeIfAbsent(r.id, k -> new ArrayList<>());
        int q = 0;
        for (BlockPos p : BlockPos.betweenClosed(centro.getX() - 11, base, centro.getZ() - 11, centro.getX() + 11, Math.max(base + raio, centro.getY() + raio), centro.getZ() + 11)) {
            double dx = p.getX() - centro.getX(), dz = p.getZ() - centro.getZ(), lado = Math.abs(-dx * fz + dz * fx), alto = Math.max(0, p.getY() - Math.max(base + 1, centro.getY()));
            if (Math.hypot(lado, alto) > raio - 0.4 + n.getRandom().nextDouble() * 0.6 || Math.abs(w.alem(p.getX() + (w.sitio == null ? 0.5 : 0), p.getZ() + (w.sitio == null ? 0.5 : 0))) > 6) continue;
            BlockState b = n.getBlockState(p);
            if (b.isAir() || b.hasBlockEntity() || b.getDestroySpeed(n, p) < 0 || !b.getFluidState().isEmpty()) continue;
            // Em reino fundado só cai o que é do muro. O que a pessoa encostou nele fica.
            if (w.blocos != null && !b.is(w.blocos.getOrDefault(p, Blocks.AIR))) continue;
            l.add(p.getX() + "|" + p.getY() + "|" + p.getZ() + "|" + BlockStateParser.serialize(b));
            n.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            if (barulho && q % 6 == 0) n.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 12, 0.5, 0.5, 0.5, 0.2);
            q++;
        }
        if (q == 0) {
            if (l.isEmpty()) m.brechas.remove(r.id);
            return 0;
        }
        if (barulho) {
            n.playSound(null, centro, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8, 0.5F);
            n.sendParticles(ParticleTypes.EXPLOSION_EMITTER, centro.getX() + 0.5, centro.getY() + 0.5, centro.getZ() + 0.5, 1, 0, 0, 0, 0);
        }
        // Reino fundado espera o dono mandar. Os outros se viram.
        m.vagas.put(vagaDaObra(r.id), r.novo() && r.deJogador() ? Long.MAX_VALUE : n.getGameTime() + CONSERTO);
        r.brecha = true;
        return q;
    }

    /** Material para fechar tudo de uma vez. */
    public static int custo(Mundo m, Reino r) {
        return (m.brechas.getOrDefault(r.id, List.of()).size() + Planta.BLOCOS_POR_UNIDADE - 1) / Planta.BLOCOS_POR_UNIDADE;
    }

    public static boolean emConserto(ServerLevel n, Mundo m, Reino r) {
        return m.brechas.containsKey(r.id) && m.vagas.getOrDefault(vagaDaObra(r.id), 0L) <= n.getGameTime();
    }

    /** O dono manda fechar já, com o que há no depósito. Nulo quando deu certo. */
    public static String mandarConsertar(ServerLevel n, Mundo m, Reino r) {
        if (!m.brechas.containsKey(r.id)) return "A muralha está inteira.";
        if (emConserto(n, m, r)) return "Já estão consertando.";
        if (br.aquiaindacresce.gente.Defesa.sobAtaque(r)) return "Ninguém conserta muro debaixo de tiro. Primeiro acabe com eles.";
        Material t = Material.values()[Math.max(0, Math.min(2, r.grau()))];
        if (!r.gastar(t, custo(m, r))) return "Precisa de " + custo(m, r) + " de " + t.nome + " no depósito.";
        m.vagas.put(vagaDaObra(r.id), 0L);
        return null;
    }

    /** Conserta um pedaço por segundo, de baixo para cima, sem fechar ninguém dentro da parede. */
    public static void consertar(ServerLevel n, Mundo m, Reino r) {
        List<String> l = m.brechas.get(r.id);
        if (l == null || m.vagas.getOrDefault(vagaDaObra(r.id), 0L) > n.getGameTime() || br.aquiaindacresce.gente.Defesa.sobAtaque(r)) return;
        for (int i = 0; i < (r.novo() ? 4 : 24) && !l.isEmpty(); i++) if (!repor(n, l, 0, i == 0, null)) return;
        fechou(m, r, l);
    }

    private static void fechou(Mundo m, Reino r, List<String> l) {
        if (!l.isEmpty()) return;
        m.brechas.remove(r.id);
        m.vagas.remove(vagaDaObra(r.id));
        r.brecha = m.estouros.containsKey(r.id);
    }

    private static BlockPos lugar(String s) {
        String[] c = s.split("\\|", 4);
        return new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
    }

    /** Devolve false quando alguém está no meio ou o lugar não está carregado. */
    private static boolean repor(ServerLevel n, List<String> l, int i, boolean som, LivingEntity quem) {
        BlockPos p = lugar(l.get(i));
        if (!n.isLoaded(p) || !n.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(quem == null ? 1.5 : 0)).isEmpty()) return false;
        String b = l.remove(i).split("\\|", 4)[3];
        BlockState e;
        try {
            e = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), b, false).blockState();
        } catch (CommandSyntaxException x) {
            // Bloco que não existe mais no jogo: fica o buraco, mas o resto do muro volta.
            e = br.aquiaindacresce.AquiAindaCresce.SUCATA.get().defaultBlockState();
        }
        if (n.getBlockState(p).canBeReplaced()) n.setBlock(p, e, 2);
        if (som) n.playSound(null, p, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5F, 0.8F);
        if (som) n.sendParticles(ParticleTypes.CRIT, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.1);
        return true;
    }

    /** O item serve para tapar buraco neste muro? Devolve quantos blocos cada um fecha. */
    private static int rende(ItemStack s, int grau) {
        return switch (grau) {
            case 0 -> s.is(ItemTags.LOGS) ? 8 : s.is(ItemTags.PLANKS) ? 2 : 0;
            case 1 -> s.is(br.aquiaindacresce.AquiAindaCresce.SUCATA.get().asItem()) ? 8 : s.is(br.aquiaindacresce.AquiAindaCresce.RETALHO.get()) ? 2 : 0;
            default -> s.is(net.minecraft.world.item.Items.IRON_INGOT) ? 8 : s.is(br.aquiaindacresce.AquiAindaCresce.CHAPA.get().asItem()) ? 4 : 0;
        };
    }

    /** Com a mão: material na mão e botão direito na beira do buraco. Agachado, o bloco é posto do jeito comum. */
    @net.neoforged.bus.api.SubscribeEvent
    public static void clicou(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.isShiftKeyDown() || e.isCanceled()) return;
        Mundo m = Estado.de(j.server);
        if (m.brechas.isEmpty() || !br.aquiaindacresce.jogo.Fogueiras.naIlha(j.serverLevel())) return;
        for (Map.Entry<String, List<String>> q : m.brechas.entrySet()) {
            Reino r = m.reinos.get(q.getKey());
            if (r == null || !m.daCasa(j.getStringUUID(), r.id) || Math.hypot(e.getPos().getX() - r.x, e.getPos().getZ() - r.z) > r.raio + 30) continue;
            int cabem = rende(e.getItemStack(), Math.max(0, r.grau())), feitos = 0;
            if (cabem == 0) continue;
            List<String> l = q.getValue();
            while (feitos < cabem && !l.isEmpty()) {
                int perto = -1;
                double d = 4.5 * 4.5;
                for (int i = 0; i < l.size(); i++) {
                    double v = lugar(l.get(i)).distSqr(e.getPos());
                    if (v < d && vago(j, l.get(i))) {
                        d = v;
                        perto = i;
                    }
                }
                if (perto < 0 || !repor(j.serverLevel(), l, perto, feitos == 0, j)) break;
                feitos++;
            }
            if (feitos == 0) continue;
            if (!j.getAbilities().instabuild) e.getItemStack().shrink(1);
            j.swing(e.getHand(), true);
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            e.setCanceled(true);
            j.displayClientMessage(Component.literal(l.isEmpty() ? "A muralha está inteira de novo" : "Faltam " + l.size() + " blocos na muralha").withStyle(l.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.YELLOW), true);
            if (l.isEmpty() && !r.dono.equals(j.getStringUUID())) m.mudarRespeito(j.getStringUUID(), r.id, 5);
            fechou(m, r, l);
            return;
        }
    }

    /** Dá para repor este bloco agora, sem ninguém no meio? */
    private static boolean vago(ServerPlayer j, String s) {
        BlockPos p = lugar(s);
        return j.serverLevel().isLoaded(p) && j.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty();
    }

    static boolean portao(BlockState b) {
        return b.is(Blocos.PORTAO.get());
    }
}
