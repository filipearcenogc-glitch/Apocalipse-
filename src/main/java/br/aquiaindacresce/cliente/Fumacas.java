package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.mundo.Ilha;
import br.aquiaindacresce.mundo.Lugares;
import br.aquiaindacresce.rede.EstadoDoMapa;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Colunas de fumaça que se veem do outro lado da zona: branca é gente, preta é bandido ou guerra, cinza é reino, vermelha é pedido de socorro. */
@EventBusSubscriber(modid = AquiAindaCresce.ID, value = Dist.CLIENT)
public final class Fumacas {
    private Fumacas() {}

    private static final ResourceLocation PUFF = AquiAindaCresce.id("textures/gui/fumaca.png");
    private static final int LONGE = 720;

    private record Coluna(double x, double y, double z, int cor, float alfa, float grossura, int altura) {}

    @SubscribeEvent
    public static void desenhar(RenderLevelStageEvent e) {
        EstadoDoMapa m = EstadoDoMapa.atual;
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || m == null || mc.level == null || Nevoa.densa()) return;
        Vec3 c = e.getCamera().getPosition();
        List<Coluna> l = new ArrayList<>();
        for (Lugares.Lugar q : Lugares.aoRedor(c.x, c.z, LONGE)) {
            if (q.tipo().fumaca == Lugares.Fumaca.NENHUMA || m.apagados().contains(q.id())) continue;
            // Destroço queimando é fraco; covil de bandido é grosso e escuro.
            boolean covil = q.tipo().bandido();
            switch (q.tipo().fumaca) {
                case BRANCA -> l.add(new Coluna(q.x(), q.y() + 2, q.z(), 0xE8E8E4, 0.5F, 0.8F, 52));
                case CINZA -> l.add(new Coluna(q.x(), q.y() + 4, q.z(), 0x8C8A88, 0.5F, 0.9F, 52));
                default -> l.add(new Coluna(q.x(), q.y() + 2, q.z(), 0x1C1A1A, covil ? 0.75F : 0.45F, covil ? 1.4F : 0.8F, covil ? 76 : 40));
            }
        }
        for (EstadoDoMapa.Reino r : m.reinos()) if (Math.hypot(r.x() - c.x, r.z() - c.z) < LONGE) l.add(new Coluna(r.x() + 14, Ilha.altura(r.x(), r.z()) + 16, r.z() - 16, 0x6E6A68, 0.6F, 2, 90));
        for (EstadoDoMapa.Ponto p : m.pontos()) if (p.tipo() == 1) l.add(new Coluna(p.x(), p.y() + 2, p.z(), 0xD8261C, 0.85F, 1.5F, 95));
        if (l.isEmpty()) return;
        l.sort(java.util.Comparator.comparingDouble(q -> -Math.hypot(q.x - c.x, q.z - c.z)));

        float luz = Math.max(0.25F, mc.level.getSkyDarken(1)), tempo = (mc.level.getGameTime() % 240000 + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20F;
        // O que passa do alcance do mundo é desenhado mais perto e menor, para dar no mesmo tamanho aparente.
        double fundo = mc.gameRenderer.getRenderDistance() * 3.2;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PUFF);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        // A rotação da câmera já está na matriz do jogo nesta etapa; repetir aqui jogaria a fumaça para fora da tela.
        Matrix4f mat = new Matrix4f();
        for (Coluna q : l) coluna(b, mat, q, c, luz, tempo, fundo);
        MeshData malha = b.build();
        if (malha != null) BufferUploader.drawWithShader(malha);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void coluna(BufferBuilder b, Matrix4f mat, Coluna q, Vec3 c, float luz, float tempo, double fundo) {
        double dx = q.x - c.x, dz = q.z - c.z, d = Math.hypot(dx, dz);
        // De perto a fogueira tem a própria fumaça.
        float some = (float) Math.min(1, Math.max(0, (d - 14) / 26)) * (float) Math.min(1, (LONGE - d) / 140);
        if (some <= 0.02) return;
        double esc = d > fundo ? fundo / d : 1, ux = -dz / Math.max(d, 1), uz = dx / Math.max(d, 1);
        int n = 16;
        for (int i = 0; i < n; i++) {
            float t = (i + tempo * 0.16F % 1) / n, larg = (2 + t * 13) * q.grossura, a = q.alfa * some * Math.min(1, t * 6) * (1 - t) * 1.25F;
            double vento = t * t * 26 * q.grossura, mexe = Math.sin(tempo * 0.25 + i * 1.9 + q.x) * t * 2.5;
            double px = (dx + vento + ux * mexe) * esc, py = (q.y - c.y + t * q.altura * 1.35) * esc, pz = (dz + vento * 0.4 + uz * mexe) * esc;
            float g = larg * (float) esc, f = (float) (i * 1.3 + tempo * 0.05 * (i % 2 == 0 ? 1 : -1));
            int cor = Math.min(255, (int) (Math.min(1, a) * 255)) << 24 | (int) ((q.cor >> 16 & 255) * luz) << 16 | (int) ((q.cor >> 8 & 255) * luz) << 8 | (int) ((q.cor & 255) * luz);
            for (int k = 0; k < 4; k++) {
                double ang = f + Math.PI / 4 + k * Math.PI / 2, h = Math.cos(ang) * g * 1.4, v = Math.sin(ang) * g * 1.4;
                b.addVertex(mat, (float) (px + ux * h), (float) (py + v), (float) (pz + uz * h)).setUv(k == 0 || k == 3 ? 1 : 0, k < 2 ? 1 : 0).setColor(cor);
            }
        }
    }
}
