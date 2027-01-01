package br.aquiaindacresce.gente;

import br.aquiaindacresce.armas.Arma;
import br.aquiaindacresce.armas.Armas;
import br.aquiaindacresce.corpo.Itens;
import br.aquiaindacresce.guerra.Maquina;
import br.aquiaindacresce.poder.Estado;
import br.aquiaindacresce.poder.Fama;
import br.aquiaindacresce.poder.Ideologia;
import br.aquiaindacresce.poder.Lealdade;
import br.aquiaindacresce.poder.Mundo;
import br.aquiaindacresce.poder.Reino;
import java.util.EnumSet;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Toda pessoa da ilha que não é jogador. O {@link Papel} decide como ela age. */
public final class Sobrevivente extends PathfinderMob {
    private static final EntityDataAccessor<Integer> MARCAS = SynchedEntityData.defineId(Sobrevivente.class, EntityDataSerializers.INT), PELE = SynchedEntityData.defineId(Sobrevivente.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FISICO = SynchedEntityData.defineId(Sobrevivente.class, EntityDataSerializers.INT);
    /** Sorteio de rosto e acessórios: a mesma pessoa é sempre igual. */
    private static final EntityDataAccessor<Integer> JEITO = SynchedEntityData.defineId(Sobrevivente.class, EntityDataSerializers.INT);
    /** Um grupo de aparência por reino, mais andarilho, bandido e aliado; depois os cinco reis. */
    public static final int PELES = 16, PELE_DE_REI = 8;

    public Papel papel = Papel.ANDARILHO;
    public String reino = "";
    /** Jogador a quem obedece, ou que o mantém preso. */
    public UUID senhor;
    /** Aliado que o rei jogador emprestou a quem serve a ele. Continua sendo do rei. */
    UUID emprestado;
    /** Servo leal indo receber alguém, e até quando. */
    private ServerPlayer visita;
    private int ateVisita;
    public final Lealdade lealdade = new Lealdade(20, 30, 0);
    public boolean seguindo, traidor, rendido, construtor;
    /** Veio para um ataque comandado por um jogador. Some quando a batalha acaba. */
    public boolean tropa;
    /** Carrega a carga que vai abrir a muralha. Não se salva, como a tropa. */
    boolean sapador;
    /** Está numa batalha entre reis. Eles vêm de armadura e escudo: uns aos outros, demoram a cair. */
    boolean emBatalha;
    /** O prédio em que este morador trabalha. */
    public br.aquiaindacresce.poder.Predio emprego;
    private BlockPos posto;
    private int raioDoPosto;
    public int treino, oficio;
    /** Quem ele veio caçar. */
    UUID presa;
    /** É o próprio {@link br.aquiaindacresce.poder.Rival}, e não gente do bando dele. */
    public boolean rival;
    private long ultimoDia = -1;
    private boolean ofendido;
    /** Veste e carrega o que saiu do arsenal do reino. Se morrer, o reino perde. */
    public boolean equipado;

    public Sobrevivente(EntityType<? extends Sobrevivente> tipo, Level nivel) {
        super(tipo, nivel);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 34);
    }

    // ---------------------------------------------------------------- preparo

    public void preparar(Papel p, String r) {
        papel = p;
        reino = r;
        traidor = rendido = ofendido = false;
        var a = getRandom();
        int grupo = switch (r) { case "A" -> 0; case "B" -> 1; case "C" -> 2; case "D" -> 3; case "N" -> 4; default -> p.bandido() ? 6 : p == Papel.MORADOR || p == Papel.ANDARILHO || p == Papel.PERDIDO || p == Papel.REFEM || p == Papel.LIDER ? 5 : p == Papel.MEDICO ? PELE_DE_REI + 5 : p == Papel.CACADOR ? PELE_DE_REI + 6 : p == Papel.DESERTOR ? PELE_DE_REI + 7 : 7; };
        entityData.set(PELE, p == Papel.REI ? PELE_DE_REI + Math.min(grupo, 4) : grupo);
        entityData.set(JEITO, a.nextInt(1 << 20));
        lealdade.medo = 20 + a.nextInt(25);
        lealdade.ambicao = 10 + a.nextInt(55);
        lealdade.fome = 0;
        Item arma = switch (p) {
            case REI -> Armas.doRei(r);
            case COMERCIANTE, MEDICO, REFEM, PERDIDO -> null;
            case MORADOR -> um(a, null, null, net.minecraft.world.item.Items.STONE_HOE, net.minecraft.world.item.Items.WOODEN_HOE);
            case SERVO_LEAL -> net.minecraft.world.item.Items.CHEST;
            case ANDARILHO -> um(a, null, null, Armas.FACA.get(), Armas.PE_DE_CABRA.get());
            case SAQUEADOR -> um(a, Armas.PISTOLA.get(), Armas.TACO.get(), Armas.FACA.get(), Armas.MACHADO.get(), Armas.PE_DE_CABRA.get(), Armas.LANCA.get(), Armas.REVOLVER.get());
            case COLETOR -> um(a, Armas.ESPINGARDA.get(), Armas.FACAO.get(), Armas.FACAO.get(), Armas.SERRADA.get());
            case CHEFE -> um(a, Armas.PESADONA.get(), Armas.SERRADA.get(), Armas.MOTOSSERRA.get(), Armas.MARRETA.get());
            case LIDER -> Armas.REVOLVER.get();
            case ARMEIRO -> Armas.MARRETA.get();
            case CACADOR -> um(a, Armas.BESTA.get(), Armas.CARABINA.get(), Armas.LANCA.get());
            case VIGIA -> um(a, Armas.ESPINGARDA.get(), Armas.CARABINA.get(), Armas.PISTOLA.get());
            case DESERTOR -> um(a, Armas.FUZIL.get(), Armas.CARABINA.get());
            // Cada reino luta do seu jeito.
            default -> switch (r) {
                case "A" -> um(a, Armas.PISTOLA.get(), Armas.REVOLVER.get(), Armas.PE_DE_CABRA.get());
                case "B" -> um(a, Armas.BESTA.get(), Armas.BESTA.get(), Armas.LANCA.get(), Armas.PRECISAO.get());
                case "C" -> um(a, Armas.SERRADA.get(), Armas.PREGADOR.get(), Armas.MARRETA.get(), Armas.MACHADO.get());
                case "D" -> um(a, Armas.METRALHADORA.get(), Armas.FUZIL.get(), Armas.CARABINA.get());
                default -> um(a, Armas.FACAO.get(), Armas.MOTOSSERRA.get(), Armas.ESPINGARDA.get());
            };
        };
        setItemSlot(EquipmentSlot.MAINHAND, arma == null ? ItemStack.EMPTY : new ItemStack(arma));
        // A arma do rei sempre fica para quem o derrubou.
        setDropChance(EquipmentSlot.MAINHAND, p == Papel.REI && r.length() == 1 ? 2 : p == Papel.CHEFE ? 0.1F : p == Papel.SERVO_LEAL ? 0 : 0.02F);
        double vida = switch (p) { case REI -> 90; case CHEFE -> 60; case COLETOR, LIDER, DESERTOR -> 30; default -> 24; };
        vidaBase = vida;
        // A coroa e a couraça do rei fazem parte do corpo dele: protegem como antes, mas aparecem no estilo da ilha.
        getAttribute(Attributes.ARMOR).setBaseValue(p == Papel.REI ? 8 : 0);
        vestirCorpo(p == Papel.REI ? switch (r) { case "B" -> Fisico.NORMAL; case "D" -> Fisico.BRACO_DE_METAL; default -> Fisico.BRUTAMONTES; }
                : p == Papel.CHEFE ? Fisico.BRUTAMONTES
                : Fisico.sortear(a.nextInt(1000)));
        setHealth(getMaxHealth());
        // Quem atende no reino precisa ser achado de longe.
        setCustomNameVisible(atende());
        setCustomName(Component.literal(p == Papel.REI && mundo().reinos.containsKey(r) ? mundo().reinos.get(r).rei
                : Mundo.nomeNovo(new Random(a.nextLong())) + (p.bandido() ? "" : ", " + p.nome.toLowerCase())));
    }

    /** Põe nele a armadura do reino e, se houver, uma arma pesada. */
    public void equipar(boolean armadura, boolean arma) {
        equipar(armadura, arma, br.aquiaindacresce.poder.Ramo.ULTIMA);
    }

    /** Com teto: ninguém gasta o melhor do arsenal contra um acampamento. */
    public void equipar(boolean armadura, boolean arma, int teto) {
        equipado = armadura || arma;
        Reino r = mundo().reinos.get(reino);
        era = r == null ? 0 : Math.min(teto, r.era);
        // Na Era do Terror ninguém mais luta de peito aberto.
        if (armadura || era >= br.aquiaindacresce.poder.Ramo.ULTIMA) for (var p : Corte.farda(reino).pecas()) {
            ItemStack s = new ItemStack(p.get());
            EquipmentSlot onde = getEquipmentSlotForItem(s);
            setItemSlot(onde, s);
            setDropChance(onde, 0);
        }
        if (arma) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(armaDaEra(r == null ? null : r.ramo)));
        reforcar();
        if (r != null) era = r.era;
    }

    /** Era do reino quando ele recebeu o que carrega. */
    private int era;

    /** O que o arsenal entrega muda com o que o reino já descobriu. */
    private Item armaDaEra(br.aquiaindacresce.poder.Ramo ramo) {
        var a = getRandom();
        Item c = Armas.CARABINA.get(), f = Armas.FUZIL.get(), p = Armas.PRECISAO.get(), m = Armas.PESADONA.get(), l = Armas.LANCA_FOGUETES.get();
        return switch (era) {
            case 0 -> c;
            case 1 -> ramo == br.aquiaindacresce.poder.Ramo.EMBOSCADA || ramo == br.aquiaindacresce.poder.Ramo.ARTILHARIA ? um(a, c, p) : um(a, c, f);
            case 2 -> ramo == br.aquiaindacresce.poder.Ramo.EMBOSCADA ? um(a, p, p, f) : ramo == br.aquiaindacresce.poder.Ramo.ARTILHARIA ? um(a, f, p, m) : um(a, f, f, m);
            case 3 -> ramo == br.aquiaindacresce.poder.Ramo.EMBOSCADA ? um(a, p, p, m) : um(a, f, m, p, l);
            default -> ramo == br.aquiaindacresce.poder.Ramo.EMBOSCADA ? um(a, p, m) : um(a, m, m, p, l);
        };
    }

    /** Da Era do Aço em diante ninguém anda sem elmo; da Era das Máquinas em diante, a armadura vem temperada. */
    private void reforcar() {
        if (era >= 2 && getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            setItemSlot(EquipmentSlot.HEAD, new ItemStack(Corte.farda(reino).pecas().get(0).get()));
            setDropChance(EquipmentSlot.HEAD, 0);
        }
        if (era < 3) return;
        var tempera = registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION);
        for (EquipmentSlot onde : EquipmentSlot.values()) if (onde.isArmor() && !getItemBySlot(onde).isEmpty()) getItemBySlot(onde).enchant(tempera, era - 2);
    }

    /** O reino descobriu coisa nova enquanto ele estava de guarda: troca a arma e aprende o que falta. */
    private void acompanharEra() {
        if (papel != Papel.SOLDADO || traidor || rendido) return;
        Reino r = mundo().reinos.get(reino);
        if (r == null || r.era <= era) return;
        int antes = era;
        treino = Math.min(10, treino + r.era - antes);
        boolean armadura = !getItemBySlot(EquipmentSlot.CHEST).isEmpty(), arma = Armas.forte(getMainHandItem());
        boolean tinha = equipado;
        if (vigia) vigiar(armadura, r.nivel);
        else equipar(armadura, arma);
        equipado = tinha;
        float vida = getHealth() / getMaxHealth();
        vestirCorpo(fisico());
        setHealth(getMaxHealth() * vida);
    }

    /** O que a pesquisa do reino põe em cada golpe: a emboscada atrasa, o veneno envenena. */
    public void marcar(LivingEntity alvo) {
        Reino r = casa();
        if (r == null || !alvo.isAlive() || alvo instanceof br.aquiaindacresce.guerra.Maquina) return;
        if (r.sabe(br.aquiaindacresce.poder.Ramo.EMBOSCADA, 1)) alvo.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 30 + 10 * r.era, r.era >= 4 ? 1 : 0));
        if (r.sabe(br.aquiaindacresce.poder.Ramo.VENENO, 1)) {
            alvo.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 30 + 15 * r.era, 0));
            if (r.era >= 3 && alvo instanceof ServerPlayer j) br.aquiaindacresce.corpo.Corpo.de(j).radiacao = Math.min(100, br.aquiaindacresce.corpo.Corpo.de(j).radiacao + 1.5F);
        }
    }

    @Override
    public boolean doHurtTarget(Entity alvo) {
        boolean pegou = super.doHurtTarget(alvo);
        if (pegou && alvo instanceof LivingEntity e) marcar(e);
        return pegou;
    }

    /** Fica parado em cima do muro e atira de longe. */
    public boolean vigia;

    /** Arma de vigia, conforme a terra e a riqueza do reino. */
    void vigiar(boolean armadura, int nivel) {
        vigia = true;
        var a = getRandom();
        equipar(armadura, false);
        boolean avancado = nivel >= 4 || era >= 2;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(switch (reino) {
            case "A" -> avancado ? Armas.PRECISAO.get() : um(a, Armas.CARABINA.get(), Armas.REVOLVER.get());
            case "B" -> avancado ? Armas.PRECISAO.get() : Armas.BESTA.get();
            case "C" -> avancado ? Armas.PESADONA.get() : um(a, Armas.CARABINA.get(), Armas.FUZIL.get());
            case "D" -> um(a, Armas.PRECISAO.get(), Armas.FUZIL.get());
            default -> avancado ? Armas.PRECISAO.get() : um(a, Armas.CARABINA.get(), Armas.BESTA.get());
        }));
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
    }

    /** Rei da ilha dorme de noite, se ninguém tocou o alarme. Dormindo, não há canhão que o proteja de uma faca. */
    public boolean dormindo() {
        if (papel != Papel.REI || getTarget() != null || !(level() instanceof net.minecraft.server.level.ServerLevel n) || !Vigilancia.noite(n)) return false;
        Reino r = mundo().reinos.get(reino);
        return r != null && !r.novo() && !r.deJogador() && !Vigilancia.alarmado(n, r);
    }

    /** Lâmina na mão de alguém que ele não viu chegar. */
    private boolean pelasCostas(DamageSource d) {
        if (!(d.getDirectEntity() instanceof ServerPlayer j) || !(j.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem) || getTarget() != null || !papel.deReino() && !papel.bandido()) return false;
        if (dormindo()) return true;
        // Agachado atrás de um colega com a faca na mão não é assassinato.
        if (papel != Papel.REI && daCasaDe(j)) return false;
        return j.isShiftKeyDown() && getLastHurtByMob() == null && net.minecraft.world.phys.Vec3.directionFromRotation(0, getYHeadRot()).dot(j.position().subtract(position()).multiply(1, 0, 1).normalize()) < 0.1;
    }

    /** Rei da ilha com canhão de pé: fica atrás da blindagem do trono. */
    public boolean abrigado() {
        Reino r = papel == Papel.REI ? mundo().reinos.get(reino) : null;
        return r != null && !r.deJogador() && mundo().canhoes(r, level().getGameTime()) > 0;
    }

    private static Item um(net.minecraft.util.RandomSource a, Item... l) {
        return l[a.nextInt(l.length)];
    }

    /** Vida do papel, antes do corpo e do treino. */
    private double vidaBase = 24;

    private void vestirCorpo(Fisico f) {
        entityData.set(FISICO, f.ordinal());
        // O rei já tem a vida dele: o corpo grande é só presença.
        double vida = papel == Papel.REI ? vidaBase : vidaBase * f.vida;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.round(vida) + treino * 2);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(2 + f.dano + treino * 0.4);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(f.passo);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(f.firmeza);
        getAttribute(Attributes.SCALE).setBaseValue(f.tamanho);
    }

    /** Sai em busca de uma pessoa só. Não vai para o save: a caçada recomeça outro dia. */
    void cacar(ServerPlayer j) {
        presa = j.getUUID();
        tropa = true;
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64);
        clearRestriction();
        setTarget(j);
    }

    /** O chefe se foi: o bando perde o motivo. */
    void debandar() {
        presa = null;
        tropa = false;
        rendido = true;
        setTarget(null);
        getNavigation().stop();
    }

    void virarRival(br.aquiaindacresce.poder.Rival r, ServerPlayer j) {
        rival = true;
        cacar(j);
        entityData.set(PELE, 6);
        entityData.set(JEITO, r.rosto);
        entityData.set(MARCAS, r.marcas);
        treino = Math.min(10, r.nivel * 2);
        vidaBase = 34 + 12 * r.nivel;
        vestirCorpo(r.tem(br.aquiaindacresce.poder.Rival.Marca.EXPLOSAO) ? Fisico.BRACO_DE_METAL : r.tem(br.aquiaindacresce.poder.Rival.Marca.QUEDA) ? Fisico.PERNA_DE_METAL : Fisico.NORMAL);
        // Cara descoberta: a cicatriz é para você ver.
        if (r.nivel >= 3) for (var p : (r.nivel >= 5 ? br.aquiaindacresce.corpo.Itens.FORJA : br.aquiaindacresce.corpo.Itens.CACADOR).pecas().subList(1, 4)) {
            ItemStack i = new ItemStack(p.get());
            setItemSlot(getEquipmentSlotForItem(i), i);
            setDropChance(getEquipmentSlotForItem(i), 0);
        }
        Item[] a = {Armas.REVOLVER.get(), Armas.SERRADA.get(), Armas.CARABINA.get(), Armas.FUZIL.get(), Armas.PRECISAO.get(), Armas.PESADONA.get()};
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(a[Math.min(a.length, r.nivel) - 1]));
        setDropChance(EquipmentSlot.MAINHAND, 2);
        setHealth(getMaxHealth());
        setCustomName(Component.literal(r.apelido()).withStyle(net.minecraft.ChatFormatting.RED));
        setCustomNameVisible(true);
    }

    /** As cicatrizes de um rival, um bit cada. -1 para quem não é. */
    public int marcas() {
        return entityData.get(MARCAS);
    }

    public Fisico fisico() {
        return Fisico.de(entityData.get(FISICO));
    }

    public int jeito() {
        return entityData.get(JEITO);
    }

    /** Reino "L12" é o acampamento do lugar 12. */
    public boolean doAcampamento() {
        return reino.startsWith("L");
    }

    /** O lugar onde esta pessoa mora, ou nulo. */
    public br.aquiaindacresce.mundo.Lugares.Lugar lugar() {
        String v = Populacao.vaga(this);
        return v.startsWith("l:") ? br.aquiaindacresce.mundo.Lugares.TODOS.get(Integer.parseInt(v.split(":")[1])) : null;
    }

    public Mundo mundo() {
        return Estado.de(getServer());
    }

    public int pele() {
        return entityData.get(PELE);
    }

    public String nomeCurto() {
        return getName().getString().split(",")[0];
    }

    public void virarAliado(ServerPlayer j) {
        if (presa != null) debandar();
        Populacao.desocupar(this);
        papel = Papel.ALIADO;
        senhor = j.getUUID();
        reino = "";
        seguindo = true;
        rendido = traidor = ofendido = false;
        entityData.set(PELE, 7);
        ultimoDia = -1;
        setTarget(null);
        clearRestriction();
        setPersistenceRequired();
        setCustomName(Component.literal(nomeCurto() + ", aliado de " + j.getGameProfile().getName()));
        Reino r = mundo().reinoDe(j.getStringUUID());
        if (r != null) r.somarForca(1);
    }

    /** Guarda que passa a andar com quem o rei mandou. O posto continua sendo dele. */
    void escoltar(ServerPlayer j) {
        posto = hasRestriction() ? getRestrictCenter() : blockPosition();
        raioDoPosto = hasRestriction() ? (int) getRestrictRadius() : 6;
        senhor = j.getUUID();
        seguindo = true;
        clearRestriction();
    }

    void voltarAoPosto() {
        senhor = null;
        seguindo = false;
        if (posto == null || posto.distSqr(blockPosition()) > 70 * 70) discard();
        else restrictTo(posto, raioDoPosto);
    }

    /** Soldado que obedece a um jogador, na escolta ou num ataque. */
    private boolean comandado() {
        return papel == Papel.SOLDADO && senhor != null;
    }

    public void prender(ServerPlayer j) {
        if (presa != null) debandar();
        Populacao.desocupar(this);
        papel = Papel.PRISIONEIRO;
        senhor = j.getUUID();
        rendido = false;
        seguindo = true;
        setTarget(null);
        clearRestriction();
        setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        setCustomName(Component.literal(nomeCurto() + ", prisioneiro"));
    }

    /** Volta a ser um ninguém. */
    public void soltar(Papel p) {
        Populacao.desocupar(this);
        papel = p;
        senhor = null;
        seguindo = construtor = false;
        reino = "";
        setCustomName(Component.literal(nomeCurto()));
    }

    public ServerPlayer chefe() {
        return senhor == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(senhor);
    }

    /** Mercador, armeiro, médico ou servo de um reino. */
    boolean atende() {
        return !doAcampamento() && !reino.isEmpty() && (papel == Papel.COMERCIANTE || papel == Papel.ARMEIRO || papel == Papel.MEDICO || papel == Papel.SERVO_LEAL);
    }

    void emprestar(ServerPlayer j) {
        emprestado = j.getUUID();
        seguindo = true;
        clearRestriction();
    }

    void devolver() {
        emprestado = null;
        seguindo = false;
        Reino r = mundo().reinoDe(senhor.toString());
        if (r != null) {
            restrictTo(new BlockPos(r.x, r.y, r.z), 14);
            if (distanceToSqr(r.x, r.y, r.z) > 70 * 70) teleportTo(r.x + 2.5, r.y, r.z + 2.5);
        }
    }

    /** Quem ele segue e protege agora. */
    ServerPlayer guia() {
        return emprestado == null ? chefe() : getServer().getPlayerList().getPlayer(emprestado);
    }

    /** Vai até a pessoa e espera um pouco por ela. */
    void receber(ServerPlayer j) {
        visita = j;
        ateVisita = tickCount + 20 * 25;
    }

    // ---------------------------------------------------------------- quem é inimigo

    public boolean podeLutar() {
        return !rendido && !papel.pacato();
    }

    public boolean inimigo(LivingEntity e) {
        if (e == this || !e.isAlive() || !podeLutar() || dormindo()) return false;
        if (e instanceof Monster) return true;
        Mundo m = mundo();
        if (e instanceof Player p) {
            if (p.isCreative() || p.isSpectator()) return false;
            String id = p.getStringUUID();
            if (presa != null) return p.getUUID().equals(presa);
            if (traidor) return p.getUUID().equals(senhor);
            if (papel.bandido()) return m.fama(id).forca < 75;
            if (papel == Papel.ALIADO) return !p.getUUID().equals(senhor) && m.relacao(Mundo.chave(senhor.toString()), Mundo.chave(id)) == -1;
            // Acampamento lembra de quem atirou nele.
            if (doAcampamento()) return m.respeito(id, reino) <= -20;
            return papel.deReino() && m.hostil(reino, id);
        }
        if (e instanceof Maquina q) {
            if (q.deNinguem() || traidor) return false;
            // Bandido vê carro como vê quem está dentro dele.
            if (papel.bandido()) return q.getFirstPassenger() instanceof Player p && inimigo(p) || q.getFirstPassenger() instanceof Sobrevivente;
            return papel == Papel.ALIADO ? Maquina.guerra(m, "", senhor, q.reino, q.senhor) : papel.deReino() && Maquina.guerra(m, reino, null, q.reino, q.senhor);
        }
        if (!(e instanceof Sobrevivente o) || o.papel == Papel.PRISIONEIRO || o.papel == Papel.REFEM || o.rendido) return false;
        if (o.papel == Papel.REI && o.abrigado()) return false;
        if (papel.bandido() || o.papel.bandido()) return papel.bandido() != o.papel.bandido();
        if (papel == Papel.ALIADO) return o.papel == Papel.ALIADO ? !senhor.equals(o.senhor) && m.relacao(Mundo.chave(senhor.toString()), Mundo.chave(o.senhor.toString())) == -1
                : o.papel.deReino() && m.hostil(o.reino, senhor.toString());
        // Soldado luta com quem luta: morador, mercador e servo ficam fora da mira.
        if (!papel.deReino() || o.papel.deReino() && o.papel.pacato()) return false;
        if (o.papel == Papel.ALIADO) return m.hostil(reino, o.senhor.toString());
        return o.papel.deReino() && m.relacao(reino, o.reino) == -1;
    }

    /** Gente do mesmo lado: não vira alvo e a bala não acerta. */
    public boolean companheiro(LivingEntity e) {
        if ((e.getUUID().equals(senhor) || e.getUUID().equals(emprestado)) && !traidor) return true;
        if (e instanceof Maquina q) return !traidor && q.companheiro(this);
        return e instanceof Sobrevivente o && (papel.bandido() && o.papel.bandido() || doAcampamento() && reino.equals(o.reino) || papel.deReino() && o.papel.deReino() && o.reino.equals(reino)
                || papel == Papel.ALIADO && !traidor && senhor != null && senhor.equals(o.senhor) && !o.traidor);
    }

    /** O reino a que esta pessoa pertence, mesmo como aliada de quem manda nele. */
    private Reino casa() {
        if (papel == Papel.ALIADO) return senhor == null || traidor ? null : mundo().reinoDe(senhor.toString());
        return papel.deReino() ? mundo().reinos.get(reino) : null;
    }

    /** Serve à mesma bandeira que este jogador, ou é dele. */
    private boolean daCasaDe(ServerPlayer j) {
        if (papel == Papel.ALIADO && !traidor && j.getUUID().equals(senhor)) return true;
        Reino r = casa();
        return r != null && mundo().daCasa(j.getStringUUID(), r.id);
    }

    /** Matar gente da casa, ou erguer a mão contra o rei dela. No próprio reino, o dono faz o que quer. */
    private void traicao(ServerPlayer j) {
        Reino r = casa();
        String id = j.getStringUUID();
        if (r == null || r.dono.equals(id) || !daCasaDe(j)) return;
        Mundo m = mundo();
        m.trair(r.id, Mundo.chave(id));
        if (r.id.equals(m.servos.get(id))) {
            Exercito.recuar(j, m, "Você traiu quem mandava na tropa.");
            m.deixar(id);
        }
        Poder.anunciar(getServer(), j.getGameProfile().getName() + " traiu " + r.nome);
    }

    @Override
    public void setTarget(LivingEntity e) {
        // Quem leva a carga não para para brigar.
        if (sapador) e = null;
        if (e != null && !level().isClientSide) {
            // Só briga com inimigo, com quem o feriu, ou com quem o chefe está enfrentando.
            ServerPlayer j = papel == Papel.ALIADO || comandado() ? guia() : null;
            boolean motivo = inimigo(e) || e == getLastHurtByMob() || j != null && (e == j.getLastHurtByMob() || e == j.getLastHurtMob());
            // Empurrão entre gente da mesma casa não vira briga, nem os aliados terminam o que o chefe começou.
            if (motivo && !inimigo(e) && (e instanceof ServerPlayer x && daCasaDe(x) || j != null && e instanceof Sobrevivente o && o.papel != Papel.REI && o.daCasaDe(j))) motivo = false;
            if (!podeLutar() || companheiro(e) || !motivo) e = null;
        }
        super.setTarget(e);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Atirar(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(3, new Seguir(this));
        goalSelector.addGoal(3, new br.aquiaindacresce.obras.Construir(this));
        goalSelector.addGoal(5, new Moradores.Rotina(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75) {
            @Override
            public boolean canUse() {
                return !rendido && !vigia && papel != Papel.REI && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::inimigo));
    }

    /** Mantém distância e atira quando tem linha de visão. */
    private static final class Atirar extends Goal {
        private final Sobrevivente s;
        private int espera;

        Atirar(Sobrevivente s) {
            this.s = s;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return s.getTarget() != null && s.getTarget().isAlive() && s.getMainHandItem().getItem() instanceof Arma;
        }

        @Override
        public void stop() {
            s.setAggressive(false);
        }

        @Override
        public void start() {
            espera = 15;
            s.setAggressive(true);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity alvo = s.getTarget();
            if (alvo == null || !(s.getMainHandItem().getItem() instanceof Arma a)) return;
            s.getLookControl().setLookAt(alvo, 40, 40);
            double d = s.distanceTo(alvo);
            boolean ve = s.getSensing().hasLineOfSight(alvo);
            if (s.vigia) s.getNavigation().stop();
            else if (!ve || d > Math.min(a.f.alcance() * 0.75, 28)) s.getNavigation().moveTo(alvo, 1.05);
            else s.getNavigation().stop();
            if (--espera > 0 || !ve || d > a.f.alcance()) return;
            espera = Math.max(14, a.f.intervalo() + 12) + s.getRandom().nextInt(14);
            s.lookAt(alvo, 60, 60);
            Reino r = s.mundo().reinos.get(s.reino);
            float dano = (float) ((s.papel == Papel.REI ? 0.7 : 0.45) * (r == null ? 1 : r.ideologia.dano) * (1 + s.treino * 0.06));
            Arma.disparar((ServerLevel) s.level(), s, a.f, dano, 3.2 - s.treino * 0.15);
        }
    }

    /** Aliado e prisioneiro andam atrás do jogador. */
    private static final class Seguir extends Goal {
        private final Sobrevivente s;
        private int relogio, parado;
        private double perto;

        Seguir(Sobrevivente s) {
            this.s = s;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            ServerPlayer j = s.guia();
            return s.seguindo && !s.traidor && j != null && j.level() == s.level() && longe(j, 36);
        }

        @Override
        public boolean canContinueToUse() {
            ServerPlayer j = s.guia();
            return s.seguindo && j != null && longe(j, 9);
        }

        /** Para o servo leal, do outro lado da parede ainda é longe. */
        private boolean longe(ServerPlayer j, double limite) {
            double d = s.distanceToSqr(j);
            return d > limite || s.papel == Papel.SERVO_LEAL && d > 2 && !s.hasLineOfSight(j);
        }

        @Override
        public void start() {
            relogio = parado = 0;
            perto = Double.MAX_VALUE;
        }

        @Override
        public void tick() {
            ServerPlayer j = s.guia();
            if (j == null || s.isPassenger() || relogio-- > 0) return;
            relogio = 10;
            // Quem está tramando algo demora a obedecer. É um dos sinais.
            Reino r = s.mundo().reinoDe(j.getStringUUID());
            boolean enrola = s.papel == Papel.ALIADO && s.lealdade.risco(r == null ? Ideologia.COMERCIO : r.ideologia) > 40;
            s.getNavigation().moveTo(j, enrola ? 0.8 : 1.2);
            // O servo leal dá um jeito: porta fechada, escada ou muro no caminho não o deixam para trás.
            double d = s.distanceToSqr(j);
            if (d < perto - 1) {
                perto = d;
                parado = 0;
            } else parado++;
            if ((d > 40 * 40 || s.papel == Papel.SERVO_LEAL && parado >= 4) && (j.onGround() || !s.level().noCollision(j, j.getBoundingBox().move(0, -0.6, 0)))) s.teleportTo(j.getX(), j.getY(), j.getZ());
        }
    }

    // ---------------------------------------------------------------- vida

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (visita != null && tickCount % 10 == 0) {
            if (tickCount > ateVisita || !visita.isAlive() || visita.level() != level() || distanceToSqr(visita) > 60 * 60) visita = null;
            else if (distanceToSqr(visita) > 9) getNavigation().moveTo(visita, 1.15);
            else getNavigation().stop();
        }
        if (tickCount % 40 != 0) return;
        if (papel == Papel.REI) {
            boolean dorme = dormindo();
            if (dorme) getLookControl().setLookAt(getX() + getLookAngle().x, getY(), getZ() + getLookAngle().z);
            if (dorme != isCustomNameVisible()) {
                setCustomNameVisible(dorme);
                Reino r = mundo().reinos.get(reino);
                if (r != null) setCustomName(Component.literal(r.rei + (dorme ? ", dormindo" : "")));
            }
        }
        // Quem viu o inimigo há mais de um instante já gritou.
        if (papel.deReino() && getTarget() instanceof ServerPlayer x && !traidor && getSensing().hasLineOfSight(x)) {
            Reino r = mundo().reinos.get(reino);
            if (r != null && !r.novo() && mundo().hostil(reino, x.getStringUUID())) Vigilancia.alarme((net.minecraft.server.level.ServerLevel) level(), mundo(), r, x);
        }
        if (rendido && getHealth() > getMaxHealth() * 0.6F) rendido = false;
        if (tickCount % 200 == 0 && getTarget() == null) heal(1);
        acompanharEra();
        if (senhor == null) return;
        ServerPlayer j = guia();
        if (emprestado != null) {
            Reino r = mundo().reinoDe(senhor.toString());
            if (j == null || r == null || mundo().servindo(emprestado.toString()) != r || mundo().acesso(emprestado.toString(), r.id).soldados == 0) {
                devolver();
                return;
            }
        }
        if (papel == Papel.SERVO_LEAL && j == null) {
            voltarAoPosto();
            return;
        }
        if (comandado() && !tropa) {
            Reino r = mundo().reinos.get(reino);
            boolean manda = j != null && r != null && (r.dono.equals(j.getStringUUID()) || r == mundo().servindo(j.getStringUUID()));
            if (!manda) {
                voltarAoPosto();
                return;
            }
        }
        if ((papel == Papel.ALIADO || comandado()) && !traidor && getTarget() == null && j != null && distanceToSqr(j) < 900) {
            LivingEntity e = j.getLastHurtByMob() != null ? j.getLastHurtByMob() : j.getLastHurtMob();
            if (e != null && e.isAlive() && j.tickCount - Math.max(j.getLastHurtByMobTimestamp(), j.getLastHurtMobTimestamp()) < 200) setTarget(e);
        }
        long dia = level().getDayTime() / 24000L;
        if (ultimoDia < 0) ultimoDia = dia;
        if (papel == Papel.ALIADO && !traidor) {
            // Com quartel no reino, quem está em casa treina mesmo longe do boneco.
            if (tickCount % 2400 == 1200) {
                Reino casa = senhor == null ? null : mundo().reinoDe(senhor.toString());
                if (casa != null && treino < br.aquiaindacresce.poder.Predio.treino(casa.tamanho(br.aquiaindacresce.poder.Predio.QUARTEL)) && casa.contem(getX(), getZ())) treinar();
            }
            if (tickCount % 1200 == 0 && treino < 10 && perto(br.aquiaindacresce.maquinas.Blocos.BONECO.get(), 7)) treinar();
            if (dia != ultimoDia) {
                ultimoDia = dia;
                diaDeAliado();
            }
        } else if (papel == Papel.PRISIONEIRO && dia != ultimoDia) {
            ultimoDia = dia;
            diaDePrisioneiro();
        }
    }

    public boolean perto(net.minecraft.world.level.block.Block b, int r) {
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-r, -2, -r), blockPosition().offset(r, 3, r))) if (level().getBlockState(p).is(b)) return true;
        return false;
    }

    private void treinar() {
        treino++;
        vestirCorpo(fisico());
        swing(InteractionHand.MAIN_HAND);
        ServerPlayer j = chefe();
        if (j != null && (treino == 5 || treino == 10)) j.sendSystemMessage(Component.literal(nomeCurto() + (treino == 10 ? " virou um soldado de elite" : " está pegando jeito no treino")));
    }

    private void diaDeAliado() {
        Mundo m = mundo();
        String id = senhor.toString();
        Reino r = m.reinoDe(id);
        ServerPlayer j = chefe();
        boolean comeu = r != null ? r.comida > 0 : j != null && distanceToSqr(j) < 900 && br.aquiaindacresce.armas.Bolso.tirar(j, Itens.RACAO.get(), 1);
        Ideologia i = r == null ? Ideologia.COMERCIO : r.ideologia;
        lealdade.dia(comeu, i, m.fama(id));
        if (r != null) r.tensao = (r.tensao * 3 + lealdade.risco(i)) / 4;
        if (lealdade.trai(i, getRandom().nextDouble())) {
            if (j != null && distanceToSqr(j) < 80 * 80) trairAgora(j);
            else {
                if (r != null) r.forca = Math.max(0, r.forca - 1);
                soltar(Papel.SAQUEADOR);
            }
            return;
        }
        if (j == null || lealdade.risco(i) < 35 || getRandom().nextInt(3) != 0) return;
        String n = nomeCurto();
        j.sendSystemMessage(Component.literal(switch (getRandom().nextInt(4)) {
            case 0 -> n + " parou de falar quando você chegou perto.";
            case 1 -> "Ninguém sabe onde " + n + " passou a noite.";
            case 2 -> n + " está contando quantas balas você tem.";
            default -> "Você ouviu " + n + " cochichando com alguém.";
        }).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    public void trairAgora(ServerPlayer j) {
        traidor = true;
        senhor = j.getUUID();
        seguindo = false;
        setTarget(j);
        j.sendSystemMessage(Component.literal(nomeCurto() + " se voltou contra você!").withStyle(net.minecraft.ChatFormatting.RED));
    }

    private void diaDePrisioneiro() {
        ServerPlayer j = chefe();
        boolean cela = perto(Blocks.IRON_BARS, 5);
        lealdade.medo = Math.min(100, lealdade.medo + 8);
        if (!cela && !seguindo || !cela && getRandom().nextInt(3) == 0) {
            if (getRandom().nextInt(2) == 0) {
                if (j != null) j.sendSystemMessage(Component.literal(nomeCurto() + " fugiu. Prisioneiro sem grade não fica.").withStyle(net.minecraft.ChatFormatting.YELLOW));
                soltar(Papel.SAQUEADOR);
                return;
            }
        }
        Reino r = mundo().reinoDe(senhor.toString());
        if (r != null && cela) r.sucata += 6;
    }

    // ---------------------------------------------------------------- dano e morte

    /** Jogador responsável por um dano, direto ou por ordem dada a um aliado. */
    public static ServerPlayer culpado(DamageSource d) {
        Entity e = d.getEntity();
        if (e instanceof ServerPlayer j) return j;
        return e instanceof Sobrevivente s && s.papel == Papel.ALIADO && !s.traidor ? s.chefe() : null;
    }

    @Override
    public boolean hurt(DamageSource d, float v) {
        if (emBatalha && !(d.getEntity() instanceof ServerPlayer) && !d.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) v *= 0.3F;
        var caca = !level().isClientSide && isAlive() && !d.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) ? Rivalidade.de(this) : null;
        if (caca != null) {
            v *= (float) caca.couro(Rivalidade.marca(d));
            // Enquanto tiver para onde correr, nenhum golpe é o último.
            boolean foi = super.hurt(d, caca.foge() ? Math.min(v, Math.max(0.5F, getHealth() - 0.5F)) : v);
            if (foi && isAlive() && caca.foge() && getHealth() < getMaxHealth() * 0.25F) Rivalidade.fugir(this, d);
            return foi;
        }
        if (!level().isClientSide && pelasCostas(d)) {
            // Uma lâmina no escuro resolve sem barulho.
            boolean foi = super.hurt(d, 400);
            if (foi && d.getEntity() instanceof ServerPlayer k) k.displayClientMessage(Component.literal(isAlive() ? "Ele reagiu!" : "Golpe silencioso").withStyle(net.minecraft.ChatFormatting.DARK_GREEN), true);
            return foi;
        }
        // Bicho, infectado e bala perdida não deixam o reino sem mercador.
        if (!level().isClientSide && atende() && culpado(d) == null && !d.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (!level().isClientSide && abrigado() && !d.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            ServerPlayer k = d.getEntity() instanceof ServerPlayer x ? x : culpado(d);
            if (k == null || !mundo().deDentro(k.getStringUUID(), reino)) {
                if (k != null) {
                    Reino r = mundo().reinos.get(reino);
                    k.displayClientMessage(Component.literal(r.rei + " está protegido. Derrube os canhões de defesa: " + mundo().canhoes(r, level().getGameTime()) + " de " + r.defesas + " de pé").withStyle(net.minecraft.ChatFormatting.RED), true);
                    // Atirar no rei é guerra, mesmo que a bala não chegue.
                    if (daCasaDe(k)) traicao(k);
                    else if (!mundo().hostil(reino, k.getStringUUID())) mundo().mudarRespeito(k.getStringUUID(), reino, -25);
                }
                return false;
            }
        }
        boolean ok = super.hurt(d, v);
        if (!ok || level().isClientSide || !isAlive()) return ok;
        ServerPlayer j = culpado(d);
        if (j == null) return true;
        Mundo m = mundo();
        String id = j.getStringUUID();
        if (daCasaDe(j)) {
            // Pancada em gente da casa é só pancada. No rei, uma já basta.
            if (papel == Papel.REI) traicao(j);
            else j.displayClientMessage(Component.literal(nomeCurto() + ": Ei! Estamos do mesmo lado.").withStyle(net.minecraft.ChatFormatting.YELLOW), true);
            return true;
        }
        if (papel.deReino() && !ofendido && !m.hostil(reino, id)) {
            ofendido = true;
            m.mudarRespeito(id, reino, -25);
        }
        if (doAcampamento() && !ofendido) {
            ofendido = true;
            m.mudarRespeito(id, reino, -25);
        }
        // Quase morto e com medo, larga a arma.
        if (papel != Papel.REI && podeLutar() && !traidor && getHealth() < getMaxHealth() * 0.3F && m.pesoDoMedo(id) + getRandom().nextInt(60) > 45) {
            rendido = true;
            setTarget(null);
            getNavigation().stop();
            j.displayClientMessage(Component.literal(nomeCurto() + " se rendeu"), true);
        }
        return true;
    }

    @Override
    public void die(DamageSource d) {
        boolean antes = isDeadOrDying() && dead;
        super.die(d);
        if (antes || level().isClientSide) return;
        if (papel != Papel.REI && culpado(d) instanceof ServerPlayer j) traicao(j);
        if (rival) Rivalidade.morreu(this, d);
        Frente.morreu(this, culpado(d));
        Poder.morreu(this, culpado(d), d.getEntity());
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel n, DamageSource d, boolean recente) {
        super.dropCustomDeathLoot(n, d, recente);
        var a = getRandom();
        if (papel == Papel.REI) {
            spawnAtLocation(Armas.FICHA.get().getDefaultInstance().copyWithCount(20 + a.nextInt(20)));
            spawnAtLocation(new ItemStack(Diversos.PEDACO_DE_MAPA.get()));
            spawnAtLocation(new ItemStack(Armas.PECA.get(), 3));
        } else if (a.nextInt(2) == 0) spawnAtLocation(new ItemStack(Armas.FICHA.get(), 1 + a.nextInt(4)));
        // O que o morto vestia é o que há para vestir os seus.
        if (papel == Papel.SOLDADO) for (EquipmentSlot e : EquipmentSlot.values()) if (e.isArmor() && !getItemBySlot(e).isEmpty() && a.nextInt(100) < 8) {
            ItemStack p = getItemBySlot(e).copy();
            p.setDamageValue((int) (p.getMaxDamage() * (0.3 + a.nextDouble() * 0.5)));
            spawnAtLocation(p);
        }
        if (papel == Papel.CHEFE) {
            spawnAtLocation(new ItemStack(Armas.FICHA.get(), 12 + a.nextInt(14)));
            spawnAtLocation(new ItemStack(Armas.PECA.get(), 1 + a.nextInt(2)));
        }
        // Munição é rara: só às vezes sobra alguma no corpo.
        if (getMainHandItem().getItem() instanceof Arma arma && a.nextInt(papel == Papel.REI ? 1 : 8) == 0)
            spawnAtLocation(new ItemStack(arma.municao.get(), 1 + a.nextInt(papel == Papel.REI ? 12 : 2)));
        if (a.nextInt(6) == 0) spawnAtLocation(new ItemStack(Itens.TRAPO.get(), 1 + a.nextInt(2)));
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand mao) {
        if (mao != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(p instanceof ServerPlayer j)) return InteractionResult.SUCCESS;
        ItemStack item = j.getItemInHand(mao);
        if (item.is(Diversos.ALGEMA.get()) && !rival && papel != Papel.REI && papel != Papel.PRISIONEIRO && papel != Papel.REFEM && papel != Papel.PERDIDO && papel != Papel.ALIADO) {
            if (rendido || getHealth() < getMaxHealth() * 0.35F) {
                item.shrink(1);
                prender(j);
                j.sendSystemMessage(Component.literal(nomeCurto() + " agora é seu prisioneiro. Prenda perto de grades de ferro."));
            } else j.displayClientMessage(Component.literal("Ele ainda tem força para resistir"), true);
            return InteractionResult.CONSUME;
        }
        if (papel == Papel.ALIADO && j.getUUID().equals(senhor) && !traidor && (item.getItem() instanceof Arma || item.getItem() instanceof net.minecraft.world.item.SwordItem)) {
            ItemStack velha = getMainHandItem().copy();
            setItemSlot(EquipmentSlot.MAINHAND, item.copyWithCount(1));
            setDropChance(EquipmentSlot.MAINHAND, 1);
            item.shrink(1);
            if (!velha.isEmpty() && !j.getInventory().add(velha)) j.drop(velha, false);
            return InteractionResult.CONSUME;
        }
        if (papel == Papel.ALIADO && j.getUUID().equals(senhor) && !traidor && item.getItem() instanceof net.minecraft.world.item.ArmorItem couro) {
            EquipmentSlot onde = couro.getEquipmentSlot();
            ItemStack velha = getItemBySlot(onde).copy();
            setItemSlot(onde, item.copyWithCount(1));
            setDropChance(onde, 1);
            item.shrink(1);
            if (!velha.isEmpty() && !j.getInventory().add(velha)) j.drop(velha, false);
            return InteractionResult.CONSUME;
        }
        if (traidor || inimigo(j)) return InteractionResult.PASS;
        getNavigation().stop();
        Dialogos.abrir(j, this);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return presa == null && papel != Papel.ALIADO && papel != Papel.PRISIONEIRO && papel != Papel.PERDIDO && !(tropa && seguindo) && Populacao.vaga(this).isEmpty();
    }

    /** Quem tem lugar fixo não vai para o save: volta ao lugar dele quando alguém se aproxima. */
    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && !tropa && Populacao.vaga(this).isEmpty();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    // ---------------------------------------------------------------- dados

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(PELE, 5);
        b.define(FISICO, 0);
        b.define(JEITO, 0);
        b.define(MARCAS, -1);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Papel", papel.name());
        t.putString("Reino", reino);
        t.putBoolean("Vigia", vigia);
        if (emprestado != null) t.putUUID("Emprestado", emprestado);
        if (senhor != null) t.putUUID("Senhor", senhor);
        t.putIntArray("Lealdade", new int[] {lealdade.medo, lealdade.ambicao, lealdade.fome});
        t.putBoolean("Seguindo", seguindo);
        t.putBoolean("Traidor", traidor);
        t.putInt("Treino", treino);
        t.putInt("Era", era);
        t.putBoolean("Construtor", construtor);
        t.putInt("Oficio", oficio);
        if (emprego != null) t.putString("Emprego", emprego.name());
        t.putInt("Pele", pele());
        t.putInt("Fisico", entityData.get(FISICO));
        t.putInt("Jeito", jeito());
        t.putDouble("VidaBase", vidaBase);
        t.putLong("UltimoDia", ultimoDia);
        if (hasRestriction()) {
            t.putLong("Posto", getRestrictCenter().asLong());
            t.putInt("RaioPosto", (int) getRestrictRadius());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (!t.contains("Papel")) return;
        papel = Papel.valueOf(t.getString("Papel"));
        reino = t.getString("Reino");
        vigia = t.getBoolean("Vigia");
        emprestado = t.hasUUID("Emprestado") ? t.getUUID("Emprestado") : null;
        senhor = t.hasUUID("Senhor") ? t.getUUID("Senhor") : null;
        int[] l = t.getIntArray("Lealdade");
        if (l.length == 3) {
            lealdade.medo = l[0];
            lealdade.ambicao = l[1];
            lealdade.fome = l[2];
        }
        seguindo = t.getBoolean("Seguindo");
        traidor = t.getBoolean("Traidor");
        treino = t.getInt("Treino");
        era = t.getInt("Era");
        construtor = t.getBoolean("Construtor");
        oficio = t.getInt("Oficio");
        emprego = t.contains("Emprego") ? br.aquiaindacresce.poder.Predio.valueOf(t.getString("Emprego")) : null;
        entityData.set(PELE, t.getInt("Pele"));
        // Quem foi salvo antes destas aparências ganha uma fixa, tirada da própria identidade.
        int sorte = getUUID().hashCode() >>> 4;
        entityData.set(JEITO, t.contains("Jeito") ? t.getInt("Jeito") : sorte);
        if (t.contains("VidaBase")) vidaBase = t.getDouble("VidaBase");
        if (t.contains("Fisico")) entityData.set(FISICO, t.getInt("Fisico"));
        else vestirCorpo(Fisico.sortear(sorte));
        ultimoDia = t.getLong("UltimoDia");
        if (t.contains("Posto")) restrictTo(BlockPos.of(t.getLong("Posto")), t.getInt("RaioPosto"));
    }
}
