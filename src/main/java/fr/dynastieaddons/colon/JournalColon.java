package fr.dynastieaddons.colon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class JournalColon {
    public static final int JOURNAL_MAX = 40;
    public static final int HUMEUR_MAX = 100;
    public static final MapCodec<JournalColon> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.optionalFieldOf("humeur", 50).forGetter(d -> d.humeur),
            Codec.STRING.listOf().optionalFieldOf("journal", List.of()).forGetter(d -> d.journal),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("relations", Map.of()).forGetter(d -> d.relations),
            Codec.STRING.optionalFieldOf("conjoint", "").forGetter(d -> d.conjoint),
            Codec.STRING.listOf().optionalFieldOf("parents", List.of()).forGetter(d -> d.parents),
            Codec.STRING.listOf().optionalFieldOf("enfants", List.of()).forGetter(d -> d.enfants),
            Codec.LONG.optionalFieldOf("dernier_enfant", -1L).forGetter(d -> d.dernierEnfant),
            Codec.STRING.optionalFieldOf("genre", "").forGetter(d -> d.genre),
            Codec.BOOL.optionalFieldOf("enfant", false).forGetter(d -> d.enfant),
            Codec.LONG.optionalFieldOf("naissance", 0L).forGetter(d -> d.naissance)
    ).apply(i, (humeur, journal, relations, conjoint, parents, enfants, dernierEnfant, genre, enfant, naissance) -> {
        JournalColon d = new JournalColon();
        d.humeur = borner(humeur, 0, HUMEUR_MAX);
        d.journal.addAll(journal);
        while (d.journal.size() > JOURNAL_MAX) {
            d.journal.remove(0);
        }
        d.relations.putAll(relations);
        d.conjoint = conjoint;
        d.parents.addAll(parents);
        d.enfants.addAll(enfants);
        d.dernierEnfant = dernierEnfant;
        d.genre = genre;
        d.enfant = enfant;
        d.naissance = naissance;
        return d;
    }));

    public int humeur = 50;
    public final List<String> journal = new ArrayList<>();
    public final Map<String, Integer> relations = new HashMap<>();
    public String conjoint = "";
    public final List<String> parents = new ArrayList<>();
    public final List<String> enfants = new ArrayList<>();
    public long dernierEnfant = -1L;
    public String genre = "";
    public boolean enfant = false;
    public long naissance = 0L;

    public void ajouterJournal(long jour, String texte) {
        journal.add("Jour " + jour + " : " + texte);
        while (journal.size() > JOURNAL_MAX) {
            journal.remove(0);
        }
    }

    public void modifierHumeur(int delta) {
        humeur = borner(humeur + delta, 0, HUMEUR_MAX);
    }

    public int relation(UUID autre) {
        return relations.getOrDefault(autre.toString(), 0);
    }

    public void modifierRelation(UUID autre, int delta) {
        String cle = autre.toString();
        int valeur = borner(relation(autre) + delta, -100, 100);
        if (valeur == 0) {
            relations.remove(cle);
        } else {
            relations.put(cle, valeur);
        }
    }

    public boolean estMarie() {
        return !conjoint.isEmpty();
    }

    public void marier(UUID autre) {
        conjoint = autre.toString();
    }

    public void divorcer() {
        conjoint = "";
    }

    public void ajouterParent(UUID parent) {
        ajouterSiAbsent(parents, parent);
    }

    public void ajouterEnfant(UUID enfant) {
        ajouterSiAbsent(enfants, enfant);
    }

    public boolean estLieParSang(UUID propreUuid, UUID autreUuid, JournalColon autre) {
        String moi = propreUuid.toString();
        String autreId = autreUuid.toString();
        if (parents.contains(autreId) || enfants.contains(autreId)
                || autre.parents.contains(moi) || autre.enfants.contains(moi)) {
            return true;
        }
        return parents.stream().anyMatch(autre.parents::contains);
    }

    public boolean estMajeur() {
        return !enfant;
    }

    private static void ajouterSiAbsent(List<String> liste, UUID uuid) {
        String cle = uuid.toString();
        if (!liste.contains(cle)) {
            liste.add(cle);
        }
    }

    private static int borner(int valeur, int min, int max) {
        return Math.max(min, Math.min(max, valeur));
    }
}
