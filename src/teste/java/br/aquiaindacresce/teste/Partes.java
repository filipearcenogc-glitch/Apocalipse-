package br.aquiaindacresce.teste;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Reparte os testes entre os servidores: os mais longos primeiro, um para cada. */
@EventBusSubscriber(modid = "aac_teste", bus = EventBusSubscriber.Bus.MOD)
final class Partes {
    private Partes() {}

    @SubscribeEvent
    static void registrar(RegisterGameTestsEvent e) {
        int parte = Integer.getInteger("aac.parte", 0);
        String so = System.getProperty("aac.so", "");
        List<Method> l = Arrays.stream(TestesDaIlha.class.getDeclaredMethods()).filter(m -> m.isAnnotationPresent(GameTest.class))
                .sorted(Comparator.<Method>comparingInt(m -> -m.getAnnotation(GameTest.class).timeoutTicks()).thenComparing(Method::getName)).toList();
        for (int i = 0; i < l.size(); i++) if (so.isEmpty() ? i % 3 == parte : l.get(i).getName().matches(so)) e.register(l.get(i));
    }
}
