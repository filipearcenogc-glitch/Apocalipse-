package br.aquiaindacresce.mundo;

/** Paleta de blocos usada pelo gerador. Não depende do Minecraft, para poder ser testada fora do jogo. */
public enum Bloco {
    AR("minecraft:air", 0),
    ROCHA_MATRIZ("minecraft:bedrock", 0x333333),
    PEDRA("minecraft:stone", 0x7D7D7D),
    ARDOSIA("minecraft:deepslate", 0x505053),
    TERRA("minecraft:dirt", 0x866043),
    GRAMA("minecraft:grass_block", 0x6E8B4A),
    PODZOL("minecraft:podzol", 0x5B4121),
    TERRA_SECA("minecraft:coarse_dirt", 0x77553B),
    AREIA("minecraft:sand", 0xDBCFA3),
    CASCALHO("minecraft:gravel", 0x837F7E),
    NEVE("minecraft:snow_block", 0xEDF3F4),
    AGUA("minecraft:water", 0x5E7F35),
    BASALTO("minecraft:smooth_basalt", 0x48484E),
    MAGMA("minecraft:magma_block", 0x8E3F1F),
    CARVAO("minecraft:coal_ore", 0x555555),
    FERRO("minecraft:iron_ore", 0x88776B),
    COBRE("minecraft:copper_ore", 0x7C7D78),
    OURO("minecraft:deepslate_gold_ore", 0x73674E),
    REDSTONE("minecraft:deepslate_redstone_ore", 0x684848),
    DIAMANTE("minecraft:deepslate_diamond_ore", 0x536A6A),
    CINZA("aqui_ainda_cresce:cinza", 0x5A5450),
    ASFALTO("aqui_ainda_cresce:asfalto_rachado", 0x37383B),
    CONCRETO("aqui_ainda_cresce:concreto_rachado", 0x99968F),
    SUCATA("aqui_ainda_cresce:sucata", 0x7A5238),
    CHAPA("aqui_ainda_cresce:chapa_enferrujada", 0x8F6A4E),
    RESIDUO("aqui_ainda_cresce:residuo_radioativo", 0x9BE04A),
    FOGUEIRA("aqui_ainda_cresce:fogueira_mundial", 0xFF7A1E),
    TRONO("aqui_ainda_cresce:trono", 0x8A2A22),
    FLOR("minecraft:poppy", 0xD03020),
    TRIGO("minecraft:wheat[age=7]", 0xC9A84A),
    TERRA_ARADA("minecraft:farmland[moisture=7]", 0x4A2F1C),
    GRADE_X("minecraft:iron_bars[east=true,west=true]", 0x8A8C90),
    GRADE_Z("minecraft:iron_bars[north=true,south=true]", 0x8A8C90),
    BONECO("aqui_ainda_cresce:boneco_de_treino", 0xC4A454),
    TIJOLO("minecraft:bricks", 0x96614F),
    PEDREGULHO("minecraft:cobblestone", 0x7F7F7F),
    TIJOLO_PEDRA("minecraft:cracked_stone_bricks", 0x767676),
    VIDRO("minecraft:gray_stained_glass", 0x4C5560),
    TRONCO("minecraft:spruce_log", 0x3A2510),
    TRONCO_CARVALHO("minecraft:oak_log", 0x6D5533),
    TRONCO_MORTO("minecraft:stripped_dark_oak_log", 0x4A3929),
    TABUA("minecraft:spruce_planks", 0x735531),
    TABUA_CARVALHO("minecraft:oak_planks", 0xA2834F),
    FOLHA("minecraft:oak_leaves[persistent=true]", 0x4C6B2C),
    PINHO("minecraft:spruce_leaves[persistent=true]", 0x3E5A3C),
    FENO("minecraft:hay_block", 0xA68B0C),
    CONCRETO_PRETO("minecraft:black_concrete", 0x080A0F),
    CARRO_VERMELHO("minecraft:red_terracotta", 0x8F3D2E),
    CARRO_AZUL("minecraft:cyan_terracotta", 0x575B5B),
    CARRO_AMARELO("minecraft:yellow_terracotta", 0xBA8523),
    BARRIL("minecraft:barrel[facing=up]", 0x86643A),
    ESCADA("minecraft:ladder[facing=south]", 0x7C6036),
    TOCHA("minecraft:lantern", 0xF0B060),
    OSSO("minecraft:bone_block", 0xE5E1CF),
    LA_VERMELHA("minecraft:red_wool", 0xA02722),
    FERRO_BLOCO("minecraft:iron_block", 0xDCDCDC),
    CAPIM("minecraft:short_grass", 0x6E8B4A),
    ARBUSTO_MORTO("minecraft:dead_bush", 0x6B4F29);

    public final String id;
    public final int cor;

    Bloco(String id, int cor) {
        this.id = id;
        this.cor = cor;
    }
}
