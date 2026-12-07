package toni.lib.animation;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import toni.lib.animation.easing.EasingType;
import toni.lib.animation.effects.IAnimationEffect;

import java.util.function.Function;

public class AnimationEffect implements IAnimationEffect {

    public float in;
    public float out;

    public float intensity;
    public float speed;

    public Type type;

    public AnimationEffect(float in, float out, float intensity, float speed, Type type) {
        this.in = in;
        this.out = out;
        this.type = type;
        this.intensity = intensity;
        this.speed = speed;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(in);
        buf.writeFloat(out);
        buf.writeFloat(intensity);
        buf.writeFloat(speed);
        buf.writeEnum(type);
    }

    public static AnimationEffect decode(FriendlyByteBuf buf) {
        var in = buf.readFloat();
        var out = buf.readFloat();
        var intensity = buf.readFloat();
        var speed = buf.readFloat();
        var type = buf.readEnum(Type.class);

        return new AnimationEffect(in, out, intensity, speed, type);
    }

    public enum Type implements IAnimationFunction {
        WAVE {
            @Override
            public float calculate(AnimationEffect effect, float time) {
                return effect.intensity * Mth.cos(effect.speed * time);
            }
        }
    }

    public float getIn() { return in; }
    public void setIn(float in) { this.in = in; }

    public float getOut() { return out; }
    public void setOut(float out) { this.out = out; }

    public float getIntensity() { return intensity; }
    public void setIntensity(float intensity) { this.intensity = intensity; }

    public float getSpeed() { return speed; }
    public void setSpeed(float speed) { this.speed = speed; }
}
