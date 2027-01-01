package ac.rook.generator.extractor.item;

import ac.rook.generator.extracted.Bytes;
import ac.rook.generator.extracted.item.ComponentValue;
import ac.rook.generator.extracted.item.ExtractedItem;
import ac.rook.generator.extractor.game.Names;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

public final class Items {
    private final RegistryAccess registries;

    public Items(RegistryAccess registries) {
        this.registries = registries;
    }

    public List<ExtractedItem> extract() {
        List<ExtractedItem> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            List<ComponentValue> components = new ArrayList<>();
            for (TypedDataComponent<?> component : item.components()) {
                components.add(new ComponentValue(
                        Names.of(BuiltInRegistries.DATA_COMPONENT_TYPE, component.type()), encode(component)));
            }
            items.add(new ExtractedItem(Names.of(BuiltInRegistries.ITEM, item), components));
        }
        return items;
    }

    private <T> Bytes encode(TypedDataComponent<T> component) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        component.type().streamCodec().encode(buffer, component.value());
        return new Bytes(ByteBufUtil.getBytes(buffer));
    }
}
