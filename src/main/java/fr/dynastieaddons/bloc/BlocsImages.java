package fr.dynastieaddons.bloc;

import fr.dynastieaddons.DynastieAddons;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = DynastieAddons.MODID)
public final class BlocsImages {
    private static final String[][] DEFS = {
            {"pierre_grise_brute", "C", ""},
            {"dalle_pierre_grise", "S", ""},
            {"escaliers_pierre_grise", "E", "pierre_grise_brute"},
            {"pierre_rouge_brute", "C", ""},
            {"dalle_pierre_rouge", "S", ""},
            {"escaliers_pierre_rouge", "E", "pierre_rouge_brute"},
    };
    private static final Map<String, Block> BLOCS = new HashMap<>();
    private static final List<Item> OBJETS = new ArrayList<>();

    private BlocsImages() {
    }

    private static Identifier id(String nom) {
        return Identifier.fromNamespaceAndPath(DynastieAddons.MODID, nom);
    }

    private static BlockBehaviour.Properties proprietes(String nom) {
        return BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id(nom)))
                .mapColor(MapColor.STONE)
                .strength(1.5F, 6.0F)
                .sound(SoundType.STONE);
    }

    private static Block creer(String[] definition) {
        BlockBehaviour.Properties properties = proprietes(definition[0]);
        return switch (definition[1]) {
            case "S" -> new SlabBlock(properties);
            case "E" -> new StairBlock(BLOCS.get(definition[2]).defaultBlockState(), properties);
            default -> new Block(properties);
        };
    }

    @SubscribeEvent
    public static void enregistrer(RegisterEvent event) {
        for (String[] definition : DEFS) {
            event.register(Registries.BLOCK, id(definition[0]), () -> {
                Block block = creer(definition);
                BLOCS.put(definition[0], block);
                return block;
            });
        }
        for (String[] definition : DEFS) {
            event.register(Registries.ITEM, id(definition[0]), () -> {
                Item item = new BlockItem(BLOCS.get(definition[0]), new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, id(definition[0])))
                        .useBlockDescriptionPrefix());
                OBJETS.add(item);
                return item;
            });
        }
        event.register(Registries.CREATIVE_MODE_TAB, id("blocs"), () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.dynastieaddons.blocs"))
                .icon(() -> new ItemStack(BLOCS.getOrDefault("pierre_grise_brute", net.minecraft.world.level.block.Blocks.STONE)))
                .displayItems((parametres, sortie) -> OBJETS.forEach(sortie::accept))
                .build());
    }
}
