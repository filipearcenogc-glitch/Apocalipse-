package br.aquiaindacresce.teste;

import br.aquiaindacresce.gente.Bicho;
import br.aquiaindacresce.gente.Gentes;
import br.aquiaindacresce.gente.Infectado;
import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Palco comum: cada teste começa com a política do primeiro dia e sem ninguém solto na ilha. */
@EventBusSubscriber(modid = "aac_teste")
final class Cenario {
    private Cenario() {}

    private static final boolean TESTE = Boolean.getBoolean("neoforge.gameTestServer");
    /** Liga a população natural da ilha. */
    static boolean povoar;
    /** Deixa passar só quem vem em tropa (caravana, emboscada), sem povoar os reinos em volta. */
    static boolean tropas;
    static int nascidos;
    private static boolean meu;

    @SubscribeEvent
    static void nasceu(EntityJoinLevelEvent e) {
        if (povoar && e.getEntity() instanceof Sobrevivente) nascidos++;
        if (tropas && e.getEntity() instanceof Sobrevivente s && s.tropa) return;
        if (!TESTE || meu || povoar || e.getLevel().isClientSide) return;
        if (e.getEntity() instanceof Sobrevivente || e.getEntity() instanceof Infectado || e.getEntity() instanceof Bicho || e.getEntity() instanceof br.aquiaindacresce.guerra.Maquina q && !q.tropa && q.senhor == null) e.setCanceled(true);
    }

    @SubscribeEvent
    static void tique(ServerTickEvent.Pre e) {
        if (TESTE) for (Boneco b : new ArrayList<>(Boneco.TODOS)) if (!b.isRemoved()) b.doTick();
    }

    static void carregar(ServerLevel n, int x, int z, int raio) {
        for (int cx = (x >> 4) - raio; cx <= (x >> 4) + raio; cx++) for (int cz = (z >> 4) - raio; cz <= (z >> 4) + raio; cz++) {
            n.setChunkForced(cx, cz, true);
            n.getChunk(cx, cz);
        }
    }

    /** Volta a ilha ao começo: ninguém vivo, reinos originais, dia claro. */
    static Mundo comecar(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        povoar = false;
        tropas = false;
        for (Boneco b : new ArrayList<>(Boneco.TODOS)) b.sair();
        for (Entity e : new ArrayList<>((Collection<Entity>) com.google.common.collect.Lists.newArrayList(n.getAllEntities()))) if (!(e instanceof net.minecraft.world.entity.player.Player)) e.discard();
        n.setDayTime(6000);
        n.setWeatherParameters(1000000, 0, false, false);
        Mundo m = Estado.de(n.getServer());
        try {
            for (String c : new String[] {"relacoes", "traidos", "respeito", "carreiras", "golpistas", "feitos", "noticias", "espioes", "acessos", "ganhos", "moradias", "vassalos", "ataques", "bercos", "ausentes", "infiltrados", "destrancados", "brechas", "desarmados", "intrusos"}) {
                Field f = Mundo.class.getDeclaredField(c);
                f.setAccessible(true);
                if (f.get(m) instanceof Map<?, ?> k) k.clear();
                else ((Collection<?>) f.get(m)).clear();
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        br.aquiaindacresce.gente.Vigilancia.zerar();
        m.reinos.clear();
        m.reinos.putAll(Mundo.inicial().reinos);
        m.famas.clear();
        m.servos.clear();
        m.campanhas.clear();
        m.obras.clear();
        m.vagas.clear();
        m.ultimoDia = 0;
        m.rivais.clear();
        m.encontros.clear();
        m.estouros.clear();
        m.brechas.clear();
        m.noiteDeTerror = -1;
        m.senhorDaIlha = "";
        m.caravanas.clear();
        m.colosso = null;
        m.voltaDoColosso = -1;
        m.colossosMortos = 0;
        m.fimDaCoalizao(0);
        return m;
    }

    /** Alguém que já fez tudo que a ilha pede de um rei. */
    static void veterano(Mundo m, Boneco j) {
        var f = m.feitos(j.getStringUUID());
        f.covis = f.missoes = 99;
        for (int i = 0; i < 20; i++) f.ruinas.add(i);
        f.projetos.addAll(java.util.List.of(br.aquiaindacresce.poder.Encomenda.values()));
    }

    static int chao(int x, int z) {
        return Ilha.altura(x, z) + 1;
    }

    static <T extends Mob> T por(ServerLevel n, EntityType<T> t, double x, double y, double z) {
        T e = t.create(n);
        e.moveTo(x, y, z, 0, 0);
        e.setPersistenceRequired();
        meu = true;
        n.addFreshEntity(e);
        meu = false;
        return e;
    }

    static Sobrevivente gente(ServerLevel n, Papel p, String reino, double x, double y, double z) {
        Sobrevivente s = por(n, Gentes.SOBREVIVENTE.get(), x, y, z);
        s.preparar(p, reino);
        return s;
    }

    /** Limpa um quadrado e põe chão de pedra em y-1. */
    static void arena(ServerLevel n, BlockPos p, int r) {
        carregar(n, p.getX(), p.getZ(), (r >> 4) + 2);
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-r, -1, -r), p.offset(r, 8, r)))
            n.setBlock(q, (q.getY() < p.getY() ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
    }

    static void ok(boolean certo, String oQue) {
        if (!certo) throw new GameTestAssertException(oQue);
    }

    static void igual(Object tem, Object quero, String oQue) {
        if (!java.util.Objects.equals(tem, quero)) throw new GameTestAssertException(oQue + ": esperava " + quero + ", veio " + tem);
    }
}
