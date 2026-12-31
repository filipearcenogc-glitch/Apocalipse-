package br.aquiaindacresce.teste;

import br.aquiaindacresce.gente.MenuDeBotoes;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Jogador simulado: usa os mesmos menus, itens e blocos que um jogador de verdade, e guarda tudo que lê no chat. */
final class Boneco extends ServerPlayer {
    static final List<Boneco> TODOS = new ArrayList<>();
    final List<String> lido = new ArrayList<>();

    private Boneco(ServerLevel n, CommonListenerCookie c) {
        super(n.getServer(), n, c.gameProfile(), c.clientInformation());
    }

    static Boneco entrar(ServerLevel n, String nome, double x, double y, double z) {
        CommonListenerCookie c = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), nome), false);
        Boneco b = new Boneco(n, c);
        Connection rede = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(rede);
        NetworkRegistry.configureMockConnection(rede);
        n.getServer().getPlayerList().placeNewPlayer(rede, b, c);
        b.setGameMode(GameType.SURVIVAL);
        b.getInventory().clearContent();
        b.ir(x, y, z);
        TODOS.add(b);
        return b;
    }

    void ir(double x, double y, double z) {
        Cenario.carregar(serverLevel(), (int) x, (int) z, 2);
        teleportTo(serverLevel(), x, y, z, 0, 0);
        setOnGround(true);
    }

    void sair() {
        TODOS.remove(this);
        getServer().getPlayerList().remove(this);
    }

    @Override
    public void sendSystemMessage(Component c, boolean barra) {
        lido.add(c.getString());
        super.sendSystemMessage(c, barra);
    }

    boolean leu(String parte) {
        return lido.stream().anyMatch(s -> s.contains(parte));
    }

    void segurar(ItemLike i, int q) {
        setItemInHand(InteractionHand.MAIN_HAND, q == 0 ? ItemStack.EMPTY : new ItemStack(i, q));
    }

    int tem(ItemLike i) {
        Item item = i.asItem();
        return getInventory().countItem(item);
    }

    void dar(ItemLike i, int q) {
        while (q > 0) {
            ItemStack s = new ItemStack(i);
            s.setCount(Math.min(q, s.getMaxStackSize()));
            q -= s.getCount();
            getInventory().add(s);
        }
    }

    void falarCom(Entity e) {
        interactOn(e, InteractionHand.MAIN_HAND);
    }

    void falarE(Entity e, String nome) {
        closeContainer();
        falarCom(e);
        clicar(nome);
    }

    void usarItem() {
        gameMode.useItem(this, level(), getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    /** Puxa o gatilho da arma que está na mão. */
    void atirar() {
        new br.aquiaindacresce.rede.Gatilho(false).puxar(this);
    }

    void usarBloco(BlockPos p) {
        usarBloco(p, Direction.UP);
    }

    void usarBloco(BlockPos p, Direction lado) {
        gameMode.useItemOn(this, level(), getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p).relative(lado, 0.5), lado, p, false));
    }

    void olhar(Entity e) {
        lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getBoundingBox().getCenter());
    }

    boolean temBotao(String nome) {
        return casa(nome) >= 0;
    }

    private int casa(String nome) {
        List<String> l = MenuDeBotoes.opcoes(this);
        for (int i = 0; i < l.size(); i++) if (l.get(i).contains(nome)) return i;
        return -1;
    }

    boolean semMenu() {
        return MenuDeBotoes.opcoes(this).isEmpty();
    }

    /** Clica no botão da conversa aberta cujo nome contém o texto. */
    void clicar(String nome) {
        int i = casa(nome);
        if (i < 0) throw new GameTestAssertException("não há botão \"" + nome + "\" no menu: " + MenuDeBotoes.opcoes(this));
        MenuDeBotoes.clicar(this, i);
    }

    @Override
    public void closeContainer() {
        MenuDeBotoes.esquecer(this);
        super.closeContainer();
    }
}
