# Citadel's smithing redirect on 1.20.1: left dead (2027-01-02)

`com.github.alexthe666.citadel.mixin.SmithingMenuMixin` redirects `RecipeManager.getRecipesFor(RecipeType, Container, Level)` in `SmithingMenu.createResult`
to add the recipes of `CitadelRecipes.registerSmithingRecipe`. 1.21.1 calls it with a `SmithingRecipeInput` and takes a list of `RecipeHolder`s, so the
redirect finds no point and is skipped; vanilla smithing is unaffected.

Not repaired:
- No jar of the local 1.20.1 corpus calls `registerSmithingRecipe` (Alex's Mobs, Alex's Caves and Ice and Fire included), so the list is empty and the
  redirect would add nothing.
- A generic repair is not small: the wrapper would have to turn the new input back into a `Container`, unwrap the holders for the handler and wrap the
  recipes it adds (which have no id) into holders again.

Take it up when a mod is found that registers smithing recipes in code.
