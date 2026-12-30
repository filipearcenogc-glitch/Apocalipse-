package br.aquiaindacresce.gente;

import static br.aquiaindacresce.AquiAindaCresce.ITENS;

import br.aquiaindacresce.mundo.Ilha;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;

/** Algemas, animais em caixote e o mapa do último lugar vivo. */
public final class Diversos {
    private Diversos() {}

    public static final DeferredItem<Item> ALGEMA = ITENS.registerSimpleItem("algema");
    public static final DeferredItem<Item> PEDACO_DE_MAPA = ITENS.registerSimpleItem("pedaco_de_mapa");
    public static final DeferredItem<Item> SEMENTE = ITENS.registerSimpleItem("semente_viva", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> MAPA = ITENS.register("mapa_completo", () -> new Mapa(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> VACA = caixote("caixote_de_vaca", () -> EntityType.COW);
    public static final DeferredItem<Item> PORCO = caixote("caixote_de_porco", () -> EntityType.PIG);
    public static final DeferredItem<Item> OVELHA = caixote("caixote_de_ovelha", () -> EntityType.SHEEP);
    public static final DeferredItem<Item> GALINHA = caixote("caixote_de_galinha", () -> EntityType.CHICKEN);

    public static void carregar() {}

    private static DeferredItem<Item> caixote(String nome, Supplier<EntityType<? extends Mob>> bicho) {
        return ITENS.register(nome, () -> new Caixote(new Item.Properties().stacksTo(4), bicho));
    }

    private static final class Caixote extends Item {
        private final Supplier<EntityType<? extends Mob>> bicho;

        Caixote(Properties p, Supplier<EntityType<? extends Mob>> bicho) {
            super(p);
            this.bicho = bicho;
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel n)) return InteractionResult.SUCCESS;
            BlockPos p = c.getClickedPos().relative(c.getClickedFace());
            Mob m = bicho.get().create(n);
            if (m == null) return InteractionResult.FAIL;
            m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            m.finalizeSpawn(n, n.getCurrentDifficultyAt(p), MobSpawnType.SPAWN_EGG, null);
            m.setPersistenceRequired();
            n.addFreshEntity(m);
            c.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
    }

    private static final class Mapa extends Item {
        Mapa(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level n, Player j, InteractionHand mao) {
            if (!n.isClientSide) {
                double dx = Ilha.JARDIM_X - j.getX(), dz = Ilha.JARDIM_Z - j.getZ();
                String[] rumos = {"sul", "sudoeste", "oeste", "noroeste", "norte", "nordeste", "leste", "sudeste"};
                int i = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8);
                j.displayClientMessage(Component.literal("\"Aqui ainda cresce\": " + (int) Math.hypot(dx, dz) + " blocos para " + rumos[i]).withStyle(ChatFormatting.GREEN), true);
            }
            return InteractionResultHolder.success(j.getItemInHand(mao));
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
            l.add(Component.literal("Um círculo vermelho e uma frase escrita à mão").withStyle(ChatFormatting.GRAY));
        }
    }
}
