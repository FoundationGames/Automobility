package io.github.foundationgames.automobility.recipe;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Clients no longer receive recipes from vanilla, so the client list is filled by the loader's recipe sync. */
public enum AutoMechanicRecipes {;
    private static List<RecipeHolder<AutoMechanicTableRecipe>> clientRecipes = List.of();

    public static void setClientRecipes(Collection<RecipeHolder<AutoMechanicTableRecipe>> recipes) {
        clientRecipes = List.copyOf(recipes);
    }

    @SuppressWarnings("unchecked")
    public static List<AutoMechanicTableRecipe> get(Level level) {
        Collection<RecipeHolder<AutoMechanicTableRecipe>> holders = clientRecipes;

        if (level instanceof ServerLevel server) {
            var found = new ArrayList<RecipeHolder<AutoMechanicTableRecipe>>();
            for (var holder : server.recipeAccess().getRecipes()) {
                if (holder.value().getType() == AutoMechanicTableRecipe.TYPE) {
                    found.add((RecipeHolder<AutoMechanicTableRecipe>) holder);
                }
            }
            holders = found;
        }

        var result = new ArrayList<AutoMechanicTableRecipe>();
        for (var holder : holders) {
            var recipe = holder.value();
            recipe.sortId = holder.id().identifier();
            result.add(recipe);
        }
        result.sort(null);
        return result;
    }
}
