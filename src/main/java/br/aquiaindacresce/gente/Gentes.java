package br.aquiaindacresce.gente;

import br.aquiaindacresce.AquiAindaCresce;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Gentes {
    private Gentes() {}

    public static final DeferredRegister<EntityType<?>> TIPOS = DeferredRegister.create(Registries.ENTITY_TYPE, AquiAindaCresce.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Sobrevivente>> SOBREVIVENTE = TIPOS.register("sobrevivente",
            () -> EntityType.Builder.<Sobrevivente>of(Sobrevivente::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build("sobrevivente"));
    public static final DeferredHolder<EntityType<?>, EntityType<Infectado>> INFECTADO = TIPOS.register("infectado",
            () -> EntityType.Builder.<Infectado>of(Infectado::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build("infectado"));
    public static final DeferredHolder<EntityType<?>, EntityType<Bicho>> CAO = TIPOS.register("cao_radioativo",
            () -> EntityType.Builder.<Bicho>of(Bicho::new, MobCategory.MONSTER).sized(0.7F, 0.9F).clientTrackingRange(8).build("cao_radioativo"));
    public static final DeferredHolder<EntityType<?>, EntityType<Bicho>> JAVALI = TIPOS.register("javali_mutante",
            () -> EntityType.Builder.<Bicho>of(Bicho::new, MobCategory.MONSTER).sized(1.2F, 1.4F).clientTrackingRange(8).build("javali_mutante"));

    public static final DeferredHolder<EntityType<?>, EntityType<br.aquiaindacresce.armas.Arremesso>> ARREMESSO = TIPOS.register("arremesso",
            () -> EntityType.Builder.<br.aquiaindacresce.armas.Arremesso>of(br.aquiaindacresce.armas.Arremesso::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("arremesso"));

    /** O que o Colosso arranca do chão e joga. */
    public static final DeferredHolder<EntityType<?>, EntityType<br.aquiaindacresce.armas.Arremesso>> ENTULHO = TIPOS.register("entulho",
            () -> EntityType.Builder.<br.aquiaindacresce.armas.Arremesso>of(br.aquiaindacresce.armas.Arremesso::new, MobCategory.MISC).sized(1.2F, 1.2F).clientTrackingRange(8).updateInterval(5).build("entulho"));
    public static final DeferredHolder<EntityType<?>, EntityType<Carroca>> CARROCA = TIPOS.register("carroca",
            () -> EntityType.Builder.<Carroca>of(Carroca::new, MobCategory.MISC).sized(2.1F, 2.5F).eyeHeight(1.8F).clientTrackingRange(10).updateInterval(1).build("carroca"));
    public static final DeferredHolder<EntityType<?>, EntityType<Gigante>> GIGANTE = TIPOS.register("colosso",
            () -> EntityType.Builder.<Gigante>of(Gigante::new, MobCategory.MISC).sized(3.6F, 8.8F).eyeHeight(7.4F).fireImmune().clientTrackingRange(16).updateInterval(2).build("colosso"));

    public static void atributos(EntityAttributeCreationEvent e) {
        e.put(SOBREVIVENTE.get(), Sobrevivente.atributos().build());
        e.put(INFECTADO.get(), Infectado.atributos().build());
        e.put(CARROCA.get(), Carroca.atributos().build());
        e.put(GIGANTE.get(), Gigante.atributos().build());
        e.put(CAO.get(), Bicho.cao().build());
        e.put(JAVALI.get(), Bicho.javali().build());
        br.aquiaindacresce.guerra.Guerra.atributos(e);
    }
}
