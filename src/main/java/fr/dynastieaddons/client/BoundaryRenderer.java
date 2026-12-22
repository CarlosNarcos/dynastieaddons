package fr.dynastieaddons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.dynastieaddons.DynastieAddons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = DynastieAddons.MODID, value = Dist.CLIENT)
public final class BoundaryRenderer {
    private static final float HAUTEUR = 100.0F;
    private static final int COULEUR_LIGNE = 0xFF55FFFF;
    private static final int COULEUR_BAS = 0x55FF55;
    private static final int COULEUR_HAUT = 0x55AAFF;
    private static Set<BlockPos> limites = Set.of();
    private static boolean erreurSignalee;

    private BoundaryRenderer() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            limites = Set.of();
            return;
        }
        if (mc.level.getGameTime() % 20 == 0) {
            limites = calculerLimites(mc.level);
        }
    }

    private static Set<BlockPos> calculerLimites(ClientLevel level) {
        try {
            Class<?> rts = Class.forName("fr.dynastie.rts.client.RtsClient");
            if (!(boolean) rts.getMethod("actif").invoke(null)) {
                return Set.of();
            }
            Field champ = rts.getDeclaredField("infos");
            champ.setAccessible(true);
            Object infos = champ.get(null);
            if (infos == null) {
                return Set.of();
            }
            Class<?> type = infos.getClass();
            if ((boolean) type.getMethod("fondation").invoke(infos)) {
                return Set.of();
            }
            int cx = (int) type.getMethod("cx").invoke(infos);
            int cz = (int) type.getMethod("cz").invoke(infos);
            int rayon = (int) type.getMethod("portee").invoke(infos);
            return cercle(level, cx, cz, rayon);
        } catch (ReflectiveOperationException ex) {
            if (!erreurSignalee) {
                erreurSignalee = true;
                DynastieAddons.logger().warn("Impossible de lire les informations RTS de Dynastie", ex);
            }
            return Set.of();
        }
    }

    private static Set<BlockPos> cercle(ClientLevel level, int cx, int cz, int rayon) {
        int n = Math.max(64, Math.min(512, rayon * 4));
        Set<BlockPos> positions = new LinkedHashSet<>();
        for (int i = 0; i < n; i++) {
            double angle = Math.PI * 2 * i / n;
            int x = (int) Math.round(cx + Math.cos(angle) * rayon);
            int z = (int) Math.round(cz + Math.sin(angle) * rayon);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > level.getMinY()) {
                positions.add(new BlockPos(x, y, z));
            }
        }
        return positions;
    }

    @SubscribeEvent
    public static void rendu(SubmitCustomGeometryEvent event) {
        if (limites.isEmpty()) {
            return;
        }
        Vec3 cam = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack ps = event.getPoseStack();
        var collecteur = event.getSubmitNodeCollector();
        List<BlockPos> points = new ArrayList<>(limites);
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        int alpha = 0x38 + (int) (24 * (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 400.0)));
        int couleurBas = (alpha << 24) | COULEUR_BAS;
        int couleurHaut = (alpha << 24) | COULEUR_HAUT;
        if (points.size() > 1) {
            collecteur.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buffer) -> {
                for (int i = 0; i < points.size(); i++) {
                    BlockPos a = points.get(i);
                    BlockPos b = points.get((i + 1) % points.size());
                    if (a.distSqr(b) > 16) {
                        continue;
                    }
                    quad(pose, buffer, a, b, 0.0F, HAUTEUR, couleurBas, couleurHaut);
                    quad(pose, buffer, b, a, 0.0F, HAUTEUR, couleurBas, couleurHaut);
                    quad(pose, buffer, a, b, HAUTEUR, HAUTEUR + 0.5F, COULEUR_LIGNE, COULEUR_LIGNE);
                    quad(pose, buffer, b, a, HAUTEUR, HAUTEUR + 0.5F, COULEUR_LIGNE, COULEUR_LIGNE);
                }
            });
        }
        ps.popPose();
        int index = 0;
        for (BlockPos p : points) {
            ps.pushPose();
            ps.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
            VoxelShape sol = Shapes.create(new AABB(0, 0, 0, 1, 0.05, 1));
            collecteur.submitShapeOutline(ps, sol, RenderTypes.lines(), COULEUR_LIGNE, 2.0F, false);
            if (index % 4 == 0) {
                VoxelShape ligne = Shapes.create(new AABB(0.45, 0, 0.45, 0.55, HAUTEUR + 1.0F, 0.55));
                collecteur.submitShapeOutline(ps, ligne, RenderTypes.lines(), COULEUR_LIGNE, 3.0F, false);
            }
            ps.popPose();
            index++;
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, BlockPos a, BlockPos b, float y0, float y1, int couleurBas, int couleurHaut) {
        buffer.addVertex(pose, a.getX(), a.getY() + y0, a.getZ()).setColor(couleurBas);
        buffer.addVertex(pose, b.getX(), b.getY() + y0, b.getZ()).setColor(couleurBas);
        buffer.addVertex(pose, b.getX(), b.getY() + y1, b.getZ()).setColor(couleurHaut);
        buffer.addVertex(pose, a.getX(), a.getY() + y1, a.getZ()).setColor(couleurHaut);
    }

    @SubscribeEvent
    public static void deconnexion(ClientPlayerNetworkEvent.LoggingOut event) {
        limites = Set.of();
    }
}
