package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.jogo.Fogueiras;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Os baús com etiqueta que o servo leal arruma, e quem pode abrir baú dentro de um reino. */
@EventBusSubscriber(modid = AquiAindaCresce.ID)
public final class Caixas {
    private Caixas() {}

    private static final String DONO = "AacDono", TIPO = "AacCaixa";
    private static final int ALCANCE = 7;

    enum Tipo {
        ARMAS("Armas e ferramentas"), MUNICAO("Munição"), ROUPAS("Armaduras e roupas"), COMIDA("Comida e remédio"), MATERIAL("Material"), DIVERSOS("Fichas e diversos");

        final String nome;

        Tipo(String nome) {
            this.nome = nome;
        }
    }

    record Resultado(int guardados, int sobrou, int caixas) {}

    static Tipo tipo(ItemStack s) {
        Item i = s.getItem();
        if (i instanceof Arma || i instanceof SwordItem || i instanceof TieredItem || i == Items.BOW || i == Items.CROSSBOW || i == Items.SHIELD || i == Items.TRIDENT || i == Items.SHEARS || i == Armas.GANCHO.get() || i == Armas.SABOTAGEM.get()) return Tipo.ARMAS;
        if (i == Armas.LEVE.get() || i == Armas.PESADA.get() || i == Armas.CARTUCHO.get() || i == Armas.GASOLINA.get() || i == Armas.DARDO.get() || i == Armas.FOGUETE.get() || i == Armas.GRANADA.get()
                || i == Armas.MOLOTOV.get() || i instanceof br.aquiaindacresce.armas.Bomba || i == Items.ARROW || i == Items.SPECTRAL_ARROW || i == Items.TIPPED_ARROW || i == Items.GUNPOWDER) return Tipo.MUNICAO;
        if (i instanceof ArmorItem || i == Items.ELYTRA) return Tipo.ROUPAS;
        if (s.has(DataComponents.FOOD) || i == Itens.AGUA_LIMPA.get() || i == Itens.BANDAGEM.get() || i == Itens.IODO.get() || i == Itens.FILTRO.get() || i == Itens.RACAO.get() || i == Items.POTION || i == Items.WHEAT) return Tipo.COMIDA;
        if (i instanceof BlockItem || i == AquiAindaCresce.RETALHO.get() || i == Itens.TRAPO.get() || i == Armas.PECA.get() || i == Items.IRON_INGOT || i == Items.GOLD_INGOT || i == Items.COPPER_INGOT || i == Items.DIAMOND || i == Items.REDSTONE
                || i == Items.COAL || i == Items.CHARCOAL || i == Items.RAW_IRON || i == Items.RAW_COPPER || i == Items.RAW_GOLD || i == Items.STICK || i == Items.STRING || i == Items.LEATHER || i == Items.IRON_NUGGET || i == Items.FLINT) return Tipo.MATERIAL;
        return Tipo.DIVERSOS;
    }

    // ---------------------------------------------------------------- os baús

    private static List<ChestBlockEntity> meus(ServerPlayer j, BlockPos casa) {
        List<ChestBlockEntity> l = new ArrayList<>();
        ServerLevel n = j.serverLevel();
        for (BlockPos p : BlockPos.betweenClosed(casa.offset(-ALCANCE, -3, -ALCANCE), casa.offset(ALCANCE, 3, ALCANCE)))
            if (n.getBlockState(p).is(Blocks.CHEST) && n.getBlockEntity(p) instanceof ChestBlockEntity c && dono(c, j)) l.add(c);
        return l;
    }

    private static boolean dono(BlockEntity c, ServerPlayer j) {
        return c.getPersistentData().hasUUID(DONO) && c.getPersistentData().getUUID(DONO).equals(j.getUUID());
    }

    private static boolean de(ChestBlockEntity c, Tipo t) {
        return t.name().equals(c.getPersistentData().getString(TIPO));
    }

    /** Garante um baú de cada tipo em volta do ponto. Devolve quantos a pessoa tem ali. */
    static int montar(ServerPlayer j, BlockPos casa) {
        List<ChestBlockEntity> l = meus(j, casa);
        // Baú antigo, de antes das tabuletas, ganha a dele.
        for (ChestBlockEntity c : l) for (Tipo t : Tipo.values()) if (de(c, t)) placa(j.serverLevel(), c.getBlockPos(), c.getBlockState().getValue(ChestBlock.FACING), t);
        for (Tipo t : Tipo.values()) if (l.stream().noneMatch(c -> de(c, t))) {
            ChestBlockEntity c = novo(j, casa, t);
            if (c != null) l.add(c);
        }
        return l.size();
    }

    private static ChestBlockEntity novo(ServerPlayer j, BlockPos casa, Tipo t) {
        ServerLevel n = j.serverLevel();
        BlockPos p = vaga(n, casa);
        if (p == null) return null;
        Direction olha = Direction.NORTH;
        for (Direction d : Direction.Plane.HORIZONTAL) if (parede(n, p.relative(d.getOpposite())) && livre(n, p.relative(d))) olha = d;
        n.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, olha), 3);
        if (!(n.getBlockEntity(p) instanceof ChestBlockEntity c)) return null;
        c.applyComponents(DataComponentMap.builder().set(DataComponents.CUSTOM_NAME, Component.literal(t.nome + " de " + j.getGameProfile().getName())).build(), DataComponentPatch.EMPTY);
        c.getPersistentData().putUUID(DONO, j.getUUID());
        c.getPersistentData().putString(TIPO, t.name());
        c.setChanged();
        placa(n, p, olha, t);
        return c;
    }

    /** Uma tabuleta na frente do baú diz o que há dentro, sem precisar abrir. */
    private static void placa(ServerLevel n, BlockPos bau, Direction olha, Tipo t) {
        BlockPos p = bau.above();
        if (!n.getBlockState(p).isAir()) return;
        // Na parede de trás, se houver; senão, de pé em cima do baú. Placa não impede de abrir.
        boolean parede = n.getBlockState(p.relative(olha.getOpposite())).isFaceSturdy(n, p.relative(olha.getOpposite()), olha);
        n.setBlock(p, parede ? Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, olha)
                : Blocks.SPRUCE_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(olha)), 3);
        if (!(n.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SignBlockEntity s)) return;
        String[] l = t.nome.split(" e ");
        net.minecraft.world.level.block.entity.SignText x = new net.minecraft.world.level.block.entity.SignText().setColor(net.minecraft.world.item.DyeColor.WHITE).setHasGlowingText(true);
        x = x.setMessage(1, Component.literal(l[0]));
        if (l.length > 1) x = x.setMessage(2, Component.literal("e " + l[1]));
        s.setText(x, true);
        s.setWaxed(true);
        s.setChanged();
        n.sendBlockUpdated(p, n.getBlockState(p), n.getBlockState(p), 3);
    }

    private static boolean livre(ServerLevel n, BlockPos p) {
        BlockState s = n.getBlockState(p);
        return s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    private static boolean anda(ServerLevel n, BlockPos p) {
        return n.getBlockState(p).getCollisionShape(n, p).isEmpty() && n.getFluidState(p).isEmpty() && n.getBlockState(p.above()).getCollisionShape(n, p.above()).isEmpty();
    }

    private static boolean parede(ServerLevel n, BlockPos p) {
        return n.getBlockState(p).isFaceSturdy(n, p, Direction.UP) && !(n.getBlockState(p).getBlock() instanceof ChestBlock);
    }

    /** Um canto livre a que se chega andando: encostado na parede, longe da porta e sem fechar a passagem. */
    private static BlockPos vaga(ServerLevel n, BlockPos casa) {
        ArrayDeque<BlockPos> fila = new ArrayDeque<>(List.of(casa));
        Set<BlockPos> vistos = new HashSet<>(fila);
        List<BlockPos> boas = new ArrayList<>();
        while (!fila.isEmpty()) {
            BlockPos p = fila.poll();
            if (!p.equals(casa) && livre(n, p) && n.getBlockState(p.above()).isAir() && n.getBlockState(p.below()).isFaceSturdy(n, p.below(), Direction.UP) && !perto(n, p) && passa(n, p)) boas.add(p);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 0; dy >= -1; dy--) {
                BlockPos q = p.relative(d).above(dy);
                if (Math.max(Math.abs(q.getX() - casa.getX()), Math.abs(q.getZ() - casa.getZ())) > 5 || Math.abs(q.getY() - casa.getY()) > 1 || !anda(n, q) || anda(n, q.below()) && dy == 0) continue;
                if (vistos.add(q)) fila.add(q);
                break;
            }
        }
        return boas.stream().min(Comparator.comparingInt((BlockPos p) -> {
            int muros = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (parede(n, p.relative(d))) muros++;
            return muros > 0 ? 0 : 1;
        }).thenComparingDouble(p -> p.distSqr(casa))).orElse(null);
    }

    private static boolean perto(ServerLevel n, BlockPos p) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (n.getBlockState(p.relative(d)).getBlock() instanceof DoorBlock) return true;
        return false;
    }

    /** Corredor de um bloco não recebe baú: entre duas paredes ele viraria uma rolha. */
    private static boolean passa(ServerLevel n, BlockPos p) {
        return !(!anda(n, p.north()) && !anda(n, p.south()) && anda(n, p.east()) && anda(n, p.west())) && !(!anda(n, p.east()) && !anda(n, p.west()) && anda(n, p.north()) && anda(n, p.south()));
    }

    // ---------------------------------------------------------------- guardar e trazer

    static Resultado guardar(ServerPlayer j, BlockPos casa) {
        int guardou = 0, sobrou = 0;
        montar(j, casa);
        List<ChestBlockEntity> l = meus(j, casa);
        for (int i = 9; i < 36 && !l.isEmpty(); i++) {
            ItemStack s = j.getInventory().getItem(i);
            if (s.isEmpty()) continue;
            Tipo t = tipo(s);
            int antes = s.getCount();
            for (ChestBlockEntity c : l) if (de(c, t)) por(c, s);
            if (!s.isEmpty()) {
                // Baú cheio ganha um irmão ao lado; sem espaço, vai para onde couber.
                ChestBlockEntity c = novo(j, casa, t);
                if (c != null) {
                    l.add(c);
                    por(c, s);
                }
                for (ChestBlockEntity o : l) if (!de(o, t)) por(o, s);
            }
            guardou += antes - s.getCount();
            sobrou += s.getCount();
        }
        l.forEach(Caixas::arrumar);
        j.inventoryMenu.broadcastChanges();
        return new Resultado(guardou, sobrou, l.size());
    }

    private static void por(Container c, ItemStack s) {
        for (int i = 0; i < c.getContainerSize() && !s.isEmpty(); i++) {
            ItemStack x = c.getItem(i);
            if (!x.isEmpty() && ItemStack.isSameItemSameComponents(x, s)) {
                int q = Math.min(s.getCount(), x.getMaxStackSize() - x.getCount());
                x.grow(q);
                s.shrink(q);
            }
        }
        for (int i = 0; i < c.getContainerSize() && !s.isEmpty(); i++) if (c.getItem(i).isEmpty()) c.setItem(i, s.split(s.getMaxStackSize()));
        c.setChanged();
    }

    /** Junta as pilhas e põe as coisas iguais lado a lado. */
    private static void arrumar(Container c) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) l.add(c.removeItemNoUpdate(i));
        l.sort(Comparator.comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).thenComparing(s -> -s.getCount()));
        for (ItemStack s : l) por(c, s);
    }

    static Map<Tipo, Integer> resumo(ServerPlayer j, BlockPos casa) {
        Map<Tipo, Integer> m = new EnumMap<>(Tipo.class);
        for (Tipo t : Tipo.values()) m.put(t, 0);
        for (ChestBlockEntity c : meus(j, casa)) for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) m.merge(tipo(c.getItem(i)), c.getItem(i).getCount(), Integer::sum);
        return m;
    }

    static int buscar(ServerPlayer j, BlockPos casa, Tipo t) {
        int n = 0;
        for (ChestBlockEntity c : meus(j, casa)) for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty() || tipo(s) != t) continue;
            int antes = s.getCount();
            j.getInventory().add(s);
            n += antes - s.getCount();
            if (s.isEmpty()) c.setItem(i, ItemStack.EMPTY);
            c.setChanged();
        }
        return n;
    }

    // ---------------------------------------------------------------- quem abre

    /** Nulo quando pode. */
    static String recusa(ServerPlayer j, BlockPos p) {
        if (j.isCreative() || j.isSpectator() || !(j.level().getBlockEntity(p) instanceof Container c) || !Fogueiras.naIlha(j.level())) return null;
        Mundo m = Estado.de(j.server);
        String id = j.getStringUUID();
        Reino r = m.em(p.getX(), p.getZ());
        BlockEntity b = (BlockEntity) c;
        if (b.getPersistentData().hasUUID(DONO)) {
            String dono = b.getPersistentData().getUUID(DONO).toString();
            // Inimigo do dono ou do reino pode saquear: guerra é guerra.
            if (dono.equals(id) || m.relacao(Mundo.chave(dono), Mundo.chave(id)) == -1 || r != null && m.hostil(r.id, id)) return null;
            return "Este baú é de " + m.fama(dono).nome;
        }
        return r == null || m.abreBau(id, r) ? null : "Os baús daqui são de " + r.rei + ". Ele precisa liberar você";
    }

    private static boolean barrou(Player quem, BlockPos p) {
        String nao = quem instanceof ServerPlayer j ? recusa(j, p) : null;
        if (nao != null) quem.displayClientMessage(Component.literal(nao).withStyle(ChatFormatting.RED), true);
        return nao != null;
    }

    @SubscribeEvent
    public static void clicou(PlayerInteractEvent.RightClickBlock e) {
        if (barrou(e.getEntity(), e.getPos())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void quebrou(BlockEvent.BreakEvent e) {
        if (barrou(e.getPlayer(), e.getPos())) e.setCanceled(true);
    }
}
