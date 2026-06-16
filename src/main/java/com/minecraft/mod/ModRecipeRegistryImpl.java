package com.minecraft.mod;

import com.minecraft.item.Item;
import com.minecraft.item.ItemStack;

import java.util.List;
import java.util.Map;

/** Recipe registry façade for one mod; delegates to {@link ModRegistries}. */
final class ModRecipeRegistryImpl implements RecipeRegistry {

    private final Logger log;

    ModRecipeRegistryImpl(Logger log) {
        this.log = log;
    }

    @Override
    public void addShaped(String pattern, Map<Character, Item> key, ItemStack output) {
        String[] rows = pattern.split("[\\n/]");
        Map<Character, Integer> idKey = new java.util.HashMap<>();
        for (Map.Entry<Character, Item> e : key.entrySet()) {
            idKey.put(e.getKey(), e.getValue().id);
        }
        ModRegistries.addShaped(rows, idKey, output.id(), output.count());
        log.info("Added shaped recipe -> " + output.count() + "x id " + output.id());
    }

    @Override
    public void addShapeless(List<Item> inputs, ItemStack output) {
        int[] ids = new int[inputs.size()];
        for (int i = 0; i < inputs.size(); i++) {
            ids[i] = inputs.get(i).id;
        }
        ModRegistries.addShapeless(ids, output.id(), output.count());
        log.info("Added shapeless recipe -> " + output.count() + "x id " + output.id());
    }

    @Override
    public void addSmelting(Item input, ItemStack output, int ticks) {
        ModRegistries.addSmelting(input.id, output.id(), ticks);
        log.info("Added smelting recipe: id " + input.id + " -> id " + output.id());
    }
}
