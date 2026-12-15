package arcana.aspects;

import arcana.Arcana;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;

public record Aspect(Identifier id, Aspect left, Aspect right, int colour) implements Comparable<Aspect>{

	public static final Codec<Aspect> CODEC = Arcana.ARCANA_IDENTIFIER.xmap(Aspects::byName, Aspect::id);
	
	// TODO: cache aspect indices?
	public static final PacketCodec<ByteBuf, Aspect> PACKET_CODEC = PacketCodecs.indexed(Aspects.orderedAspects::get, Aspects.orderedAspects::indexOf);
	
	public MutableText name(){
		return Text.translatable("aspect." + id.getNamespace() + "." + id.getPath());
	}
	
	public MutableText desc(){
		return Text.translatable("aspect." + id.getNamespace() + "." + id.getPath() + ".desc").formatted(Formatting.GRAY);
	}
	
	public int compareTo(@NotNull Aspect o){
		return Aspects.orderedAspects.indexOf(this) - Aspects.orderedAspects.indexOf(o);
	}
	
	public AspectStack stack(int amount){
		return new AspectStack(this, amount);
	}
	
	public boolean childOf(Aspect other){
		return left == other || right == other;
	}
	
	public boolean relatedTo(Aspect other){
		return childOf(other) || other.childOf(this);
	}
	
	public boolean equals(Object obj){
		return obj instanceof Aspect other && other.id().equals(id());
	}
	
	public int hashCode(){
		return id().hashCode();
	}
}