package br.aquiaindacresce.teste;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Obedece às linhas de run/fotos/roteiro.txt, uma por vez, no cliente de verdade. O arquivo pode crescer com o jogo aberto. */
@EventBusSubscriber(modid = "aac_teste", value = Dist.CLIENT)
final class Fotografo {
    private Fotografo() {}

    private static final String ROTEIRO = System.getProperty("aac.roteiro");
    private static int linha, espera = 40;
    private static boolean criando;

    @SubscribeEvent
    static void tique(ClientTickEvent.Post e) throws Exception {
        if (ROTEIRO == null || --espera > 0) return;
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        if (mc.player == null) {
            if (!criando && mc.screen instanceof TitleScreen t) {
                criando = true;
                if (mc.getLevelSource().levelExists("Ilha")) mc.createWorldOpenFlows().openWorld("Ilha", () -> {});
                else mc.createWorldOpenFlows().createFreshLevel("Ilha", new LevelSettings("Ilha", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(12345, true, false), WorldPresets::createNormalWorldDimensions, t);
            }
            return;
        }
        List<String> l = Files.readAllLines(Path.of(ROTEIRO));
        if (linha >= l.size()) return;
        String s = l.get(linha++).trim();
        if (s.isEmpty()) return;
        System.out.println("[roteiro] " + linha + ": " + s);
        espera = 2;
        String[] c = s.split(" ", 2);
        fazer(mc, mc.player, c[0], c.length > 1 ? c[1] : "");
    }

    private static void fazer(Minecraft mc, LocalPlayer j, String o, String v) {
        switch (o) {
            case "espera" -> espera = Integer.parseInt(v);
            case "cmd" -> j.connection.sendCommand(v);
            case "foto" -> Screenshot.grab(mc.gameDirectory, v + ".png", mc.getMainRenderTarget(), m -> System.out.println("[foto] " + m.getString()));
            case "visao" -> mc.options.setCameraType(CameraType.values()[Integer.parseInt(v)]);
            case "hud" -> mc.options.hideGui = v.equals("nao");
            case "olhar" -> {
                String[] a = v.split(" ");
                j.setYRot(Float.parseFloat(a[0]));
                j.setXRot(Float.parseFloat(a[1]));
                j.yRotO = j.getYRot();
                j.xRotO = j.getXRot();
                j.yBodyRot = j.yBodyRotO = j.yHeadRot = j.yHeadRotO = j.getYRot();
            }
            case "usar" -> KeyMapping.click(mc.options.keyUse.getKey());
            case "mapa" -> KeyMapping.click(br.aquiaindacresce.cliente.Teclas.MAPA.getKey());
            case "manual" -> br.aquiaindacresce.corpo.Manual.abrir.run();
            case "clicar" -> {
                String[] a = v.split(" ");
                double x = Double.parseDouble(a[0]) / mc.getWindow().getGuiScale(), y = Double.parseDouble(a[1]) / mc.getWindow().getGuiScale();
                if (mc.screen != null) mc.screen.mouseClicked(x, y, 0);
            }
            case "roda" -> {
                String[] a = v.split(" ");
                if (mc.screen != null) mc.screen.mouseScrolled(Double.parseDouble(a[0]) / mc.getWindow().getGuiScale(), Double.parseDouble(a[1]) / mc.getWindow().getGuiScale(), 0, Double.parseDouble(a[2]));
            }
            case "tecla" -> {
                // tecla frente sim | tecla bater nao
                KeyMapping k = switch (v.split(" ")[0]) { case "frente" -> mc.options.keyUp; case "esquerda" -> mc.options.keyLeft; case "direita" -> mc.options.keyRight; case "mirar" -> mc.options.keyUse; default -> mc.options.keyAttack; };
                k.setDown(v.endsWith("sim"));
            }
            case "agachar" -> mc.options.keyShift.setDown(v.equals("sim"));
            case "encarar" -> mc.level.getEntitiesOfClass(Entity.class, j.getBoundingBox().inflate(12), x -> x != j && BuiltInRegistries.ENTITY_TYPE.getKey(x.getType()).getPath().equals(v)).stream()
                    .min(Comparator.comparingDouble(x -> x.distanceToSqr(j))).ifPresentOrElse(x -> j.lookAt(EntityAnchorArgument.Anchor.EYES, x.getEyePosition().subtract(0, 0.3, 0)), () -> System.out.println("[roteiro] ninguém: " + v));
            case "casa" -> {
                if (mc.screen instanceof br.aquiaindacresce.cliente.TelaDeConversa t) t.escolher(Integer.parseInt(v));
                else if (mc.screen instanceof AbstractContainerScreen<?> t) mc.gameMode.handleInventoryMouseClick(t.getMenu().containerId, Integer.parseInt(v), 0, ClickType.PICKUP, j);
                else System.out.println("[roteiro] nenhum menu aberto");
            }
            case "opcao" -> {
                int i = -1;
                if (mc.screen instanceof br.aquiaindacresce.cliente.TelaDeConversa t) {
                    for (int k = 0; k < t.c.opcoes().size() && i < 0; k++) if (t.c.opcoes().get(k).texto().contains(v)) i = k;
                    if (i >= 0) t.escolher(i);
                }
                if (i < 0) System.out.println("[roteiro] sem opção: " + v);
            }
            case "menu" -> {
                if (mc.screen instanceof br.aquiaindacresce.cliente.TelaDeConversa t) for (int i = 0; i < t.c.opcoes().size(); i++) System.out.println("[menu] " + i + " " + t.c.opcoes().get(i).texto());
                if (mc.screen instanceof AbstractContainerScreen<?> t) for (int i = 0; i < t.getMenu().slots.size() - 36; i++) if (t.getMenu().getSlot(i).hasItem()) System.out.println("[menu] " + i + " " + t.getMenu().getSlot(i).getItem().getHoverName().getString());
            }
            case "rato" -> org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), Double.parseDouble(v.split(" ")[0]), Double.parseDouble(v.split(" ")[1]));
            case "inventario" -> mc.setScreen(new InventoryScreen(j));
            case "fechar" -> j.closeContainer();
            case "renascer" -> {
                j.respawn();
                mc.setScreen(null);
            }
            case "onde" -> System.out.println("[onde] " + j.position() + " vida " + j.getHealth() + " tela " + mc.screen);
            case "musica" -> {
                try {
                    var f = net.minecraft.client.sounds.MusicManager.class.getDeclaredField("currentMusic");
                    f.setAccessible(true);
                    var m = (net.minecraft.client.resources.sounds.SoundInstance) f.get(mc.getMusicManager());
                    System.out.println("[musica] " + (m == null ? "nenhuma" : m.getLocation() + " " + m.getSound().getLocation() + " tocando " + mc.getSoundManager().isActive(m)) + ", pedida " + mc.getSituationalMusic().getEvent().value().getLocation());
                } catch (ReflectiveOperationException e) {
                    System.out.println("[musica] " + e);
                }
            }
            case "fim" -> mc.stop();
            default -> System.out.println("[roteiro] não entendi: " + o);
        }
    }
}
