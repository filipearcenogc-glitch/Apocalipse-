package br.aquiaindacresce.cliente;

import br.aquiaindacresce.AquiAindaCresce;
import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.armas.Bomba;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;

/** Todas as receitas do mod: escolha à esquerda, veja como montar à direita. */
public final class TelaDoManual extends Screen {
    private static final String[] ABAS = {"Tudo", "Armas", "Corte", "Roupas", "Cuidados", "Blocos"};
    private static int aba, rola;
    private static String escolhida = "";
    private final Map<String, List<RecipeHolder<?>>> receitas = new TreeMap<>();
    private final List<ItemStack> lista = new ArrayList<>();
    private EditBox busca;
    private int x, y, w, h;

    TelaDoManual() {
        super(Component.literal("Manual do Sobrevivente"));
    }

    @Override
    protected void init() {
        w = Math.min(width - 16, 400);
        h = Math.min(height - 12, 232);
        x = (width - w) / 2;
        y = (height - h) / 2;
        receitas.clear();
        for (RecipeHolder<?> r : minecraft.level.getRecipeManager().getRecipes()) {
            if (!r.id().getNamespace().equals(AquiAindaCresce.ID)) continue;
            ItemStack s = r.value().getResultItem(minecraft.level.registryAccess());
            if (!s.isEmpty()) receitas.computeIfAbsent(id(s), k -> new ArrayList<>()).add(r);
        }
        String antes = busca == null ? "" : busca.getValue();
        busca = new EditBox(font, x + w - 112, y + 7, 100, 12, Component.literal("Buscar"));
        busca.setHint(Component.literal("Buscar"));
        busca.setValue(antes);
        busca.setResponder(s -> {
            rola = 0;
            filtrar();
        });
        addRenderableWidget(busca);
        filtrar();
    }

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    private static int grupo(ItemStack s) {
        if (s.getItem() instanceof Arma || s.getItem() instanceof Bomba || s.is(Armas.FOGUETE.get()) || s.is(Armas.LEVE.get()) || s.is(Armas.PESADA.get()) || s.is(Armas.CARTUCHO.get()) || s.is(Armas.PECA.get()) || s.is(Armas.GASOLINA.get()) || s.is(Armas.DARDO.get())) return 1;
        if (s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem) return 2;
        return s.getItem() instanceof ArmorItem ? 3 : s.getItem() instanceof BlockItem ? 5 : 4;
    }

    private void filtrar() {
        lista.clear();
        String q = busca.getValue().toLowerCase();
        for (List<RecipeHolder<?>> r : receitas.values()) {
            ItemStack s = r.get(0).value().getResultItem(minecraft.level.registryAccess());
            if ((aba == 0 || !q.isEmpty() || grupo(s) == aba) && s.getHoverName().getString().toLowerCase().contains(q)) lista.add(s);
        }
        lista.sort(java.util.Comparator.comparingInt(TelaDoManual::grupo).thenComparing(s -> s.getHoverName().getString()));
        if (lista.stream().noneMatch(s -> id(s).equals(escolhida)) && !lista.isEmpty()) escolhida = id(lista.get(0));
        rola = Math.max(0, Math.min(rola, maximo()));
    }

    private int linhas() {
        return (h - 62) / 19;
    }

    private int maximo() {
        return Math.max(0, lista.size() - linhas());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float p) {
        g.fillGradient(0, 0, width, height, 0x70000000, 0xB0000000);
        Painel.chapa(g, x, y, w, h);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float p) {
        super.render(g, mx, my, p);
        g.drawString(font, title, x + 12, y + 9, Painel.LARANJA);
        Painel.fita(g, x + 12, y + 22, w - 24);
        int aw = (w - 24) / ABAS.length;
        for (int i = 0; i < ABAS.length; i++) {
            int ax = x + 12 + i * aw;
            Painel.botao(g, ax, y + 28, aw - 2, 14, i == aba || Painel.em(mx, my, ax, y + 28, aw - 2, 14));
            g.drawString(font, Painel.cortar(font, ABAS[i], aw - 8), ax + 6, y + 31, i == aba ? Painel.LARANJA : Painel.TEXTO);
        }
        ItemStack dica = ItemStack.EMPTY;
        int lw = 150, ly = y + 48;
        for (int i = 0; i < linhas() && i + rola < lista.size(); i++) {
            ItemStack s = lista.get(i + rola);
            int yy = ly + i * 19;
            boolean este = id(s).equals(escolhida);
            Painel.botao(g, x + 12, yy, lw, 18, este || Painel.em(mx, my, x + 12, yy, lw, 18));
            g.renderItem(s, x + 17, yy + 1);
            g.drawString(font, Painel.cortar(font, s.getHoverName().getString(), lw - 28), x + 37, yy + 5, este ? Painel.LARANJA : Painel.TEXTO);
        }
        if (maximo() > 0) {
            int total = linhas() * 19, tam = Math.max(10, total * linhas() / lista.size()), sy = ly + (total - tam) * rola / maximo();
            g.fill(x + 12 + lw + 1, ly, x + 12 + lw + 3, ly + total, 0xFF0F0C0A);
            g.fill(x + 12 + lw + 1, sy, x + 12 + lw + 3, sy + tam, Painel.LARANJA);
        }
        int rx = x + lw + 26, rw = x + w - 12 - rx, ry = ly;
        List<RecipeHolder<?>> rs = receitas.getOrDefault(escolhida, List.of());
        if (!rs.isEmpty()) {
            RecipeHolder<?> r = rs.get((int) (System.currentTimeMillis() / 2500 % rs.size()));
            ItemStack fim = r.value().getResultItem(minecraft.level.registryAccess());
            g.drawString(font, Painel.cortar(font, fim.getHoverName().getString(), rw), rx, ry, Painel.TEXTO);
            boolean forno = r.value() instanceof AbstractCookingRecipe;
            g.drawString(font, forno ? "Feito na fornalha ou fogueira" : cabeNaMao(r.value()) ? "Feito na mão ou na bancada" : "Feito na bancada", rx, ry + 11, Painel.APAGADO);
            int nv = br.aquiaindacresce.guerra.Bancada.nivel(fim);
            if (nv > 0) g.drawString(font, Painel.cortar(font, "Só no seu reino: " + br.aquiaindacresce.poder.Reino.nomeDoNivel(nv) + " ou mais", rw), rx, ry + 22, Painel.LARANJA);
            int gy = ry + (nv > 0 ? 36 : 26);
            List<Ingredient> in = r.value().getIngredients();
            int larg = r.value() instanceof ShapedRecipe q ? q.getWidth() : 3;
            for (int i = 0; i < 9; i++) {
                int sx = rx + i % 3 * 20, sy = gy + i / 3 * 20;
                g.fill(sx, sy, sx + 19, sy + 19, 0xFF0F0C0A);
                g.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFF3A322B);
            }
            Map<String, Integer> conta = new java.util.LinkedHashMap<>();
            for (int i = 0; i < in.size() && i < 9; i++) {
                ItemStack[] op = in.get(i).getItems();
                if (op.length == 0) continue;
                ItemStack s = op[(int) (System.currentTimeMillis() / 900 % op.length)];
                int c = forno ? 1 : i % larg, l = forno ? 1 : i / larg, sx = rx + c * 20 + 1, sy = gy + l * 20 + 1;
                g.renderItem(s, sx + 1, sy + 1);
                if (Painel.em(mx, my, sx, sy, 18, 18)) dica = s;
                conta.merge(op[0].getHoverName().getString() + (op.length > 1 ? " (ou parecido)" : ""), 1, Integer::sum);
            }
            g.drawString(font, "=", rx + 66, gy + 26, Painel.LARANJA);
            g.fill(rx + 76, gy + 16, rx + 102, gy + 42, Painel.LARANJA);
            g.fill(rx + 77, gy + 17, rx + 101, gy + 41, 0xFF2A2420);
            g.renderItem(fim, rx + 81, gy + 21);
            g.renderItemDecorations(font, fim, rx + 81, gy + 21);
            if (Painel.em(mx, my, rx + 77, gy + 17, 24, 24)) dica = fim;
            int ty = gy + 68;
            for (var c : conta.entrySet()) {
                if (ty > y + h - 14) break;
                g.drawString(font, Painel.cortar(font, c.getValue() + "x " + c.getKey(), rw), rx, ty, Painel.TEXTO);
                ty += 11;
            }
        } else g.drawString(font, "Nada com esse nome", rx, ry, Painel.APAGADO);
        if (!dica.isEmpty()) g.renderTooltip(font, dica, mx, my);
    }

    private static boolean cabeNaMao(Recipe<?> r) {
        return r.canCraftInDimensions(2, 2);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        int aw = (w - 24) / ABAS.length;
        for (int i = 0; i < ABAS.length; i++) if (Painel.em(mx, my, x + 12 + i * aw, y + 28, aw - 2, 14)) {
            aba = i;
            rola = 0;
            busca.setValue("");
            filtrar();
            Painel.clique();
            return true;
        }
        for (int i = 0; i < linhas() && i + rola < lista.size(); i++) if (Painel.em(mx, my, x + 12, y + 48 + i * 19, 150, 18)) {
            escolhida = id(lista.get(i + rola));
            Painel.clique();
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double a, double b) {
        rola = Math.max(0, Math.min(maximo(), rola - (int) Math.signum(b) * 2));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
