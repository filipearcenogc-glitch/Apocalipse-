package br.aquiaindacresce.poder;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Guarda o {@link Mundo} junto com o save. */
public final class Estado extends SavedData {
    public final Mundo mundo;

    private Estado(Mundo m) {
        mundo = m;
    }

    private static Estado ler(CompoundTag t, HolderLookup.Provider r) {
        ListTag l = t.getList("linhas", Tag.TAG_STRING);
        List<String> linhas = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) linhas.add(l.getString(i));
        return new Estado(Mundo.ler(linhas));
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        ListTag l = new ListTag();
        for (String s : mundo.salvar()) l.add(StringTag.valueOf(s));
        t.put("linhas", l);
        return t;
    }

    /** Quem pega o mundo pode mudá-lo, então ele é sempre marcado para salvar. */
    public static Mundo de(MinecraftServer s) {
        Estado e = s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<Estado>(() -> new Estado(Mundo.inicial()), Estado::ler), "aqui_ainda_cresce_poder");
        e.setDirty();
        return e.mundo;
    }
}
