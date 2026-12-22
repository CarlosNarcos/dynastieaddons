package fr.dynastieaddons.client;

import com.mojang.blaze3d.vertex.PoseStack;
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
import java.util.LinkedHashSet;
import java.util.Set;

@EventBusSubscriber(modid = DynastieAddons.MODID, value = Dist.CLIENT)
public final class BoundaryRenderer {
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
        int index = 0;
        for (BlockPos p : limites) {
            ps.pushPose();
            ps.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
            VoxelShape sol = Shapes.create(new AABB(0, 0, 0, 1, 0.15, 1));
            collecteur.submitShapeOutline(ps, sol, RenderTypes.lines(), 0xFFFFE066, 2.0F, false);
            VoxelShape mur = Shapes.create(new AABB(0, 0, 0, 1, 2, 1));
            collecteur.submitShapeOutline(ps, mur, RenderTypes.lines(), 0x80FFE066, 2.0F, false);
            if (index % 8 == 0) {
                VoxelShape poteau = Shapes.create(new AABB(0, 0, 0, 1, 3, 1));
                collecteur.submitShapeOutline(ps, poteau, RenderTypes.lines(), 0xFFFFE066, 3.0F, false);
            }
            ps.popPose();
            index++;
        }
    }

    @SubscribeEvent
    public static void deconnexion(ClientPlayerNetworkEvent.LoggingOut event) {
        limites = Set.of();
    }
}
