package toni.lib.modifiers;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.util.Mth;
//? if >=1.19 {
import net.minecraft.util.RandomSource;
//?}
import java.util.UUID;

public class ModifierDefinition
{
    private final String ID;
    private final UUID Resource;

    public ModifierDefinition(String modid, String path)
    {
        ID = path;

        //? if >=1.19 {
        Resource = Mth.createInsecureUUID(RandomSource.create(path.hashCode()));
        //?} else {
        /*Resource = Mth.createInsecureUUID(new java.util.Random(path.hashCode())); // the same numbers as RandomSource
        *///?}
    }

    public void removeModifier(AttributeInstance attribute) {
        attribute.removeModifier(Resource);
    }

    public void addPermanentModifier(AttributeInstance attribute, double value) {
        attribute.addPermanentModifier(new AttributeModifier(Resource, ID, value, AttributeModifier.Operation.ADDITION));
    }
}
