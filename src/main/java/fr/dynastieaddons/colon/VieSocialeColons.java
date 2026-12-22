package fr.dynastieaddons.colon;

import fr.dynastie.colonie.Colonie;
import fr.dynastie.colonie.DynastieData;
import fr.dynastie.colonie.Metier;
import fr.dynastie.colonie.Simulation;
import fr.dynastie.entite.Colon;
import fr.dynastieaddons.DynastieAddons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = DynastieAddons.MODID)
public final class VieSocialeColons {
    private static final int PERIODE = 1200;
    private static final int PORTEE = 16;
    private static final long JOUR = 24000L;

    private VieSocialeColons() {
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long temps = server.overworld().getGameTime();
        if (temps % PERIODE != 0) {
            return;
        }
        ServerLevel level = server.overworld();
        RandomSource random = level.getRandom();
        long jour = Simulation.jour(temps);
        DynastieData data = DynastieData.get(server);
        for (Colonie colonie : data.toutes()) {
            if (colonie.centre == null) {
                continue;
            }
            List<Colon> colons = new ArrayList<>(level.getEntitiesOfClass(Colon.class,
                    new AABB(colonie.centre).inflate(colonie.rayonVie(), 64, colonie.rayonVie()),
                    c -> c.getColonieId() == colonie.id && c.isAlive() && !c.estVagabond() && !c.estSoudard()));
            if (colons.isEmpty()) {
                continue;
            }
            for (Colon colon : colons) {
                JournalColon d = JournalColons.donnees(colon);
                if (d.enfant && temps - d.naissance >= 2 * JOUR) {
                    d.enfant = false;
                    d.ajouterJournal(jour, "J'ai grandi et je peux maintenant trouver ma place dans la colonie.");
                    d.modifierHumeur(5);
                }
                if (random.nextInt(4) == 0) {
                    observer(colon, d, random, jour);
                }
            }
            for (int i = 0; i < colons.size(); i++) {
                for (int j = i + 1; j < colons.size(); j++) {
                    Colon a = colons.get(i);
                    Colon b = colons.get(j);
                    if (a.distanceToSqr(b) > PORTEE * PORTEE || random.nextInt(3) != 0) {
                        continue;
                    }
                    converser(a, b, random, jour);
                }
            }
            if (temps % JOUR == 0) {
                List<Colon[]> naissances = new ArrayList<>();
                for (int i = 0; i < colons.size(); i++) {
                    for (int j = i + 1; j < colons.size(); j++) {
                        Colon a = colons.get(i);
                        Colon b = colons.get(j);
                        JournalColon da = JournalColons.donnees(a);
                        JournalColon db = JournalColons.donnees(b);
                        if (da.estMarie() && da.conjoint.equals(b.getUUID().toString())
                                && db.estMarie() && db.conjoint.equals(a.getUUID().toString())) {
                            if (da.dernierEnfant != jour && db.dernierEnfant != jour
                                    && colonie.populationTotale() < Simulation.capacite(colonie)
                                    && random.nextInt(6) == 0) {
                                naissances.add(new Colon[]{a, b});
                            }
                        } else if (!da.estMarie() && !db.estMarie() && da.estMajeur() && db.estMajeur()
                                && !da.estLieParSang(a.getUUID(), b.getUUID(), db)
                                && da.relation(b.getUUID()) >= 80 && random.nextInt(4) == 0) {
                            marier(colonie, a, b, da, db, jour);
                        }
                    }
                }
                for (Colon[] couple : naissances) {
                    naitre(colonie, couple[0], couple[1], jour);
                }
            }
        }
    }

    private static void observer(Colon colon, JournalColon d, RandomSource random, long jour) {
        boolean positif = random.nextBoolean();
        String metier = colon.getMetier().nom.toLowerCase();
        String texte;
        if (positif) {
            texte = switch (random.nextInt(4)) {
                case 0 -> "J'ai bien travaillé comme " + metier + " aujourd'hui.";
                case 1 -> "Ma colonie avance et je me sens utile.";
                case 2 -> "J'ai trouvé un moment calme près de chez moi.";
                default -> "Je suis fier de faire partie de cette communauté.";
            };
            d.modifierHumeur(2);
        } else {
            texte = switch (random.nextInt(4)) {
                case 0 -> "Je manque d'énergie en ce moment.";
                case 1 -> "Le travail me semble plus difficile aujourd'hui.";
                case 2 -> "J'aimerais avoir plus de temps pour moi.";
                default -> "Je me sens un peu seul dans la colonie.";
            };
            d.modifierHumeur(-2);
        }
        d.ajouterJournal(jour, texte);
    }

    private static void converser(Colon a, Colon b, RandomSource random, long jour) {
        JournalColon da = JournalColons.donnees(a);
        JournalColon db = JournalColons.donnees(b);
        int delta = random.nextInt(7) - 2;
        da.modifierRelation(b.getUUID(), delta);
        db.modifierRelation(a.getUUID(), delta);
        int emotion = delta >= 0 ? 2 : -2;
        da.modifierHumeur(emotion);
        db.modifierHumeur(emotion);
        String phrase = delta >= 0
                ? "Nous avons bien discuté et pris du plaisir à nous voir."
                : "Notre discussion était tendue et je ne me sens pas bien.";
        da.ajouterJournal(jour, "J'ai discuté avec " + b.getPrenom() + " : " + phrase);
        db.ajouterJournal(jour, "J'ai discuté avec " + a.getPrenom() + " : " + phrase);
        if (delta >= 0) {
            da.ajouterJournal(jour, "Je me sens content après cet échange avec " + b.getPrenom() + ".");
            db.ajouterJournal(jour, "Je me sens content après cet échange avec " + a.getPrenom() + ".");
        } else {
            da.ajouterJournal(jour, "Je me sens triste après notre discussion avec " + b.getPrenom() + ".");
            db.ajouterJournal(jour, "Je me sens triste après notre discussion avec " + a.getPrenom() + ".");
        }
    }

    private static void marier(Colonie colonie, Colon a, Colon b, JournalColon da, JournalColon db, long jour) {
        da.marier(b.getUUID());
        db.marier(a.getUUID());
        da.modifierRelation(b.getUUID(), 10);
        db.modifierRelation(a.getUUID(), 10);
        da.modifierHumeur(15);
        db.modifierHumeur(15);
        da.ajouterJournal(jour, "Notre mariage avec " + b.getPrenom() + " a été célébré.");
        db.ajouterJournal(jour, "Notre mariage avec " + a.getPrenom() + " a été célébré.");
        colonie.noter(jour, a.getPrenom() + " et " + b.getPrenom() + " se sont mariés");
        DynastieData.get(a.level().getServer()).setDirty();
    }

    private static void naitre(Colonie colonie, Colon a, Colon b, long jour) {
        if (colonie.populationTotale() >= Simulation.capacite(colonie)) {
            return;
        }
        JournalColon da = JournalColons.donnees(a);
        JournalColon db = JournalColons.donnees(b);
        if (!a.isAlive() || !b.isAlive() || !da.estMarie() || !db.estMarie()
                || !da.conjoint.equals(b.getUUID().toString()) || !db.conjoint.equals(a.getUUID().toString())
                || da.dernierEnfant == jour || db.dernierEnfant == jour) {
            return;
        }
        ServerLevel level = (ServerLevel) a.level();
        Colon enfant = Simulation.faireApparaitre(level, colonie, Metier.SANS_METIER);
        if (enfant == null) {
            return;
        }
        colonie.ajouterPop(Metier.SANS_METIER, 1);
        DynastieData.get(level.getServer()).setDirty();
        JournalColon de = JournalColons.donnees(enfant);
        de.enfant = true;
        de.naissance = level.getGameTime();
        de.genre = level.getRandom().nextBoolean() ? "fils" : "fille";
        de.ajouterParent(a.getUUID());
        de.ajouterParent(b.getUUID());
        da.ajouterEnfant(enfant.getUUID());
        db.ajouterEnfant(enfant.getUUID());
        da.dernierEnfant = jour;
        db.dernierEnfant = jour;
        String designation = de.genre.equals("fille") ? "la fille" : "le fils";
        de.ajouterJournal(jour, "Je suis " + designation + " de " + a.getPrenom() + " et de " + b.getPrenom() + ".");
        da.ajouterJournal(jour, "Notre " + de.genre + " " + enfant.getPrenom() + " est né.");
        db.ajouterJournal(jour, "Notre " + de.genre + " " + enfant.getPrenom() + " est né.");
        da.modifierHumeur(10);
        db.modifierHumeur(10);
        colonie.noter(jour, a.getPrenom() + " et " + b.getPrenom() + " ont eu un " + de.genre);
    }
}
