package git.nova.mave_rats.block;

import git.nova.mave_rats.init.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

import java.util.Locale;
import java.util.function.Supplier;

public enum CheeseType implements StringRepresentable {
    NONE(null),
    SWISS(ModItems.SWISS_CHEESE),
    CHEDDAR(ModItems.CHEDDAR_CHEESE),
    GORGONZOLA(ModItems.GORGONZOLA_CHEESE);

    private final Supplier<Item> item;

    CheeseType(Supplier<Item> item) {
        this.item = item;
    }

    public Item getItem() {
        return this.item == null ? null : this.item.get();
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
