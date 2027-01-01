package br.aquiaindacresce.obras;

import br.aquiaindacresce.gente.Papel;
import br.aquiaindacresce.gente.Sobrevivente;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.EnumSet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;

/** Anda até o próximo bloco da obra e trabalha. Quanto mais experiência, mais rápido. */
public final class Construir extends Goal {
    private final Sobrevivente s;
    private int espera, preso, avisado;

    public Construir(Sobrevivente s) {
        this.s = s;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private Obra obra() {
        if (s.senhor == null) return null;
        Mundo m = s.mundo();
        Reino r = m.reinoDe(s.senhor.toString());
        return r == null || Terreno.pendente(r) ? null : m.obraDe(r.id);
    }

    @Override
    public boolean canUse() {
        return s.construtor && s.papel == Papel.ALIADO && !s.traidor && !s.seguindo && s.getTarget() == null && obra() != null;
    }

    @Override
    public void start() {
        espera = 10;
        preso = 0;
    }

    @Override
    public void stop() {
        s.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (--espera > 0) return;
        Obra o = obra();
        if (o == null) return;
        Mundo m = s.mundo();
        Reino r = m.reinos.get(o.reino);
        ServerLevel n = (ServerLevel) s.level();
        ServerPlayer j = s.chefe();
        Planta.Peca q = Canteiro.proxima(n, o);
        if (q == null) {
            if (Canteiro.pronta(o)) {
                s.oficio = Math.min(10, s.oficio + 1);
                Canteiro.entregar(m, r, o, j);
            }
            espera = 40;
            return;
        }
        double dx = q.x() + 0.5 - s.getX(), dz = q.z() + 0.5 - s.getZ(), d = Math.hypot(dx, dz);
        s.getLookControl().setLookAt(q.x() + 0.5, q.y() + 0.5, q.z() + 0.5);
        if (d > 5.5 && preso < 12) {
            // Caminho bloqueado não pode parar a obra: depois de 6 segundos ele dá um jeito.
            preso++;
            s.getNavigation().moveTo(q.x() + 0.5 - dx / d * 2.5, s.getY(), q.z() + 0.5 - dz / d * 2.5, 1.0);
            espera = 10;
            return;
        }
        if (d <= 5.5) preso = 0;
        if (!Canteiro.assentar(n, m, r, o, q, s)) {
            espera = 60;
            if (j != null && ++avisado % 10 == 1) j.sendSystemMessage(Component.literal(s.nomeCurto() + ": ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("acabou " + o.material().nome + ". Sem material não tem " + o.projeto.nome.toLowerCase() + ".").withStyle(ChatFormatting.WHITE)));
            return;
        }
        avisado = 0;
        // Obra grande rende: cada viagem assenta um punhado de blocos do mesmo canto.
        for (int i = 0; i < 3 && o.projeto.predio != null; i++) {
            Planta.Peca v = Canteiro.proxima(n, o);
            if (v == null || Math.hypot(v.x() + 0.5 - s.getX(), v.z() + 0.5 - s.getZ()) > 7 || !Canteiro.assentar(n, m, r, o, v, s)) break;
        }
        espera = q.abrir() ? 6 : Math.max(9, 22 - s.oficio);
    }
}
