package br.aquiaindacresce.guerra;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.poder.Encomenda;
import br.aquiaindacresce.poder.Estado;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;

/** Papel velho com um desenho técnico. Estudado, libera a oficina do reino; na bancada, entra na receita e não se gasta. */
public final class Projeto extends Item {
    public static final DeferredItem<Projeto> ARMADURAS = projeto("projeto_de_armaduras", Encomenda.ARMADURAS), ARMAS = projeto("projeto_de_armas", Encomenda.ARMAS),
            CARRO = projeto("projeto_de_carro", Encomenda.CARRO), CANHAO = projeto("projeto_de_canhao", Encomenda.DEFESA);

    public final Encomenda qual;

    private Projeto(Properties p, Encomenda qual) {
        super(p);
        this.qual = qual;
    }

    static void carregar() {}

    private static DeferredItem<Projeto> projeto(String nome, Encomenda e) {
        return AquiAindaCresce.ITENS.register(nome, () -> new Projeto(new Item.Properties().stacksTo(1), e));
    }

    public static Projeto de(Encomenda e) {
        return (switch (e) { case ARMADURAS -> ARMADURAS; case ARMAS -> ARMAS; case CARRO -> CARRO; case DEFESA -> CANHAO; }).get();
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack s) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack s) {
        return s.copyWithCount(1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level n, Player p, InteractionHand mao) {
        if (p instanceof ServerPlayer j) {
            boolean novo = Estado.de(j.server).feitos(j.getStringUUID()).projetos.add(qual);
            j.displayClientMessage(Component.literal(novo ? "Você entendeu o desenho. A oficina do seu reino já pode: " + qual.nome.toLowerCase() : "Este você já sabe de cor. Ele ainda serve na bancada").withStyle(novo ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
            n.playSound(null, j.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.8F);
        }
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(mao), n.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Clique para estudar").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Na bancada não se gasta").withStyle(ChatFormatting.DARK_GRAY));
    }
}
