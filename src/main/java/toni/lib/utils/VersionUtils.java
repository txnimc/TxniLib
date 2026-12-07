package toni.lib.utils;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Calls whose spelling changed between Minecraft versions. Before 1.21.11 {@code Identifier} is {@code ResourceLocation}. */
public class VersionUtils
{
    public static Identifier resource(String modid, String path) {
        //? if >=1.21 {
        return Identifier.fromNamespaceAndPath(modid, path);
        //?} else {
        /*return new Identifier(modid, path);
        *///?}
    }

    public static Identifier resource(String path) {
        //? if >=1.21 {
        return Identifier.parse(path);
        //?} else {
        /*return new Identifier(path);
        *///?}
    }

    public static Component text(String str) {
        return Component.literal(str);
    }

    public static Level level(Entity entity)
    {
        return entity.level();
    }
}
