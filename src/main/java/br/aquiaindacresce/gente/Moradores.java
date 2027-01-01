package br.aquiaindacresce.gente;

import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Gente que só mora no reino: de dia na horta ou na praça, no fim da tarde em volta do fogo, de noite dentro de casa. */
public final class Moradores {
    private Moradores() {}

    /** Horta, fogo e cama achados num reino, e quando foram procurados. */
    private record Pontos(List<BlockPos> hortas, List<BlockPos> fogos, List<BlockPos> camas, long quando) {}

    /** Gente a mais na praça conforme o nível do reino, more onde morar. */
    private static final int[] PRACA = {0, 1, 2, 4, 6};

    private static final Map<String, Pontos> PONTOS = new HashMap<>();

    public static void zerar() {
        PONTOS.clear();
    }

    private static Pontos pontos(ServerLevel n, Reino r) {
        Pontos p = PONTOS.get(r.id);
        if (p != null && n.getGameTime() - p.quando < 1200 && n.getGameTime() >= p.quando) return p;
        p = new Pontos(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), n.getGameTime());
        int m = Math.min(r.raio, 44);
        for (BlockPos q : BlockPos.betweenClosed(r.x - m, r.y - 3, r.z - m, r.x + m, r.y + 5, r.z + m)) {
            if (!n.isLoaded(q)) continue;
            BlockState b = n.getBlockState(q);
            if (b.is(Blocks.FARMLAND)) p.hortas.add(q.above());
            else if (b.is(BlockTags.CAMPFIRES)) p.fogos.add(q.immutable());
            else if (b.is(Blocks.HAY_BLOCK) || b.is(BlockTags.BEDS)) p.camas.add(q.immutable());
        }
        PONTOS.put(r.id, p);
        return p;
    }

    /** Duas pessoas por casa erguida. Os cinco reinos já têm povo. */
    static void segundo(ServerLevel n, Mundo m, Reino r, String c) {
        if (br.aquiaindacresce.obras.Terreno.pendente(r)) return;
        int quantos = r.novo() ? r.deJogador() ? Math.min(14, r.casas * 2 + PRACA[Math.max(0, Math.min(5, r.nivel) - 1)]) : 0 : Math.min(14, 7 + Math.max(0, r.nivel - 3) * 2 + r.era);
        for (int i = 0; i < quantos; i++) {
            String k = c + "povo" + i;
            if (!Populacao.aberta(n, m, k)) continue;
            double a = i * 2.39996 + 0.7, d = r.novo() ? 9 : 19 + i % 3 * 3;
            Populacao.ocupar(n, m, k, r.x + (int) (Math.cos(a) * d), r.y + (r.novo() ? 0 : 1), r.z + (int) (Math.sin(a) * d), 44, m.vagas.containsKey(k) ? 16 : 0, Gentes.SOBREVIVENTE.get(), s -> s.preparar(Papel.MORADOR, r.id));
        }
        if (r.novo() && r.deJogador() && r.casas > 0) fogueira(n, m, r, c);
    }

    /** Onde há casa há gente, e onde há gente alguém acende um fogo. */
    private static void fogueira(ServerLevel n, Mundo m, Reino r, String c) {
        String k = c + "fogo";
        long h = n.getDayTime() % 24000;
        boolean acesa = h >= 10500 && h < 22500;
        if (!m.vagas.containsKey(k)) {
            if (!pontos(n, r).fogos.isEmpty()) return;
            BlockPos b = Populacao.praca(n, r.x - 6, r.y, r.z + 8, 1);
            if (b == null || Math.abs(b.getY() - r.y) > 2) return;
            n.setBlock(b, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, acesa), 3);
            m.vagas.put(k, b.asLong());
            PONTOS.remove(r.id);
            return;
        }
        BlockPos b = BlockPos.of(m.vagas.get(k));
        if (!n.isLoaded(b)) return;
        BlockState s = n.getBlockState(b);
        if (s.is(Blocks.CAMPFIRE) && s.getValue(CampfireBlock.LIT) != acesa) n.setBlock(b, s.setValue(CampfireBlock.LIT, acesa), 3);
    }

    enum Hora { TRABALHO, FOGO, CASA }

    static Hora hora(ServerLevel n) {
        long h = n.getDayTime() % 24000;
        return h < 10500 || h >= 23500 ? Hora.TRABALHO : h < 14500 ? Hora.FOGO : Hora.CASA;
    }

    /** Aonde esta pessoa vai agora. */
    static BlockPos destino(ServerLevel n, Sobrevivente s, Reino r) {
        Pontos p = pontos(n, r);
        int eu = Math.floorMod(s.jeito(), 997);
        return switch (hora(n)) {
            // De dez em dez segundos, outro pé de trigo.
            case TRABALHO -> p.hortas.isEmpty() || !r.novo() && eu % 2 == 0 ? volta(r, s.getRandom().nextInt(1000), 7, 22) : p.hortas.get((int) ((eu * 31L + n.getGameTime() / 200) % p.hortas.size()));
            case FOGO -> {
                BlockPos f = p.fogos.isEmpty() ? new BlockPos(r.x, r.y + (r.novo() ? 0 : 1), r.z + 9) : p.fogos.get(p.fogos.size() > 2 ? eu % p.fogos.size() : 0);
                double a = eu * 0.9;
                yield f.offset((int) Math.round(Math.cos(a) * 2.6), 0, (int) Math.round(Math.sin(a) * 2.6));
            }
            case CASA -> p.camas.isEmpty() ? s.getRestrictCenter() : p.camas.get(eu % p.camas.size());
        };
    }

    private static BlockPos volta(Reino r, int sorte, int de, int ate) {
        double a = sorte * 0.137, d = de + sorte % (ate - de);
        return new BlockPos(r.x + (int) (Math.cos(a) * d), r.y + (r.novo() ? 0 : 1), r.z + (int) (Math.sin(a) * d));
    }

    /** Vive o dia. Aliado que não está seguindo ninguém também vai para o fogo no fim da tarde. */
    static final class Rotina extends Goal {
        private final Sobrevivente s;
        private BlockPos onde;
        private int relogio;

        Rotina(Sobrevivente s) {
            this.s = s;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private Reino reino() {
            if (!(s.level() instanceof ServerLevel n) || s.getTarget() != null || s.rendido) return null;
            if (s.papel == Papel.MORADOR) return s.mundo().reinos.get(s.reino);
            if (s.papel != Papel.ALIADO || s.seguindo || s.construtor || s.traidor || s.senhor == null || hora(n) != Hora.FOGO) return null;
            Reino r = s.mundo().reinoDe(s.senhor.toString());
            return r != null && r.contem(s.getX(), s.getZ()) ? r : null;
        }

        @Override
        public boolean canUse() {
            if (relogio-- > 0) return false;
            relogio = 40;
            return reino() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return reino() != null;
        }

        @Override
        public void start() {
            relogio = 0;
        }

        @Override
        public void stop() {
            relogio = 20;
            s.getNavigation().stop();
        }

        @Override
        public void tick() {
            ServerLevel n = (ServerLevel) s.level();
            if (relogio-- <= 0) {
                Reino r = reino();
                if (r == null) return;
                relogio = 160 + s.getRandom().nextInt(80);
                onde = destino(n, s, r);
                s.getNavigation().moveTo(onde.getX() + 0.5, onde.getY(), onde.getZ() + 0.5, 0.75);
                return;
            }
            if (onde == null || s.distanceToSqr(onde.getX() + 0.5, onde.getY(), onde.getZ() + 0.5) > 6) return;
            s.getLookControl().setLookAt(onde.getX() + 0.5, onde.getY(), onde.getZ() + 0.5);
            // Mão na terra: a planta agradece.
            if (hora(n) == Hora.TRABALHO && relogio % 40 == 0 && n.getBlockState(onde).getBlock() instanceof CropBlock t) {
                s.swing(InteractionHand.MAIN_HAND);
                BlockState b = n.getBlockState(onde);
                if (!t.isMaxAge(b) && s.getRandom().nextInt(6) == 0) n.setBlock(onde, t.getStateForAge(t.getAge(b) + 1), 2);
            }
        }
    }

    static void conversa(ServerPlayer j, Sobrevivente s) {
        Reino r = s.mundo().reinos.get(s.reino);
        ServerLevel n = j.serverLevel();
        String[] l = r != null && r.tensao > 60 ? new String[] {"Aqui as paredes escutam.", "Eu não disse nada. Você não ouviu nada.", "Muda de rei, muda de fome."}
                : r != null && r.comida < 20 ? new String[] {"Hoje a sopa foi água com sal.", "Meu filho dormiu sem comer.", "Sem comida, muro nenhum segura a gente."}
                : switch (hora(n)) {
                    case TRABALHO -> new String[] {"Essa terra ainda dá alguma coisa, se a gente insistir.", "Antes eu vendia seguro. Agora planto trigo.", "Muito serviço, pouca enxada."};
                    case FOGO -> new String[] {"Senta. O fogo é de todos.", "Conta uma história de antes. Qualquer uma.", "Enquanto tiver fogo aceso, ainda é casa."};
                    case CASA -> new String[] {"Shh. Tem criança dormindo.", "Tranca a porta quando sair.", "De noite eu escuto eles do lado de fora do muro."};
                };
        Dialogos.falar(j, s, l[Math.floorMod(s.jeito(), l.length)]);
    }
}
