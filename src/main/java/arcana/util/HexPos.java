package arcana.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.*;

// axial coordinate system based on https://www.redblobgames.com/grids/hexagons

public record HexPos(int q, int r){
	
	public static final Codec<HexPos> STRING_CODEC = Codec.stringResolver(HexPos::toString, HexPos::fromString);
	public static final Codec<HexPos> CODEC = Codec.withAlternative(
			RecordCodecBuilder.create(i -> i.group(
					Codec.INT.fieldOf("q").forGetter(HexPos::q),
					Codec.INT.fieldOf("r").forGetter(HexPos::r)
			).apply(i, HexPos::new)),
			STRING_CODEC
	);
	
	public static final PacketCodec<PacketByteBuf, HexPos> PACKET_CODEC = PacketCodec.tuple(
			PacketCodecs.VAR_INT, HexPos::q,
			PacketCodecs.VAR_INT, HexPos::r,
			HexPos::new
	);
	
	public static final List<HexPos> NEIGHBORS = List.of(
			new HexPos(1, 0), new HexPos(1, -1), new HexPos(0, -1),
			new HexPos(-1, 0), new HexPos(-1, 1), new HexPos(0, 1)
	);
	public static final List<HexPos> HALF_NEIGHBORS = List.of(
			new HexPos(1, 0), new HexPos(1, -1), new HexPos(0, -1)
	);
	
	public static List<HexPos> withinRadius(int radius){
		List<HexPos> ret = new ArrayList<>();
		for(int q = -radius; q <= radius; q++)
			for(int r = -radius; r <= radius; r++)
				if(Math.abs(q+r) <= radius)
					ret.add(new HexPos(q, r));
		return ret;
	}
	
	public int s(){
		return -q - r;
	}
	
	public HexPos add(HexPos other){
		return new HexPos(q + other.q, r + other.r);
	}
	
	public HexPos sub(HexPos other){
		return new HexPos(q - other.q, r - other.r);
	}
	
	public int distanceTo(HexPos other){
		return sub(other).length();
	}
	
	public boolean adjacentWith(HexPos other){
		// check that one diff is +1, one diff is -1, and the last is 0
		int diffQ = q - other.q, diffR = r - other.r, diffS = s() - other.s();
		// because the sum is 0, it suffices to check that the max value is +1 and the min value is -1
		return max(max(diffQ, diffR), diffS) == 1 && min(min(diffQ, diffR), diffS) == -1;
	}
	
	public boolean alignedWith(HexPos other){
		// same algorithm as before, except instead of requiring +1/-1/0, just require +N/-N/0
		int diffQ = q - other.q, diffR = r - other.r, diffS = s() - other.s();
		return min(min(diffQ, diffR), diffS) == -max(max(diffQ, diffR), diffS);
	}
	
	public HexPos negate(){
		return new HexPos(-q, -r);
	}
	
	public int length(){
		return max(max(abs(q), abs(r)), abs(s()));
	}
	
	// printing, parsing, serialization, deserialization
	
	public @NotNull String toString(){
		return q + "," + r;
	}
	
	public static HexPos fromString(String string){
		String[] split = string.split(",", 2);
		return new HexPos(Integer.parseInt(split[0]), Integer.parseInt(split[1]));
	}
	
	public long toLong(){
		return ((long)q << 32) | r;
	}
	
	public static HexPos fromLong(long pos){
		return new HexPos((int)((pos & 0xFFFFFFFF00000000L) >>> 32), (int)pos /* cast automatically discards bits */);
	}
	
	// byte buffers?
}