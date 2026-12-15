package arcana.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

import java.util.*;
import java.util.stream.Collectors;

public class CodecUtil{
	
	public static <K, V> Codec<Map<K, V>> assocListCodec(Codec<K> keyCodec, Codec<V> valueCodec){
		return Both.codec(keyCodec, valueCodec).listOf().xmap(
				xs -> {
					Map<K, V> map = new LinkedHashMap<>();
					for(Both<K, V> x : xs)
						map.put(x.fst(), x.snd());
					return map;
				},
				map -> {
					List<Both<K, V>> list = new ArrayList<>();
					for(Map.Entry<K, V> entry : map.entrySet())
						list.add(Both.of(entry.getKey(), entry.getValue()));
					return list;
				}
		);
	}
	
	public static <E extends Enum<E>> Codec<E> enumCodec(E[] values){
		Map<String, E> map = Arrays.stream(values).collect(Collectors.toMap(x -> x.name().toLowerCase(Locale.ROOT), x -> x));
		return Codec.STRING.flatXmap(
				name -> {
					String lower = name.toLowerCase(Locale.ROOT);
					return map.containsKey(lower) ? DataResult.success(map.get(lower)) : DataResult.error(() -> "Invalid constant name \"" + lower + "\"");
				},
				value -> DataResult.success(value.name().toLowerCase(Locale.ROOT))
		);
	}
	
	public static <T> Codec<T> classDispatch(Map<Class<? extends T>, MapCodec<? extends T>> codecMap){
		// quick lookup from/by index
		// LinkedHashMap and friends don't have anything for that
		Object2IntMap<Class<? extends T>> indices = new Object2IntOpenHashMap<>(codecMap.size());
		Int2ObjectMap<MapCodec<? extends T>> codecs = new Int2ObjectOpenHashMap<>(codecMap.size());
		int i = 0;
		for(var it : codecMap.entrySet()){
			indices.put(it.getKey(), i);
			codecs.put(i, it.getValue());
			i++;
		}
		// just dispatch by index
		return Codec.intRange(0, indices.size()).dispatch(o -> indices.get(o.getClass()), codecs::get);
	}
}