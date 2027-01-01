package br.aquiaindacresce.teste;

import static br.aquiaindacresce.teste.Cenario.arena;
import static br.aquiaindacresce.teste.Cenario.chao;
import static br.aquiaindacresce.teste.Cenario.comecar;
import static br.aquiaindacresce.teste.Cenario.gente;
import static br.aquiaindacresce.teste.Cenario.igual;
import static br.aquiaindacresce.teste.Cenario.ok;
import static br.aquiaindacresce.teste.Cenario.por;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.corpo.Corpo;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.corpo.Medidores;
import br.aquiaindacresce.gente.Diversos;
import br.aquiaindacresce.gente.Exercito;
import br.aquiaindacresce.gente.Gentes;
import br.aquiaindacresce.gente.Infectado;
import br.aquiaindacresce.gente.Jardim;
import br.aquiaindacresce.gente.Missoes;
import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Pedagio;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.guerra.Canhao;
import br.aquiaindacresce.gente.Socorro;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.maquinas.Blocos;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.obras.Obra;
import br.aquiaindacresce.obras.Planta;
import br.aquiaindacresce.obras.Projeto;
import br.aquiaindacresce.poder.Cargo;
import br.aquiaindacresce.poder.Ideologia;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** As mecânicas do TAREFA.md, uma por uma. Cada teste roda sozinho, porque a política da ilha é uma só. */
@PrefixGameTestTemplate(false)
public final class TestesDaIlha {
    private static final int X = 1200, Z = 700;
    private static final String V = "vazio";

    /** Longe do palco comum: o que estes testes constroem fica de pé e atrapalharia os outros. */
    private static BlockPos palcoDeObra(ServerLevel n, int dx, int dz) {
        BlockPos p = new BlockPos(X + dx, 90, Z + dz);
        arena(n, p, 50);
        return p;
    }

    private static BlockPos palco(ServerLevel n, int r) {
        BlockPos p = new BlockPos(X, 80, Z);
        arena(n, p, r);
        return p;
    }

    private static Boneco jogador(ServerLevel n, String nome, BlockPos p) {
        return Boneco.entrar(n, nome, p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }

    private static ItemStack garrafaDoRio() {
        return PotionContents.createItemStack(Items.POTION, Potions.WATER);
    }

    // ------------------------------------------------------------ corpo

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "sede", timeoutTicks = 1200)
    public static void sede(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        Boneco j = jogador(n, "Sedento", palco(n, 6));
        Medidores m = Corpo.de(j);
        float[] antes = new float[1];
        h.startSequence().thenExecuteAfter(100, () -> {
            ok(m.sede < 20, "a sede devia cair sozinha");
            m.sede = 0;
            antes[0] = j.getHealth();
        }).thenExecuteAfter(200, () -> {
            ok(j.getHealth() < antes[0], "sede zerada devia ferir");
            j.setHealth(20);
            m.sede = 5;
            j.segurar(Itens.AGUA_LIMPA.get(), 1);
            j.usarItem();
        }).thenExecuteAfter(50, () -> {
            ok(m.sede > 13 && m.sede <= 14, "água limpa devia dar 9 de sede, ficou em " + m.sede);
            ok(m.radiacao == 0, "água limpa não irradia");
            ok(j.getMainHandItem().is(Items.GLASS_BOTTLE), "devia sobrar a garrafa");
            m.sede = 5;
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, garrafaDoRio());
            j.usarItem();
        }).thenExecuteAfter(50, () -> {
            ok(m.sede > 9 && m.sede <= 10, "água do rio devia dar 5, ficou em " + m.sede);
            ok(m.radiacao > 4, "água do rio devia irradiar");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "frio", timeoutTicks = 3000)
    public static void frioECasaco(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        int x = -1000, z = -1500;
        BlockPos p = new BlockPos(x, chao(x, z) + 3, z);
        arena(n, p, 6);
        Boneco j = jogador(n, "Friorento", p);
        Medidores m = Corpo.de(j);
        float[] c = new float[1];
        h.startSequence().thenExecute(() -> m.calor = 60).thenExecuteAfter(200, () -> {
            ok(m.calor < 58, "neve de dia sem roupa devia esfriar, está em " + m.calor);
            j.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Itens.CASACO.get()));
            c[0] = m.calor;
        }).thenExecuteAfter(200, () -> {
            ok(m.calor > c[0] + 5, "de casaco, de dia, devia esquentar");
            n.setDayTime(18000);
            m.calor = c[0] = 60;
        }).thenExecuteAfter(200, () -> {
            ok(m.calor < c[0], "só o casaco não aguenta a noite na neve");
            j.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Itens.GORRO.get()));
            j.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Itens.CALCA.get()));
            j.setItemSlot(EquipmentSlot.FEET, new ItemStack(Itens.BOTAS.get()));
            c[0] = m.calor;
        }).thenExecuteAfter(200, () -> {
            ok(m.calor > c[0] + 5, "o conjunto completo aguenta a noite na neve");
            for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) j.setItemSlot(s, ItemStack.EMPTY);
            n.setBlock(p.offset(2, 0, 0), Blocks.CAMPFIRE.defaultBlockState(), 3);
            m.calor = 20;
        }).thenExecuteAfter(200, () -> {
            ok(m.calor > 50, "a fogueira devia aquecer rápido");
            n.removeBlock(p.offset(2, 0, 0), false);
            m.calor = 0;
            j.setHealth(20);
        }).thenExecuteAfter(100, () -> ok(j.getHealth() < 20, "congelado devia perder vida")).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "radiacao", timeoutTicks = 2000)
    public static void radiacaoMascaraEIodo(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        int x = 480, z = -50;
        BlockPos p = new BlockPos(x, chao(x, z) + 3, z);
        arena(n, p, 6);
        Boneco j = jogador(n, "Irradiado", p);
        Medidores m = Corpo.de(j);
        float[] sem = new float[1];
        h.startSequence().thenExecute(() -> m.radiacao = 0).thenExecuteAfter(400, () -> {
            sem[0] = m.radiacao;
            ok(sem[0] > 1.5, "o Núcleo devia irradiar, ficou em " + sem[0]);
            j.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Itens.MASCARA.get()));
            m.radiacao = 0;
        }).thenExecuteAfter(400, () -> {
            ok(m.radiacao > 0 && m.radiacao < sem[0] * 0.3, "a máscara devia barrar 80%: " + m.radiacao + " contra " + sem[0]);
            m.radiacao = 80;
        }).thenExecuteAfter(40, () -> {
            igual((int) j.getMaxHealth(), 14, "vida máxima com 80 de radiação");
            j.segurar(Itens.IODO.get(), 1);
            j.usarItem();
        }).thenExecuteAfter(60, () -> {
            ok(m.radiacao < 47, "o iodo devia tirar 35, ficou em " + m.radiacao);
            igual((int) j.getMaxHealth(), 18, "a vida máxima devia voltar aos poucos");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "cura", timeoutTicks = 2000)
    public static void cura(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        Boneco j = jogador(n, "Ferido", palco(n, 6));
        float[] v = new float[1];
        h.startSequence().thenExecute(() -> j.setHealth(8)).thenExecuteAfter(400, () -> {
            ok(j.getHealth() > 9, "alimentado e aquecido devia curar, está em " + j.getHealth());
            j.setHealth(8);
            Fogueiras.marcarCombate(j);
        }).thenExecuteAfter(200, () -> {
            igual(j.getHealth(), 8F, "em combate não cura");
            j.segurar(Itens.BANDAGEM.get(), 1);
            j.usarItem();
        }).thenExecuteAfter(50, () -> ok(j.getHealth() >= 12, "bandagem devia curar 4")).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "fervida", timeoutTicks = 1500)
    public static void aguaFervida(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 6), f = p.offset(2, 0, 0);
        Boneco j = jogador(n, "Cozinheiro", p);
        n.setBlock(f, Blocks.CAMPFIRE.defaultBlockState(), 3);
        var rm = n.getRecipeManager();
        ok(rm.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(garrafaDoRio()), n).map(r -> r.value().getResultItem(n.registryAccess()).is(Itens.AGUA_LIMPA.get())).orElse(false), "fornalha devia ferver água");
        ok(rm.getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(garrafaDoRio()), n).isPresent(), "defumador devia ferver água");
        ok(rm.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(2, 1, List.of(garrafaDoRio(), new ItemStack(Itens.FILTRO.get()))), n).isPresent(), "filtro devia limpar água");
        h.startSequence().thenExecuteAfter(2, () -> {
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, garrafaDoRio());
            j.usarBloco(f);
            ok(j.getMainHandItem().isEmpty(), "a garrafa devia ir para a fogueira");
        }).thenExecuteAfter(620, () -> ok(j.tem(Itens.AGUA_LIMPA.get()) + n.getEntitiesOfClass(ItemEntity.class, new AABB(f).inflate(4), i -> i.getItem().is(Itens.AGUA_LIMPA.get())).size() > 0, "a fogueira devia soltar água limpa")).thenSucceed();
    }

    // ------------------------------------------------------------ fogueiras

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "fogueiras", timeoutTicks = 800)
    public static void fogueiras(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        Ilha.Fogueira a = Ilha.FOGUEIRAS.get(0), b = Ilha.FOGUEIRAS.get(1);
        BlockPos pa = new BlockPos(a.x(), Ilha.alturaFogueira(a) + 1, a.z()), pb = new BlockPos(b.x(), Ilha.alturaFogueira(b) + 1, b.z());
        Boneco j = jogador(n, "Viajante", pa.south(2));
        h.startSequence().thenExecuteAfter(2, () -> {
            for (Ilha.Fogueira f : Ilha.FOGUEIRAS) {
                Cenario.carregar(n, f.x(), f.z(), 1);
                ok(n.getBlockState(new BlockPos(f.x(), Ilha.alturaFogueira(f) + 1, f.z())).is(AquiAindaCresce.FOGUEIRA.get()), "falta a fogueira de " + f.nome());
            }
            j.usarBloco(pa);
            ok(Fogueiras.conhece(j, a), "clicar devia descobrir");
            ok(!j.temBotao(b.nome()), "fogueira não descoberta não pode mostrar o nome");
            ok(j.temBotao("Ficar aqui") && !j.temBotao("Viajar"), "não pode viajar para fogueira desconhecida");
            j.closeContainer();
            j.ir(pb.getX() + 0.5, pb.getY(), pb.getZ() + 2.5);
            j.usarBloco(pb);
            Fogueiras.marcarCombate(j);
            j.clicar(a.nome());
            ok(j.distanceToSqr(Vec3.atCenterOf(pb)) < 30, "em combate não viaja");
            ok(!j.lido.isEmpty(), "devia avisar do combate");
        }).thenExecuteAfter(250, () -> {
            j.usarBloco(pb);
            j.clicar(a.nome());
            ok(j.distanceToSqr(Vec3.atCenterOf(pa)) < 30, "devia ter viajado");
            BlockPos pes = j.blockPosition();
            ok(n.getBlockState(pes).getCollisionShape(n, pes).isEmpty() && n.getBlockState(pes.above()).getCollisionShape(n, pes.above()).isEmpty(), "chegou dentro de um bloco");
        }).thenSucceed();
    }

    // ------------------------------------------------------------ armas e energia

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "armas", timeoutTicks = 5000)
    public static void armas(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 14);
        Boneco j = jogador(n, "Atirador", p);
        GameTestSequence s = h.startSequence();
        for (var arma : List.of(Armas.PISTOLA, Armas.METRALHADORA, Armas.ESPINGARDA, Armas.FUZIL, Armas.PRECISAO, Armas.REVOLVER, Armas.SERRADA, Armas.CARABINA, Armas.PESADONA, Armas.PREGADOR, Armas.BESTA,
                Armas.MOEDA, Armas.ARAPUCA, Armas.FORNALHA, Armas.LOBO, Armas.PROFESSOR)) {
            Infectado[] alvo = new Infectado[1];
            Arma a = arma.get();
            String nome = a.toString();
            s.thenExecuteAfter(5, () -> {
                j.getInventory().clearContent();
                j.segurar(a, 1);
                j.atirar();
                igual(Arma.balas(j.getMainHandItem()), 0, nome + " sem munição");
                ok(j.leu("Sem munição"), "devia avisar que falta munição");
                j.dar(a.municao.get(), a.f.pente() + 3);
            }).thenExecuteAfter(30, () -> {
                j.atirar();
                igual(Arma.balas(j.getMainHandItem()), a.f.pente(), nome + " recarregada");
                igual(j.tem(a.municao.get()), 3, nome + ": munição que sobra no bolso");
            }).thenExecuteAfter(a.f.recarga() + 5, () -> {
                alvo[0] = por(n, Gentes.INFECTADO.get(), p.getX() + 0.5, p.getY(), p.getZ() + 6.5);
                alvo[0].setNoAi(true);
                j.setHealth(20);
            }).thenExecuteAfter(3, () -> {
                float vida = alvo[0].getHealth();
                j.olhar(alvo[0]);
                j.atirar();
                igual(Arma.balas(j.getMainHandItem()), a.f.pente() - 1, nome + " depois do tiro");
                // Arma que espalha pode errar um tiro; cinco seguidos, não.
                for (int i = 0; i < 5 && alvo[0].getHealth() >= vida; i++) Arma.disparar(n, j, a.f, 1, 1);
                ok(alvo[0].getHealth() < vida, nome + " devia ferir a 6 blocos");
                alvo[0].discard();
            });
        }
        // Com a arma no olho o tiro vai onde se aponta; da cintura, nem sempre.
        Infectado[] z = new Infectado[1];
        int[] certos = new int[2];
        s.thenExecuteAfter(5, () -> {
            z[0] = por(n, Gentes.INFECTADO.get(), p.getX() + 0.5, p.getY(), p.getZ() + 13.5);
            z[0].setNoAi(true);
            j.ir(p.getX() + 0.5, p.getY(), p.getZ() - 12.5);
        });
        for (int v = 0; v < 2; v++) for (int k = 0; k < 30; k++) {
            int qual = v;
            s.thenExecuteAfter(4, () -> {
                j.segurar(Armas.METRALHADORA.get(), 1);
                j.getMainHandItem().set(Armas.BALAS.get(), 25);
                j.olhar(z[0]);
                if (qual == 1 && !j.isUsingItem()) j.usarItem();
                igual(Arma.mirando(j), qual == 1, "mirando");
                z[0].setHealth(z[0].getMaxHealth());
                j.atirar();
                igual(Arma.balas(j.getMainHandItem()), 24, "atirou");
                if (z[0].getHealth() < z[0].getMaxHealth()) certos[qual]++;
            });
        }
        s.thenExecute(() -> {
            System.out.println("[mira] a 26 blocos: da cintura " + certos[0] + " de 30, mirando " + certos[1] + " de 30");
            ok(certos[1] >= 27 && certos[0] <= 22, "mirar devia valer a pena: " + certos[0] + " e " + certos[1]);
            z[0].discard();
        }).thenSucceed();
    }

    /** Bala de soldado passa pelo colega e a do aliado passa pelo chefe; as dos outros ferem. */
    @GameTest(templateNamespace = "aac_teste", template = V, batch = "fogoamigo", timeoutTicks = 400)
    public static void balaNaoFereCompanheiro(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 14);
        Boneco j = jogador(n, "Chefe", p.offset(6, 0, 3));
        double x = p.getX() + 0.5, z = p.getZ() + 0.5;
        Sobrevivente atira = gente(n, Papel.SOLDADO, "A", x, p.getY(), z), colega = gente(n, Papel.SOLDADO, "A", x, p.getY(), z + 3);
        Sobrevivente rival = gente(n, Papel.SOLDADO, "B", x - 4, p.getY(), z), aliado = gente(n, Papel.ANDARILHO, "", x + 6, p.getY(), z);
        Infectado fim = por(n, Gentes.INFECTADO.get(), x, p.getY(), z + 6), fimDoChefe = por(n, Gentes.INFECTADO.get(), x + 6, p.getY(), z + 6);
        for (var m : List.of(atira, colega, rival, aliado, fim, fimDoChefe)) m.setNoAi(true);
        aliado.virarAliado(j);
        h.startSequence().thenExecuteAfter(3, () -> {
            var frente = new net.minecraft.world.phys.Vec3(0, 0, 1);
            // Altura fixa: um brutamontes atiraria por cima da cabeça do alvo.
            java.util.function.Function<Sobrevivente, Vec3> alto = q -> new Vec3(q.getX(), p.getY() + 1.1, q.getZ());
            j.setHealth(20);
            float a = colega.getHealth(), b = fim.getHealth(), c = fimDoChefe.getHealth();
            Arma.tiro(n, atira, alto.apply(atira), frente, 20, 4);
            igual(colega.getHealth(), a, "vida do colega");
            ok(fim.getHealth() < b, "a bala devia seguir até o infectado");
            Arma.tiro(n, aliado, alto.apply(aliado), frente, 20, 4);
            igual(j.getHealth(), 20F, "vida do chefe");
            ok(fimDoChefe.getHealth() < c, "a bala do aliado devia seguir até o infectado");
            Arma.tiro(n, rival, alto.apply(atira), frente, 20, 4);
            ok(colega.getHealth() < a, "soldado de outro reino fere");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "energia", timeoutTicks = 2000)
    public static void maquinasSoComEnergia(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 14);
        Boneco j = jogador(n, "Eletricista", p);
        BlockPos ger = p.offset(-3, 0, -3), fab = ger.east(2), tor = ger.east(4), cer = ger.east(6);
        Infectado[] z = new Infectado[2];
        h.startSequence().thenExecuteAfter(2, () -> {
            Object[][] l = {{ger, Blocos.GERADOR.get()}, {ger.east(), Blocos.CABO.get()}, {fab, Blocos.FABRICA.get()}, {fab.east(), Blocos.CABO.get()}, {tor, Blocos.TORRETA.get()}, {tor.east(), Blocos.CABO.get()}, {cer, Blocos.CERCA.get()}};
            for (Object[] o : l) {
                j.segurar((net.minecraft.world.level.block.Block) o[1], 1);
                j.usarBloco(((BlockPos) o[0]).below());
                ok(n.getBlockState((BlockPos) o[0]).is((net.minecraft.world.level.block.Block) o[1]), "não colocou " + o[1]);
            }
            j.setShiftKeyDown(true);
            j.segurar(Items.GUNPOWDER, 2);
            j.usarBloco(fab);
            ok(j.getMainHandItem().isEmpty(), "agachado devia pôr a pilha inteira");
            j.segurar(Items.COPPER_INGOT, 2);
            j.usarBloco(fab);
            j.segurar(AquiAindaCresce.RETALHO.get(), 2);
            j.usarBloco(fab);
            j.segurar(Armas.LEVE.get(), 20);
            j.setShiftKeyDown(false);
            j.usarBloco(tor);
            ok(j.getMainHandItem().isEmpty(), "a torreta devia guardar as balas");
            z[0] = por(n, Gentes.INFECTADO.get(), tor.getX() + 0.5, tor.getY(), tor.getZ() - 6.5);
            z[1] = por(n, Gentes.INFECTADO.get(), cer.getX() + 0.5, cer.getY(), cer.getZ() + 1.1);
            z[0].setNoAi(true);
            z[1].setNoAi(true);
        }).thenExecuteAfter(200, () -> {
            igual(z[0].getHealth(), z[0].getMaxHealth(), "torreta sem energia não atira");
            igual(z[1].getHealth(), z[1].getMaxHealth(), "cerca sem energia não fere");
            j.segurar(Items.AIR, 0);
            j.usarBloco(fab);
            ok(j.leu("SEM ENERGIA") && j.leu("Pronta: 0"), "fábrica sem energia não produz: " + j.lido);
            j.segurar(Items.COAL, 5);
            j.usarBloco(ger);
        }).thenExecuteAfter(120, () -> {
            j.segurar(Items.AIR, 0);
            j.usarBloco(fab);
            ok(j.leu("SÓ TRABALHA DENTRO DO SEU REINO") && j.leu("Pólvora 2"), "fábrica fora de um reino não trabalha: " + j.lido);
            Mundo m = br.aquiaindacresce.poder.Estado.de(n.getServer());
            Reino r = m.fundar(j.getStringUUID(), fab.getX(), fab.getY(), fab.getZ());
            j.setShiftKeyDown(true);
            j.usarBloco(fab);
            ok(j.leu("PEDE FORTALEZA"), "acampamento não faz munição pesada: " + j.lido);
            j.usarBloco(fab);
            j.usarBloco(fab);
            j.setShiftKeyDown(false);
            r.nivel = 5;
        }).thenExecuteAfter(300, () -> {
            ok(z[0].isDeadOrDying() || z[0].getHealth() < z[0].getMaxHealth(), "torreta ligada devia atirar");
            ok(z[1].isDeadOrDying() || z[1].getHealth() < z[1].getMaxHealth(), "cerca ligada devia ferir");
            ok(n.getBlockState(fab).getValue(BlockStateProperties.LIT), "a fábrica devia estar acesa");
            j.segurar(Items.AIR, 0);
            j.usarBloco(fab);
            igual(j.tem(Armas.LEVE.get()), 20, "a fábrica devia render 10 por carga");
        }).thenSucceed();
    }

    /** Fuzil na bancada: em lugar nenhum fora do próprio reino, e lá só a partir de Fortaleza. */
    @GameTest(templateNamespace = "aac_teste", template = V, batch = "oficina", timeoutTicks = 400)
    public static void armaDeGuerraPedeReino(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 8);
        Boneco j = jogador(n, "Ferreiro", p);
        Mundo m = br.aquiaindacresce.poder.Estado.de(n.getServer());
        n.setBlockAndUpdate(p.east(), net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState());
        java.util.function.Function<String, Boolean> sai = nome -> {
            var bancada = new net.minecraft.world.inventory.CraftingMenu(9, j.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(n, p.east()));
            var receita = (net.minecraft.world.item.crafting.ShapedRecipe) n.getRecipeManager().byKey(AquiAindaCresce.id(nome)).orElseThrow().value();
            for (int i = 0; i < receita.getIngredients().size(); i++) {
                var in = receita.getIngredients().get(i);
                if (!in.isEmpty()) bancada.getSlot(1 + i / receita.getWidth() * 3 + i % receita.getWidth()).set(in.getItems()[0].copy());
            }
            return bancada.getSlot(0).hasItem();
        };
        h.startSequence().thenExecuteAfter(3, () -> {
            ok(sai.apply("pistola"), "pistola se faz em qualquer lugar");
            ok(!sai.apply("fuzil") && j.leu("a partir de Fortaleza"), "fuzil fora do reino: " + j.lido);
            Reino r = m.fundar(j.getStringUUID(), p.getX(), p.getY(), p.getZ());
            ok(sai.apply("submetralhadora"), "acampamento faz submetralhadora");
            ok(!sai.apply("fuzil"), "acampamento não faz fuzil");
            r.nivel = 3;
            ok(sai.apply("fuzil") && !sai.apply("lanca_foguetes"), "fortaleza faz fuzil, e não lança-foguetes");
            r.nivel = 4;
            ok(sai.apply("lanca_foguetes"), "cidade faz lança-foguetes");
        }).thenSucceed();
    }

    // ------------------------------------------------------------ pedágio

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "pedagio", timeoutTicks = 800)
    public static void pedagio(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        int y = 0;
        Cenario.carregar(n, 1910, -685, 3);
        for (int k = 90; k > 60 && y == 0; k--) if (!n.getBlockState(new BlockPos(1910, k, -685)).getCollisionShape(n, new BlockPos(1910, k, -685)).isEmpty()) y = k + 1;
        ok(y > 60, "a ponte não existe");
        int alt = y;
        Sobrevivente c = gente(n, Papel.COBRADOR, "A", 1908.5, alt, -684.5);
        c.setNoAi(true);
        Boneco bom = Boneco.entrar(n, "Pagador", 1910.5, alt, -664.5), mau = Boneco.entrar(n, "Penetra", 1910.5, alt, -663.5);
        h.startSequence().thenExecuteAfter(40, () -> {
            ok(bom.leu("Pedágio à frente"), "devia avisar antes do meio");
            bom.dar(Armas.FICHA.get(), 7);
            bom.ir(1910.5, alt, -676.5);
            bom.falarCom(c);
            bom.clicar("Pagar");
            igual(bom.tem(Armas.FICHA.get()), 2, "o pedágio custa " + Pedagio.PRECO);
            bom.ir(1910.5, alt, -684.5);
        }).thenExecuteAfter(40, () -> {
            ok(!m.hostil("A", bom.getStringUUID()), "quem pagou não pode virar alvo");
            mau.ir(1910.5, alt, -684.5);
        }).thenExecuteAfter(40, () -> {
            ok(m.hostil("A", mau.getStringUUID()), "quem furou devia virar alvo");
            ok(mau.leu("furou o pedágio"), "o cobrador devia gritar");
            ok(c.inimigo(mau) && !c.inimigo(bom), "o cobrador mira só em quem furou");
        }).thenSucceed();
    }

    // ------------------------------------------------------------ gente

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "recrutar", timeoutTicks = 4000)
    public static void recrutarOrdensETreino(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 14);
        Boneco j = jogador(n, "Chefe", p);
        Sobrevivente s = gente(n, Papel.ANDARILHO, "", p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
        double[] onde = new double[3];
        h.startSequence().thenExecuteAfter(5, () -> {
            j.falarCom(s);
            j.clicar("Recrutar com comida");
            igual(s.papel, Papel.ANDARILHO, "sem ração não recruta");
            j.dar(Itens.RACAO.get(), 4);
            j.falarCom(s);
            j.clicar("Recrutar com comida");
            igual(s.papel, Papel.ALIADO, "devia virar aliado");
            igual(j.tem(Itens.RACAO.get()), 1, "custa 3 rações");
            j.segurar(Armas.TACO.get(), 1);
            j.falarCom(s);
            ok(s.getMainHandItem().is(Armas.TACO.get()), "devia pegar a arma");
            j.getInventory().clearContent();
            j.ir(p.getX() + 12.5, p.getY(), p.getZ() + 12.5);
        }).thenExecuteAfter(160, () -> {
            ok(s.distanceTo(j) < 7, "devia seguir o chefe, está a " + s.distanceTo(j));
            j.falarCom(s);
            j.clicar("Guarde este lugar");
            onde[0] = s.getX();
            onde[1] = s.getZ();
            j.ir(p.getX() - 12.5, p.getY(), p.getZ() - 12.5);
        }).thenExecuteAfter(300, () -> {
            ok(Math.hypot(s.getX() - onde[0], s.getZ() - onde[1]) < 9, "quem guarda não sai do lugar");
            j.ir(s.getX() + 1, s.getY(), s.getZ());
            j.falarCom(s);
            j.clicar("Patrulhe");
            ok(!s.seguindo && s.getRestrictRadius() > 20, "patrulha circula mais longe");
            j.falarCom(s);
            j.clicar("Guarde este lugar");
            // O corpo é sorteado: um magro nasce com menos de 24.
            onde[2] = s.getMaxHealth();
            n.setBlock(s.blockPosition().offset(3, 0, 0), Blocos.BONECO.get().defaultBlockState(), 3);
        }).thenExecuteAfter(2500, () -> {
            ok(s.treino >= 1, "perto do boneco devia treinar");
            ok(s.getMaxHealth() > onde[2], "treino devia dar mais vida");
            CompoundTag t = new CompoundTag();
            s.addAdditionalSaveData(t);
            Sobrevivente c = Gentes.SOBREVIVENTE.get().create(n);
            c.readAdditionalSaveData(t);
            ok(c.papel == Papel.ALIADO && j.getUUID().equals(c.senhor) && c.treino == s.treino, "o aliado devia sobreviver ao salvar");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "prisao", timeoutTicks = 600)
    public static void prenderESoltar(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 10);
        Boneco j = jogador(n, "Carcereiro", p);
        Sobrevivente s = gente(n, Papel.SOLDADO, "B", p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
        h.startSequence().thenExecuteAfter(5, () -> {
            j.segurar(Diversos.ALGEMA.get(), 1);
            j.falarCom(s);
            ok(s.papel == Papel.SOLDADO && j.leu("força para resistir"), "inteiro ele resiste");
            s.setHealth(4);
            j.falarCom(s);
            igual(s.papel, Papel.PRISIONEIRO, "ferido devia ser preso");
            ok(j.getMainHandItem().isEmpty(), "gasta a algema");
            j.falarCom(s);
            j.clicar("Deixar preso");
            ok(!s.seguindo, "devia ficar");
            j.falarCom(s);
            j.clicar("Interrogar");
            j.falarCom(s);
            j.clicar("Soltar");
            igual(s.papel, Papel.ANDARILHO, "solto vira andarilho");
            ok(s.senhor == null, "solto não tem dono");
        }).thenSucceed();
    }

    // ------------------------------------------------------------ poder

    private static Reino fundar(ServerLevel n, Boneco j, BlockPos p) {
        Mundo m = br.aquiaindacresce.poder.Estado.de(n.getServer());
        Cenario.veterano(m, j);
        List<Sobrevivente> g = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Sobrevivente s = gente(n, Papel.ANDARILHO, "", j.getX(), j.getY(), j.getZ());
            s.virarAliado(j);
            g.add(s);
        }
        j.segurar(Blocos.TRONO.get(), 1);
        j.usarBloco(p.below());
        g.forEach(Sobrevivente::discard);
        Reino r = m.reinoDe(j.getStringUUID());
        if (r != null) r.forca -= 3;
        return r;
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "fundar", timeoutTicks = 600)
    public static void fundarReino(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 10);
        Boneco j = jogador(n, "Fundador", p), o = jogador(n, "Vizinho", p.south(3));
        h.startSequence().thenExecuteAfter(5, () -> {
            j.segurar(Blocos.TRONO.get(), 1);
            j.usarBloco(p.east(3).below());
            ok(m.reinoDe(j.getStringUUID()) == null && n.getBlockState(p.east(3)).isAir(), "desconhecido não funda reino");
            ok(j.leu("derrubar mais 2 covis, cumprir mais 3 missões, explorar mais 5 ruínas, ter 3 aliados a mais"), "devia dizer o que falta: " + j.lido);
            Reino r = fundar(n, j, p.east(3));
            ok(r != null, "o trono devia fundar um reino: " + j.lido);
            igual(m.reinos.size(), 6, "seis reinos");
            ok(fundar(n, o, p.west(3)) == null && n.getBlockState(p.west(3)).isAir(), "não pode fundar colado em outro");
            j.segurar(Items.AIR, 0);
            j.dar(Itens.RACAO.get(), 3);
            j.usarBloco(p.east(3));
            int antes = r.comida;
            j.clicar("Guardar comida");
            igual(r.comida, antes + 24, "comida no celeiro");
            Ideologia i = r.ideologia;
            j.clicar("Regime");
            ok(r.ideologia != i, "o regime devia mudar");
            o.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            o.usarBloco(p.east(3));
            ok(o.leu("Só há um jeito de sentar nele") && o.semMenu(), "trono alheio não abre");
            Mundo c = Mundo.ler(m.salvar());
            igual(c.salvar(), m.salvar(), "salvar e abrir");
            n.destroyBlock(p.east(3), false);
            ok(m.reinoDe(j.getStringUUID()) == null, "sem trono não há reino");
        }).thenSucceed();
    }

    private static BlockPos salaDoRei(ServerLevel n, Reino r) {
        Cenario.carregar(n, r.x, r.z, (r.raio >> 4) + 2);
        return new BlockPos(r.x, r.y + 1, r.z - 3);
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "tomar", timeoutTicks = 1200)
    public static void matarReiETomarOTrono(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        GameTestSequence s = h.startSequence();
        List<Boneco> js = new ArrayList<>();
        for (String id : List.of("A", "B", "C", "D", "N")) {
            Reino r = m.reinos.get(id);
            s.thenExecute(() -> {
                BlockPos sala = salaDoRei(n, r);
                js.forEach(Boneco::sair);
                js.clear();
                js.add(jogador(n, "Regicida" + id, sala.south(5)));
                js.get(0).setInvulnerable(true);
                Cenario.povoar = true;
            }).thenExecuteAfter(100, () -> {
                Cenario.povoar = false;
                Boneco j = js.get(0);
                BlockPos sala = salaDoRei(n, r), trono = null;
                List<Sobrevivente> reis = n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(20), x -> x.papel == Papel.REI);
                igual(reis.size(), 1, "reis em " + r.nome);
                Sobrevivente rei = reis.get(0);
                ok(!rei.isInWall(), "o rei de " + r.nome + " nasceu dentro da parede");
                ok(n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(90), x -> x.papel == Papel.COMERCIANTE).size() == 1, "falta o comerciante de " + r.nome);
                for (Papel q : new Papel[] {Papel.COMERCIANTE, Papel.ARMEIRO, Papel.MEDICO, Papel.SERVO_LEAL}) {
                    List<Sobrevivente> g = n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(60), x -> x.papel == q);
                    igual(g.size(), 1, q.nome + " em " + r.nome);
                    ok(!g.get(0).isInWall() && Math.abs(g.get(0).getY() - r.y) < 4 && g.get(0).isCustomNameVisible(), q.nome + " de " + r.nome + " fora do lugar: " + g.get(0).position());
                    g.get(0).hurt(n.damageSources().generic(), 100);
                    ok(g.get(0).isAlive(), "ninguém mata " + q.nome + " sem querer");
                }
                ok(n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(90), x -> x.papel == Papel.SOLDADO).size() > 1, "faltam soldados em " + r.nome);
                for (BlockPos q : BlockPos.betweenClosed(sala.offset(-12, -3, -12), sala.offset(12, 12, 12))) if (n.getBlockState(q).is(Blocos.TRONO.get())) trono = q.immutable();
                ok(trono != null, "falta o trono de " + r.nome);
                String nome = rei.getName().getString();
                igual(nome, r.rei, "nome do rei");
                ok(rei.getMainHandItem().is(Armas.doRei(id)), "o rei de " + r.nome + " devia ter a arma dele, tem " + rei.getMainHandItem());
                List<Canhao> canhoes = n.getEntitiesOfClass(Canhao.class, new AABB(sala).inflate(60));
                System.out.println("[cerco] " + r.nome + ": canhões em " + canhoes.stream().map(q -> q.blockPosition().subtract(sala).toShortString()).toList() + " de " + r.defesas);
                igual(canhoes.size(), r.defesas, "canhões em " + r.nome);
                rei.hurt(n.damageSources().playerAttack(j), 1000);
                ok(!rei.isDeadOrDying() && j.leu("Derrube os canhões de defesa: " + r.defesas), "canhão de pé protege o rei: " + j.lido);
                int gente = n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(90), x -> x.papel == Papel.SOLDADO && !x.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()).size();
                ok(gente > 1, "soldados deviam vestir a armadura do reino, vestem " + gente);
                for (Canhao q : canhoes) q.hurt(n.damageSources().explosion(null, j), 1000);
                ok(j.leu("está exposto"), "devia avisar que o rei ficou sem defesa");
                rei.hurt(n.damageSources().playerAttack(j), 1000);
                ok(rei.isDeadOrDying(), "o rei devia morrer");
                ok(r.dono.isEmpty() && !r.rei.equals(nome) && j.leu("não tem um reino à altura"), "sem reino à altura outro rei assume em " + r.nome);
                Cenario.veterano(m, j);
                r.nivel = 1;
                Sobrevivente outro = gente(n, Papel.REI, id, rei.getX(), rei.getY(), rei.getZ());
                outro.hurt(n.damageSources().playerAttack(j), 1000);
                igual(r.dono, j.getStringUUID(), "o trono devia mudar de dono em " + r.nome);
                ok(n.getEntitiesOfClass(ItemEntity.class, rei.getBoundingBox().inflate(6), i -> i.getItem().is(Diversos.PEDACO_DE_MAPA.get())).size() >= 1, "rei devia deixar um pedaço de mapa");
                j.segurar(Items.AIR, 0);
                j.usarBloco(trono);
                ok(j.temBotao("Regime"), "o novo dono devia governar pelo trono de " + r.nome);
                j.closeContainer();
                j.gameMode.destroyBlock(trono);
                ok(n.getBlockState(trono).is(Blocos.TRONO.get()), "trono original não quebra");
            });
        }
        s.thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "alianca", timeoutTicks = 600)
    public static void vassaloETraicao(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 10);
        Boneco j = jogador(n, "Diplomata", p);
        String id = j.getStringUUID(), eu = Mundo.chave(id);
        Sobrevivente a = gente(n, Papel.REI, "A", p.getX() + 2.5, p.getY(), p.getZ() + 0.5), b = gente(n, Papel.REI, "B", p.getX() - 2.5, p.getY(), p.getZ() + 0.5);
        h.startSequence().thenExecuteAfter(5, () -> {
            igual(m.relacao("A", "B"), -1, "ninguém é aliado de ninguém");
            for (int i = 0; i < 2; i++) {
                j.dar(Armas.FICHA.get(), 10);
                j.falarCom(a);
                ok(!j.temBotao("aliança") && j.temBotao("Jurar servir"), "ou serve, ou é guerra");
                j.clicar("Oferecer tributo");
            }
            ok(m.respeito(id, "A") == 4 && j.tem(Armas.FICHA.get()) == 10 && j.leu("Já peguei o seu hoje"), "um tributo por dia");
            for (int i = 0; i < 9; i++) {
                m.ultimoDia++;
                j.dar(Armas.FICHA.get(), 10);
                j.falarCom(a);
                j.clicar("Oferecer tributo");
            }
            igual(m.respeito(id, "A"), 20, "ficha só compra o começo da confiança");
            j.falarCom(b);
            j.clicar("Declarar guerra");
            igual(m.relacao("B", eu), -1, "guerra declarada");
            ok(!m.seTrairam("B", eu), "guerra sem juramento não é traição");
            // Com um trono, a conversa muda: quem se ajoelha para quem?
            Reino meu = m.fundar(id, -2900, 70, 0);
            m.desarmados.remove(id);
            ok(a.inimigo(j), "rei novo está em guerra com todos");
            m.desarmados.add(id);
            ok(!a.inimigo(j), "de mãos limpas ainda se conversa");
            j.falarCom(a);
            ok(!j.temBotao("Jurar servir"), "rei não vira servo");
            j.clicar("Ajoelhe-se diante de");
            ok(m.relacao("A", meu.id) == -1 && j.leu("reino menor que o meu"), "acampamento não manda em fortaleza");
            meu.nivel = 3;
            meu.forca = 60;
            j.falarCom(a);
            j.clicar("Ajoelhe-se diante de");
            ok(m.senhorDe("A") == meu && m.daCasa(id, "A"), "vassalo");
            j.falarCom(a);
            j.clicar("Trair");
            ok(m.relacao("A", meu.id) == -1 && m.hostil("A", id) && a.inimigo(j), "os traídos atacam");
            ok(!m.ajoelhar("A", meu.id) && m.recusaJoelho(meu, m.reinos.get("A")).contains("segunda chance"), "nunca mais");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "carreira", timeoutTicks = 900)
    public static void carreiraNaCorte(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Servidor", p);
        String id = j.getStringUUID();
        Reino r = m.reinos.get("C");
        Sobrevivente rei = gente(n, Papel.REI, "C", p.getX() + 2.5, p.getY(), p.getZ() + 0.5), a = gente(n, Papel.SOLDADO, "C", p.getX() - 4.5, p.getY(), p.getZ() + 0.5),
                b = gente(n, Papel.SOLDADO, "C", p.getX() - 4.5, p.getY(), p.getZ() + 4.5), loja = gente(n, Papel.COMERCIANTE, "C", p.getX() + 0.5, p.getY(), p.getZ() - 2.5);
        Runnable corte = () -> {
            j.falarCom(rei);
            j.clicar("Meu serviço");
        };
        h.startSequence().thenExecuteAfter(5, () -> {
            j.falarCom(rei);
            j.clicar("Jurar servir");
            igual(m.servindo(id), r, "juramento");
            corte.run();
            ok(!j.temBotao("escolta") && !j.temBotao("exército") && !j.temBotao("cofre"), "servo não manda em nada");
            j.clicar("Pedir promoção");
            igual(m.carreira(id).cargo, Cargo.SERVO, "sem mérito não sobe");
            // Missão.
            j.clicar("Pedir uma missão");
            j.clicar("Considere feito");
            Missoes.Missao q = Missoes.atual(j);
            ok(q != null && q.rei().equals("C") && q.merito() > 0, "missão do rei: " + q);
            j.clicar("Sobre a minha missão");
            for (int i = 0; i < 40 && q.tipo() != Missoes.Tipo.ENTREGAR; i++) {
                m.carreira(id).missoes = 0;
                j.clicar("Não vou conseguir");
                m.carreira(id).merito = i + 1;
                j.clicar("Pedir uma missão");
                j.clicar("Considere feito");
                q = Missoes.atual(j);
            }
            m.carreira(id).merito = 0;
            m.carreira(id).missoes = 1;
            igual(q.tipo(), Missoes.Tipo.ENTREGAR, "alguma entrega");
            j.dar(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(q.item())), q.quantos());
            corte.run();
            j.clicar("Missão cumprida");
            igual(m.carreira(id).merito, q.merito(), "mérito da missão");
            ok(j.tem(Armas.FICHA.get()) >= q.premio() && Missoes.atual(j) == null, "missão paga e encerrada");
            igual(m.respeito(id, "C"), 9, "confiança do juramento e da missão");
            j.clicar("Pedir uma missão");
            j.clicar("Considere feito");
            Missoes.Missao seg = Missoes.atual(j);
            ok(seg != null, "segunda missão do dia");
            j.clicar("Não vou conseguir");
            j.clicar("Pedir uma missão");
            ok(Missoes.atual(j) == null && j.leu("Por hoje chega"), "duas missões por dia");
            m.carreira(id).merito = q.merito();
            // Doação.
            j.dar(AquiAindaCresce.RETALHO.get(), 64);
            int sucata = r.sucata;
            j.clicar("Contribuir");
            j.clicar("16 x");
            igual(r.sucata, sucata + 16, "sucata no cofre");
            ok(m.carreira(id).merito > q.merito(), "doação dá mérito");
            j.clicar("Voltar");
            // Soldado: farda e desconto.
            m.merecer(id, 20);
            m.mudarRespeito(id, "C", 5 - m.respeito(id, "C"));
            j.clicar("Pedir promoção");
            ok(m.carreira(id).cargo == Cargo.SERVO && j.leu("3 de confiança"), "mérito sem confiança não sobe");
            m.mudarRespeito(id, "C", 20);
            j.clicar("Pedir promoção");
            igual(m.carreira(id).cargo, Cargo.SOLDADO, "promovido");
            ok(j.tem(Itens.CONJUNTOS.stream().filter(c -> c.id().equals("forja")).findFirst().orElseThrow().pecas().get(1).get()) == 1, "ganhou a farda");
            j.closeContainer();
            j.falarCom(loja);
            int antes = j.tem(Armas.FICHA.get());
            j.dar(Armas.FICHA.get(), 20);
            j.clicar("Clean Water");
            igual(j.tem(Armas.FICHA.get()), antes + 17, "água de 3 com desconto ainda é 3");
            j.clicar("Light Ammo");
            igual(j.tem(Armas.FICHA.get()), antes + 1, "munição custa o dobro: 16 com desconto");
            j.closeContainer();
            // Sargento: escolta.
            m.merecer(id, 60);
            corte.run();
            j.clicar("Pedir promoção");
            j.clicar("Pedir escolta");
            igual(Exercito.escolta(j).size(), 2, "dois na escolta");
            ok(a.seguindo && b.seguindo && !a.inimigo(j) && a.companheiro(j), "escolta obedece");
            j.closeContainer();
            j.ir(p.getX() + 11.5, p.getY(), p.getZ() - 9.5);
        }).thenExecuteAfter(100, () -> {
            ok(a.distanceTo(j) < 9 && b.distanceTo(j) < 9, "a escolta devia seguir: " + a.distanceTo(j) + " e " + b.distanceTo(j));
            Sobrevivente x = gente(n, Papel.SAQUEADOR, "", p.getX() + 8.5, p.getY(), p.getZ() - 4.5);
            x.hurt(n.damageSources().playerAttack(j), 1);
            a.setTarget(x);
            igual(a.getTarget(), x, "escolta luta contra bandido");
            x.discard();
            j.ir(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            // Capitão: melhorar o reino.
            m.merecer(id, 100);
            m.mudarRespeito(id, "C", 15);
            corte.run();
            j.clicar("Dispensar a escolta");
            ok(a.senhor == null && !b.seguindo, "dispensados");
            j.clicar("Pedir promoção");
            igual(m.carreira(id).cargo, Cargo.CAPITAO, "capitão");
            r.sucata = 700;
            r.fichas = 300;
            r.comida = 100;
            j.clicar("Melhorar o reino");
            j.clicar("Subir para Cidade");
            igual(r.nivel, 4, "o reino subiu");
            int forca = r.forca;
            j.clicar("Recrutar");
            igual(r.forca, forca + 3, "recrutou");
            j.clicar("Voltar");
            ok(!j.temBotao("Falar dos outros reinos"), "capitão não faz política");
            // General e Mão do Rei.
            m.merecer(id, 500);
            m.mudarRespeito(id, "C", 60);
            j.clicar("Pedir promoção");
            j.clicar("Falar dos outros reinos");
            m.reinos.get("B").forca = 8;
            r.forca = 30;
            j.clicar("Exigir que Toca Verde se ajoelhe");
            ok(m.senhorDe("B") == r && !m.hostil("B", id), "vassalo pedido pelo general");
            j.clicar("Romper com Toca Verde");
            igual(m.relacao("C", "B"), 1, "uma ordem grande por dia");
            m.carreira(id).diaOrdem = -1;
            j.clicar("Romper com Toca Verde");
            m.desarmados.remove(id);
            ok(m.hostil("B", id), "inimigo do reino é inimigo do general");
            igual(m.relacao("C", "B"), -1, "traído");
            ok(m.recusaJoelho(r, m.reinos.get("B")).contains("segunda chance"), "não tem volta");
            j.clicar("Voltar");
            j.clicar("Pedir promoção");
            igual(m.carreira(id).cargo, Cargo.MAO, "Mão do Rei");
            int bolso = j.tem(Armas.FICHA.get());
            r.fichas = 100;
            j.clicar("Usar o cofre");
            j.clicar("Usar o cofre");
            igual(j.tem(Armas.FICHA.get()), bolso + 40, "cofre uma vez por dia");
            j.clicar("O que cada cargo");
            j.clicar("Voltar");
            br.aquiaindacresce.gente.Poder.passarDia(n.getServer(), m);
            igual(j.tem(Armas.FICHA.get()), bolso + 60, "salário da Mão do Rei");
            // O rei cai sozinho: o trono é da Mão.
            r.dono = "";
            rei.kill();
            igual(r.dono, id, "a Mão do Rei herda");
            ok(m.servindo(id) == null, "quem reina não serve mais ali");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "ataque", timeoutTicks = 1600)
    public static void comandarAtaque(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Reino c = m.reinos.get("C"), d = m.reinos.get("D");
        BlockPos p = palco(n, 8), sala = salaDoRei(n, d);
        Boneco j = jogador(n, "General", p);
        String id = j.getStringUUID();
        Sobrevivente fornalha = gente(n, Papel.REI, "C", p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
        m.ultimoDia = 5;
        m.jurar(id, "C");
        m.merecer(id, 130);
        m.mudarRespeito(id, "C", 40);
        while (m.promover(id) != null) { }
        c.forca = 30;
        j.setInvulnerable(true);
        Sobrevivente[] lobo = new Sobrevivente[1];
        BlockPos[] campo = new BlockPos[1];
        h.startSequence().thenExecuteAfter(5, () -> {
            m.ajoelhar("B", "C");
            j.falarCom(fornalha);
            j.clicar("Meu serviço");
            j.clicar("Comandar o exército");
            ok(!j.temBotao("Toca Verde") && j.temBotao("Alfândega"), "todos são inimigos, menos o vassalo");
            j.clicar("Covil");
            j.clicar("Marchar contra");
            ok(j.leu("Ninguém marcha às cegas"), "sem espiar não marcha");
            c.fichas = 100;
            j.clicar("Mandar um espião");
            igual(c.fichas, 75, "o espião custa");
            m.observou(id, "D");
            c.armaduras = c.armas = 0;
            j.falarCom(fornalha);
            j.clicar("Meu serviço");
            j.clicar("Comandar o exército");
            j.clicar("Covil");
            j.clicar("Marchar contra");
            ok(j.leu("12 armaduras, 12 armas pesadas") && m.campanhas.isEmpty(), "sem preparo não marcha: " + j.lido.get(j.lido.size() - 1));
            // Agora com o arsenal cheio.
            c.armaduras = c.armas = 30;
            c.carros = 3;
            c.comida = 200;
            j.clicar("Marchar contra");
            j.clicar("Eu vou na frente");
            ok(m.campanhas.containsKey(id), "campanha marcada");
            igual(c.comida, 152, "a marcha come");
            igual(j.tem(Blocos.ESTANDARTE.get()), 1, "recebeu o estandarte");
            ok(m.recusaOrdem(br.aquiaindacresce.poder.Ordem.ATAQUE, id, d) != null, "um ataque por dia");
            igual(Exercito.tropa(j).size(), 0, "longe do alvo não há tropa");
            j.segurar(Blocos.ESTANDARTE.get(), 1);
            j.ir(sala.getX() + 3.5, sala.getY() + 30, sala.getZ() + 6.5);
            n.setBlock(sala.offset(0, 28, 6), Blocks.STONE.defaultBlockState(), 3);
            j.usarBloco(sala.offset(0, 28, 6));
            ok(!m.campanhas.get(id).armado() && j.leu("Perto demais"), "cerco se arma fora dos muros: " + j.lido.subList(Math.max(0, j.lido.size() - 3), j.lido.size()) + j.getMainHandItem() + n.getBlockState(sala.offset(0, 29, 6)));
            int x = d.x, z = d.z + d.raio + 40;
            Cenario.carregar(n, x, z, 3);
            campo[0] = new BlockPos(x, chao(x, z) + 6, z);
            for (BlockPos q : BlockPos.betweenClosed(campo[0].offset(-14, -1, -14), campo[0].offset(14, 6, 14))) n.setBlock(q, (q.getY() < campo[0].getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
            j.ir(x + 2.5, campo[0].getY(), z + 0.5);
            j.segurar(Blocos.ESTANDARTE.get(), 1);
            j.usarBloco(campo[0].below());
            ok(m.campanhas.get(id).armado() && n.getBlockState(campo[0]).is(Blocos.ESTANDARTE.get()), "cerco armado: " + j.lido.get(j.lido.size() - 1));
            j.segurar(Items.AIR, 0);
            j.usarBloco(campo[0]);
            j.clicar("Avançar");
            igual(Exercito.tropa(j).size(), 0, "no primeiro dia a tropa ainda não chegou");
            m.ultimoDia++;
            int antes = d.forca;
            m.cercar();
            igual(d.forca, antes - 2, "cercado perde gente");
            Cenario.povoar = true;
            j.usarBloco(campo[0]);
            j.clicar("Avançar");
            ok(Exercito.tropa(j).size() >= 12, "a tropa e os motoristas: " + Exercito.tropa(j).size());
            List<br.aquiaindacresce.guerra.Carro> carros = n.getEntitiesOfClass(br.aquiaindacresce.guerra.Carro.class, new AABB(campo[0]).inflate(20));
            ok(carros.size() >= 2 && carros.stream().anyMatch(q -> q.blindado()), "carros da tropa: " + carros.size());
            for (Sobrevivente s : Exercito.tropa(j)) if (!s.isPassenger()) ok(s.equipado && Armas.forte(s.getMainHandItem()), "tropa vestida e armada");
            // Quem comanda pode tomar o volante; o soldado passa para o lado.
            j.falarCom(carros.get(0));
            ok(carros.get(0).getControllingPassenger() == j && carros.get(0).getPassengers().size() == 2, "o comandante assume o volante");
            j.stopRiding();
            d.defesas = 0;
            j.ir(sala.getX() + 0.5, sala.getY(), sala.getZ() + 6.5);
            for (Sobrevivente s : Exercito.tropa(j)) if (!s.isPassenger()) s.teleportTo(j.getX(), j.getY(), j.getZ());
            Cenario.povoar = true;
        }).thenWaitUntil(() -> ok(!Exercito.tropa(j).isEmpty(), "a tropa devia chegar")).thenExecuteAfter(30, () -> {
            ok(Exercito.tropa(j).size() >= 5, "tropa pequena: " + Exercito.tropa(j).size());
            lobo[0] = n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(30), x -> x.papel == Papel.REI).stream().findFirst().orElse(null);
            ok(lobo[0] != null || d.rei.isEmpty() || m.relacao("C", "D") == 1, "falta o rei do Covil");
            if (lobo[0] != null) ok(Exercito.tropa(j).get(0).inimigo(lobo[0]), "a tropa devia querer o rei");
        }).thenWaitUntil(() -> {
            // A tropa luta sozinha; o golpe final sai mais rápido para o teste não depender da mira.
            if (lobo[0] != null && lobo[0].isAlive()) lobo[0].setHealth(Math.min(lobo[0].getHealth(), 3));
            ok(m.relacao("C", "D") == 1, "o rei ainda está de pé. tropa " + Exercito.tropa(j).size() + " rei " + (lobo[0] == null ? "?" : lobo[0].getHealth() + " alvo da tropa " + Exercito.tropa(j).stream().map(x -> String.valueOf(x.getTarget())).distinct().toList()));
        }).thenExecute(() -> {
            Cenario.povoar = false;
            ok(d.dono.isEmpty(), "a terra é do rei, não do general");
            igual(m.carreira(id).merito >= 80 + 45, true, "mérito da vitória");
            ok(m.campanhas.isEmpty() && j.leu("Vitória"), "campanha encerrada");
            // Agora com as próprias mãos: o servo escolhe.
            m.reinos.get("B").defesas = 0;
            Sobrevivente mae = gente(n, Papel.REI, "B", j.getX() + 2, j.getY(), j.getZ());
            mae.hurt(n.damageSources().playerAttack(j), 1000);
            igual(m.reinos.get("B").dono, id, "quem mata leva");
            j.clicar("Entregar a " + c.rei);
            ok(m.reinos.get("B").dono.isEmpty() && m.relacao("C", "B") == 1 && m.servindo(id) == c, "trono entregue ao rei");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "subir", timeoutTicks = 600)
    public static void subirOMeuReino(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 10);
        Boneco j = jogador(n, "Rainha", p), o = jogador(n, "Vassalo", p.south(3));
        h.startSequence().thenExecuteAfter(70, () -> {
            Reino r = fundar(n, j, p.east(3));
            igual(r.nivel, 1, "começa como acampamento");
            j.segurar(Items.AIR, 0);
            j.dar(Armas.FICHA.get(), 40);
            j.usarBloco(p.east(3));
            j.clicar("Subir para Vila");
            igual(r.nivel, 1, "não sobe de graça");
            j.clicar("Guardar fichas");
            j.clicar("Guardar fichas");
            igual(r.fichas, 40, "fichas guardadas");
            r.sucata = 80;
            r.casas = 1;
            j.clicar("Subir para Vila");
            igual(r.nivel, 2, "virou vila");
            igual(r.fichas + r.sucata, 0, "gastou");
            ok(j.temBotao("Subir para Fortaleza"), "próximo degrau");
            j.clicar("Comandar o exército");
            j.clicar("Alfândega");
            j.clicar("Marchar contra");
            ok(m.campanhas.isEmpty() && j.leu("às cegas"), "vila não ataca às cegas");
            m.observou(j.getStringUUID(), "A");
            j.clicar("Marchar contra");
            ok(m.campanhas.isEmpty() && j.leu("ser Fortaleza"), "vila não toma fortaleza: " + j.lido.get(j.lido.size() - 1));
            r.nivel = 3;
            r.armaduras = r.armas = 8;
            r.carros = 2;
            r.comida = 60;
            j.clicar("Marchar contra");
            ok(!j.temBotao("sem mim"), "reino fundado não ataca sem o dono");
            j.clicar("Eu vou na frente");
            ok(m.campanhas.containsKey(j.getStringUUID()), "rei também comanda");
            // Outro jogador serve a esta rainha.
            m.jurar(o.getStringUUID(), r.id);
            j.segurar(Items.AIR, 0);
            j.falarCom(o);
            j.clicar("Cuidar deste servo");
            j.clicar("Promover a Soldado");
            igual(m.carreira(o.getStringUUID()).cargo, Cargo.SERVO, "a rainha também espera mérito e confiança");
            m.merecer(o.getStringUUID(), 20);
            m.mudarRespeito(o.getStringUUID(), r.id, 5);
            j.clicar("Promover a Soldado");
            igual(m.carreira(o.getStringUUID()).cargo, Cargo.SOLDADO, "promovido pela rainha");
            o.getInventory().selected = 8;
            o.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            o.usarBloco(p.east(3));
            ok(o.temBotao("Contribuir"), "o servo usa a corte pelo trono: " + o.lido);
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "reijogador", timeoutTicks = 900)
    public static void reiJogadorDaMissaoEPermissao(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12), t = p.east(3), bau = p.west(4);
        Boneco a = jogador(n, "Ana", p), b = jogador(n, "Bruno", p.south(2)), c = jogador(n, "Caio", p.south(4));
        String ib = b.getStringUUID();
        List<Sobrevivente> g = new ArrayList<>();
        Reino[] r = new Reino[1];
        h.startSequence().thenExecuteAfter(70, () -> {
            r[0] = fundar(n, a, t);
            ok(r[0] != null, "fundou");
            r[0].fichas = 50;
            for (int i = 0; i < 3; i++) {
                Sobrevivente s = gente(n, Papel.ANDARILHO, "", p.getX() - 2.5 + i, p.getY(), p.getZ() - 4.5);
                s.virarAliado(a);
                s.seguindo = false;
                g.add(s);
            }
            for (Boneco x : List.of(a, b, c)) x.getInventory().selected = 8;
            for (Boneco x : List.of(a, b, c)) x.segurar(Items.AIR, 0);
            b.falarCom(a);
            ok(!b.temBotao("aliança"), "não existe aliança");
            b.clicar("Jurar servir");
            ok(m.servindo(ib) == null && a.leu("quer servir a você"), "quem decide é a rainha");
            a.falarE(b, "Aceitar o juramento");
            igual(m.servindo(ib), r[0], "jurou ao rei jogador");
            // Baú do reino: só com licença.
            n.setBlock(bau, Blocks.CHEST.defaultBlockState(), 3);
            b.usarBloco(bau);
            ok(!(b.containerMenu instanceof net.minecraft.world.inventory.ChestMenu) && b.leu("precisa liberar você"), "baú trancado: " + b.lido);
            c.usarBloco(bau);
            ok(!(c.containerMenu instanceof net.minecraft.world.inventory.ChestMenu), "estranho não abre");
            b.gameMode.destroyBlock(bau);
            ok(n.getBlockState(bau).is(Blocks.CHEST), "nem quebra");
            // Pede a missão; a rainha escolhe.
            b.falarE(a, "Falar com o meu rei");
            ok(!b.temBotao("escolta") && !b.temBotao("exército") && !b.temBotao("cofre"), "servo sem nada liberado");
            b.clicar("Pedir uma missão");
            ok(a.leu("Bruno pede uma missão") && m.acesso(ib, r[0].id).querMissao, "o pedido chega: " + a.lido);
            a.usarBloco(t);
            a.clicar("Meu pessoal");
            a.clicar("Bruno");
            a.clicar("Dar a missão que ele pediu");
            a.clicar("Entregar material");
            a.clicar("8 x Iron Ingot");
            a.clicar("20 fichas");
            ok(b.temBotao("Considere feito"), "a missão aparece para ele: " + b.lido);
            b.clicar("Considere feito");
            ok(a.leu("Bruno aceitou a missão") && Missoes.atual(b) != null, "aceitou");
            b.dar(Items.IRON_INGOT, 8);
            b.falarE(a, "Falar com o meu rei");
            b.clicar("Missão cumprida");
            igual(b.tem(Armas.FICHA.get()), 20, "pago");
            igual(r[0].fichas, 30, "do cofre da rainha");
            igual(r[0].metal, 32, "metal no depósito");
            igual(m.carreira(ib).merito, 8, "mérito");
            igual(m.respeito(ib, r[0].id), 5, "confiança espera o julgamento");
            // A rainha julga.
            a.falarE(b, "Cuidar deste servo");
            a.clicar("Julgar o serviço");
            a.clicar("Está preparado");
            igual(m.respeito(ib, r[0].id), 13, "a confiança subiu");
            ok(b.leu("confia mais em você") && !a.temBotao("Julgar"), "avisado");
            // Soldados e baús.
            a.clicar("Soldados: 0");
            a.clicar("2 soldados");
            a.clicar("Baús: negado");
            ok(a.temBotao("Baús: liberado"), "liberado");
            b.closeContainer();
            b.usarBloco(bau);
            ok(b.containerMenu instanceof net.minecraft.world.inventory.ChestMenu, "agora abre");
            b.closeContainer();
            b.falarE(a, "Falar com o meu rei");
            b.clicar("Pedir escolta");
            igual(Exercito.escolta(b).size(), 2, "dois emprestados");
            ok(b.leu("2 homens vão"), "avisou");
            b.closeContainer();
            b.ir(p.getX() - 9.5, p.getY(), p.getZ() + 9.5);
        }).thenExecuteAfter(120, () -> {
            for (Sobrevivente s : Exercito.escolta(b)) ok(s.distanceTo(b) < 9 && a.getUUID().equals(s.senhor), "seguem o servo e continuam da rainha: " + s.distanceTo(b));
            b.ir(p.getX() + 0.5, p.getY(), p.getZ() + 2.5);
            a.falarE(b, "Cuidar deste servo");
            a.clicar("Expulsar");
            a.clicar("Expulsar");
            ok(m.servindo(ib) == null && Exercito.escolta(b).isEmpty(), "expulso, sem soldados");
            b.closeContainer();
            b.usarBloco(bau);
            ok(!(b.containerMenu instanceof net.minecraft.world.inventory.ChestMenu), "e sem baú");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "servoleal", timeoutTicks = 1200)
    public static void servoLealGuardaOLoot(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Reino r = m.reinos.get("A");
        BlockPos sala = salaDoRei(n, r), casa = new BlockPos(r.x + 30, r.y + 1, r.z + 45);
        Boneco j = jogador(n, "Morador", sala.south(6)), o = jogador(n, "Curioso", sala.south(7));
        j.setInvulnerable(true);
        o.setInvulnerable(true);
        // Uma casinha de pedra com porta aberta.
        for (BlockPos q : BlockPos.betweenClosed(casa.offset(-4, -1, -4), casa.offset(4, 4, 4))) {
            boolean muro = Math.abs(q.getX() - casa.getX()) == 4 || Math.abs(q.getZ() - casa.getZ()) == 4 || q.getY() == casa.getY() - 1 || q.getY() == casa.getY() + 4;
            boolean porta = q.getX() == casa.getX() && q.getZ() == casa.getZ() + 4 && (q.getY() == casa.getY() || q.getY() == casa.getY() + 1);
            n.setBlock(q, muro && !porta ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        Sobrevivente[] s = new Sobrevivente[1];
        Cenario.povoar = true;
        h.startSequence().thenExecuteAfter(100, () -> {
            List<Sobrevivente> l = n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(60), x -> x.papel == Papel.SERVO_LEAL);
            igual(l.size(), 1, "um servo leal");
            s[0] = l.get(0);
            j.falarCom(s[0]);
            ok(j.leu("nada") || !j.temBotao("casa"), "sem confiança ele não serve");
            m.mudarRespeito(j.getStringUUID(), "A", 25);
        }).thenExecuteAfter(40, () -> {
            ok(j.leu("Escolha uma casa aqui"), "ele se oferece: " + j.lido);
            j.ir(s[0].getX() + 1, s[0].getY(), s[0].getZ());
            j.falarCom(s[0]);
            j.clicar("Escolher a minha casa");
            j.ir(casa.getX() + 0.5, casa.getY(), casa.getZ() + 0.5);
            // Porta emparedada: mesmo assim ele chega.
            for (int k = 0; k < 2; k++) n.setBlock(casa.offset(0, k, 4), Blocks.STONE.defaultBlockState(), 2);
            s[0].teleportTo(casa.getX() + 0.5, casa.getY(), casa.getZ() + 5.5);
        }).thenWaitUntil(() -> ok(s[0].distanceToSqr(j) < 9 && s[0].hasLineOfSight(j), "o servo não chegou: " + s[0].position())).thenExecuteAfter(5, () -> {
            j.falarCom(s[0]);
            j.clicar("Minha casa é aqui");
            j.getInventory().clearContent();
            j.getInventory().setItem(0, new ItemStack(Armas.PISTOLA.get()));
            j.getInventory().setItem(9, new ItemStack(Armas.FUZIL.get()));
            j.getInventory().setItem(10, new ItemStack(Armas.LEVE.get(), 30));
            j.getInventory().setItem(11, new ItemStack(Armas.LEVE.get(), 30));
            j.getInventory().setItem(12, new ItemStack(Itens.RACAO.get(), 5));
            j.getInventory().setItem(13, new ItemStack(Itens.CASACO.get()));
            j.getInventory().setItem(14, new ItemStack(Items.IRON_INGOT, 7));
            j.getInventory().setItem(15, new ItemStack(Armas.FICHA.get(), 9));
        }).thenExecuteAfter(5, () -> {
            java.util.Map<String, net.minecraft.world.level.block.entity.ChestBlockEntity> l = new java.util.HashMap<>();
            for (BlockPos q : BlockPos.betweenClosed(casa.offset(-3, 0, -3), casa.offset(3, 1, 3))) if (n.getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c) l.put(c.getName().getString().split(" de Morador")[0], c);
            igual(l.size(), 6, "seis baús com etiqueta: " + l.keySet());
            s[0].teleportTo(j.getX() + 1, j.getY(), j.getZ());
            j.falarCom(s[0]);
            j.clicar("Guarde o que eu trouxe");
            ok(j.leu("Guardei 83 coisas"), "guardou: " + j.lido.get(j.lido.size() - 1));
            ok(j.tem(Armas.PISTOLA.get()) == 1 && j.tem(Armas.FUZIL.get()) == 0, "a barra fica com ele");
            igual(l.get("Armas e ferramentas").countItem(Armas.FUZIL.get()), 1, "fuzil no baú de armas");
            igual(l.get("Munição").countItem(Armas.LEVE.get()), 60, "munição");
            igual(l.get("Munição").getItem(0).getCount(), 60, "pilhas juntas");
            igual(l.get("Comida e remédio").countItem(Itens.RACAO.get()), 5, "comida");
            igual(l.get("Armaduras e roupas").countItem(Itens.CASACO.get()), 1, "roupa");
            igual(l.get("Material").countItem(Items.IRON_INGOT), 7, "material");
            igual(l.get("Fichas e diversos").countItem(Armas.FICHA.get()), 9, "fichas");
            BlockPos q = l.get("Munição").getBlockPos();
            o.ir(casa.getX() + 0.5, casa.getY(), casa.getZ() + 0.5);
            o.usarBloco(q);
            ok(!(o.containerMenu instanceof net.minecraft.world.inventory.ChestMenu) && o.leu("Este baú é de Morador"), "só o dono abre");
            j.closeContainer();
            j.segurar(Items.AIR, 0);
            j.usarBloco(q);
            ok(j.containerMenu instanceof net.minecraft.world.inventory.ChestMenu, "o dono abre");
            j.closeContainer();
            j.falarCom(s[0]);
            j.clicar("Traga uma coisa");
            j.clicar("Munição");
            igual(j.tem(Armas.LEVE.get()), 60, "trouxe a munição");
            // Cheio, o baú ganha um irmão.
            for (int i = 9; i < 36; i++) j.getInventory().setItem(i, new ItemStack(Items.IRON_SWORD));
            j.clicar("Voltar");
            j.clicar("Guarde o que eu trouxe");
            igual(j.tem(Items.IRON_SWORD), 0, "coube tudo");
            Cenario.povoar = false;
            int placas = 0;
            for (BlockPos onde : BlockPos.betweenClosed(casa.offset(-4, 0, -4), casa.offset(4, 3, 4))) if (n.getBlockEntity(onde) instanceof net.minecraft.world.level.block.entity.SignBlockEntity x && !x.getFrontText().getMessage(1, false).getString().isEmpty()) placas++;
            igual(placas, 7, "uma tabuleta por baú, com o irmão");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "aplainar", timeoutTicks = 4000)
    public static void terrenoAplainado(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        // O pior terreno que ainda dá área inteira.
        int[] pior = null;
        int maior = -1;
        for (int x = -2600; x < 2600; x += 90) for (int z = -2000; z < 1900; z += 90) {
            if (Ilha.costa(x, z) < 60 || Ilha.altura(x, z) < Ilha.NIVEL_MAR + 2 || br.aquiaindacresce.obras.Terreno.limite(x, z).raio() < 40) continue;
            int c = Ilha.altura(x, z), soma = 0;
            for (int dx = -40; dx <= 40; dx += 8) for (int dz = -40; dz <= 40; dz += 8) soma += Math.abs(Ilha.altura(x + dx, z + dz) - c);
            if (soma > maior) {
                maior = soma;
                pior = new int[] {x, z};
            }
        }
        int X = pior[0], Z = pior[1], y = chao(X, Z);
        Cenario.carregar(n, X, Z, 5);
        BlockPos t = new BlockPos(X, y, Z);
        n.setBlock(t, Blocks.AIR.defaultBlockState(), 3);
        // Um abrigo do jogador no meio do caminho.
        int ax = X + 20, az = Z + 20, ay = chao(ax, az);
        for (int k = 0; k < 3; k++) n.setBlock(new BlockPos(ax, ay + k, az), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        Boneco j = jogador(n, "Mestre", t.south(2));
        j.setInvulnerable(true);
        Reino[] r = new Reino[1];
        h.startSequence().thenExecuteAfter(5, () -> {
            r[0] = fundar(n, j, t);
            ok(r[0] != null, "não fundou: " + j.lido);
            igual(r[0].plano, 40, "área inteira: " + j.lido);
        }).thenWaitUntil(() -> ok(!br.aquiaindacresce.obras.Terreno.pendente(r[0]), "ainda em " + r[0].limpos)).thenExecute(() -> {
            int errado = 0, folha = 0;
            StringBuilder q = new StringBuilder();
            BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
            for (int x = X - 40; x <= X + 40; x++) for (int z = Z - 40; z <= Z + 40; z++) {
                if (Math.abs(x - ax) <= 2 && Math.abs(z - az) <= 2 || x == X && z == Z) continue;
                boolean firme = n.getBlockState(b.set(x, y - 1, z)).isCollisionShapeFullBlock(n, b) && n.getBlockState(b.set(x, y - 2, z)).isCollisionShapeFullBlock(n, b);
                boolean livre = true;
                for (int k = 0; k < 30; k++) livre &= n.getBlockState(b.set(x, y + k, z)).isAir();
                // Destroço da ilha não pode virar remendo no chão novo.
                int nat = Ilha.altura(x, z);
                if (nat < y - 1) firme &= n.getBlockState(b.set(x, y - 1, z)).is(br.aquiaindacresce.geracao.GeradorDaIlha.estado(br.aquiaindacresce.mundo.Gerador.gerar(x >> 4, z >> 4).ler(x, nat, z)).getBlock());
                if (firme && livre) continue;
                if (++errado < 8) q.append(x - X).append(",").append(z - Z).append(" ").append(n.getBlockState(b.set(x, y - 1, z))).append(n.getBlockState(b.set(x, y, z))).append("; ");
            }
            for (int x = X - 52; x <= X + 52; x++) for (int z = Z - 52; z <= Z + 52; z++) for (int k = 0; k < 40; k++)
                if (n.getBlockState(b.set(x, y + k, z)).is(net.minecraft.tags.BlockTags.LEAVES)) {
                    boolean galho = false;
                    for (BlockPos g : BlockPos.betweenClosed(b.offset(-5, -8, -5), b.offset(5, 3, 5))) galho |= n.getBlockState(g).is(net.minecraft.tags.BlockTags.LOGS);
                    if (!galho) folha++;
                }
            System.out.println("[obra] terreno em " + X + ", " + Z + ", desnível " + maiorDesnivel(X, Z) + ": " + errado + " colunas erradas, " + folha + " folhas soltas. " + q);
            ok(errado == 0, errado + " colunas não ficaram planas: " + q);
            ok(folha < 12, "folhas soltas no ar: " + folha);
            for (int k = 0; k < 3; k++) ok(n.getBlockState(new BlockPos(ax, ay + k, az)).is(Blocks.OAK_PLANKS), "o abrigo do jogador devia continuar");
            ok(j.leu("Terreno pronto") && !j.isInWall() && j.getY() >= y - 0.1, "jogador em pé no terreno: " + j.position());
            // Salvar guarda o que já foi feito.
            igual(Mundo.ler(m.salvar()).reinoDe(j.getStringUUID()).limpos, r[0].limpos, "salvo");
        }).thenSucceed();
    }

    private static int maiorDesnivel(int x, int z) {
        int min = 999, max = 0;
        for (int dx = -40; dx <= 40; dx += 4) for (int dz = -40; dz <= 40; dz += 4) {
            min = Math.min(min, Ilha.altura(x + dx, z + dz));
            max = Math.max(max, Ilha.altura(x + dx, z + dz));
        }
        return max - min;
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "traido", timeoutTicks = 1500)
    public static void aliadoTraiEReiMortoPerdeOReino(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Rei", p);
        Sobrevivente s = gente(n, Papel.ANDARILHO, "", p.getX() + 3.5, p.getY(), p.getZ() + 0.5);
        Reino[] r = new Reino[1];
        h.startSequence().thenExecuteAfter(5, () -> {
            r[0] = fundar(n, j, p.east(5));
            r[0].comida = 0;
            s.virarAliado(j);
            igual(r[0].forca, 1, "aliado vira força");
            s.lealdade.ambicao = 100;
            s.lealdade.fome = 100;
            s.lealdade.medo = 0;
            j.setHealth(20);
        }).thenWaitUntil(() -> {
            // Cada virada de dia é uma chance; ninguém aguenta muitas com fome.
            if (!s.traidor) n.setDayTime(n.getDayTime() + 24000);
            ok(s.traidor || s.papel == Papel.SAQUEADOR, "ainda leal");
        }).thenExecute(() -> {
            ok(s.traidor && j.leu("se voltou contra você"), "perto do chefe a traição é na cara");
            ok(s.inimigo(j), "o traidor mira no chefe");
        }).thenWaitUntil(() -> ok(j.getHealth() < j.getMaxHealth() || j.isDeadOrDying(), "o traidor devia atacar")).thenExecute(() -> {
            if (!j.isDeadOrDying()) j.hurt(n.damageSources().mobAttack(s), 1000);
            ok(j.isDeadOrDying(), "o rei devia morrer");
            ok(m.reinoDe(j.getStringUUID()) == null, "rei morto perde o reino");
            igual(r[0].rei, s.nomeCurto(), "quem matou assume");
            ok(m.hostil(r[0].id, j.getStringUUID()), "o reino perdido é inimigo");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "jogadores", timeoutTicks = 14000)
    public static void entreJogadores(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco a = jogador(n, "Ana", p), b = jogador(n, "Bruno", p.south(2));
        String ka = Mundo.chave(a.getStringUUID()), kb = Mundo.chave(b.getStringUUID());
        h.startSequence().thenExecuteAfter(70, () -> {
            a.falarCom(b);
            ok(!a.temBotao("aliança") && !a.temBotao("Jurar servir"), "sem bandeira não há a quem servir");
            igual(m.relacao(ka, kb), 0, "dois desconhecidos");
            m.fundar(a.getStringUUID(), -2900, 70, 0);
            b.falarE(a, "Jurar servir");
            a.falarE(b, "Aceitar o juramento");
            igual(m.relacao(ka, kb), 1, "mesma bandeira");
            a.falarCom(b);
            a.clicar("Exigir tributo");
            b.dar(Armas.FICHA.get(), 25);
            b.getInventory().selected = 8;
            b.falarCom(a);
            b.clicar("Pagar 20");
            igual(a.tem(Armas.FICHA.get()), 20, "tributo recebido");
            a.getInventory().selected = 8;
            a.falarCom(b);
            a.clicar("Trair");
            igual(m.relacao(ka, kb), -1, "guerra");
            b.falarCom(a);
            b.clicar("Jurar servir");
            ok(b.leu("Traidor não serve"), "traiu, acabou");
            a.segurar(Diversos.ALGEMA.get(), 1);
            a.falarCom(b);
            ok(a.leu("força para resistir"), "inteiro não se prende");
            b.setHealth(5);
            a.falarCom(b);
            ok(br.aquiaindacresce.gente.EntreJogadores.cativo(b), "devia prender");
            b.ir(p.getX() + 11, p.getY(), p.getZ() + 11);
        }).thenExecuteAfter(30, () -> {
            ok(b.distanceTo(a) < 10, "o cativo não se afasta");
            a.falarCom(b);
            a.clicar("resgate");
            b.dar(Armas.FICHA.get(), 20);
            b.falarCom(a);
            b.clicar("Pagar 20");
            ok(!br.aquiaindacresce.gente.EntreJogadores.cativo(b), "pagou, saiu");
            b.setHealth(5);
            a.segurar(Diversos.ALGEMA.get(), 1);
            a.falarCom(b);
            ok(br.aquiaindacresce.gente.EntreJogadores.cativo(b), "preso de novo");
        }).thenExecuteAfter(12100, () -> ok(!br.aquiaindacresce.gente.EntreJogadores.cativo(b), "em 10 minutos escapa")).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "arsenal", timeoutTicks = 600)
    public static void arsenalDoTrono(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Armeira", p);
        h.startSequence().thenExecuteAfter(70, () -> {
            Reino r = fundar(n, j, p.east(3));
            m.feitos(j.getStringUUID()).projetos.clear();
            j.segurar(Items.AIR, 0);
            for (var q : Itens.CONJUNTOS.get(4).pecas()) j.dar(q.get(), 1);
            j.dar(Itens.CONJUNTOS.get(0).pecas().get(0).get(), 1);
            j.getInventory().setItem(20, new ItemStack(Armas.FUZIL.get()));
            j.getInventory().setItem(21, new ItemStack(Armas.PISTOLA.get()));
            j.usarBloco(p.east(3));
            j.clicar("Arsenal");
            j.clicar("Guardar armaduras");
            igual(r.armaduras + "/" + r.pecas, "1/1", "cinco peças");
            j.clicar("Guardar armas pesadas");
            igual(r.armas, 1, "só a pesada conta");
            igual(j.tem(Armas.PISTOLA.get()) + j.tem(Armas.FUZIL.get()), 1, "a pistola fica");
            r.sucata = r.fichas = 500;
            j.clicar("Forjar 5 armaduras");
            ok(r.armaduras == 1 && j.leu("Ninguém sabe fazer"), "sem projeto não forja");
            j.segurar(br.aquiaindacresce.guerra.Projeto.ARMADURAS.get(), 1);
            j.usarItem();
            j.segurar(br.aquiaindacresce.guerra.Projeto.CARRO.get(), 1);
            j.usarItem();
            j.segurar(br.aquiaindacresce.guerra.Projeto.CANHAO.get(), 1);
            j.usarItem();
            j.segurar(Items.AIR, 0);
            j.clicar("Forjar 5 armaduras");
            igual(r.armaduras, 6, "forjou");
            j.clicar("Montar um carro");
            ok(r.carros == 0 && j.leu("Só a partir de Vila"), "acampamento não tem oficina de carro: " + j.lido.get(j.lido.size() - 1));
            r.nivel = 2;
            j.clicar("Montar um carro");
            igual(r.carros, 1, "vila monta um");
            j.clicar("Tirar um carro");
            ok(r.carros == 0 && j.tem(br.aquiaindacresce.guerra.Guerra.ITEM_CARRO.get()) == 1, "tirou da garagem");
            j.clicar("Guardar um carro");
            igual(r.carros, 1, "guardou");
            j.clicar("Erguer um canhão");
            j.closeContainer();
            igual(r.defesas, 0, "só conta depois de posto");
            j.getInventory().selected = j.getInventory().findSlotMatchingItem(new ItemStack(br.aquiaindacresce.guerra.Guerra.ITEM_CANHAO.get()));
            j.usarBloco(p.offset(-5, -1, 0));
            igual(r.defesas, 1, "canhão conta como defesa");
            List<Canhao> k = n.getEntitiesOfClass(Canhao.class, new AABB(p).inflate(12));
            igual(k.size(), 1, "canhão de pé");
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            j.setShiftKeyDown(true);
            j.falarCom(k.get(0));
            j.setShiftKeyDown(false);
            ok(r.defesas == 0 && j.tem(br.aquiaindacresce.guerra.Guerra.ITEM_CANHAO.get()) == 1, "desmontado deixa de contar");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "maquinas_de_guerra", timeoutTicks = 1200)
    public static void canhaoECarros(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 22);
        Boneco j = jogador(n, "Piloto", p);
        String id = j.getStringUUID();
        j.setInvulnerable(true);
        Canhao k = Cenario.por(n, br.aquiaindacresce.guerra.Guerra.CANHAO.get(), p.getX() + 0.5, p.getY(), p.getZ() + 18.5);
        k.preparar(m.reinos.get("D"));
        var carro = Cenario.por(n, br.aquiaindacresce.guerra.Guerra.CARRO.get(), p.getX() + 6.5, p.getY(), p.getZ() + 0.5);
        var tanque = Cenario.por(n, br.aquiaindacresce.guerra.Guerra.BLINDADO.get(), p.getX() - 6.5, p.getY(), p.getZ() + 0.5);
        carro.senhor = tanque.senhor = j.getUUID();
        Infectado z = Cenario.por(n, br.aquiaindacresce.gente.Gentes.INFECTADO.get(), p.getX() + 6.5, p.getY(), p.getZ() - 12.5);
        z.setNoAi(true);
        float[] v = new float[3];
        h.startSequence().thenExecuteAfter(40, () -> {
            ok(!k.inimigo(j), "em paz o canhão não atira");
            igual(k.getHealth(), k.getMaxHealth(), "ninguém bateu nele");
            k.hurt(n.damageSources().source(br.aquiaindacresce.armas.Arma.BALA, j), 20);
            v[0] = k.getMaxHealth() - k.getHealth();
            ok(v[0] > 0 && v[0] < 4, "bala só arranha: " + v[0]);
            m.guerrear("D", Mundo.chave(id));
            ok(k.inimigo(j), "em guerra atira");
            j.setInvulnerable(false);
            j.setHealth(20);
        }).thenWaitUntil(() -> ok(j.getHealth() < 20, "o canhão devia acertar: ele em " + k.position() + " vivo " + k.isAlive() + " olha " + k.yHeadRot + ", eu em " + j.position() + " vida " + j.getHealth() + " de " + j.getMaxHealth() + ", inimigo " + k.inimigo(j) + ", hora " + n.getDayTime() + ", visão " + br.aquiaindacresce.gente.Vigilancia.visao(j, k) + ", perto " + n.getEntities(k, k.getBoundingBox().inflate(30)).stream().map(x -> x.getType().toShortString() + x.blockPosition().toShortString()).toList())).thenExecute(() -> {
            j.setInvulnerable(true);
            v[0] = k.getHealth();
            j.segurar(Armas.LANCA_FOGUETES.get(), 1);
        }).thenWaitUntil(() -> {
            // Da cintura o foguete abre: errou, recarrega e tenta de novo.
            j.getMainHandItem().set(Armas.BALAS.get(), 1);
            j.olhar(k);
            j.atirar();
            ok(k.getHealth() < v[0] - 15, "foguete devia doer no canhão: " + v[0] + " -> " + k.getHealth());
        }).thenExecute(() -> {
            // Carro: gasolina, volante, gatilho.
            j.segurar(Armas.GASOLINA.get(), 1);
            j.falarCom(carro);
            igual(carro.tanque(), br.aquiaindacresce.guerra.Carro.GALAO, "um galão");
            j.falarCom(carro);
            ok(j.getVehicle() == carro, "entrou");
            j.setYRot(180);
            j.setXRot(2);
            v[1] = z.getHealth();
            carro.gatilho(j);
            ok(j.leu("Sem munição"), "sem bala não atira");
            j.dar(Armas.PESADA.get(), 30);
        }).thenExecuteAfter(20, () -> { }).thenExecuteFor(40, () -> {
            j.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, z.getBoundingBox().getCenter());
            carro.gatilho(j);
        }).thenExecute(() -> {
            ok(z.getHealth() < v[1] || !z.isAlive(), "a metralhadora devia acertar");
            ok(j.tem(Armas.PESADA.get()) < 25, "gastou munição");
            j.stopRiding();
            // Desmontar devolve o carro.
            j.getInventory().selected = 7;
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            carro.setHealth(carro.getMaxHealth());
            j.setShiftKeyDown(true);
            j.falarCom(carro);
            j.setShiftKeyDown(false);
            ok(carro.isRemoved() && j.tem(br.aquiaindacresce.guerra.Guerra.ITEM_CARRO.get()) == 1, "desmontou");
            j.falarCom(tanque);
            ok(j.getVehicle() == tanque, "entrou no blindado");
            j.setInvulnerable(false);
            j.setHealth(20);
            v[2] = tanque.getHealth();
            v[0] = k.getHealth();
            j.dar(Armas.FOGUETE.get(), 16);
        }).thenWaitUntil(() -> {
            j.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, k.getBoundingBox().getCenter());
            tanque.gatilho(j);
            ok(!k.isAlive(), "o blindado devia derrubar o canhão: " + k.getHealth());
        }).thenExecute(() -> {
            igual(j.getHealth(), 20F, "dentro do blindado não se leva tiro");
            ok(tanque.getHealth() < v[2] && tanque.isAlive(), "a lataria leva por ele");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "olheiro", timeoutTicks = 2400)
    public static void olharDePerto(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Reino d = m.reinos.get("D");
        Boneco j = jogador(n, "Olheiro", palco(n, 8));
        String id = j.getStringUUID();
        m.jurar(id, "C");
        Cenario.carregar(n, d.x, d.z + d.raio + 34, 2);
        BlockPos p = new BlockPos(d.x, chao(d.x, d.z + d.raio + 34) + 30, d.z + d.raio + 34);
        n.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
        j.ir(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        j.setInvulnerable(true);
        // Desarmado seria só um viajante: quem espia de arma na mão é inimigo.
        j.segurar(Armas.PISTOLA.get(), 1);
        h.startSequence().thenExecuteAfter(200, () -> {
            ok(j.leu("Observando Covil") && !m.sabe(id, "D"), "leva tempo: " + j.lido);
            Sobrevivente s = gente(n, Papel.SOLDADO, "D", p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            m.carreira(id).cargo = br.aquiaindacresce.poder.Cargo.CAPITAO;
            s.setTarget(j);
        }).thenExecuteAfter(40, () -> {
            ok(j.leu("Viram você"), "visto perde o progresso");
            for (Sobrevivente s : n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(20))) s.discard();
        }).thenWaitUntil(() -> ok(m.sabe(id, "D"), "devia acabar sabendo")).thenExecute(() -> ok(j.leu("canhões e muralha de metal"), "relatório")).thenSucceed();
    }

    // ------------------------------------------------------------ obras

    /** Quantas peças da planta ficaram diferentes do desenho. */
    private static int erradas(ServerLevel n, Obra o, StringBuilder quais) {
        java.util.Map<BlockPos, Planta.Peca> fim = new java.util.LinkedHashMap<>();
        for (Planta.Peca q : Planta.desenhar(o)) if (!q.abrir()) fim.put(new BlockPos(q.x(), q.y(), q.z()), q);
        int e = 0;
        for (var k : fim.entrySet()) {
            var quero = br.aquiaindacresce.geracao.GeradorDaIlha.estado(k.getValue().bloco()).getBlock();
            var tem = n.getBlockState(k.getKey()).getBlock();
            if (tem == quero) continue;
            e++;
            if (e <= 6) quais.append(k.getKey().subtract(new BlockPos(o.x, o.y, o.z)).toShortString()).append(" ").append(tem).append(" em vez de ").append(quero).append("; ");
        }
        return e;
    }

    private static void obra(GameTestHelper h, Projeto projeto, String menu, int trabalhadores) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        // Cada obra tem o seu terreno.
        final int X = 1080 + projeto.ordinal() * 60, Z = 820;
        Cenario.carregar(n, X, Z, 5);
        BlockPos t = new BlockPos(X, chao(X, Z), Z);
        n.setBlock(t, Blocks.AIR.defaultBlockState(), 3);
        Boneco j = jogador(n, "Mestre", t.south(2));
        List<Sobrevivente> g = new ArrayList<>();
        Reino[] r = new Reino[1];
        Obra[] o = new Obra[1];
        boolean[] trono = new boolean[1];
        h.startSequence().thenExecuteAfter(5, () -> {
            r[0] = fundar(n, j, t);
            ok(r[0] != null, "não fundou: " + j.lido);
            for (int i = 0; i < trabalhadores; i++) {
                int x = X + 3 + i * 2, z = Z + 4;
                Sobrevivente s = gente(n, Papel.ANDARILHO, "", x + 0.5, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
                s.virarAliado(j);
                g.add(s);
            }
            if (projeto != Projeto.MURALHA) j.ir(X + 0.5, chao(X, Z + 16), Z + 16.5);
        }).thenWaitUntil(() -> ok(!br.aquiaindacresce.obras.Terreno.pendente(r[0]), "aplainando: " + r[0].limpos)).thenExecuteAfter(40, () -> {
            if (projeto != Projeto.MURALHA) j.ir(X + 0.5, r[0].y, Z + 16.5);
            j.segurar(Items.AIR, 0);
            j.falarCom(g.get(0));
            j.clicar("Construir");
            ok(j.temBotao("Muralha"), "o aliado devia abrir as obras");
            j.clicar(menu);
            if (projeto == Projeto.MURALHA) j.clicar("pequena");
            j.clicar(projeto.nome);
            o[0] = m.obraDe(r[0].id);
            ok(o[0] != null, "a obra devia entrar na fila: " + j.lido);
            igual(o[0].projeto, projeto, "projeto");
            // Só um punhado de material: tem que parar no meio.
            j.dar(projeto == Projeto.PRISAO ? Items.IRON_INGOT : Items.SPRUCE_LOG, 3);
            j.usarBloco(t);
            ok(!j.semMenu() || j.distanceToSqr(Vec3.atCenterOf(t)) > 60, "trono não abriu");
            j.closeContainer();
            j.falarCom(g.get(0));
            j.clicar("Ver as obras");
            j.clicar("Entregar material");
            igual(j.tem(Items.SPRUCE_LOG) + j.tem(Items.IRON_INGOT), 0, "material entregue");
            j.clicar("Pôr todos");
        }).thenExecuteAfter(1, () -> {
            // Uma vaca parada no terreno não pode travar a obra.
            if (projeto != Projeto.MURALHA) por(n, net.minecraft.world.entity.EntityType.COW, o[0].x + 2.5, o[0].y + 1, o[0].z - 1.5).setNoAi(true);
        }).thenWaitUntil(() -> ok(j.leu("Sem material não tem"), "devia parar e avisar, feito " + o[0].feito + " pagos " + o[0].pagos + " em " + g.get(0).position())).thenExecute(() -> {
            igual(o[0].pagos, 48, "12 de material pagam 48 blocos");
            trono[0] = true;
        }).thenExecuteAfter(100, () -> {
            igual(o[0].pagos, 48, "sem material a obra fica parada");
            r[0].madeira = r[0].metal = 2000;
            j.ir(X - 12.5, chao(X - 13, Z), Z + 0.5);
        }).thenWaitUntil(() -> {
            j.setHealth(20);
            Corpo.de(j).sede = 20;
            n.setDayTime(6000);
            ok(j.leu("Obra pronta"), "obra parada em " + o[0].feito + " de " + Planta.desenhar(o[0]).size() + ", construtor em " + g.get(0).position() + " preso=" + g.get(0).isInWall() + " alvo=" + g.get(0).getTarget());
        }).thenExecute(() -> {
            StringBuilder q = new StringBuilder();
            int e = erradas(n, o[0], q), total = (int) Planta.desenhar(o[0]).stream().filter(x -> !x.abrir()).count();
            System.out.println("[obra] " + o[0].nome() + ": " + e + " de " + total + " diferentes. " + q);
            ok(e <= total / 50, e + " blocos fora do desenho: " + q);
            for (Sobrevivente s : g) ok(s.isAlive() && !s.isInWall(), "construtor morto ou emparedado em " + s.position());
            if (projeto == Projeto.CASA) igual(r[0].casas, 1, "casas");
            if (projeto == Projeto.HORTA) igual(r[0].hortas, 1, "hortas");
            if (projeto == Projeto.MURALHA) igual(r[0].muralha, 1, "muralha");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "obra_casa", timeoutTicks = 20000)
    public static void obraCasa(GameTestHelper h) {
        obra(h, Projeto.CASA, "Casa", 2);
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "obra_torre", timeoutTicks = 20000)
    public static void obraTorre(GameTestHelper h) {
        obra(h, Projeto.TORRE, "Torre", 2);
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "obra_horta", timeoutTicks = 20000)
    public static void obraHorta(GameTestHelper h) {
        obra(h, Projeto.HORTA, "Horta", 2);
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "obra_prisao", timeoutTicks = 20000)
    public static void obraPrisao(GameTestHelper h) {
        obra(h, Projeto.PRISAO, "Prisão", 2);
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "obra_campo", timeoutTicks = 20000)
    public static void obraCampo(GameTestHelper h) {
        obra(h, Projeto.CAMPO, "Campo", 2);
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "obra_muralha", timeoutTicks = 40000)
    public static void obraMuralha(GameTestHelper h) {
        obra(h, Projeto.MURALHA, "Muralha", 5);
    }

    // ------------------------------------------------------------ mundo vivo

    private static Lugares.Lugar lugar(java.util.function.Predicate<Lugares.Lugar> qual) {
        return Lugares.TODOS.stream().filter(qual).findFirst().orElseThrow();
    }

    /** Chega a um lugar com a população ligada. */
    private static Boneco visitar(ServerLevel n, String nome, Lugares.Lugar l, int longe) {
        Cenario.carregar(n, l.x(), l.z(), 4);
        Boneco j = Boneco.entrar(n, nome, l.x() + longe + 0.5, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, l.x() + longe, l.z()), l.z() + 0.5);
        j.setInvulnerable(true);
        Cenario.povoar = true;
        return j;
    }

    private static List<Sobrevivente> pessoas(ServerLevel n, Lugares.Lugar l) {
        return n.getEntitiesOfClass(Sobrevivente.class, new AABB(l.x() - 34, l.y() - 20, l.z() - 34, l.x() + 34, l.y() + 40, l.z() + 34), x -> x.isAlive());
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "vagas", timeoutTicks = 1200)
    public static void cadaUmTemOSeuLugar(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Lugares.Lugar l = lugar(x -> x.tipo() == Lugares.Tipo.FAMILIA);
        Boneco[] j = {visitar(n, "Visita", l, 6)};
        String[] nome = new String[1];
        BlockPos[] onde = new BlockPos[1];
        int[] quantos = new int[1];
        java.util.function.Supplier<Sobrevivente> lider = () -> pessoas(n, l).stream().filter(x -> x.papel == Papel.LIDER).findFirst().orElse(null);
        h.startSequence().thenExecuteAfter(100, () -> {
            quantos[0] = pessoas(n, l).size();
            long vagas = Lugares.vagas(l).stream().filter(v -> !List.of("INFECTADO", "CAO", "JAVALI").contains(v.papel())).count();
            igual(quantos[0], (int) vagas, "gente em " + l.nome());
            Sobrevivente s = lider.get();
            ok(s != null, "falta quem chefia");
            for (Sobrevivente x : pessoas(n, l)) ok(!x.isInWall(), "nasceu na parede: " + x.position());
            nome[0] = s.nomeCurto();
            onde[0] = s.getRestrictCenter();
            ok(br.aquiaindacresce.jogo.Mapas.conhece(j[0], l), "entrar devia marcar o lugar no mapa");
            // Vai embora e volta: tem que ser a mesma pessoa no mesmo ponto.
            for (Sobrevivente x : pessoas(n, l)) x.discard();
        }).thenExecuteAfter(60, () -> {
            Sobrevivente s = lider.get();
            ok(s != null && s.nomeCurto().equals(nome[0]) && s.getRestrictCenter().equals(onde[0]), "devia voltar a mesma pessoa no mesmo lugar");
            igual(pessoas(n, l).size(), quantos[0], "ninguém a mais");
            s.hurt(n.damageSources().fellOutOfWorld(), 1000);
        }).thenExecuteAfter(100, () -> {
            ok(lider.get() == null, "morto não pode voltar na hora");
            m.vagas.replaceAll((k, v) -> 1L);
            j[0].ir(l.x() + 60, chao(l.x() + 60, l.z()) + 1, l.z());
        }).thenExecuteAfter(100, () -> {
            ok(lider.get() != null, "dias depois alguém ocupa o lugar");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "lugares", timeoutTicks = 4000)
    public static void todoTipoDeLugarTemGente(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        GameTestSequence s = h.startSequence();
        List<Boneco> j = new ArrayList<>();
        for (Lugares.Tipo t : Lugares.Tipo.values()) {
            Lugares.Lugar l = lugar(x -> x.tipo() == t);
            s.thenExecute(() -> {
                j.forEach(Boneco::sair);
                j.clear();
                j.add(visitar(n, "Turista", l, 3));
            }).thenExecuteAfter(70, () -> {
                AABB a = new AABB(l.x() - 44, l.y() - 30, l.z() - 44, l.x() + 44, l.y() + 40, l.z() + 44);
                List<net.minecraft.world.entity.Mob> g = n.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, a, x -> x instanceof Sobrevivente || x instanceof Infectado || x instanceof br.aquiaindacresce.gente.Bicho);
                int vagas = Lugares.vagas(l).size();
                System.out.println("[lugar] " + t + " " + l.nome() + ": " + g.size() + " presentes para " + vagas + " vagas");
                ok(g.size() >= vagas * 0.7, l.nome() + " (" + t + ") em " + l.x() + " " + l.z() + ": só " + g.size() + " de " + vagas);
                for (var x : g) ok(!x.isInWall(), t + ": alguém preso na parede em " + x.position());
                g.forEach(net.minecraft.world.entity.Entity::discard);
            });
        }
        s.thenExecute(() -> Cenario.povoar = false).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "missoes", timeoutTicks = 1500)
    public static void missoesDoAcampamento(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        java.util.Set<Missoes.Tipo> vistos = java.util.EnumSet.noneOf(Missoes.Tipo.class);
        for (Lugares.Lugar l : Lugares.TODOS) if (l.tipo() == Lugares.Tipo.FAMILIA) {
            Missoes.Missao q = Missoes.proposta(n, l);
            vistos.add(q.tipo());
            ok(q.premio() > 0 && q.lugar() != null && (q.tipo() != Missoes.Tipo.LIMPAR || q.lugar().tipo().bandido()), "proposta estranha: " + q);
        }
        igual(vistos.size(), 3, "tipos de trabalho");
        Lugares.Lugar entrega = lugar(l -> l.tipo() == Lugares.Tipo.FAMILIA && Missoes.proposta(n, l).tipo() == Missoes.Tipo.ENTREGAR), busca = lugar(l -> l.tipo() == Lugares.Tipo.FAMILIA && Missoes.proposta(n, l).tipo() == Missoes.Tipo.BUSCAR),
                limpa = lugar(l -> l.tipo() == Lugares.Tipo.FAMILIA && Missoes.proposta(n, l).tipo() == Missoes.Tipo.LIMPAR);
        Boneco j = visitar(n, "Ajudante", entrega, 5);
        java.util.function.Function<Lugares.Lugar, Sobrevivente> lider = l -> pessoas(n, l).stream().filter(x -> x.papel == Papel.LIDER).findFirst().orElseThrow();
        java.util.function.Consumer<Lugares.Lugar> ir = l -> {
            Cenario.carregar(n, l.x(), l.z(), 4);
            j.ir(l.x() + 4.5, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, l.x() + 4, l.z()), l.z() + 0.5);
        };
        java.util.function.Consumer<Lugares.Lugar> aceitar = l -> {
            Sobrevivente s = lider.apply(l);
            j.ir(s.getX() + 1, s.getY(), s.getZ());
            j.falarCom(s);
            j.clicar("Precisa de ajuda");
            j.clicar("Pode deixar comigo");
            ok(Missoes.atual(j) != null, "devia ter aceitado");
        };
        java.util.function.Consumer<Lugares.Lugar> cobrar = l -> {
            Sobrevivente s = lider.apply(l);
            j.ir(s.getX() + 1, s.getY(), s.getZ());
            int premio = Missoes.atual(j).premio(), antes = j.tem(Armas.FICHA.get());
            j.falarCom(s);
            j.clicar("Está feito");
            igual(j.tem(Armas.FICHA.get()), antes + premio, "pagamento");
            ok(Missoes.atual(j) == null, "missão encerrada");
        };
        h.startSequence().thenExecuteAfter(60, () -> {
            aceitar.accept(entrega);
            Missoes.Missao q = Missoes.atual(j);
            Sobrevivente s = lider.apply(entrega);
            j.falarCom(s);
            ok(!j.temBotao("Está feito"), "sem o material não recebe");
            j.dar(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(q.item())), q.quantos());
            cobrar.accept(entrega);
            ir.accept(busca);
        }).thenExecuteAfter(60, () -> {
            aceitar.accept(busca);
            ir.accept(Missoes.atual(j).lugar());
        }).thenExecuteAfter(60, () -> {
            ok(Missoes.atual(j).posta(), "a encomenda devia aparecer");
            Lugares.Lugar q = Missoes.atual(j).lugar();
            var e = n.getEntitiesOfClass(ItemEntity.class, new AABB(q.x() - 40, 0, q.z() - 40, q.x() + 40, 200, q.z() + 40), i -> i.getItem().is(Itens.ENCOMENDA.get()));
            ok(!e.isEmpty() || j.tem(Itens.ENCOMENDA.get()) == 1, "falta a encomenda");
            if (!e.isEmpty()) {
                e.get(0).discard();
                j.dar(Itens.ENCOMENDA.get(), 1);
            }
            ir.accept(busca);
        }).thenExecuteAfter(60, () -> {
            cobrar.accept(busca);
            ir.accept(limpa);
        }).thenExecuteAfter(60, () -> {
            aceitar.accept(limpa);
            ir.accept(Missoes.atual(j).lugar());
        }).thenExecuteAfter(60, () -> {
            Lugares.Lugar q = Missoes.atual(j).lugar();
            List<Sobrevivente> g = pessoas(n, q);
            Sobrevivente chefe = g.stream().filter(x -> x.papel == Papel.CHEFE).findFirst().orElseThrow(), refem = g.stream().filter(x -> x.papel == Papel.REFEM).findFirst().orElse(null);
            for (Sobrevivente x : g) if (x.papel.bandido()) x.hurt(n.damageSources().playerAttack(j), 1000);
            ok(!chefe.isAlive() && Missoes.atual(j).feita(), "derrubar o chefe devia cumprir");
            if (refem != null) {
                j.ir(refem.getX() + 1, refem.getY(), refem.getZ());
                j.falarCom(refem);
                j.clicar("Venha comigo");
                igual(refem.papel, Papel.ALIADO, "refém solto vira aliado");
            }
        }).thenExecuteAfter(60, () -> {
            ok(pessoas(n, Missoes.atual(j).lugar()).stream().noneMatch(x -> x.papel.bandido()), "covil vencido devia ficar vazio");
            ir.accept(limpa);
        }).thenExecuteAfter(60, () -> {
            j.getInventory().clearContent();
            cobrar.accept(limpa);
            ok(j.tem(Armas.LEVE.get()) >= 16, "covil derrubado paga em munição");
            ok(j.getInventory().items.stream().filter(k -> !k.isEmpty()).count() >= 3, "e em material de guerra");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "radio", timeoutTicks = 1500)
    public static void radioResgateEEmboscada(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        Boneco j = Boneco.entrar(n, "Ouvinte", 1230.5, chao(1230, 1230) + 1, 1230.5);
        j.setInvulnerable(true);
        Lugares.Lugar[] l = new Lugares.Lugar[1];
        Runnable atender = () -> {
            j.segurar(Itens.RADIO.get(), 1);
            j.usarItem();
            j.clicar("Quem é você");
            j.clicar("Aguenta firme");
            List<br.aquiaindacresce.rede.EstadoDoMapa.Ponto> p = new ArrayList<>();
            Socorro.pontos(j, p);
            igual(p.size(), 1, "o pedido devia ir para o mapa");
            l[0] = Lugares.em(p.get(0).x(), p.get(0).z());
            Cenario.carregar(n, l[0].x(), l[0].z(), 4);
            Cenario.povoar = true;
            j.ir(l[0].x() + 20.5, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, l[0].x() + 20, l[0].z()), l[0].z() + 0.5);
        };
        h.startSequence().thenExecuteAfter(5, () -> {
            ok(Socorro.chamar(j, false), "devia haver ruína por perto");
            atender.run();
        }).thenExecuteAfter(60, () -> {
            Sobrevivente p = pessoas(n, l[0]).stream().filter(x -> x.papel == Papel.PERDIDO).findFirst().orElse(null);
            ok(p != null, "devia haver alguém para salvar em " + l[0].nome());
            ok(!n.getEntitiesOfClass(Infectado.class, p.getBoundingBox().inflate(24)).isEmpty(), "ele devia estar cercado");
            for (Infectado z : n.getEntitiesOfClass(Infectado.class, p.getBoundingBox().inflate(40))) z.discard();
            j.ir(p.getX() + 1, p.getY(), p.getZ());
            j.falarCom(p);
            j.clicar("Venha comigo");
            igual(p.papel, Papel.ALIADO, "o resgatado devia seguir");
            Cenario.povoar = false;
            for (var e : n.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(80))) e.discard();
            j.ir(1230.5, chao(1230, 1230) + 1, 1230.5);
            ok(Socorro.chamar(j, true), "segundo pedido");
            atender.run();
        }).thenExecuteAfter(60, () -> {
            List<Sobrevivente> g = n.getEntitiesOfClass(Sobrevivente.class, new AABB(l[0].x() - 50, 0, l[0].z() - 50, l[0].x() + 50, 200, l[0].z() + 50), x -> x.papel == Papel.COLETOR);
            ok(g.size() >= 3, "a emboscada devia ter bandidos, tem " + g.size());
            ok(g.stream().allMatch(x -> x.inimigo(j)), "e eles atacam");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "bombas", timeoutTicks = 400)
    public static void bombasEArmaduras(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 14);
        Boneco j = jogador(n, "Bombeiro", p);
        int antes = 0;
        for (Itens.Conjunto c : List.of(Itens.ESTRADA, Itens.ALFANDEGA, Itens.MILITAR, Itens.FORJA)) {
            EquipmentSlot[] e = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < 4; i++) j.setItemSlot(e[i], new ItemStack(c.pecas().get(i).get()));
            j.doTick();
            igual(Itens.vestidas(j, c), 4, "peças vestidas " + c.id());
            ok(j.getArmorValue() > antes, c.id() + " devia proteger mais que o anterior: " + j.getArmorValue());
            antes = j.getArmorValue();
        }
        Infectado[] z = new Infectado[1];
        GameTestSequence s = h.startSequence();
        for (var b : List.of(Armas.GRANADA, Armas.MOLOTOV)) s.thenExecuteAfter(30, () -> {
            if (z[0] != null) z[0].discard();
            z[0] = por(n, Gentes.INFECTADO.get(), p.getX() + 0.5, p.getY(), p.getZ() + 9.5);
            z[0].setNoAi(true);
            j.segurar(b.get(), 1);
            j.olhar(z[0]);
            j.usarItem();
            ok(j.getMainHandItem().isEmpty(), "gasta a bomba");
        }).thenExecuteAfter(40, () -> ok(z[0].getHealth() < z[0].getMaxHealth() || z[0].isDeadOrDying(), b.get() + " devia ferir"));
        s.thenExecute(() -> {
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-9, -1, 0), p.offset(9, -1, 12))) ok(n.getBlockState(q).is(Blocks.STONE), "bomba não abre buraco");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "lojas", timeoutTicks = 400)
    public static void lojasVendemArmaduras(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 8);
        Boneco j = jogador(n, "Freguês", p);
        h.startSequence().thenExecuteAfter(3, () -> {
            for (String r : List.of("A", "B", "C", "D", "N")) {
                Sobrevivente s = gente(n, Papel.COMERCIANTE, r, p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
                j.getInventory().clearContent();
                j.dar(Armas.FICHA.get(), 300);
                Mundo m = br.aquiaindacresce.poder.Estado.de(n.getServer());
                m.desarmados.add(j.getStringUUID());
                m.jurar(j.getStringUUID(), r);
                j.falarCom(s);
                Itens.Conjunto f = Itens.CONJUNTOS.stream().filter(x -> x.id().equals(switch (r) { case "A" -> "alfandega"; case "B" -> "cacador"; case "C" -> "forja"; case "D" -> "militar"; default -> "ossos"; })).findFirst().orElseThrow();
                j.clicar(new ItemStack(f.pecas().get(1).get()).getHoverName().getString());
                igual(j.tem(f.pecas().get(1).get()), 0, "servo não compra armadura de " + r);
                igual(j.tem(Armas.FICHA.get()), 300, "nem paga");
                m.carreira(j.getStringUUID()).cargo = Cargo.SARGENTO;
                j.falarCom(s);
                Itens.Conjunto c = Itens.CONJUNTOS.stream().filter(x -> x.id().equals(switch (r) { case "A" -> "alfandega"; case "B" -> "cacador"; case "C" -> "forja"; case "D" -> "militar"; default -> "ossos"; })).findFirst().orElseThrow();
                j.clicar(new ItemStack(c.pecas().get(1).get()).getHoverName().getString());
                igual(j.tem(c.pecas().get(1).get()), 1, "comprou o peitoral de " + r);
                ok(j.tem(Armas.FICHA.get()) < 300 && !j.semMenu(), "pagou e a loja continua aberta");
                for (int i = 0; i < 4; i++) j.clicar(new ItemStack(Armas.LEVE.get()).getHoverName().getString());
                igual(j.tem(Armas.LEVE.get()), r.equals("A") ? 12 : 0, "munição contada por dia, somando todas as lojas");
                s.discard();
            }
        }).thenSucceed();
    }

    // ------------------------------------------------------------ final e dados

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "mapa", timeoutTicks = 600)
    public static void quatroPedacosLevamAoJardim(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        int y = chao(Ilha.JARDIM_X + 60, Ilha.JARDIM_Z);
        Boneco j = Boneco.entrar(n, "Achador", Ilha.JARDIM_X + 60, y + 1, Ilha.JARDIM_Z);
        ItemStack q = new ItemStack(Diversos.PEDACO_DE_MAPA.get());
        ok(n.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 1, List.of(q, q, q)), n).isEmpty(), "três pedaços não bastam");
        var mapa = n.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(2, 2, List.of(q, q, q, q)), n);
        ok(mapa.isPresent(), "quatro pedaços deviam formar o mapa");
        h.startSequence().thenExecuteAfter(5, () -> {
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, mapa.get().value().getResultItem(n.registryAccess()).copy());
            j.usarItem();
            ok(j.leu("60 blocos para oeste"), "o mapa devia apontar para o jardim: " + j.lido);
            ok(!Jardim.dentro(j.getX(), j.getZ()), "ainda fora");
            j.ir(Ilha.JARDIM_X + 3, chao(Ilha.JARDIM_X, Ilha.JARDIM_Z) + 1, Ilha.JARDIM_Z + 3);
            Corpo.de(j).radiacao = 10;
        }).thenExecuteAfter(60, () -> {
            igual(j.tem(Diversos.SEMENTE.get()), 2, "sementes do jardim");
            ok(j.leu("encontrou o lugar onde ainda cresce"), "o rádio devia anunciar");
            ok(Corpo.de(j).radiacao < 10, "o jardim não irradia");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "dados", timeoutTicks = 200)
    public static void receitasESaques(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        long receitas = n.getRecipeManager().getRecipes().stream().filter(r -> r.id().getNamespace().equals(AquiAindaCresce.ID)).count();
        igual(receitas, 93L, "receitas carregadas");
        for (var r : n.getRecipeManager().getRecipes()) if (r.id().getNamespace().equals(AquiAindaCresce.ID)) ok(!r.value().getResultItem(n.registryAccess()).isEmpty(), "receita vazia " + r.id());
        for (String s : List.of("carro", "ruina", "reino", "nucleo", "hospital", "militar", "acampamento", "saque", "mercado", "bunker", "navio")) {
            var t = n.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, AquiAindaCresce.id("chests/" + s)));
            int itens = 0, balas = 0;
            for (int i = 0; i < 200; i++) for (ItemStack k : t.getRandomItems(new LootParams.Builder(n).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST))) {
                itens++;
                ok(br.aquiaindacresce.guerra.Bancada.nivel(k) == 0 || br.aquiaindacresce.poder.Oficina.municao(br.aquiaindacresce.guerra.Bancada.nome(k.getItem())), "material de guerra no baú de " + s + ": " + k);
                ok(!(k.getItem() instanceof br.aquiaindacresce.guerra.Projeto), "projeto no baú de " + s);
                if (k.is(Armas.LEVE.get()) || k.is(Armas.PESADA.get()) || k.is(Armas.CARTUCHO.get())) balas += k.getCount();
            }
            System.out.println("[saque] " + s + ": " + itens / 200.0 + " itens e " + balas / 200.0 + " balas por baú");
            ok(itens > 200, "baú de " + s + " vazio");
            ok(balas < 200, "munição demais no baú de " + s);
        }
        h.succeed();
    }

    /** Fica por último: a ilha viva, com gente e bicho nascendo, por alguns dias. */
    @GameTest(templateNamespace = "aac_teste", template = V, batch = "vida", timeoutTicks = 8000)
    public static void ilhaViva(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        List<Boneco> l = new ArrayList<>();
        int[][] onde = {{1230, 1230}, {-1900, 300}, {-600, -1700}, {480, -200}};
        for (int[] o : onde) {
            Boneco j = Boneco.entrar(n, "Morador" + l.size(), o[0] + 0.5, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, o[0], o[1]), o[1] + 0.5);
            j.ir(o[0] + 0.5, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, o[0], o[1]), o[1] + 0.5);
            j.setInvulnerable(true);
            Cenario.carregar(n, o[0], o[1], 4);
            l.add(j);
        }
        Cenario.povoar = true;
        Cenario.nascidos = 0;
        h.startSequence().thenExecuteFor(6000, () -> {
            if (n.getGameTime() % 5 == 0) n.setDayTime(n.getDayTime() + 60);
        }).thenExecute(() -> {
            int inf = 0, bicho = 0, gente = 0, outros = 0;
            for (var e : n.getAllEntities()) {
                if (e instanceof Infectado) inf++;
                else if (e instanceof br.aquiaindacresce.gente.Bicho) bicho++;
                else if (e instanceof Sobrevivente) gente++;
                else if (e instanceof net.minecraft.world.entity.monster.Monster) outros++;
            }
            System.out.println("[vida] infectados " + inf + ", bichos " + bicho + ", gente viva " + gente + " de " + Cenario.nascidos + " que apareceram, mobs comuns " + outros);
            ok(inf > 0 && Cenario.nascidos > 0, "a ilha devia ter gente e infectados");
            igual(outros, 0, "mobs comuns na ilha");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    // ---------------------------------------------------------------- guerra pelas muralhas

    private static List<Sobrevivente> vigias(ServerLevel n, Reino r) {
        return n.getEntitiesOfClass(Sobrevivente.class, new AABB(new BlockPos(r.x, r.y, r.z)).inflate(r.raio + 20, 40, r.raio + 20), x -> x.vigia && x.reino.equals(r.id));
    }

    private static int portoesFechados(ServerLevel n, Reino r) {
        int q = 0;
        for (int[] p : br.aquiaindacresce.mundo.Reinos.entradas(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z))) if (n.getBlockState(new BlockPos(p[0], r.y + 1, p[1])).is(Blocos.PORTAO.get())) q++;
        return q;
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "muralhas", timeoutTicks = 2400)
    public static void muralhasTemVigiasCarrosEPortao(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        GameTestSequence s = h.startSequence();
        List<Boneco> js = new ArrayList<>();
        for (String id : List.of("A", "B", "C", "D", "N")) {
            Reino r = m.reinos.get(id);
            s.thenExecute(() -> {
                n.setDayTime(6000);
                js.forEach(Boneco::sair);
                js.clear();
                Cenario.carregar(n, r.x, r.z, (r.raio >> 4) + 3);
                r.forca = 30;
                r.carros = 3;
                js.add(jogador(n, "Visita" + id, salaDoRei(n, r).south(5)));
                js.get(0).setInvulnerable(true);
            }).thenExecuteAfter(20, () -> {
                // Carro que outro teste deixou gravado no chão volta sem motorista e não conta.
                n.getEntitiesOfClass(br.aquiaindacresce.guerra.Carro.class, new AABB(new BlockPos(r.x, r.y, r.z)).inflate(r.raio + 60)).forEach(net.minecraft.world.entity.Entity::discard);
                Cenario.povoar = true;
            }).thenExecuteAfter(120, () -> {
                List<Sobrevivente> v = vigias(n, r);
                int portoes = br.aquiaindacresce.mundo.Reinos.entradas(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z)).size();
                List<br.aquiaindacresce.guerra.Carro> c = n.getEntitiesOfClass(br.aquiaindacresce.guerra.Carro.class, new AABB(new BlockPos(r.x, r.y, r.z)).inflate(r.raio + 40, 30, r.raio + 40), q -> br.aquiaindacresce.mundo.Reinos.alemDoMuro(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z), q.getX(), q.getZ()) > 3);
                System.out.println("[cerco] " + r.nome + ": vigias " + v.size() + " em alturas " + v.stream().map(q -> (int) q.getY() - r.y).toList() + ", carros na frente " + c.size() + " de " + portoes + " portões");
                ok(v.size() >= 7, "vigias de " + r.nome + ": " + v.size());
                var salvo = new net.minecraft.nbt.CompoundTag();
                v.get(0).saveWithoutId(salvo);
                Sobrevivente lido = Gentes.SOBREVIVENTE.get().create(n);
                lido.load(salvo);
                ok(lido.vigia, "continua vigia depois de carregar o mundo");
                for (Sobrevivente q : v) ok(q.getY() >= r.y + 3.5 && !q.isInWall() && q.getMainHandItem().getItem() instanceof Arma, "vigia de " + r.nome + " devia estar em cima do muro: " + q.position());
                ok(c.size() >= Math.min(portoes, 3) - 1 && c.size() >= 1 && c.stream().allMatch(q -> q.getFirstPassenger() != null), "carros diante de " + r.nome + ": " + c.stream().map(q -> q.blockPosition().toShortString() + " idade " + q.tickCount + " tropa " + q.tropa + " motorista " + q.getFirstPassenger()).toList());
                igual(portoesFechados(n, r), 0, "de dia o portão de " + r.nome + " fica aberto");
                n.setDayTime(15000);
                // Um morador parado bem no vão na hora de fechar: tem de sair sozinho.
                int[] vao = br.aquiaindacresce.mundo.Reinos.entradas(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z)).get(0);
                n.getEntitiesOfClass(Sobrevivente.class, new AABB(new BlockPos(r.x, r.y, r.z)).inflate(r.raio, 6, r.raio), q -> q.reino.equals(r.id) && !q.vigia && !q.isPassenger()).stream().findFirst().ifPresent(q -> q.teleportTo(vao[0] + 0.5, r.y + 1, vao[1] + 0.5));
                js.get(0).ir(r.x + 0.5, r.y + 60, r.z + 0.5);
                js.get(0).setNoGravity(true);
            }).thenIdle(45).thenWaitUntil(() -> igual(portoesFechados(n, r), br.aquiaindacresce.mundo.Reinos.entradas(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z)).size(), "o vão esvazia e o portão de " + r.nome + " fecha")).thenExecute(() -> {
                Cenario.povoar = false;
                int todos = br.aquiaindacresce.mundo.Reinos.entradas(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z)).size();
                igual(portoesFechados(n, r), todos, "de noite os portões de " + r.nome + " fecham");
                // Fechado quer dizer fechado: ninguém passa a pé pelo vão.
                for (int[] p : br.aquiaindacresce.mundo.Reinos.entradas(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z))) for (int k = -6; k <= 6; k++) {
                    int x = p[0] + Math.abs(p[3]) * k, z = p[1] + Math.abs(p[2]) * k;
                    boolean passa = true;
                    // Procura um corredor livre de 2 de altura atravessando o muro nesta coluna.
                    for (int t = -2; t <= 2 && passa; t++) for (int y = 1; y <= 2; y++) if (!n.getBlockState(new BlockPos(x + p[2] * t, r.y + y, z + p[3] * t)).getCollisionShape(n, new BlockPos(x + p[2] * t, r.y + y, z + p[3] * t)).isEmpty()) passa = false;
                    ok(!passa, "fresta no portão de " + r.nome + " em " + x + ", " + z);
                }
            });
        }
        s.thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "brecha", timeoutTicks = 2400)
    public static void cargaAbreBrechaEOReinoConserta(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Reino r = m.reinos.get("B");
        var sitio = br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z);
        double[] a = br.aquiaindacresce.mundo.Reinos.ameias(sitio, 10).get(3);
        Cenario.carregar(n, r.x, r.z, (r.raio >> 4) + 3);
        int mx = (int) Math.round(r.x + Math.cos(a[0]) * a[1]), mz = (int) Math.round(r.z + Math.sin(a[0]) * a[1]);
        Boneco j = jogador(n, "Sapador", new BlockPos(r.x, r.y + 60, r.z));
        j.setNoGravity(true);
        j.setInvulnerable(true);
        int cheio = r.carrosParaRomper();
        java.util.function.IntSupplier muro = () -> {
            int q = 0;
            for (BlockPos p : BlockPos.betweenClosed(new BlockPos(mx - 5, r.y + 1, mz - 5), new BlockPos(mx + 5, r.y + 12, mz + 5))) if (!n.getBlockState(p).isAir()) q++;
            return q;
        };
        int[] antes = new int[1];
        h.startSequence().thenExecuteAfter(5, () -> {
            antes[0] = muro.getAsInt();
            Vec3 b = new Vec3(mx + 0.5, r.y + 1.5, mz + 0.5);
            r.muralha = r.muralhaPronta = 2;
            br.aquiaindacresce.guerra.Brechas.estouro(n, j, b, 20, 1);
            ok(muro.getAsInt() == antes[0] && j.leu("Use uma carga térmica"), "carga fraca não abre metal: " + j.lido);
            br.aquiaindacresce.guerra.Brechas.estouro(n, j, b, 40, 2);
            int q = antes[0] - muro.getAsInt();
            System.out.println("[cerco] a carga térmica arrancou " + q + " de " + antes[0] + " blocos");
            ok(q >= 12 && r.brecha && j.leu("Brecha aberta"), "brecha pequena: " + q);
            ok(cheio > 0 && r.carrosParaRomper() == 0, "com brecha não precisa de carro");
            // Dá para andar de fora para dentro?
            for (double t = -3; t <= 1.8; t += 0.5) {
                BlockPos p = BlockPos.containing(r.x + 0.5 + Math.cos(a[0]) * (a[1] + t), r.y + 1, r.z + 0.5 + Math.sin(a[0]) * (a[1] + t));
                ok(n.getBlockState(p).getCollisionShape(n, p).isEmpty() && n.getBlockState(p.above()).getCollisionShape(n, p.above()).isEmpty(), "entulho na brecha a " + t + ": " + n.getBlockState(p) + n.getBlockState(p.above()));
            }
            List<String> salvo = m.salvar();
            Mundo w = Mundo.ler(salvo);
            ok(w.salvar().equals(salvo) && w.reinos.get("B").brecha && w.brechas.get("B").size() == m.brechas.get("B").size(), "brecha salva");
            br.aquiaindacresce.guerra.Brechas.consertar(n, m, r);
            ok(r.brecha, "conserto só depois de dois dias");
            m.vagas.put(br.aquiaindacresce.guerra.Brechas.vagaDaObra("B"), 0L);
            for (int i = 0; i < 30; i++) br.aquiaindacresce.guerra.Brechas.consertar(n, m, r);
            ok(!r.brecha && muro.getAsInt() == antes[0], "muro inteiro de novo: " + muro.getAsInt() + " de " + antes[0]);
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "furtivo", timeoutTicks = 2400)
    public static void entrarDesarmadoOuNaCaladaDaNoite(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Reino r = m.reinos.get("A"), casa = m.reinos.get("C");
        BlockPos sala = salaDoRei(n, r);
        Boneco j = jogador(n, "Sombra", sala.south(5));
        String id = j.getStringUUID();
        Sobrevivente[] g = new Sobrevivente[3];
        h.startSequence().thenExecuteAfter(5, () -> {
            // De mãos limpas entra em paz; mesmo de farda inimiga.
            g[0] = gente(n, Papel.SOLDADO, "A", sala.getX() + 0.5, sala.getY(), sala.getZ() + 9.5);
            g[0].setNoAi(true);
            j.setInvulnerable(true);
            Cenario.povoar = true;
        }).thenExecuteAfter(45, () -> {
            ok(m.desarmados.contains(id) && !g[0].inimigo(j), "desarmado anda em paz");
            j.segurar(Armas.PISTOLA.get(), 1);
        }).thenWaitUntil(() -> ok(j.leu("só anda armado quem é da casa"), "aviso ao entrar armado")).thenExecute(() -> {
            ok(!m.hostil("A", id), "aviso ainda não é guerra");
            j.segurar(Items.AIR, 0);
        }).thenWaitUntil(() -> ok(j.leu("Assim está melhor"), "guardou a tempo")).thenExecute(() -> j.segurar(Armas.PISTOLA.get(), 1))
                .thenWaitUntil(() -> ok(m.hostil("A", id) && j.leu("O alarme de Alfândega tocou"), "armado lá dentro é guerra")).thenExecute(() -> {
            Cenario.povoar = false;
            for (Sobrevivente x : n.getEntitiesOfClass(Sobrevivente.class, new AABB(sala).inflate(120))) x.discard();
            br.aquiaindacresce.gente.Vigilancia.zerar();
            m.intrusos.clear();
            m.mudarRespeito(id, "A", -60);
            // Noite: o rei dorme, e de longe ninguém vê quem anda agachado no escuro.
            n.setDayTime(15000);
            BlockPos p = palco(n, 20);
            j.ir(p.getX() + 0.5, p.getY(), p.getZ() - 9.5);
            g[1] = gente(n, Papel.SOLDADO, "A", p.getX() + 0.5, p.getY(), p.getZ() + 9.5);
            g[1].setNoAi(true);
            g[1].setYHeadRot(180);
            double emPe = br.aquiaindacresce.gente.Vigilancia.visao(j, g[1]);
            j.setShiftKeyDown(true);
            double frente = br.aquiaindacresce.gente.Vigilancia.visao(j, g[1]);
            g[1].setYHeadRot(0);
            double costas = br.aquiaindacresce.gente.Vigilancia.visao(j, g[1]);
            System.out.println("[furtivo] em pé " + emPe + ", agachado " + frente + ", pelas costas " + costas);
            ok(costas < 0.06 && frente < 0.3 && frente < emPe && emPe < 0.6, "visão: " + emPe + " " + frente + " " + costas);
            br.aquiaindacresce.gente.Vigilancia.barulho(j);
            ok(br.aquiaindacresce.gente.Vigilancia.visao(j, g[1]) > 1, "tiro entrega a posição");
            br.aquiaindacresce.gente.Vigilancia.zerar();
            // Faca pelas costas: um golpe. Pela frente: só um corte.
            j.segurar(Armas.FACA.get(), 1);
            j.ir(p.getX() + 0.5, p.getY(), p.getZ() + 11);
            j.setShiftKeyDown(true);
            g[1].hurt(n.damageSources().playerAttack(j), 3);
            ok(g[1].isAlive(), "pela frente ele aguenta");
            g[2] = gente(n, Papel.SOLDADO, "A", p.getX() + 5.5, p.getY(), p.getZ() + 9.5);
            g[2].setYHeadRot(0);
            j.ir(p.getX() + 5.5, p.getY(), p.getZ() + 8);
            j.setShiftKeyDown(true);
            g[2].hurt(n.damageSources().playerAttack(j), 3);
            ok(!g[2].isAlive() && j.leu("Golpe silencioso"), "pelas costas é um só");
            Sobrevivente rei = gente(n, Papel.REI, "A", p.getX() - 5.5, p.getY(), p.getZ() + 0.5);
            ok(rei.dormindo() && !rei.inimigo(j), "o rei dorme de noite");
            casa.nivel = 4;
            rei.hurt(n.damageSources().playerAttack(j), 3);
            ok(!rei.isAlive() && j.leu("Ninguém obedece"), "canhão nenhum protege quem dorme, mas o trono pede um reino à altura: " + j.lido);
            m.jurar(id, "C");
            m.merecer(id, 500);
            m.mudarRespeito(id, "C", 60);
            while (m.promover(id) != null);
            Sobrevivente outro = gente(n, Papel.REI, "A", p.getX() - 5.5, p.getY(), p.getZ() + 0.5);
            br.aquiaindacresce.gente.Vigilancia.alarme(n, m, r, jogador(n, "Barulhento", sala));
            ok(!outro.dormindo(), "alarme acorda o rei");
            outro.hurt(n.damageSources().playerAttack(j), 3);
            ok(outro.isAlive(), "acordado, está atrás dos canhões");
            br.aquiaindacresce.gente.Vigilancia.zerar();
            outro.hurt(n.damageSources().playerAttack(j), 3);
            igual(r.dono, id, "golpe na calada da noite");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "infiltrado", timeoutTicks = 1200)
    public static void ganchoSabotagemEInfiltrado(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Rato", p);
        String id = j.getStringUUID();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-3, 0, 3), p.offset(3, 7, 4))) n.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
        Canhao c = por(n, br.aquiaindacresce.guerra.Guerra.CANHAO.get(), p.getX() + 0.5, p.getY(), p.getZ() - 4.5);
        c.preparar(m.reinos.get("A"));
        c.setNoAi(true);
        h.startSequence().thenExecuteAfter(5, () -> {
            j.segurar(Armas.GANCHO.get(), 1);
            j.ir(p.getX() + 0.5, p.getY(), p.getZ() + 1.8);
            j.usarItem();
            ok(j.isUsingItem(), "gancho preso: " + j.lido);
        }).thenWaitUntil(() -> {
            // O boneco não tem cliente: o empurrão do gancho é aplicado aqui.
            j.move(net.minecraft.world.entity.MoverType.SELF, j.getDeltaMovement());
            ok(!j.isUsingItem(), "subindo: " + j.position());
        }).thenExecuteAfter(1, () -> {
            for (int i = 0; i < 6; i++) j.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -0.2, 0.12));
            ok(j.getY() >= p.getY() + 7.9 && j.getHealth() == j.getMaxHealth(), "devia estar em cima do muro: " + j.position());
            j.segurar(Armas.SABOTAGEM.get(), 1);
            j.ir(p.getX() + 0.5, p.getY(), p.getZ() - 2);
            j.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c.position().add(0, 1, 0));
            j.usarItem();
            ok(j.isUsingItem(), "começou a sabotar: " + j.lido);
        }).thenWaitUntil(() -> ok(c.isRemoved() && j.leu("Sabotando"), "canhão ainda de pé")).thenExecute(() -> {
            igual(j.getMainHandItem().getDamageValue(), 1, "o kit gasta");
            // Por dentro: o reino da Forja infiltra alguém no Covil.
            Reino f = m.reinos.get("C"), d = m.reinos.get("D");
            m.jurar(id, "C");
            m.merecer(id, 500);
            m.mudarRespeito(id, "C", 60);
            while (m.promover(id) != null);
            f.fichas = 500;
            Sobrevivente rei = gente(n, Papel.REI, "C", p.getX() + 3.5, p.getY(), p.getZ() - 2.5);
            j.ir(p.getX() + 2.5, p.getY(), p.getZ() - 2.5);
            j.falarCom(rei);
            j.clicar("Meu serviço");
            j.clicar("Comandar o exército");
            j.clicar("Covil");
            j.clicar("Gente nossa lá dentro");
            j.clicar("Infiltrar alguém");
            ok(m.infiltrados.isEmpty() && j.leu("Primeiro espie"), "sem saber de nada não infiltra");
            m.observou(id, "D");
            j.clicar("Infiltrar alguém");
            var i = m.infiltrados.get(id);
            ok(i != null && f.fichas == 440 && i.alvo.equals("D"), "infiltrado: " + i);
            j.clicar("Destrancar o portão");
            ok(!m.destrancado("D"), "sem influência não faz nada");
            i.influencia = 60;
            j.clicar("Comprar guardas");
            j.clicar("Destrancar o portão");
            ok(m.destrancado("D") && i.influencia == 52, "portão destrancado");
            j.clicar("Estragar um canhão");
            igual(m.canhoes(d, n.getGameTime()), d.defesas, "um serviço por dia");
            i.servico = -1;
            j.clicar("Estragar um canhão");
            igual(m.canhoes(d, n.getGameTime()), d.defesas - 1, "canhão estragado por dentro");
            i.servico = -1;
            d.pesquisa = 50;
            j.clicar("Queimar os desenhos");
            ok(d.pesquisa == 0 && d.atraso == Mundo.DIAS_DE_ATRASO, "pesquisa queimada");
            i.servico = -1;
            i.influencia = 90;
            d.era = 2;
            f.pesquisa = 30;
            j.clicar("Roubar a pesquisa");
            ok(f.era == 1 && f.pesquisa == 9 && j.leu("Era da Pólvora"), "desenho roubado leva à era seguinte: " + f.era + " " + f.pesquisa + " " + j.lido);
            j.clicar("Voltar");
            j.clicar("Derrubar a muralha");
            j.clicar("Voltar");
            j.clicar("Na calada da noite");
            j.clicar("Voltar");
        }).thenSucceed();
    }

    /** Reino temido recebe enviados: aceitar traz o bloco inteiro; matar traz guerra. */
    @GameTest(templateNamespace = "aac_teste", template = V, batch = "enviado", timeoutTicks = 900)
    public static void enviadoComMedo(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Temido", p.east(5));
        j.setInvulnerable(true);
        String id = j.getStringUUID();
        Reino r = m.fundar(id, p.getX(), p.getY(), p.getZ()), b = m.reinos.get("B"), d = m.reinos.get("D");
        m.ajoelhar("D", "B");
        r.nivel = 4;
        r.comida = 900;
        b.fichas = b.sucata = 100;
        for (String k : List.of("A", "C", "N")) m.trair(k, r.id);
        Runnable chamar = () -> {
            for (int i = 0; i < 300 && m.enviadoEm(r.id) == null; i++) {
                r.forca = r.armaduras = r.armas = 48;
                m.fama(id).forca = 100;
                // Parelhos, o vassalo se levantaria.
                b.forca = 26;
                d.forca = 8;
                if (m.senhorDe("D") != b) {
                    // O sorteio do dia pode fazer o Covil trair; aqui ele é perdoado.
                    m.traidos.removeIf(x -> x.contains("B") && x.contains("D"));
                    m.ajoelhar("D", "B");
                }
                m.dia(new java.util.Random(i), java.util.Set.of(r.id));
            }
            // No dia em que o enviado saiu, o Covil pode ter se levantado.
            if (m.senhorDe("D") != b) {
                m.traidos.removeIf(x -> x.contains("B") && x.contains("D"));
                m.ajoelhar("D", "B");
            }
            igual(m.senhorDe("D"), b, "o Covil ainda serve a Toca");
            igual(m.enviadoEm(r.id), b, "a Toca fala por ela e pelo Covil");
        };
        java.util.function.Supplier<Sobrevivente> enviado = () -> n.getEntitiesOfClass(Sobrevivente.class, j.getBoundingBox().inflate(14), s -> s.getName().getString().startsWith("Enviado de")).stream().findFirst().orElse(null);
        h.startSequence().thenExecuteAfter(5, () -> {
            chamar.run();
            Cenario.povoar = true;
        }).thenWaitUntil(() -> ok(enviado.get() != null, "esperando o enviado")).thenExecute(() -> {
            Sobrevivente s = enviado.get();
            ok(s.getMainHandItem().isEmpty() && !s.inimigo(j), "vem de mãos vazias");
            j.falarCom(s);
            ok(!j.temBotao("recrut"), "enviado não se recruta");
            j.clicar("Aceitar os joelhos");
            ok(m.senhorDe("B") == r && m.senhorDe("D") == r && !m.hostil("D", id), "o bloco veio inteiro: " + m.senhorDe("B") + " " + m.senhorDe("D") + " " + m.hostil("D", id) + " " + j.lido);
        }).thenWaitUntil(() -> ok(enviado.get() == null, "recado dado, ele vai embora")).thenExecute(() -> {
            m.vassalosDe(r.id).forEach(v -> m.reinos.get(v.id).forca = 20);
            br.aquiaindacresce.gente.Dialogos.trono(j, r);
            ok(!j.temBotao("Receber o enviado"), "ninguém mais espera");
            // Outra vez, e agora o rei mata quem veio em paz.
            m.reinos.remove("D");
            m.reinos.remove("B");
            Reino v = new Reino("V7", "Bando", "Torto", br.aquiaindacresce.poder.Ideologia.TIRANIA, p.getX() + 900, p.getY(), p.getZ(), 30, 12, 50);
            m.reinos.put(v.id, v);
            for (int i = 0; i < 300 && m.enviadoEm(r.id) == null; i++) {
                r.forca = r.armaduras = r.armas = 48;
                v.forca = 12;
                m.fama(id).forca = 100;
                m.dia(new java.util.Random(i), java.util.Set.of(r.id));
            }
            igual(m.enviadoEm(r.id), v, "bando também tem medo");
            br.aquiaindacresce.gente.Dialogos.trono(j, r);
            ok(j.temBotao("Receber o enviado de " + v.nome), v.nome + ": dá para receber pelo trono");
        }).thenWaitUntil(() -> ok(enviado.get() != null, "esperando o segundo")).thenExecute(() -> {
            int cruel = m.fama(id).crueldade;
            enviado.get().hurt(j.damageSources().playerAttack(j), 500);
            ok(m.enviadoEm(r.id) == null && m.fama(id).crueldade >= cruel + 20 && m.ataqueContra(r.id) != null, "sangue de enviado traz guerra");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    /** Soldado de guarda acompanha a era do reino; o ramo aparece no tiro; o dono pesquisa pelo trono. */
    @GameTest(templateNamespace = "aac_teste", template = V, batch = "eras", timeoutTicks = 600)
    public static void reinosMudamDeEra(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Inventor", p);
        j.setInvulnerable(true);
        String id = j.getStringUUID();
        Reino o = m.reinos.get("N"), b = m.reinos.get("B");
        Sobrevivente s = gente(n, Papel.SOLDADO, "N", p.getX() + 5.5, p.getY(), p.getZ() + 5.5), t = gente(n, Papel.SOLDADO, "B", p.getX() - 5.5, p.getY(), p.getZ() + 5.5);
        s.equipar(true, true);
        t.equipar(false, false);
        m.desarmados.add(id);
        ok(s.getMainHandItem().is(Armas.CARABINA.get()), "era da sucata só tem carabina");
        double vida = s.getMaxHealth();
        Infectado z = por(n, Gentes.INFECTADO.get(), p.getX() + 0.5, p.getY(), p.getZ() - 6.5), y = por(n, Gentes.INFECTADO.get(), p.getX() + 3.5, p.getY(), p.getZ() - 6.5);
        z.setNoAi(true);
        y.setNoAi(true);
        h.startSequence().thenExecuteAfter(5, () -> {
            o.era = 4;
            b.era = 2;
        }).thenExecuteAfter(60, () -> {
            ok(Armas.forte(s.getMainHandItem()) && !s.getMainHandItem().is(Armas.CARABINA.get()), "arma da era nova: " + s.getMainHandItem());
            ok(s.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEnchanted() && s.getMaxHealth() > vida && s.treino >= 4, "armadura temperada e mais treino");
            ok(!t.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty(), "da Era do Aço em diante todos têm elmo");
            var frente = new Vec3(0, 0, 1);
            Arma.tiro(n, t, z.position().add(0, 1, -3), frente, 8, 1);
            Arma.tiro(n, s, y.position().add(0, 1, -3), frente, 8, 1);
            ok(z.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "tiro da Toca atrasa");
            s.marcar(j);
            ok(j.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "bala do Ossário envenena");
            // No reino do jogador.
            Reino r = m.fundar(id, p.getX(), p.getY(), p.getZ());
            r.sucata = r.fichas = 200;
            br.aquiaindacresce.gente.Dialogos.trono(j, r);
            j.clicar("Pesquisa");
            j.clicar("Blindados");
            igual(r.ramo, br.aquiaindacresce.poder.Ramo.BLINDADOS, "caminho escolhido");
            j.clicar("Pagar a oficina");
            j.clicar("Pagar a oficina");
            j.clicar("Pagar a oficina");
            ok(r.pesquisa == 24 && r.sucata == 140 && r.fichas == 170, "duas vezes por dia: " + r.pesquisa);
            m.ultimoDia++;
            r.pesquisa = 65;
            j.clicar("Voltar");
            j.clicar("Pesquisa");
            j.clicar("Pagar a oficina");
            ok(r.era == 1 && j.leu("Oficina de Motores"), "chegou à Era da Pólvora: " + j.lido);
            j.clicar("Voltar");
        }).thenSucceed();
    }

    // ---------------------------------------------------------------- a vida e a defesa do meu reino

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "defesa", timeoutTicks = 3600)
    public static void ataqueAoMeuReino(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 42);
        Cenario.carregar(n, X, Z, 4);
        Boneco j = jogador(n, "Defensor", p.east(2));
        String id = j.getStringUUID();
        // Reino pequeno, para a leva nascer perto.
        Reino r = new Reino("R1", "Reino do Defensor", "Defensor", br.aquiaindacresce.poder.Ideologia.TIRANIA, p.getX(), p.getY(), p.getZ(), 6, 0, 0), d = m.reinos.get("D");
        r.dono = id;
        m.reinos.put(r.id, r);
        r.nivel = 3;
        r.comida = r.sucata = r.fichas = 90;
        d.forca = 40;
        d.carros = 2;
        j.setInvulnerable(true);
        Sobrevivente a = gente(n, Papel.ANDARILHO, "", p.getX() + 20, p.getY(), p.getZ() + 0.5);
        a.virarAliado(j);
        a.seguindo = false;
        a.construtor = true;
        a.setInvulnerable(true);
        java.util.function.Supplier<List<Sobrevivente>> tropa = () -> n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(90), s -> s.reino.equals("D"));
        h.startSequence().thenExecuteAfter(40, () -> {
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-4, 0, -4), p.offset(4, 2, 4))) if (Math.max(Math.abs(q.getX() - p.getX()), Math.abs(q.getZ() - p.getZ())) == 4) n.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
            for (int k = -4; k <= 4; k += 8) for (int y = 0; y < 2; y++) {
                n.setBlock(p.offset(0, y, k), Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF, y == 0 ? net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER : net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
                n.setBlock(p.offset(k, y, 0), n.getBlockState(p.offset(0, y, k)), 2);
            }
            Cenario.povoar = true;
            br.aquiaindacresce.gente.Defesa.comecar(n, d, r, j);
            Cenario.povoar = false;
        }).thenExecuteAfter(2, () -> {
            int q = tropa.get().size();
            ok(q >= 6 && br.aquiaindacresce.gente.Defesa.sobAtaque(r) && j.leu("chegou com"), "leva: " + q + " " + j.lido);
            ok(!a.construtor, "o sino tira o construtor da obra");
            // Dois lados: a leva não vem toda do mesmo canto.
            double maior = 0;
            for (Sobrevivente s : tropa.get()) for (Sobrevivente o : tropa.get()) maior = Math.max(maior, s.distanceTo(o));
            ok(maior > 25, "vieram todos juntos: " + maior);
            System.out.println("[defesa] leva de " + q + ", carros " + n.getEntitiesOfClass(br.aquiaindacresce.guerra.Carro.class, new AABB(p).inflate(90)).size());
            // O rei se afasta: a leva tem que arrombar a porta e chegar sozinha ao trono.
            a.discard();
            j.ir(p.getX() + 0.5, p.getY() + 45, p.getZ() + 0.5);
            j.setNoGravity(true);
        }).thenWaitUntil(() -> ok(j.leu("Levaram"), "ainda não saquearam: " + tropa.get().stream().map(s -> (int) Math.sqrt(s.distanceToSqr(p.getCenter()))).toList())).thenExecute(() -> {
            igual(r.fichas, 60, "um terço do cofre");
            ok(!br.aquiaindacresce.gente.Defesa.sobAtaque(r) && tropa.get().isEmpty(), "foram embora com o que levaram");
            Cenario.povoar = true;
            br.aquiaindacresce.gente.Defesa.comecar(n, d, r, j);
            Cenario.povoar = false;
            int fichas = r.fichas;
            for (Sobrevivente s : tropa.get()) s.hurt(n.damageSources().playerAttack(j), 1000);
            ok(fichas == 60, "conta");
        }).thenWaitUntil(() -> ok(j.leu("Os que sobraram fugiram"), "vitória")).thenExecute(() -> {
            ok(r.fichas > 60 && r.sucata > 60 && !br.aquiaindacresce.gente.Defesa.sobAtaque(r), "prêmio no cofre: " + r.fichas);
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "moradores", timeoutTicks = 2400)
    public static void moradoresTemRotina(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 30);
        n.setDayTime(3000);
        Boneco j = jogador(n, "Prefeito", p.east(3));
        String id = j.getStringUUID();
        j.setInvulnerable(true);
        Reino r = m.fundar(id, p.getX(), p.getY(), p.getZ());
        r.casas = 2;
        r.hortas = 1;
        r.comida = 100;
        BlockPos horta = p.offset(-14, 0, 0), casa = p.offset(14, 0, 0);
        for (BlockPos q : BlockPos.betweenClosed(horta.offset(-2, -1, -2), horta.offset(2, -1, 2))) {
            n.setBlock(q, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
            n.setBlock(q.above(), Blocks.WHEAT.defaultBlockState(), 2);
        }
        n.setBlock(casa, Blocks.HAY_BLOCK.defaultBlockState(), 2);
        java.util.function.Supplier<List<Sobrevivente>> povo = () -> n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(60), s -> s.papel == Papel.MORADOR && s.reino.equals(r.id));
        java.util.function.ToDoubleFunction<BlockPos> media = o -> povo.get().stream().mapToDouble(s -> Math.hypot(s.getX() - o.getX(), s.getZ() - o.getZ())).average().orElse(99);
        BlockPos[] fogo = new BlockPos[1];
        Cenario.povoar = true;
        h.startSequence().thenWaitUntil(() -> igual(povo.get().size(), 4, "dois por casa")).thenWaitUntil(() -> ok(media.applyAsDouble(horta) < 5, "de dia na horta: " + media.applyAsDouble(horta)))
                .thenExecuteAfter(200, () -> {
            int cresceu = 0;
            for (BlockPos q : BlockPos.betweenClosed(horta.offset(-2, 0, -2), horta.offset(2, 0, 2))) cresceu += n.getBlockState(q).is(Blocks.WHEAT) ? n.getBlockState(q).getValue(net.minecraft.world.level.block.CropBlock.AGE) : 0;
            System.out.println("[povo] trigo cresceu " + cresceu + " com a ajuda deles");
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-20, -2, -20), p.offset(20, 3, 20))) if (n.getBlockState(q).is(Blocks.CAMPFIRE)) fogo[0] = q.immutable();
            ok(fogo[0] != null && !n.getBlockState(fogo[0]).getValue(net.minecraft.world.level.block.CampfireBlock.LIT), "fogueira apagada de dia");
            j.falarCom(povo.get().get(0));
            n.setDayTime(12000);
        }).thenWaitUntil(() -> ok(media.applyAsDouble(fogo[0]) < 4.5 && n.getBlockState(fogo[0]).getValue(net.minecraft.world.level.block.CampfireBlock.LIT), "no fogo: " + media.applyAsDouble(fogo[0]))).thenExecute(() -> {
            ok(povo.get().stream().noneMatch(s -> s.isOnFire() || s.getHealth() < s.getMaxHealth()), "ninguém se queima");
            n.setDayTime(16000);
        }).thenWaitUntil(() -> ok(media.applyAsDouble(casa) < 4, "de noite em casa: " + media.applyAsDouble(casa))).thenExecute(() -> igual(povo.get().size(), 4, "os mesmos quatro")).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "infectados", timeoutTicks = 600)
    public static void infectadosVariados(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        comecar(h);
        BlockPos p = palco(n, 14);
        n.setDayTime(18000);
        Boneco j = jogador(n, "Isca", p);
        List<Infectado> l = new ArrayList<>();
        for (int t = 0; t < 6; t++) {
            Infectado i = por(n, Gentes.INFECTADO.get(), p.getX() + 0.5, p.getY(), p.getZ() + 9.5);
            i.preparar(t);
            i.setNoAi(true);
            l.add(i);
        }
        h.startSequence().thenExecuteAfter(5, () -> {
            ok(l.get(3).getBbHeight() < 0.7 && l.get(5).getBbHeight() > 2.2 && l.get(5).getMaxHealth() == 75 && l.get(4).tipo() == 4, "corpos: " + l.get(3).getBbHeight() + " " + l.get(5).getBbHeight());
            var t = new net.minecraft.nbt.CompoundTag();
            l.get(3).saveWithoutId(t);
            Infectado o = Gentes.INFECTADO.get().create(n);
            o.load(t);
            ok(o.tipo() == 3 && o.getBbHeight() < 0.7, "salvo e lido");
            // O rastejador passa por um vão de um bloco e chega na perna de quem se escondeu.
            for (int x = -14; x <= 14; x++) for (int y = 0; y < 4; y++) if (x != 0 || y != 0) n.setBlock(p.offset(x, y, 5), Blocks.STONE.defaultBlockState(), 2);
            l.get(3).setNoAi(false);
            l.get(3).setTarget(j);
        }).thenWaitUntil(() -> ok(j.getHealth() < j.getMaxHealth(), "rastejador em " + l.get(3).position())).thenSucceed();
    }

    /** Já aconteceu: o foguete do blindado matou o rei e a guerra não acabava. */
    @GameTest(templateNamespace = "aac_teste", template = V, batch = "blindado", timeoutTicks = 200)
    public static void blindadoDaTropaMataORei(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Reino d = m.reinos.get("D");
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Marechal", p);
        String id = j.getStringUUID();
        m.jurar(id, "C");
        m.marchar(id, m.reinos.get("C"), d);
        d.defesas = 0;
        var q = Cenario.por(n, br.aquiaindacresce.guerra.Guerra.BLINDADO.get(), p.getX() + 6.5, p.getY(), p.getZ() + 0.5);
        q.reino = "C";
        Sobrevivente t = gente(n, Papel.SOLDADO, "C", p.getX() + 6.5, p.getY(), p.getZ() + 0.5), rei = gente(n, Papel.REI, "D", p.getX() + 0.5, p.getY(), p.getZ() + 8.5), povo = gente(n, Papel.MORADOR, "D", p.getX() + 3.5, p.getY(), p.getZ() + 8.5);
        t.tropa = true;
        t.senhor = j.getUUID();
        t.startRiding(q, true);
        h.startSequence().thenExecuteAfter(3, () -> {
            ok(t.inimigo(rei) && !t.inimigo(povo) && !q.inimigo(povo), "mira no rei, não no povo");
            ok(t.chefe() == j, "a tropa obedece ao marechal");
            if (rei.isAlive()) rei.hurt(n.damageSources().source(br.aquiaindacresce.armas.Arma.BALA, q), 1000);
            igual(m.relacao("C", "D"), 1, "o rei caiu, a guerra acabou");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "pancada", timeoutTicks = 400)
    public static void baterNaoEhTrair(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 12);
        Boneco j = jogador(n, "Desastrado", p), o = jogador(n, "Atrevido", p.east(3)), rj = jogador(n, "Chefao", p.west(8));
        String id = j.getStringUUID(), outro = o.getStringUUID();
        for (Boneco b : List.of(j, o, rj)) b.setInvulnerable(true);
        m.jurar(id, "A");
        m.jurar(outro, "A");
        Sobrevivente g = gente(n, Papel.SOLDADO, "A", p.getX() + 0.5, p.getY(), p.getZ() + 3.5), colega = gente(n, Papel.SOLDADO, "A", p.getX() + 2.5, p.getY(), p.getZ() + 5.5);
        Sobrevivente rei = gente(n, Papel.REI, "A", p.getX() - 4.5, p.getY(), p.getZ() + 6.5), meu = gente(n, Papel.ANDARILHO, "", p.getX() + 1.5, p.getY(), p.getZ() - 2.5);
        meu.virarAliado(j);
        h.startSequence().thenExecuteAfter(5, () -> {
            for (int i = 0; i < 3; i++) {
                g.invulnerableTime = 0;
                g.hurt(n.damageSources().playerAttack(j), 4);
            }
            j.setLastHurtMob(g);
            j.segurar(Armas.FACA.get(), 1);
            j.setShiftKeyDown(true);
            colega.setYHeadRot(0);
            colega.hurt(n.damageSources().playerAttack(j), 1);
            ok(colega.isAlive(), "faca em colega não mata na hora");
            j.setShiftKeyDown(false);
            j.segurar(Items.AIR, 0);
            meu.hurt(n.damageSources().playerAttack(j), 1);
            ok(g.isAlive() && g.getHealth() < g.getMaxHealth() && j.leu("Estamos do mesmo lado"), "doeu e reclamou");
        }).thenExecuteAfter(60, () -> {
            ok(m.daCasa(id, "A") && "A".equals(m.servos.get(id)) && !m.seTrairam("A", Mundo.chave(id)), "bater não é trair");
            ok(g.getTarget() == null && colega.getTarget() == null && meu.getTarget() == null && g.isAlive() && !g.rendido, "ninguém compra a briga: " + g.getTarget() + colega.getTarget() + meu.getTarget());
            g.hurt(n.damageSources().playerAttack(j), 1000);
            ok(m.seTrairam("A", Mundo.chave(id)) && !m.servos.containsKey(id) && m.hostil("A", id) && colega.inimigo(j), "matar é trair");
            ok(m.daCasa(outro, "A"), "o outro não tem nada com isso");
            rei.hurt(n.damageSources().playerAttack(o), 1);
            ok(rei.isAlive() && m.seTrairam("A", Mundo.chave(outro)) && !m.servos.containsKey(outro), "no rei, um golpe basta, mesmo com canhão de pé");
            // Aliado de outro jogador, no reino dele.
            Reino r = m.fundar(rj.getStringUUID(), p.getX(), p.getY(), p.getZ());
            m.jurar(outro, r.id);
            Sobrevivente a = gente(n, Papel.ANDARILHO, "", p.getX() - 6.5, p.getY(), p.getZ() + 0.5);
            a.virarAliado(rj);
            ok(m.daCasa(outro, r.id), "serve ao jogador");
            a.hurt(n.damageSources().playerAttack(o), 1);
            ok(m.daCasa(outro, r.id), "bater no aliado do rei jogador não é trair");
            a.hurt(n.damageSources().playerAttack(o), 1000);
            ok(!m.servos.containsKey(outro) && m.hostil(r.id, outro), "matar é");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "rival", timeoutTicks = 1600)
    public static void rivalFogeLembraEMorre(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Boneco j = jogador(n, "Presa", palco(n, 48));
        String id = j.getStringUUID();
        j.setInvulnerable(true);
        m.fama(id).forca = 60;
        var r = m.novoRival(id, new java.util.Random(4));
        r.nivel = 2;
        Cenario.povoar = true;
        br.aquiaindacresce.gente.Rivalidade.comecar(j);
        ok(j.leu("seguindo"), "o aviso vem antes");
        h.startSequence().thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Rivalidade.emCampo(j) != null, "ele aparece")).thenExecuteAfter(40, () -> {
            Sobrevivente s = br.aquiaindacresce.gente.Rivalidade.emCampo(j);
            ok(s.rival && s.inimigo(j) && !s.shouldBeSaved() && s.marcas() == 0, "caça esta pessoa, mesmo com fama alta");
            s.invulnerableTime = 0;
            s.hurt(n.damageSources().source(Arma.BALA, j), 5000);
            ok(s.isRemoved() && !s.isDeadOrDying(), "foge na fumaça em vez de morrer");
            ok(r.fugas == 1 && r.nivel == 3 && r.tem(br.aquiaindacresce.poder.Rival.Marca.BALA) && r.volta > m.ultimoDia && br.aquiaindacresce.gente.Rivalidade.emCampo(j) == null, "leva a marca da bala");
            r.fugas = br.aquiaindacresce.poder.Rival.FUGAS;
            br.aquiaindacresce.gente.Rivalidade.comecar(j);
        }).thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Rivalidade.emCampo(j) != null, "ele volta")).thenWaitUntil(() -> ok(j.leu("errou por um dedo"), "e lembra")).thenExecute(() -> {
            Sobrevivente s = br.aquiaindacresce.gente.Rivalidade.emCampo(j);
            ok((s.marcas() & 4) != 0 && s.getMainHandItem().is(Armas.CARABINA.get()) && !s.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "mais forte e com a cicatriz");
            int antes = m.fama(id).forca;
            s.invulnerableTime = 0;
            s.hurt(n.damageSources().source(Arma.BALA, j), 5000);
            ok(s.isDeadOrDying() && m.fama(id).forca >= antes + 15 && m.rivais.get(id).irmao.equals(r.nome), "dessa vez morreu, e tinha um irmão");
            m.rivais.put(id, r);
            r.fugas = 0;
            br.aquiaindacresce.gente.Rivalidade.comecar(j);
        }).thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Rivalidade.emCampo(j) != null, "de novo")).thenExecute(() -> {
            j.setInvulnerable(false);
            j.hurt(n.damageSources().genericKill(), 10000);
            ok(r.vitorias == 1 && r.ganhouPorUltimo && r.nivel == 4 && br.aquiaindacresce.gente.Rivalidade.emCampo(j) == null, "ele venceu e cresceu: " + r.vitorias + " " + r.nivel);
            Cenario.povoar = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "vila", timeoutTicks = 2400)
    public static void reinoCresceSemDerrubarNada(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 30);
        Boneco j = jogador(n, "Prefeito", p.above(0).east(1));
        j.setInvulnerable(true);
        Reino r = m.fundar(j.getStringUUID(), p.getX(), p.getY(), p.getZ());
        // Casa, piso e horta de alguém, espalhados pela área.
        java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> meus = new java.util.HashMap<>();
        for (int x = -28; x <= 28; x += 7) for (int z = -28; z <= 28; z += 14) for (int k = 0; k < 2; k++) {
            BlockPos b = p.offset(x, k - 1, z + 3);
            n.setBlockAndUpdate(b, (k == 0 ? Blocks.OAK_PLANKS : x % 2 == 0 ? Blocks.CHEST : Blocks.COBBLESTONE_WALL).defaultBlockState());
            meus.put(b, n.getBlockState(b));
        }
        h.startSequence().thenWaitUntil(() -> ok((r.vila & 7) == 7, "acampamento: " + r.vila)).thenExecuteAfter(120, () -> {
            igual(r.vila, 7, "no nível 1, só barraca e fogo");
            r.nivel = 5;
            br.aquiaindacresce.obras.Crescimento.zerar();
        }).thenWaitUntil(() -> ok(r.vila == (1 << br.aquiaindacresce.obras.Vila.values().length) - 1, "tudo de pé: " + Integer.toBinaryString(r.vila))).thenExecute(() -> {
            meus.forEach((b, e) -> ok(n.getBlockState(b).equals(e), "o que é do jogador fica: " + b + " " + n.getBlockState(b)));
            BlockPos e = BlockPos.of(m.vagas.get("r:" + r.id + ":estatua"));
            ok(n.getBlockState(e.above(6)).is(Blocks.PLAYER_HEAD), "a estátua tem o rosto do dono");
            BlockPos corpo = e.above(3);
            n.setBlockAndUpdate(e.above(4), Blocks.DIAMOND_BLOCK.defaultBlockState());
            br.aquiaindacresce.obras.Crescimento.dourar(n, m, r);
            ok(n.getBlockState(corpo).is(Blocks.GOLD_BLOCK) && n.getBlockState(e.above(4)).is(Blocks.DIAMOND_BLOCK), "vira ouro, menos o que mexeram");
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "terror", timeoutTicks = 1800)
    public static void noiteDeTerror(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 50);
        Boneco j = jogador(n, "Acordado", p);
        String id = j.getStringUUID();
        j.setInvulnerable(true);
        m.fama(id).forca = 10;
        Cenario.povoar = true;
        n.setDayTime(13000);
        h.startSequence().thenExecuteAfter(30, () -> {
            ok(!br.aquiaindacresce.gente.Terror.ativo(), "noite comum");
            m.noiteDeTerror = m.ultimoDia;
        }).thenExecuteAfter(30, () -> {
            ok(br.aquiaindacresce.gente.Terror.ativo() && j.leu("neblina chegou"), "a neblina desce");
            double quieto = br.aquiaindacresce.gente.Terror.chama(j);
            j.setShiftKeyDown(true);
            ok(br.aquiaindacresce.gente.Terror.chama(j) < 4 && quieto < 20, "sombra no escuro");
            n.setBlockAndUpdate(p.east(), Blocks.LANTERN.defaultBlockState());
        }).thenExecuteAfter(20, () -> {
            ok(br.aquiaindacresce.gente.Terror.chama(j) > 20, "luz chama");
            br.aquiaindacresce.gente.Vigilancia.barulho(j);
            ok(br.aquiaindacresce.gente.Terror.chama(j) > 60, "barulho chama mais");
        }).thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Terror.horda().stream().anyMatch(i -> i.getTarget() == j), "a horda vem")).thenExecute(() -> {
            ok(br.aquiaindacresce.gente.Terror.horda().stream().noneMatch(i -> i.shouldBeSaved()), "ninguém vai para o save");
            n.setDayTime(23100);
        }).thenExecuteAfter(40, () -> {
            ok(!br.aquiaindacresce.gente.Terror.ativo() && br.aquiaindacresce.gente.Terror.horda().isEmpty() && n.getEntitiesOfClass(Infectado.class, j.getBoundingBox().inflate(80), i -> i.daHorda).isEmpty(), "o sol leva todos");
            igual(m.fama(id).forca, 15, "quem ficou de pé ganha nome");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    private static Reino quaseSenhor(ServerLevel n, Mundo m, Boneco j, BlockPos p) {
        Reino r = m.fundar(j.getStringUUID(), p.getX(), p.getY(), p.getZ());
        r.nivel = 4;
        r.forca = r.armaduras = r.armas = 50;
        r.comida = 900;
        r.vila = -1;
        m.fama(j.getStringUUID()).nome = "Ze";
        for (int k = 0; k < 6 && m.coalizao.isEmpty(); k++) {
            for (String g : List.of("A", "B", "C", "D")) m.ajoelhar(g, r.id);
            // Um deles pode ter traído no sorteio do dia, e traidor não volta.
            if (k > 1) m.ajoelhar("N", r.id);
            m.dia(new java.util.Random(k), java.util.Set.of(r.id));
        }
        igual(m.coalizao, r.id, "os livres se juntam");
        m.diasDaCoalizao = 0;
        return r;
    }

    private static List<Sobrevivente> livres(ServerLevel n, BlockPos p) {
        return n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(90), s -> s.isAlive() && s.reino.equals("VZ"));
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "coroa", timeoutTicks = 3000)
    public static void ultimaGuerraCoroa(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 62);
        Boneco j = jogador(n, "Imperador", p);
        j.setInvulnerable(true);
        Reino r = quaseSenhor(n, m, j, p);
        ok(m.visiveis().stream().noneMatch(x -> x.id.equals("VZ")), "não aparecem no mapa");
        Cenario.povoar = true;
        GameTestSequence q = h.startSequence();
        for (int i = 1; i <= 3; i++) {
            int k = i;
            q = q.thenWaitUntil(() -> ok(livres(n, p).size() >= 5, "leva " + k)).thenExecuteAfter(5, () -> {
                List<Sobrevivente> l = livres(n, p);
                ok(l.get(0).inimigo(j), "vieram pelo rei");
                if (k == 1) ok(n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(40), s -> s.tropa && s.reino.length() == 1 && s.inimigo(l.get(0)) && !s.inimigo(j)).size() >= 4, "quem serve veio ajudar");
                for (Sobrevivente s : l) s.hurt(n.damageSources().genericKill(), 10000);
            }).thenWaitUntil(() -> ok(livres(n, p).isEmpty() && (k == 3 || br.aquiaindacresce.gente.Coroa.onda() == k), "segurou " + k));
        }
        q.thenWaitUntil(() -> igual(m.senhorDaIlha, j.getStringUUID(), "coroado")).thenExecute(() -> {
            ok(j.getInventory().contains(new ItemStack(Itens.COROA.get())), "a coroa é dele");
            ok(m.livres() == null && m.coalizao.isEmpty() && m.fama(j.getStringUUID()).forca == 100, "acabou");
            ok(n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(40), s -> s.tropa && s.reino.length() == 1).isEmpty(), "a ajuda voltou para casa");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "semcoroa", timeoutTicks = 2400)
    public static void tronoTomadoPerdeACoroa(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 62);
        Boneco j = jogador(n, "Quase", p);
        j.setInvulnerable(true);
        Reino r = quaseSenhor(n, m, j, p);
        int antes = m.vassalosDe(r.id).size();
        Cenario.povoar = true;
        h.startSequence().thenWaitUntil(() -> ok(livres(n, p).size() >= 5, "chegaram")).thenExecute(() -> {
            j.ir(p.getX() + 24.5, p.getY(), p.getZ() + 24.5);
        }).thenWaitUntil(() -> {
            List<Sobrevivente> l = livres(n, p);
            for (int i = 0; i < Math.min(5, l.size()); i++) {
                l.get(i).setInvulnerable(true);
                if (l.get(i).distanceToSqr(Vec3.atCenterOf(p)) > 36) l.get(i).teleportTo(p.getX() + i - 2, p.getY(), p.getZ() + 2.5);
            }
            ok(m.coalizao.isEmpty(), "ainda lutam");
        }).thenExecute(() -> {
            ok(m.senhorDaIlha.isEmpty() && m.reinoDe(j.getStringUUID()) == r, "sem coroa, mas ainda rei");
            ok(m.vassalosDe(r.id).size() < antes && livres(n, p).isEmpty() && m.livres() == null, "parte dos que serviam foi embora");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "marcos", timeoutTicks = 2400)
    public static void reinosDosReisMudamDeCara(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        var marcos = br.aquiaindacresce.obras.Marco.values();
        StringBuilder falta = new StringBuilder();
        for (String id : List.of("A", "B", "C", "D", "N")) {
            Reino r = m.reinos.get(id);
            Cenario.carregar(n, r.x, r.z, 8);
            for (var k : marcos) ok(!k.merece(r), id + " começa sem nada novo: " + k);
            r.nivel = 5;
            r.era = br.aquiaindacresce.poder.Ramo.ULTIMA;
            java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> antes = new java.util.HashMap<>();
            for (BlockPos b : BlockPos.betweenClosed(r.x - 60, r.y + 1, r.z - 60, r.x + 60, r.y + 12, r.z + 60)) {
                var e = n.getBlockState(b);
                if (!e.isAir() && !e.canBeReplaced() && !e.getCollisionShape(n, b).isEmpty() && (Math.hypot(b.getX() - r.x, b.getZ() - r.z) < r.raio || !br.aquiaindacresce.obras.Canteiro.natural(e) && !e.is(net.minecraft.tags.BlockTags.LOGS) && !e.is(net.minecraft.tags.BlockTags.LEAVES))) antes.put(b.immutable(), e);
            }
            long relogio = System.nanoTime();
            for (var k : br.aquiaindacresce.poder.Predio.values()) for (int t = 1; t <= 3; t++) if (!br.aquiaindacresce.obras.Crescimento.erguer(n, r, k)) falta.append(id).append(' ').append(k).append(t).append("; ");
            r.predios.forEach((k, v) -> System.out.println("[obra] " + id + " " + k + " em " + (v[1] - r.x) + ", " + (v[3] - r.z) + " altura " + (v[2] - r.y) + (Math.hypot(v[1] - r.x, v[3] - r.z) > r.raio ? " fora do muro" : "")));
            System.out.println("[obra] " + id + " em " + (System.nanoTime() - relogio) / 1000000 + " ms");
            for (var k : marcos) if (!br.aquiaindacresce.obras.Crescimento.erguer(n, r, k)) falta.append(id).append(' ').append(k).append("; ");
            antes.forEach((b, e) -> ok(n.getBlockState(b).is(e.getBlock()), id + " perdeu " + e + " em " + b));
            for (int[] p : br.aquiaindacresce.gente.Populacao.postos(r)) ok(n.getBlockState(new BlockPos(r.x + p[0], r.y + 1, r.z + p[1])).getCollisionShape(n, BlockPos.ZERO).isEmpty(), id + " posto tapado");
            ok(n.getBlockState(new BlockPos(r.x, r.y + 2, r.z - 7)).is(br.aquiaindacresce.maquinas.Blocos.TRONO.get()), id + " trono no lugar");
        }
        igual(falta.toString(), "", "sem lugar");
        h.succeed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "frente", timeoutTicks = 4000)
    public static void reisSeEnfrentamDeVerdade(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 56);
        Boneco j = jogador(n, "Curioso", p.offset(0, 0, 50));
        j.setInvulnerable(true);
        Reino a = m.reinos.get("A"), c = m.reinos.get("C");
        a.forca = c.forca = 26;
        a.carros = 2;
        var e = new br.aquiaindacresce.poder.Encontro("A", "C", p.getX(), p.getZ(), 0);
        m.encontros.add(e);
        long[] hora = new long[1];
        int ra = m.respeito(j.getStringUUID(), "A"), fama = m.fama(j.getStringUUID()).forca;
        Cenario.povoar = true;
        h.startSequence().thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Frente.lado(e, 0).size() >= 6 && br.aquiaindacresce.gente.Frente.lado(e, 1).size() >= 6, "dois exércitos")).thenExecute(() -> {
            var l = br.aquiaindacresce.gente.Frente.lado(e, 0);
            var d = br.aquiaindacresce.gente.Frente.lado(e, 1);
            ok(l.get(0).inimigo(d.get(0)) && d.get(0).inimigo(l.get(0)) && !l.get(0).inimigo(l.get(1)), "um contra o outro");
            ok(!l.get(0).inimigo(j), "quem só olha não apanha");
            ok(j.leu("escolher um lado"), "a pessoa é avisada");
            hora[0] = n.getGameTime();
        }).thenWaitUntil(() -> ok(a.forca + c.forca <= 48, "eles se matam sozinhos")).thenExecuteAfter(600, () -> {
            System.out.println("[cerco] batalha: " + (n.getGameTime() - hora[0]) / 20 + " s, " + a.forca + " x " + c.forca);
            ok(m.encontros.contains(e), "ainda lutam depois de meio minuto");
        }).thenExecute(() -> {
            for (Sobrevivente s : br.aquiaindacresce.gente.Frente.lado(e, 1)) {
                s.invulnerableTime = 0;
                s.hurt(n.damageSources().source(Arma.BALA, j), 5000);
            }
        }).thenWaitUntil(() -> {
            // A pessoa segue do lado da Alfândega até o fim.
            for (Sobrevivente s : br.aquiaindacresce.gente.Frente.lado(e, 1)) if (n.getGameTime() % 60 == 0) {
                s.invulnerableTime = 0;
                s.hurt(n.damageSources().source(Arma.BALA, j), 5000);
            }
            ok(m.encontros.isEmpty(), "acaba");
        }).thenExecute(() -> {
            ok(c.forca < 26, "os mortos fazem falta: " + c.forca);
            ok(m.respeito(j.getStringUUID(), "A") >= ra + 20 && m.fama(j.getStringUUID()).forca > fama && j.leu("de que lado"), "quem ajudou ganha respeito");
        }).thenWaitUntil(() -> ok(n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(70), s -> s.isAlive() && s.tropa).isEmpty(), "voltam para casa")).thenExecute(() -> {
            // Ninguém foi ver: decide na conta quando o sol cai.
            m.encontros.add(new br.aquiaindacresce.poder.Encontro("B", "D", p.getX() + 900, p.getZ(), 0));
            n.setDayTime(13000);
        }).thenWaitUntil(() -> ok(m.encontros.isEmpty(), "resolve sem ninguém ver")).thenExecute(() -> {
            ok(n.getEntitiesOfClass(Sobrevivente.class, new AABB(p.offset(900, 0, 0)).inflate(90), s -> s.tropa).isEmpty(), "sem soldado à toa");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    /** Muralha encomendada e já pronta. */
    private static void murar(ServerLevel n, Reino r, int nivel, int tamanho) {
        br.aquiaindacresce.obras.Obra o = new br.aquiaindacresce.obras.Obra(r.id, br.aquiaindacresce.obras.Projeto.MURALHA, nivel, tamanho, r.x, r.y, r.z);
        o.plano = true;
        r.plano = tamanho + 2;
        for (var p : br.aquiaindacresce.obras.Planta.desenhar(o)) n.setBlock(new BlockPos(p.x(), p.y(), p.z()), br.aquiaindacresce.geracao.GeradorDaIlha.estado(p.bloco()), 2);
        r.muralha = r.muralhaPronta = nivel + 1;
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "sapador", timeoutTicks = 4000)
    public static void inimigoEstouraOMuroEODonoConserta(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palco(n, 64);
        Boneco j = jogador(n, "Murado", p.offset(2, 0, 2));
        j.setInvulnerable(true);
        Reino r = m.fundar(j.getStringUUID(), p.getX(), p.getY(), p.getZ()), de = m.reinos.get("C");
        murar(n, r, 1, 26);
        // Um baú encostado no muro, do lado de dentro, é da pessoa.
        java.util.Set<BlockPos> meus = new java.util.HashSet<>();
        for (int k = -20; k <= 20; k++) for (int l : new int[] {-24, 24}) for (BlockPos b : new BlockPos[] {p.offset(k, 0, l), p.offset(l, 0, k)}) if (n.getBlockState(b).isAir()) {
            n.setBlockAndUpdate(b, Blocks.BOOKSHELF.defaultBlockState());
            meus.add(b);
        }
        de.nivel = 2;
        ok(de.carga() < r.grau(), "vila não fura sucata");
        de.nivel = 3;
        de.forca = de.armaduras = de.armas = 24;
        de.carros = 0;
        Cenario.povoar = true;
        ok(br.aquiaindacresce.gente.Defesa.comecar(n, de, r, j) >= 5, "chegaram");
        h.startSequence().thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Defesa.sapador(r) != null, "alguém leva a carga")).thenExecute(() -> {
            ok(j.leu("com uma carga"), "a pessoa é avisada");
            br.aquiaindacresce.gente.Defesa.sapador(r).hurt(n.damageSources().genericKill(), 10000);
        }).thenWaitUntil(() -> ok(j.leu("caiu antes do estouro"), "dá para impedir")).thenExecute(() -> ok(!r.brecha, "sem estouro, sem buraco"))
        .thenWaitUntil(() -> ok(r.brecha && m.brechas.containsKey(r.id), "na segunda, abre")).thenExecute(() -> {
            int q = m.brechas.get(r.id).size();
            ok(q >= 12 && j.leu("Abriram uma brecha"), "buraco de gente: " + q);
            for (BlockPos b : meus) ok(n.getBlockState(b).is(Blocks.BOOKSHELF), "o que é da pessoa fica");
            r.sucata = 500;
            ok(br.aquiaindacresce.guerra.Brechas.mandarConsertar(n, m, r).contains("debaixo de tiro"), "não no meio da briga");
            for (Sobrevivente s : n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(90), s -> s.reino.equals("C"))) s.hurt(n.damageSources().genericKill(), 10000);
        }).thenWaitUntil(() -> ok(!br.aquiaindacresce.gente.Defesa.sobAtaque(r), "venceu")).thenExecuteAfter(40, () -> {
            ok(r.brecha, "sem ordem ninguém conserta");
            // Um pedaço com a própria mão.
            List<String> l = m.brechas.get(r.id);
            int antes = l.size();
            String[] c = l.get(0).split("\\|", 4);
            BlockPos b = new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
            j.ir(p.getX() + 2.5, p.getY(), p.getZ() + 2.5);
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(br.aquiaindacresce.AquiAindaCresce.SUCATA.get(), 2));
            var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(b), net.minecraft.core.Direction.UP, b, false);
            ok(net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(j, net.minecraft.world.InteractionHand.MAIN_HAND, b, hit).isCanceled(), "a mão conserta");
            ok(m.brechas.get(r.id).size() == antes - 8 && j.getMainHandItem().getCount() == 1, "um bloco de sucata fecha oito: " + antes + " " + m.brechas.get(r.id).size());
            int s = r.sucata, custo = br.aquiaindacresce.guerra.Brechas.custo(m, r);
            igual(br.aquiaindacresce.guerra.Brechas.mandarConsertar(n, m, r), null, "o dono manda");
            ok(custo > 0 && r.sucata == s - custo, "gasta do depósito");
        }).thenWaitUntil(() -> ok(!r.brecha && m.brechas.isEmpty(), "inteira de novo")).thenExecute(() -> {
            br.aquiaindacresce.obras.Obra o = new br.aquiaindacresce.obras.Obra(r.id, br.aquiaindacresce.obras.Projeto.MURALHA, 1, 26, r.x, r.y, r.z);
            o.plano = true;
            for (var q : br.aquiaindacresce.obras.Planta.desenhar(o)) if (!q.abrir()) ok(n.getBlockState(new BlockPos(q.x(), q.y(), q.z())).is(br.aquiaindacresce.geracao.GeradorDaIlha.estado(q.bloco()).getBlock()), "falta bloco no muro");
            Cenario.povoar = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "estouro", timeoutTicks = 2400)
    public static void reiEstouraOMuroDeOutroRei(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        Reino a = m.reinos.get("A"), b = m.reinos.get("B");
        Cenario.carregar(n, b.x, b.z, (b.raio >> 4) + 3);
        for (int i = 0; i < 60 && !b.brecha; i++) {
            a.nivel = 3;
            a.forca = a.armas = a.armaduras = 40;
            a.carros = 0;
            b.forca = 20;
            var e = new br.aquiaindacresce.poder.Encontro("A", "B", 0, 0, 0);
            m.encontros.add(e);
            m.encerrar(e, true, new java.util.Random(i));
        }
        ok(b.brecha && m.estouros.containsKey("B") && m.brechas.isEmpty(), "na conta, o muro caiu");
        igual(Mundo.ler(m.salvar()).estouros, m.estouros, "salva");
        br.aquiaindacresce.guerra.Brechas.pendente(n, m, b, false);
        ok(m.estouros.isEmpty() && m.brechas.get("B").size() >= 12 && b.brecha, "e o buraco está lá para quem chega");
        m.vagas.put(br.aquiaindacresce.guerra.Brechas.vagaDaObra("B"), 0L);
        for (int i = 0; i < 40; i++) br.aquiaindacresce.guerra.Brechas.consertar(n, m, b);
        ok(!b.brecha && m.brechas.isEmpty(), "eles mesmos consertam");
        h.succeed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "canteiro", timeoutTicks = 9000)
    public static void aliadosErguemMinaEFabricaSozinhos(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palcoDeObra(n, 260, 0);
        // Chão grosso, para haver o que cavar.
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-32, -8, -32), p.offset(32, -1, 32))) n.setBlock(q, (q.getY() == p.getY() - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
        Boneco j = jogador(n, "Mestre", p.offset(3, 0, 3));
        j.setInvulnerable(true);
        Reino r = m.fundar(j.getStringUUID(), p.getX(), p.getY(), p.getZ());
        r.plano = 40;
        r.limpos = br.aquiaindacresce.obras.Terreno.colunas(r);
        r.nivel = 2;
        r.madeira = 400;
        n.setDayTime(1000);
        List<Sobrevivente> time = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Sobrevivente s = gente(n, Papel.ALIADO, "", p.getX() - 2 + i, p.getY(), p.getZ() + 5);
            s.senhor = j.getUUID();
            s.construtor = true;
            s.seguindo = false;
            time.add(s);
        }
        for (String t : List.of("Mina", "Fábrica")) {
            br.aquiaindacresce.obras.MenuDeObras.abrir(j, r);
            j.clicar("Produção");
            j.clicar(t);
            j.clicar("Escolham o lugar");
        }
        igual(m.obras.size(), 2, "duas na fila: " + j.lido);
        long hora = n.getGameTime();
        h.startSequence().thenWaitUntil(() -> ok(m.obras.isEmpty(), "obra em " + (m.obras.isEmpty() ? "" : m.obras.get(0).nome() + " " + m.obras.get(0).feito + " de " + br.aquiaindacresce.obras.Canteiro.planta(m.obras.get(0)).size()))).thenExecute(() -> {
            System.out.println("[obra] mina e fábrica em " + (n.getGameTime() - hora) / 20 + " s com 6, gastou " + (400 - r.madeira) + " de madeira");
            ok(r.tamanho(br.aquiaindacresce.poder.Predio.MINA) == 1 && r.tamanho(br.aquiaindacresce.poder.Predio.FABRICA) == 1, "os dois de pé");
            for (Sobrevivente s : time) ok(s.isAlive() && !s.isInWall() && s.getHealth() > s.getMaxHealth() * 0.5, "gente inteira: " + s.position() + " " + s.getHealth());
        }).thenSucceed();
    }

    /** Ergue na hora a primeira obra da fila, com um construtor só. */
    private static void erguerObra(ServerLevel n, Mundo m, Reino r, Boneco j, Sobrevivente s) {
        var o = m.obraDe(r.id);
        for (int i = 0; i < 5000; i++) {
            var q = br.aquiaindacresce.obras.Canteiro.proxima(n, o);
            if (q == null && br.aquiaindacresce.obras.Canteiro.pronta(o)) break;
            // Confere até 400 blocos por vez.
            if (q == null) continue;
            ok(br.aquiaindacresce.obras.Canteiro.assentar(n, m, r, o, q, s), "faltou material em " + o.nome());
        }
        ok(br.aquiaindacresce.obras.Canteiro.pronta(o), "obra parada");
        br.aquiaindacresce.obras.Canteiro.entregar(m, r, o, j);
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "industria", timeoutTicks = 4000)
    public static void reinoProduzComGenteTrabalhando(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = comecar(h);
        BlockPos p = palcoDeObra(n, 260, 260);
        Boneco j = jogador(n, "Patrao", p.offset(2, 0, 2));
        j.setInvulnerable(true);
        Reino r = m.fundar(j.getStringUUID(), p.getX(), p.getY(), p.getZ());
        r.plano = 40;
        r.limpos = br.aquiaindacresce.obras.Terreno.colunas(r);
        r.nivel = 2;
        r.madeira = r.sucata = r.metal = 2000;
        Sobrevivente pedreiro = gente(n, Papel.ANDARILHO, "", p.getX() + 30, p.getY(), p.getZ() + 30);
        var todos = br.aquiaindacresce.poder.Predio.values();
        for (var t : todos) {
            br.aquiaindacresce.obras.MenuDeObras.abrir(j, r);
            j.clicar("Produção");
            j.clicar(t.nome);
            j.clicar("Escolham o lugar");
            ok(m.obraDe(r.id) != null, t.nome + " encomendada: " + j.lido);
            var o = m.obraDe(r.id);
            System.out.println("[obra] " + o.nome() + " em " + (o.x - r.x) + ", " + (o.z - r.z));
            erguerObra(n, m, r, j, pedreiro);
            igual(r.tamanho(t), 1, t.nome);
        }
        br.aquiaindacresce.obras.MenuDeObras.abrir(j, r);
        j.clicar("Produção");
        j.clicar("Mina");
        j.clicar("Aumentar para 2");
        ok(m.obraDe(r.id) == null, "vila não aguenta mina grande");
        for (int nivel = 1; nivel < 3; nivel++) {
            r.nivel = nivel + 2;
            for (var t : todos) {
                br.aquiaindacresce.obras.MenuDeObras.abrir(j, r);
                j.clicar("Produção");
                j.clicar(t.nome);
                j.clicar("Aumentar para");
                erguerObra(n, m, r, j, pedreiro);
                igual(r.tamanho(t), nivel + 1, t.nome);
                int[] v = r.predios.get(t);
                var o = new br.aquiaindacresce.obras.Obra(r.id, br.aquiaindacresce.obras.Projeto.de(t), nivel, 0, v[1], v[2], v[3]);
                o.plano = true;
                StringBuilder quais = new StringBuilder();
                int errados = 0, blocos = 0;
                for (var q : br.aquiaindacresce.obras.Planta.desenhar(o)) if (!q.abrir()) {
                    blocos++;
                    if (!n.getBlockState(new BlockPos(q.x(), q.y(), q.z())).is(br.aquiaindacresce.geracao.GeradorDaIlha.estado(q.bloco()).getBlock()) && errados++ < 5) quais.append(q).append(n.getBlockState(new BlockPos(q.x(), q.y(), q.z())));
                }
                System.out.println("[obra] " + o.nome() + ": " + errados + " de " + blocos + " diferentes");
                igual(errados + "" + quais, "0", t.nome + " torta: " + errados);
            }
        }
        r.comida = 500;
        Cenario.povoar = true;
        java.util.Set<br.aquiaindacresce.poder.Predio> vistos = new java.util.HashSet<>();
        h.startSequence().thenWaitUntil(() -> {
            for (Sobrevivente s : n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(50), s -> s.emprego != null)) {
                int[] v = r.predios.get(s.emprego);
                if (br.aquiaindacresce.obras.Industria.postos(s.emprego, 3).stream().anyMatch(q -> s.distanceToSqr(v[1] + q.x() + 0.5, v[2] + 1 + q.y(), v[3] + q.z() + 0.5) < 6) && s.swinging) vistos.add(s.emprego);
            }
            igual(vistos.size(), 5, "todo prédio tem gente trabalhando: " + vistos);
            var bichos = n.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, new AABB(p).inflate(50));
            igual(bichos.size(), br.aquiaindacresce.obras.Industria.gado(3).size(), "gado na fazenda");
        }).thenExecute(() -> {
            int a = r.armaduras + r.armas;
            for (int d = 0; d < 20 && n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(50), s -> s.papel == Papel.ALIADO).isEmpty(); d++) {
                r.comida = 500;
                br.aquiaindacresce.gente.Poder.passarDia(n.getServer(), m);
            }
            Sobrevivente novo = n.getEntitiesOfClass(Sobrevivente.class, new AABB(p).inflate(50), s -> s.papel == Papel.ALIADO).stream().findFirst().orElse(null);
            ok(novo != null && novo.treino >= 6 && j.getUUID().equals(novo.senhor) && j.leu("se alistou"), "recruta já treinado");
            ok(r.armaduras + r.armas > a, "a oficina arma o reino");
        }).thenWaitUntil(() -> {
            int[] v = r.predios.get(br.aquiaindacresce.poder.Predio.FAZENDA);
            for (var b : n.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, new AABB(p).inflate(60)))
                ok(java.util.Arrays.stream(br.aquiaindacresce.obras.Industria.Bicho.values()).anyMatch(k -> br.aquiaindacresce.obras.Industria.noCercado(k, v, b.getX(), b.getZ())), "bicho fugiu: " + b);
        }).thenExecute(() -> {
            Cenario.povoar = false;
        }).thenSucceed();
    }

    // ------------------------------------------------------------ estradas e Colosso

    /** Carrega a estrada em volta de um ponto da viagem e devolve onde ele fica. */
    private static BlockPos naEstrada(ServerLevel n, Mundo m, br.aquiaindacresce.poder.Caravana c, double feito) {
        double[] p = c.em(m, feito);
        Cenario.carregar(n, (int) p[0], (int) p[1], 5);
        int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
        return new BlockPos(x, n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static br.aquiaindacresce.poder.Caravana saiu(Mundo m, String reino, int guardas) {
        Reino r = m.reinos.get(reino);
        r.comida = 200;
        r.fichas = 300;
        String vila = m.feiras().stream().filter(v -> m.caminho(r, v) > 700).min(java.util.Comparator.comparingDouble(v -> m.caminho(r, v))).orElseThrow();
        var c = m.enviar(r, vila, br.aquiaindacresce.poder.Caravana.Carga.COMIDA, 60, br.aquiaindacresce.poder.Caravana.Carga.METAL, guardas, new java.util.Random(4));
        ok(c != null, "a caravana devia sair");
        c.emboscada = -1;
        return c;
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "caravana1", timeoutTicks = 2400)
    public static void escoltar_uma_caravana_ate_a_feira(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = Cenario.comecar(h);
        Cenario.tropas = true;
        var c = saiu(m, "A", 3);
        c.feito = 300;
        Boneco j = jogador(n, "Escolta", naEstrada(n, m, c, 303));
        j.setInvulnerable(true);
        double[] antes = new double[1];
        int[] fichas = new int[1];
        h.startSequence().thenWaitUntil(() -> {
            var k = br.aquiaindacresce.gente.Caravanas.carroca(c);
            ok(k != null && br.aquiaindacresce.gente.Caravanas.mercador(c) != null && br.aquiaindacresce.gente.Caravanas.mercador(c).getVehicle() == k, "carroça com condutor");
            igual(br.aquiaindacresce.gente.Caravanas.guardas(c).size(), 3, "guardas");
        }).thenExecute(() -> {
            antes[0] = c.feito;
            br.aquiaindacresce.gente.Dialogos.abrir(j, br.aquiaindacresce.gente.Caravanas.mercador(c));
            j.clicar("Oferecer escolta");
        }).thenIdle(440).thenExecute(() -> {
            var k = br.aquiaindacresce.gente.Caravanas.carroca(c);
            System.out.println("[estrada] andou " + (c.feito - antes[0]) + " em 10 s, y " + k.getY() + " chão " + n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, k.getBlockX(), k.getBlockZ()));
            ok(c.feito - antes[0] > 15, "a carroça devia andar, andou " + (c.feito - antes[0]));
            for (Sobrevivente s : br.aquiaindacresce.gente.Caravanas.guardas(c)) ok(s.distanceTo(k) < 18, "guarda ficou para trás: " + s.distanceTo(k));
            c.emboscada = c.feito + 2;
            c.bando = 3;
        }).thenWaitUntil(() -> ok(!br.aquiaindacresce.gente.Caravanas.inimigos(c).isEmpty(), "emboscada")).thenIdle(40).thenExecute(() -> {
            antes[0] = c.feito;
            ok(!br.aquiaindacresce.gente.Caravanas.inimigos(c).isEmpty(), "ainda há luta");
        }).thenIdle(30).thenExecute(() -> {
            ok(c.feito - antes[0] < 0.5, "parada durante a emboscada");
            br.aquiaindacresce.gente.Caravanas.inimigos(c).forEach(s -> s.hurt(n.damageSources().playerAttack(j), 500));
        }).thenWaitUntil(() -> ok(c.feito > antes[0] + 4, "volta a andar")).thenExecute(() -> {
            fichas[0] = br.aquiaindacresce.armas.Bolso.contar(j, Armas.FICHA.get());
            // O fim da estrada precisa estar carregado antes, ou a carroça some no salto e a escolta se perde.
            naEstrada(n, m, c, c.rota(m).tamanho() - 8);
        }).thenIdle(40).thenExecute(() -> {
            double fim = c.rota(m).tamanho() - 8;
            BlockPos p = naEstrada(n, m, c, fim);
            c.feito = fim;
            j.teleportTo(n, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        }).thenWaitUntil(() -> {
            ok(c.trocou, "trocou na feira");
            igual(c.carga, br.aquiaindacresce.poder.Caravana.Carga.METAL, "volta com metal");
            ok(j.leu("pagou a escolta") && br.aquiaindacresce.armas.Bolso.contar(j, Armas.FICHA.get()) >= fichas[0] + 12, "escolta paga");
        }).thenExecute(() -> c.feito = c.rota(m).tamanho() * 2 - 300).thenExecute(() -> {
            // Longe de todos, ela segue na conta, sem corpo.
            BlockPos p = naEstrada(n, m, c, 320);
            j.teleportTo(n, 0.5, 200, 0.5, 0, 0);
        }).thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Caravanas.carroca(c) == null, "a carroça some quando não há ninguém")).thenExecute(() -> antes[0] = c.feito)
        .thenIdle(60).thenExecute(() -> {
            ok(c.feito > antes[0] + 4, "continua viagem sem ninguém olhando");
            ok(n.getEntitiesOfClass(br.aquiaindacresce.gente.Carroca.class, new AABB(-4000, -64, -4000, 4000, 400, 4000)).isEmpty(), "nenhuma carroça esquecida");
            Cenario.tropas = false;
        }).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "caravana2", timeoutTicks = 900)
    public static void assaltar_uma_caravana(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = Cenario.comecar(h);
        Cenario.tropas = true;
        var c = saiu(m, "B", 0);
        c.feito = 300;
        Boneco j = jogador(n, "Assaltante", naEstrada(n, m, c, 303));
        j.setInvulnerable(true);
        int respeito = m.respeito(j.getStringUUID(), "B");
        h.startSequence().thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Caravanas.carroca(c) != null && br.aquiaindacresce.gente.Caravanas.mercador(c) != null, "carroça")).thenExecute(() -> {
            var k = br.aquiaindacresce.gente.Caravanas.carroca(c);
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            k.interact(j, net.minecraft.world.InteractionHand.MAIN_HAND);
            j.clicar("Isto é um assalto");
            ok(m.caravanas.contains(c), "de mão vazia ninguém entrega");
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Armas.MARRETA.get()));
            k.interact(j, net.minecraft.world.InteractionHand.MAIN_HAND);
            j.clicar("Isto é um assalto");
            ok(!m.caravanas.contains(c), "carga tomada");
            igual(br.aquiaindacresce.armas.Bolso.contar(j, Itens.RACAO.get()), 7, "60 de comida valem 7 rações");
            ok(m.respeito(j.getStringUUID(), "B") < respeito, "o reino não esquece");
        }).thenWaitUntil(() -> ok(n.getEntitiesOfClass(br.aquiaindacresce.gente.Carroca.class, j.getBoundingBox().inflate(60)).isEmpty(), "a carroça vai embora")).thenExecute(() -> Cenario.tropas = false).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "caravana3", timeoutTicks = 200)
    public static void mandar_caravana_do_trono(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = Cenario.comecar(h);
        BlockPos p = palco(n, 20);
        Boneco j = jogador(n, "Mercador", p);
        Reino r = m.fundar(j.getStringUUID(), 1500, 90, 600);
        r.comida = 200;
        r.fichas = 50;
        br.aquiaindacresce.gente.Dialogos.trono(j, r);
        j.clicar("Caravanas");
        j.clicar("Para ");
        j.clicar("Levar 60 de comida");
        j.clicar("de metal");
        j.clicar("2 guardas");
        igual(m.caravanasDe(r.id).size(), 1, "na estrada");
        igual(r.comida, 140, "saiu do depósito");
        igual(r.fichas, 50 - 2 * br.aquiaindacresce.poder.Caravana.PRECO_DO_GUARDA, "guardas pagos");
        h.succeed();
    }

    private static br.aquiaindacresce.poder.Colosso soltar(Mundo m, String reino, double x, double z) {
        m.colosso = new br.aquiaindacresce.poder.Colosso(0, x, z);
        m.colosso.rumar(reino, x, z);
        return m.colosso;
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "colosso1", timeoutTicks = 2400)
    public static void derrubar_o_colosso(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = Cenario.comecar(h);
        BlockPos p = palcoDeObra(n, -260, 260);
        Boneco j = jogador(n, "Matador", p.offset(0, 0, 30));
        j.setInvulnerable(true);
        var c = soltar(m, "A", p.getX(), p.getZ());
        c.descanso = 10000;
        int fama = m.fama(j.getStringUUID()).forca;
        float[] v = new float[1];
        h.startSequence().thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Rastro.corpo() != null, "o Colosso tem corpo")).thenExecute(() -> {
            var g = br.aquiaindacresce.gente.Rastro.corpo();
            g.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            v[0] = g.getHealth();
            g.hurt(n.damageSources().source(Arma.BALA, j), 10);
            float bala = v[0] - g.getHealth();
            v[0] = g.getHealth();
            g.hurt(n.damageSources().explosion(null, j), 10);
            float bomba = v[0] - g.getHealth();
            System.out.println("[colosso] bala " + bala + " bomba " + bomba);
            ok(bala > 0 && bomba > bala * 3, "explosivo machuca muito mais que bala");
        }).thenWaitUntil(() -> {
            var g = br.aquiaindacresce.gente.Rastro.corpo();
            ok(Math.hypot(g.getX() - j.getX(), g.getZ() - j.getZ()) < 12, "vem para cima: " + g.position());
            ok(Math.abs(g.getY() - p.getY()) < 1, "no chão: " + g.getY());
        }).thenWaitUntil(() -> igual(br.aquiaindacresce.gente.Rastro.corpo().acao(), br.aquiaindacresce.gente.Gigante.PISAO, "pisão")).thenExecute(() -> {
            var g = br.aquiaindacresce.gente.Rastro.corpo();
            n.setBlock(g.blockPosition(), br.aquiaindacresce.maquinas.Blocos.ARMADILHA.get().defaultBlockState(), 3);
        }).thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Rastro.corpo().preso(), "preso na armadilha")).thenExecute(() -> {
            var g = br.aquiaindacresce.gente.Rastro.corpo();
            ok(n.getEntitiesOfClass(br.aquiaindacresce.gente.Gigante.class, g.getBoundingBox()).size() == 1, "um só");
            v[0] = g.getHealth();
            for (int k = 0; k < 400; k++) g.hurt(n.damageSources().explosion(null, null), 100);
            ok(g.isAlive() && g.getHealth() < v[0], "sem um jogador por trás, ninguém o derruba: " + g.getHealth());
            g.setHealth(g.getMaxHealth());
            v[0] = g.getHealth();
            n.explode(j, g.getX() + 3, g.getY() + 2, g.getZ(), 3, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
            System.out.println("[colosso] foguete de verdade, preso: " + (v[0] - g.getHealth()));
            ok(v[0] - g.getHealth() > 30, "explosão de verdade tira " + (v[0] - g.getHealth()));
            // Quem chega no fim e dá um golpe só também entra na partilha, e este foi o maior.
            Boneco f = jogador(n, "Final", p.offset(30, 0, 30));
            g.hurt(n.damageSources().explosion(null, f), 5000);
            ok(m.colosso == null && m.colossosMortos == 1, "caiu");
            igual(br.aquiaindacresce.armas.Bolso.contar(f, Armas.CORACAO.get()), 1, "coração de quem mais feriu");
            ok(m.fama(j.getStringUUID()).forca >= fama + 10 && m.fama(f.getStringUUID()).forca >= 15, "fama dos dois");
        }).thenWaitUntil(() -> ok(n.getEntitiesOfClass(br.aquiaindacresce.gente.Gigante.class, new AABB(p).inflate(60)).isEmpty(), "o corpo some")).thenSucceed();
    }

    @GameTest(templateNamespace = "aac_teste", template = V, batch = "colosso2", timeoutTicks = 7000)
    public static void colosso_arromba_um_reino(GameTestHelper h) {
        ServerLevel n = h.getLevel();
        Mundo m = Cenario.comecar(h);
        Reino r = m.reinos.get("A");
        Cenario.carregar(n, r.x, r.z, 8);
        Boneco j = jogador(n, "Vizinho", new BlockPos(r.x, 200, r.z));
        j.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        j.getAbilities().flying = true;
        var c = soltar(m, "A", 0, -340);
        c.feito = c.rota(m).tamanho() - 80;
        double[] q = c.rota(m).em(c.feito);
        c.x = q[0];
        c.z = q[1];
        r.comida = 100;
        // Gente em cima e dentro da muralha não pode fazê-lo atravessar a parede.
        for (int k = 0; k < 4; k++) {
            double a = Math.atan2(c.z - r.z, c.x - r.x) + (k - 1.5) * 0.06;
            Sobrevivente s = gente(n, Papel.SOLDADO, "A", r.x + Math.cos(a) * (r.raio - 14), r.y + 1, r.z + Math.sin(a) * (r.raio - 14));
            s.setNoAi(true);
            s.setInvulnerable(true);
        }
        BlockPos trono = new BlockPos(r.x, r.y, r.z);
        h.startSequence().thenWaitUntil(() -> ok(br.aquiaindacresce.gente.Rastro.corpo() != null, "corpo")).thenWaitUntil(() -> {
            var g = br.aquiaindacresce.gente.Rastro.corpo();
            if (m.brechas.isEmpty() && br.aquiaindacresce.mundo.Reinos.alemDoMuro(br.aquiaindacresce.mundo.Reinos.sitio(r.x, r.z), g.getX(), g.getZ()) < 2) throw new IllegalStateException("atravessou a muralha em " + g.position());
            ok(!m.brechas.isEmpty(), "muralha caiu");
        })
        .thenExecute(() -> System.out.println("[colosso] brecha aberta por ele em " + br.aquiaindacresce.gente.Rastro.corpo().position())).thenIdle(300).thenExecute(() -> {
            var g = br.aquiaindacresce.gente.Rastro.corpo();
            System.out.println("[colosso] depois de entrar " + g.position() + " trono " + trono);
            ok(Math.hypot(g.getX() - r.x, g.getZ() - r.z) < r.raio, "entrou pela brecha");
        }).thenWaitUntil(() -> ok(!c.alvo.equals("A"), "vai embora")).thenExecute(() -> igual(r.comida, 80, "comeu parte da comida")).thenSucceed();
    }
}
