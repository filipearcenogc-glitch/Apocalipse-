package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.guerra.Carro;
import br.aquiaindacresce.guerra.Guerra;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.maquinas.Muralhas;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.mundo.Ruido;
import br.aquiaindacresce.mundo.Zona;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Põe cada pessoa e cada bicho no lugar que é só dele. Quem morre deixa a vaga aberta por um tempo; ninguém aparece do nada. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Populacao {
    private Populacao() {}

    private static final String VAGA = "AacVaga";
    private static final int MINUTO = 1200, DIA = 24000;

    /** Guardas fixos fora dos reinos: pontes e cidades do caminho. */
    private record Posto(String reino, Papel papel, int x, int z, int quantos, int raio) {}

    private static final List<Posto> POSTOS = List.of(
            new Posto("A", Papel.COBRADOR, 1910, -685, 4, 5), new Posto("A", Papel.COBRADOR, -30, 1610, 4, 5),
            new Posto("B", Papel.SOLDADO, -1880, -640, 8, 34), new Posto("N", Papel.SOLDADO, 0, -925, 9, 34));

    private static Map<String, Entity> vivos = Map.of();

    /** Vazio para quem não tem lugar fixo. */
    public static String vaga(Entity e) {
        return e.getPersistentData().getString(VAGA);
    }

    /** Foi recrutado, preso ou expulso: o lugar dele fica vazio por uns dias. */
    static void desocupar(Entity e) {
        String v = vaga(e);
        if (v.isEmpty() || !(e.level() instanceof ServerLevel n)) return;
        e.getPersistentData().remove(VAGA);
        Estado.de(n.getServer()).vagas.put(v, n.getGameTime() + espera(v, e));
    }

    private static long espera(String v, Entity e) {
        return switch (v.charAt(0)) {
            case 'r' -> v.endsWith("rei") ? 0 : v.contains("povo") || v.contains(":gado:") ? DIA : v.contains("loja") || v.endsWith("servo") ? 5 * MINUTO : e instanceof br.aquiaindacresce.guerra.Maquina ? 3 * DIA / 2 : 8 * MINUTO;
            case 'p' -> 10 * MINUTO;
            case 'l' -> e instanceof Sobrevivente ? 3 * DIA : DIA;
            default -> DIA / 2;
        };
    }

    @SubscribeEvent
    public static void morreu(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (e.getEntity() instanceof Sobrevivente s && s.papel == Papel.CHEFE && s.lugar() != null) Missoes.covilCaiu(s, Sobrevivente.culpado(e.getSource()));
        String v = vaga(e.getEntity());
        if (v.isEmpty()) return;
        // A marca continua no corpo, para ele não ser salvo; só a vaga é que abre.
        ServerLevel n = (ServerLevel) e.getEntity().level();
        if (v.contains(":gado:") && Sobrevivente.culpado(e.getSource()) instanceof ServerPlayer j) {
            // Roubar boi de rei tem preço.
            Mundo m = Estado.de(n.getServer());
            Reino r = m.reinos.get(v.split(":")[1]);
            if (r != null && !r.deJogador()) {
                m.mudarRespeito(j.getStringUUID(), r.id, -4);
                j.displayClientMessage(net.minecraft.network.chat.Component.literal("O gado de " + r.nome + " tem dono. Eles vão lembrar.").withStyle(net.minecraft.ChatFormatting.RED), true);
            }
        }
        Estado.de(n.getServer()).vagas.put(v, n.getGameTime() + espera(v, e.getEntity()));
    }

    /** O chefe deste covil está morto e ninguém tomou o lugar dele ainda. */
    public static boolean limpo(ServerLevel n, Mundo m, Lugares.Lugar l) {
        return m.vagas.getOrDefault("l:" + l.id() + ":0", 0L) > n.getGameTime();
    }

    static void segundo(ServerLevel n, Mundo m) {
        List<ServerPlayer> js = n.players();
        if (js.isEmpty()) return;
        Map<String, Entity> v = new HashMap<>();
        for (Entity e : n.getAllEntities()) {
            String k = vaga(e);
            if (!k.isEmpty() && e.isAlive()) v.put(k, e);
        }
        vivos = v;
        Enviado.segundo(n, m, v);
        Exercito.segundo(n, m);
        for (Reino r : m.visiveis()) if (perto(js, r.x, r.z, r.raio + 80)) guarnicao(n, m, r);
        for (int i = 0; i < POSTOS.size(); i++) if (perto(js, POSTOS.get(i).x, POSTOS.get(i).z, POSTOS.get(i).raio + 80)) posto(n, m, POSTOS.get(i), i);
        for (ServerPlayer j : js) {
            Vigilancia.entrada(j, m);
            Pedagio.vigiar(j);
            Jardim.vigiar(j, m);
            br.aquiaindacresce.jogo.Mapas.segundo(j, m);
            Missoes.segundo(j);
            Exercito.olhar(j, m);
            Socorro.segundo(j);
            ServoLeal.segundo(j, m);
            if (j.isSpectator()) continue;
            for (Lugares.Lugar l : Lugares.aoRedor(j.getX(), j.getZ(), 115)) moradores(n, m, l);
            tocas(n, m, j);
        }
        if (n.getGameTime() % DIA < 20) m.vagas.entrySet().removeIf(x -> x.getKey().charAt(0) != 'l' && !x.getKey().endsWith(":fogo") && !x.getKey().endsWith(":estatua") && x.getValue() < n.getGameTime());
    }

    private static boolean perto(List<ServerPlayer> js, double x, double z, double d) {
        for (ServerPlayer j : js) if (Math.hypot(j.getX() - x, j.getZ() - z) < d) return true;
        return false;
    }

    /** Nulo quando não há onde pôr. */
    static Sobrevivente criar(ServerLevel n, int x, int z, Papel p, String reino) {
        BlockPos b = chao(n, x, z);
        return b == null ? null : criarEm(n, b, p, reino);
    }

    static Sobrevivente criarEm(ServerLevel n, BlockPos b, Papel p, String reino) {
        return criarEm(n, b, p, reino, s -> { });
    }

    static Sobrevivente criarEm(ServerLevel n, BlockPos b, Papel p, String reino, Consumer<Sobrevivente> antes) {
        Sobrevivente s = Gentes.SOBREVIVENTE.get().create(n);
        if (s == null) return null;
        s.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, n.getRandom().nextFloat() * 360, 0);
        antes.accept(s);
        s.preparar(p, reino);
        n.addFreshEntity(s);
        return s;
    }

    private static BlockPos chao(ServerLevel n, int x, int z) {
        if (!n.hasChunk(x >> 4, z >> 4)) return null;
        BlockPos b = new BlockPos(x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return cabe(n, b) ? b : null;
    }

    private static boolean cabe(ServerLevel n, BlockPos b) {
        return n.getFluidState(b).isEmpty() && n.getFluidState(b.below()).isEmpty() && n.getBlockState(b).getCollisionShape(n, b).isEmpty() && n.getBlockState(b.above()).getCollisionShape(n, b.above()).isEmpty()
                && n.getBlockState(b.below()).isFaceSturdy(n, b.below(), net.minecraft.core.Direction.UP) && !n.getBlockState(b.below()).is(BlockTags.LEAVES);
    }

    /** O pé mais próximo do ponto marcado, sempre na mesma ordem: quem volta, volta ao mesmo lugar. */
    static BlockPos achar(ServerLevel n, int x, int y, int z) {
        for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !n.hasChunk(x + dx >> 4, z + dz >> 4)) continue;
            for (int k = 0; k < 9; k++) {
                BlockPos b = new BlockPos(x + dx, y + ((k & 1) == 0 ? -k / 2 : (k + 1) / 2), z + dz);
                if (cabe(n, b)) return b;
            }
        }
        return null;
    }

    /** Quem está nesta vaga agora. Nulo quando ela está aberta. */
    static Entity vivo(String chave) {
        Entity e = vivos.get(chave);
        return e != null && e.isAlive() ? e : null;
    }

    /** Falta alguém nesta vaga, e já é hora de outro chegar? */
    static boolean aberta(ServerLevel n, Mundo m, String chave) {
        return !vivos.containsKey(chave) && m.vagas.getOrDefault(chave, 0L) <= n.getGameTime();
    }

    /** Põe alguém na vaga, se ela estiver aberta. Nulo quando não é a hora ou não há lugar. */
    static <T extends Mob> T ocupar(ServerLevel n, Mundo m, String chave, int x, int y, int z, int raio, int distancia, EntityType<T> tipo, Consumer<T> preparo) {
        long antes = m.vagas.getOrDefault(chave, 0L);
        if (vivos.containsKey(chave) || antes > n.getGameTime() || !n.isPositionEntityTicking(new BlockPos(x, y, z))) return null;
        // Substituto não surge na cara de ninguém.
        if (distancia > 0 && n.getNearestPlayer(x, y, z, distancia, false) != null) return null;
        BlockPos b = achar(n, x, y, z);
        T e = b == null ? null : tipo.create(n);
        if (e == null) return null;
        e.getPersistentData().putString(VAGA, chave);
        // Nome, rosto e arma saem da vaga: a mesma pessoa volta igual. Se ela morreu, quem vem depois é outra.
        e.getRandom().setSeed(chave.hashCode() * 31L + antes);
        e.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, e.getRandom().nextFloat() * 360, 0);
        preparo.accept(e);
        e.getRandom().setSeed(n.getRandom().nextLong());
        e.restrictTo(b, raio);
        n.addFreshEntity(e);
        vivos.put(chave, e);
        return e;
    }

    // ---------------------------------------------------------------- reinos

    private static void guarnicao(ServerLevel n, Mundo m, Reino r) {
        Muralhas.avancar(n, r);
        if (!Frente.noMuro(r)) br.aquiaindacresce.guerra.Brechas.pendente(n, m, r, false);
        if (r.novo()) br.aquiaindacresce.guerra.Brechas.consertar(n, m, r);
        // Reino fundado por jogador só tem os aliados que ele juntou.
        String c = "r:" + r.id + ":";
        servicos(n, m, r, c);
        Moradores.segundo(n, m, r, c);
        if (r.novo() && r.deJogador()) return;
        if (r.deJogador() && vivos.get(c + "rei") instanceof Sobrevivente s) s.soltar(Papel.ANDARILHO);
        // Reino nascido de um bando também precisa de um trono para ser tomado.
        BlockPos assento = new BlockPos(r.x, r.y, r.z);
        if (r.novo() && n.isLoaded(assento) && !n.getBlockState(assento).is(Blocos.TRONO.get())) n.setBlock(assento, Blocos.TRONO.get().defaultBlockState(), 3);
        EntityType<Sobrevivente> gente = Gentes.SOBREVIVENTE.get();
        if (!r.deJogador()) ocupar(n, m, c + "rei", r.x, r.y + (r.novo() ? 0 : 1), r.z + (r.novo() ? 2 : -3), 4, 0, gente, s -> s.preparar(Papel.REI, r.id));
        List<int[]> postos = postos(r);
        for (int i = 0; i < Math.min(postos.size(), r.forca); i++) {
            int[] p = postos.get(i);
            int k = i;
            boolean primeira = !m.vagas.containsKey(c + i);
            ocupar(n, m, c + i, r.x + p[0], r.y + (r.novo() ? 0 : 1), r.z + p[1], i < 3 ? 5 : 9, primeira ? 0 : 14, gente, s -> {
                // Reino que cresceu tem guarda mais bem treinada.
                s.treino = r.treino(r.novo() ? (r.nivel - 1) * 2 : Math.max(0, r.nivel - 3) * 2);
                s.preparar(Papel.SOLDADO, r.id);
                s.equipar(k < r.armaduras, k < r.armas);
            });
        }
        defesas(n, m, r, c, assento);
        Vigilancia.segundo(n, m, r);
    }

    /** Quem atende no reino: o servo leal do trono e os mercadores. Reino que você fundou atrai um a cada nível. */
    private static void servicos(ServerLevel n, Mundo m, Reino r, String c) {
        if (br.aquiaindacresce.obras.Terreno.pendente(r)) return;
        EntityType<Sobrevivente> gente = Gentes.SOBREVIVENTE.get();
        int y = r.y + (r.novo() ? 0 : 1), z = r.novo() ? 7 : 16;
        ocupar(n, m, c + "servo", r.x + 3, y, r.z + (r.novo() ? 2 : 1), 5, 0, gente, s -> s.preparar(Papel.SERVO_LEAL, r.id));
        int bancas = !r.novo() ? 3 : r.deJogador() ? r.nivel - 1 : 1;
        Papel[] quem = {Papel.COMERCIANTE, Papel.ARMEIRO, Papel.MEDICO};
        int[] dx = {6, 2, -4};
        for (int i = 0; i < Math.min(3, bancas); i++) {
            Papel p = quem[i];
            ocupar(n, m, c + "loja" + (i == 0 ? "" : i + 1), r.x + dx[i], y, r.z + z, 2, 0, gente, s -> s.preparar(p, r.id));
        }
    }

    /** Canhões em volta da praça e, em reino que tem carros, um de guarda. */
    private static void defesas(ServerLevel n, Mundo m, Reino r, String c, BlockPos assento) {
        double longe = r.novo() ? 13 : Math.min(r.raio * 0.42, 24);
        for (int i = 0; i < r.defesas; i++) {
            String k = Mundo.vagaDoCanhao(r.id, i);
            double a = Math.PI / 4 + i * Math.PI * 2 / Math.max(4, r.defesas);
            int x = r.x + (int) Math.round(Math.cos(a) * longe), z = r.z + (int) Math.round(Math.sin(a) * longe);
            boolean primeira = !m.vagas.containsKey(k);
            // Canhão que não tem onde ficar não pode proteger o rei.
            if (!vivos.containsKey(k) && m.vagas.getOrDefault(k, 0L) <= n.getGameTime() && n.isPositionEntityTicking(new BlockPos(x, r.y, z)) && praca(n, x, r.y + 1, z, 2) == null) {
                m.vagas.put(k, n.getGameTime() + DIA);
                continue;
            }
            BlockPos b = vivos.containsKey(k) ? null : praca(n, x, r.y + 1, z, 2);
            if (b != null) ocupar(n, m, k, b.getX(), b.getY(), b.getZ(), 1, primeira ? 0 : 20, Guerra.CANHAO.get(), q -> q.preparar(r));
        }
        String k = c + "carro";
        if (r.carros < 2 || r.novo() || vivos.containsKey(k)) return;
        BlockPos b = praca(n, r.x - 9, r.y + 1, r.z + 18, 3);
        Carro q = b == null ? null : ocupar(n, m, k, b.getX(), b.getY(), b.getZ(), 6, m.vagas.containsKey(k) ? 24 : 0, r.blindado() ? Guerra.BLINDADO.get() : Guerra.CARRO.get(), x -> x.reino = r.id);
        if (q != null) tripular(n, q, r, null);
    }

    /** Põe um soldado ao volante. Com chefe, o carro é da tropa dele. */
    static void tripular(ServerLevel n, Carro q, Reino r, ServerPlayer chefe) {
        Sobrevivente s = criarEm(n, q.blockPosition(), Papel.SOLDADO, r.id, x -> {
            x.treino = r.treino(1 + (r.nivel - 1) * 2);
            x.tropa = true;
            if (chefe != null) x.senhor = chefe.getUUID();
        });
        if (s != null) s.startRiding(q, true);
    }

    /** Lugar aberto e plano, com folga em volta, perto do ponto marcado. */
    static BlockPos praca(ServerLevel n, int x, int y, int z, int folga) {
        for (int r = 0; r <= 8; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !n.hasChunk(x + dx >> 4, z + dz >> 4)) continue;
            for (int k = 0; k < 7; k++) {
                BlockPos b = new BlockPos(x + dx, y + ((k & 1) == 0 ? -k / 2 : (k + 1) / 2), z + dz);
                if (cabe(n, b) && n.canSeeSky(b) && n.noCollision(new net.minecraft.world.phys.AABB(b).inflate(folga - 0.9, 0, folga - 0.9).expandTowards(0, 1.5, 0))) return b;
            }
        }
        return null;
    }

    public static List<int[]> postos(Reino r) {
        for (Ilha.Sitio s : Ilha.SITIOS) if (!r.novo() && s.tipo() == Ilha.Tipo.REINO && s.x() == r.x && s.z() == r.z) return br.aquiaindacresce.mundo.Reinos.postos(s);
        List<int[]> l = new ArrayList<>();
        for (int i = 0; i < 9; i++) l.add(new int[] {(int) Math.round(Math.cos(i * 0.7) * (6 + i % 3 * 4)), (int) Math.round(Math.sin(i * 0.7) * (6 + i % 3 * 4))});
        return l;
    }

    private static void posto(ServerLevel n, Mundo m, Posto p, int qual) {
        Reino r = m.reinos.get(p.reino);
        if (r == null || r.forca < 3) return;
        for (int i = 0; i < p.quantos; i++) {
            double a = i * 6.283 / p.quantos + 0.5, d = p.papel == Papel.COBRADOR ? 3.5 : 12 + i % 3 * (p.raio - 14) / 2.0;
            int x = p.x + (int) Math.round(Math.cos(a) * d), z = p.z + (int) Math.round(Math.sin(a) * d);
            int y = p.papel == Papel.COBRADOR ? n.hasChunk(x >> 4, z >> 4) ? n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : 66 : Ilha.altura(x, z) + 1;
            ocupar(n, m, "p:" + qual + ":" + i, x, y, z, p.papel == Papel.COBRADOR ? 5 : 12, m.vagas.containsKey("p:" + qual + ":" + i) ? 16 : 0, Gentes.SOBREVIVENTE.get(), s -> s.preparar(p.papel, p.reino));
        }
    }

    // ---------------------------------------------------------------- acampamentos e ruínas

    private static void moradores(ServerLevel n, Mundo m, Lugares.Lugar l) {
        List<Lugares.Vaga> v = Lugares.vagas(l);
        for (int i = 0; i < v.size(); i++) {
            Lugares.Vaga q = v.get(i);
            String chave = "l:" + l.id() + ":" + i;
            int y = q.y() != Integer.MIN_VALUE ? q.y() : l.tipo() == Lugares.Tipo.NAVIO || l.tipo() == Lugares.Tipo.BATALHA || l.tipo() == Lugares.Tipo.CASAS ? Ilha.altura(q.x(), q.z()) + 1 : l.y() + 1;
            int longe = m.vagas.containsKey(chave) ? 24 : 0;
            // Um covil sem chefe fica vazio até outro chegar.
            if (l.tipo().bandido() && i > 0 && limpo(n, m, l)) continue;
            if (selvagem(n, m, chave, q.papel(), q.x(), y, q.z(), q.raio(), longe, l.zona())) continue;
            Papel p = Papel.valueOf(q.papel());
            ocupar(n, m, chave, q.x(), y, q.z(), q.raio(), longe, Gentes.SOBREVIVENTE.get(), s -> s.preparar(p, l.tipo().amigo() ? "L" + l.id() : ""));
        }
        // De vez em quando sobrou um bicho saudável numa fazenda. Um só, para sempre.
        String cria = "l:" + l.id() + ":cria";
        if (l.tipo() == Lugares.Tipo.FAZENDA && l.id() % 3 == 0 && !m.vagas.containsKey(cria) && n.isPositionEntityTicking(new BlockPos(l.x(), l.y(), l.z()))) {
            Mob b = List.of(EntityType.CHICKEN, EntityType.PIG, EntityType.SHEEP, EntityType.COW).get(l.id() / 3 % 4).create(n);
            BlockPos onde = achar(n, l.x() + 2, l.y() + 1, l.z() + 3);
            if (b == null || onde == null) return;
            b.moveTo(onde.getX() + 0.5, onde.getY(), onde.getZ() + 0.5, 0, 0);
            b.setPersistenceRequired();
            if (n.addFreshEntity(b)) m.vagas.put(cria, Long.MAX_VALUE);
        }
    }

    /** Devolve false quando a espécie não é bicho nem infectado. */
    private static boolean selvagem(ServerLevel n, Mundo m, String chave, String especie, int x, int y, int z, int raio, int longe, Zona zona) {
        boolean paz = n.getDifficulty() == Difficulty.PEACEFUL;
        switch (especie) {
            case "INFECTADO" -> {
                if (paz) return true;
                ocupar(n, m, chave, x, y, z, raio, longe, Gentes.INFECTADO.get(), i -> i.preparar(Infectado.sortear(i.getRandom().nextInt(100), zona)));
            }
            case "CAO", "JAVALI" -> {
                if (!paz) ocupar(n, m, chave, x, y, z, raio, longe, especie.equals("CAO") ? Gentes.CAO.get() : Gentes.JAVALI.get(), b -> { });
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- tocas

    private static final int MALHA = 50;

    /** Entre um lugar e outro há tocas, sempre as mesmas. Algumas só acordam à noite. */
    private static void tocas(ServerLevel n, Mundo m, ServerPlayer j) {
        boolean noite = !n.isDay();
        for (int gx = Math.floorDiv(j.getBlockX() - 72, MALHA); gx <= Math.floorDiv(j.getBlockX() + 72, MALHA); gx++)
            for (int gz = Math.floorDiv(j.getBlockZ() - 72, MALHA); gz <= Math.floorDiv(j.getBlockZ() + 72, MALHA); gz++) {
                int x = gx * MALHA + (int) (Ruido.acaso(gx, gz, 400) * MALHA), z = gz * MALHA + (int) (Ruido.acaso(gx, gz, 401) * MALHA);
                if (Math.hypot(x - j.getX(), z - j.getZ()) > 78) continue;
                Zona zona = Ilha.zona(x, z);
                double sorte = Ruido.acaso(gx, gz, 402), dia = switch (zona) { case MAR -> 0; case A -> 0.3; case B -> 0.42; case C, D -> 0.5; default -> 0.95; };
                if (dia == 0 || sorte > dia * 2.1 || Ilha.costa(x, z) < 8 || m.em(x, z) != null || Jardim.dentro(x, z) || Lugares.em(x, z) != null || br.aquiaindacresce.mundo.Bercos.perto(x, z, 48)) continue;
                boolean noturna = sorte > dia;
                double e = Ruido.acaso(gx, gz, 403);
                boolean brabo = zona == Zona.NUCLEO;
                String especie = e < (brabo ? 0.14 : zona == Zona.B ? 0.14 : 0.04) ? "JAVALI" : e < (brabo ? 0.38 : zona == Zona.A ? 0.14 : 0.3) ? "CAO" : "INFECTADO";
                int quantos = especie.equals("CAO") ? 2 + (gx + gz & 1) : especie.equals("INFECTADO") && (brabo || noturna) ? 2 : 1;
                for (int i = 0; i < quantos; i++) {
                    String chave = (noturna ? "n:" : "t:") + gx + ":" + gz + ":" + i;
                    if (!noturna || noite) selvagem(n, m, chave, especie, x + i * 2, Ilha.altura(x + i * 2, z) + 1, z + i, 20, 20, zona);
                    else if (vivos.get(chave) instanceof Mob b && b.getTarget() == null && n.getNearestPlayer(b, 24) == null) b.discard();
                }
            }
        // Fogo aceso no escuro se vê de longe.
        if (noite && n.getRandom().nextInt(6) == 0 && m.em(j.getX(), j.getZ()) == null && fogueiraPerto(n, j))
            for (Monster b : n.getEntitiesOfClass(Monster.class, j.getBoundingBox().inflate(54, 20, 54))) if (b.getTarget() == null && n.getRandom().nextInt(3) == 0) {
                b.clearRestriction();
                b.setTarget(j);
            }
    }

    private static boolean fogueiraPerto(ServerLevel n, ServerPlayer j) {
        BlockPos p = j.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-8, -2, -8), p.offset(8, 3, 8))) {
            BlockState b = n.getBlockState(q);
            if (b.is(BlockTags.CAMPFIRES) && b.getValue(BlockStateProperties.LIT)) return true;
        }
        return false;
    }
}
