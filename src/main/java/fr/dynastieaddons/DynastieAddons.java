package fr.dynastieaddons;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(DynastieAddons.MODID)
public final class DynastieAddons {
    public static final String MODID = "dynastieaddons";
    private static final Logger LOGGER = LogUtils.getLogger();

    public DynastieAddons() {
    }

    public static Logger logger() {
        return LOGGER;
    }
}
