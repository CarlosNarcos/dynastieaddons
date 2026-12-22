package fr.dynastieaddons.mixin;

import fr.dynastie.colon.EcranColon;
import fr.dynastie.colon.EcranColonPayload;
import fr.dynastie.entite.Colon;
import fr.dynastieaddons.colon.JournalColons;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EcranColon.class, remap = false)
public abstract class EcranColonJournalMixin {
    @Inject(method = "contenu(Lnet/minecraft/server/level/ServerPlayer;Lfr/dynastie/entite/Colon;Z)Lfr/dynastie/colon/EcranColonPayload;",
            at = @At("RETURN"), remap = false)
    private static void dynastieaddons$journal(ServerPlayer joueur, Colon colon, boolean ouvrir,
            CallbackInfoReturnable<EcranColonPayload> cir) {
        EcranColonPayload payload = cir.getReturnValue();
        if (payload == null || !payload.prive()) {
            return;
        }
        payload.infos().addAll(0, JournalColons.lignesAffichage(joueur, colon));
        payload.boutons().add(new EcranColonPayload.Bouton("Journal interne",
                "Humeur, relations, famille et souvenirs complets dans le chat",
                "dynastieaddons journal " + colon.getUUID()));
    }
}
