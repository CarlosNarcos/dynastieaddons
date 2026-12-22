package fr.dynastieaddons.colon;

import fr.dynastie.colonie.Colonie;
import fr.dynastie.entite.Colon;
import fr.dynastieaddons.DynastieAddons;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = DynastieAddons.MODID)
public final class JournalColons {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(DynastieAddons.MODID, "journal_colon");
    public static AttachmentType<JournalColon> TYPE;

    private JournalColons() {
    }

    @SubscribeEvent
    public static void registres(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID, () -> {
            TYPE = AttachmentType.builder(JournalColon::new).serialize(JournalColon.CODEC).build();
            return TYPE;
        });
    }

    public static JournalColon donnees(Colon colon) {
        return colon.getData(TYPE);
    }

    public static String humeur(int valeur) {
        if (valeur >= 80) {
            return "heureux";
        }
        if (valeur >= 60) {
            return "content";
        }
        if (valeur >= 40) {
            return "neutre";
        }
        if (valeur >= 20) {
            return "triste";
        }
        return "malheureux";
    }

    public static String relation(int valeur) {
        if (valeur >= 40) {
            return "proche";
        }
        if (valeur <= -40) {
            return "tendu";
        }
        return "neutre";
    }

    public static List<String> lignesAffichage(ServerPlayer joueur, Colon colon) {
        JournalColon d = donnees(colon);
        MinecraftServer server = joueur.level().getServer();
        List<String> lignes = new ArrayList<>();
        String situation = d.estMarie() ? "conjoint : " + nom(server, d.conjoint) : "célibataire";
        lignes.add("§6Journal interne §7— §f" + humeur(d.humeur) + " §7(" + d.humeur + "/100) §8· §7" + situation);
        if (d.journal.isEmpty()) {
            lignes.add("§8Aucun souvenir pour le moment.");
        } else {
            lignes.add("§7" + d.journal.get(d.journal.size() - 1));
        }
        List<String> famille = new ArrayList<>();
        if (!d.parents.isEmpty()) {
            famille.add("Parents : " + noms(server, d.parents));
        }
        if (!d.enfants.isEmpty()) {
            famille.add("Enfants : " + noms(server, d.enfants));
        }
        if (!famille.isEmpty()) {
            lignes.add("§7Famille : §f" + String.join(" · ", famille));
        }
        String relations = relations(server, d, 2);
        if (!relations.isEmpty()) {
            lignes.add("§7Relations : " + relations);
        }
        return lignes;
    }

    public static void envoyerJournal(ServerPlayer joueur, Colon colon) {
        JournalColon d = donnees(colon);
        MinecraftServer server = joueur.level().getServer();
        joueur.sendSystemMessage(Component.literal("§6Journal interne de " + colon.getPrenom()));
        joueur.sendSystemMessage(Component.literal("§7Humeur : §f" + humeur(d.humeur) + " §7(" + d.humeur + "/100)"));
        joueur.sendSystemMessage(Component.literal(d.estMarie()
                ? "§7Conjoint : §f" + nom(server, d.conjoint)
                : "§7Situation : célibataire"));
        if (!d.parents.isEmpty()) {
            joueur.sendSystemMessage(Component.literal("§7Parents : §f" + noms(server, d.parents)));
        }
        if (!d.enfants.isEmpty()) {
            joueur.sendSystemMessage(Component.literal("§7Enfants : §f" + noms(server, d.enfants)));
        }
        String relations = relations(server, d, 20);
        if (!relations.isEmpty()) {
            joueur.sendSystemMessage(Component.literal("§7Relations : " + relations));
        }
        if (d.journal.isEmpty()) {
            joueur.sendSystemMessage(Component.literal("§8Aucun souvenir pour le moment."));
            return;
        }
        for (String entry : d.journal) {
            joueur.sendSystemMessage(Component.literal("§7" + entry));
        }
    }

    @SubscribeEvent
    public static void commandes(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("dynastieaddons").then(Commands.literal("journal")
                .then(Commands.argument("uuid", StringArgumentType.word()).executes(JournalColons::journal))));
    }

    private static int journal(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer joueur = ctx.getSource().getPlayer();
        if (joueur == null) {
            return 0;
        }
        UUID uuid;
        try {
            uuid = UUID.fromString(StringArgumentType.getString(ctx, "uuid"));
        } catch (IllegalArgumentException ex) {
            ctx.getSource().sendFailure(Component.literal("UUID de colon invalide."));
            return 0;
        }
        List<Colon> trouves = joueur.level().getEntitiesOfClass(Colon.class, joueur.getBoundingBox().inflate(32),
                c -> c.getUUID().equals(uuid));
        if (trouves.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Ce colon n'est pas à portée."));
            return 0;
        }
        Colon colon = trouves.get(0);
        Colonie colonie = colon.colonie();
        if (colonie == null || !colonie.joueur || !joueur.getUUID().equals(colonie.proprietaire)) {
            ctx.getSource().sendFailure(Component.literal("Seul le propriétaire de la colonie peut lire ce journal."));
            return 0;
        }
        envoyerJournal(joueur, colon);
        return 1;
    }

    private static String noms(MinecraftServer server, List<String> uuids) {
        List<String> noms = new ArrayList<>();
        for (String uuid : uuids) {
            noms.add(nom(server, uuid));
        }
        return String.join(", ", noms);
    }

    private static String relations(MinecraftServer server, JournalColon d, int limite) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(d.relations.entrySet());
        entries.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        List<String> textes = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : entries) {
            if (textes.size() >= limite) {
                break;
            }
            int valeur = entry.getValue();
            textes.add(nom(server, entry.getKey()) + " " + (valeur >= 0 ? "+" : "") + valeur
                    + " §8(" + relation(valeur) + ")§7");
        }
        return String.join(", ", textes);
    }

    private static String nom(MinecraftServer server, String uuid) {
        try {
            UUID id = UUID.fromString(uuid);
            for (ServerLevel level : server.getAllLevels()) {
                Entity entity = level.getEntity(id);
                if (entity instanceof Colon colon) {
                    return colon.getPrenom();
                }
            }
        } catch (IllegalArgumentException ex) {
            return uuid;
        }
        return uuid.length() > 8 ? uuid.substring(0, 8) : uuid;
    }
}
