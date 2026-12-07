package toni.lib.modifiers;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
//? if >=1.21 {
import net.minecraft.resources.Identifier;
import toni.lib.utils.VersionUtils;
//?} else {
/*import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import java.util.UUID;
*///?}

public class ModifierDefinition
{
    private final String ID;
    //? if >=1.21 {
    private final Identifier Resource;
    //?} else {
    /*private final UUID Resource;
    *///?}

    public ModifierDefinition(String modid, String path)
    {
        ID = path;

        //? if >=1.21 {
        Resource = VersionUtils.resource(modid, path);
        //?} else {
        /*Resource = Mth.createInsecureUUID(RandomSource.create(path.hashCode()));
        *///?}
    }

    public void removeModifier(AttributeInstance attribute) {
        attribute.removeModifier(Resource);
    }

    public void addPermanentModifier(AttributeInstance attribute, double value) {
        //? if >=1.21 {
        attribute.addPermanentModifier(new AttributeModifier(Resource, value, AttributeModifier.Operation.ADD_VALUE));
        //?} else {
        /*attribute.addPermanentModifier(new AttributeModifier(Resource, ID, value, AttributeModifier.Operation.ADDITION));
        *///?}
    }
}
