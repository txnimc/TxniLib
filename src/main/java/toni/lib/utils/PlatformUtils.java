package toni.lib.utils;

//? fabric {
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
//?}
//? forge {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.moddiscovery.ModInfo;
*///?}

/**
 * Loader questions that need no mod instance, so they also work before any mod is constructed (mixin plugins,
 * static initializers).
 */
public class PlatformUtils {

    public static boolean isDedicatedServer() {
        //? fabric {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
        //?}
        //? if forge {
        /*return FMLLoader.getDist() == Dist.DEDICATED_SERVER;
*///?}
    }

    /** The game's config folder. */
    public static java.nio.file.Path configDir() {
        //? fabric {
        return FabricLoader.getInstance().getConfigDir();
        //?} else {
        /*return FMLPaths.CONFIGDIR.get();
*///?}
    }

    public static boolean isModLoaded(String modid) {
        //? fabric {
        return FabricLoader.getInstance().isModLoaded(modid);
        //?}
        //? if forge {
        /*if (ModList.get() == null) {
            return LoadingModList.get().getMods().stream().map(ModInfo::getModId).anyMatch(modid::equals);
        }
        return ModList.get().isLoaded(modid);
*///?}
    }

    public static String getModName(String modId) {
        //? fabric {
        return FabricLoader.getInstance().getModContainer(modId).map(container -> container.getMetadata().getName()).orElse(modId);
        //?} else {
        /*return ModList.get().getModContainerById(modId).map(container -> container.getModInfo().getDisplayName()).orElse(modId);
*///?}
    }

    public static boolean isFabric() {
        //? fabric {
        return true;
        //?} else {
        /*return false;
*///?}
    }

    public static boolean isForge() {
        //? forge {
        /*return true;
*///?} else {
        return false;
        //?}
    }

    public static boolean isNeo() {
        return false;
    }

    public static boolean isForgelike() {
        //? fabric {
        return false;
        //?} else {
        /*return true;
*///?}
    }
}
