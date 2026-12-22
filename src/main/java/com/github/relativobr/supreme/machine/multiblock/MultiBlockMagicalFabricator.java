package com.github.relativobr.supreme.machine.multiblock;

import com.github.relativobr.supreme.util.CompatUtils;
import com.github.relativobr.supreme.util.MaterialCompat;
import io.github.thebusybiscuit.slimefun5.libraries.xseries.XMaterial;
import com.github.relativobr.supreme.Supreme;
import com.github.relativobr.supreme.util.ItemGroups;
import com.github.relativobr.supreme.util.SupremeItemStack;
import io.github.thebusybiscuit.slimefun5.api.events.MultiBlockCraftEvent;
import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun5.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun5.core.attributes.NotPlaceable;
import io.github.thebusybiscuit.slimefun5.core.multiblocks.MultiBlockMachine;
import io.github.thebusybiscuit.slimefun5.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun5.utils.SlimefunUtils;
import java.util.List;
import javax.annotation.ParametersAreNonnullByDefault;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import io.github.thebusybiscuit.slimefun5.libraries.keys.NamespacedKey;
import io.github.thebusybiscuit.slimefun5.utils.compatibility.InventoryCompat;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dispenser;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class MultiBlockMagicalFabricator extends MultiBlockMachine implements NotPlaceable {

  public static final SlimefunItemStack MAGICAL_FABRICATOR = new SupremeItemStack("SUPREME_MULTIBLOCK_MAGICAL", MaterialCompat.safe(XMaterial.CRYING_OBSIDIAN));
  public static final RecipeType MACHINE_MAGICAL_FABRICATOR = new RecipeType(
      new NamespacedKey(Supreme.inst(), "SUPREME_MULTIBLOCK_MAGICAL_KEY"), MAGICAL_FABRICATOR);

  @ParametersAreNonnullByDefault
  public MultiBlockMagicalFabricator() {
    super(ItemGroups.MACHINES_CATEGORY, MAGICAL_FABRICATOR,
        new ItemStack[]{new ItemStack(MaterialCompat.safe(XMaterial.CRYING_OBSIDIAN)), new ItemStack(MaterialCompat.safe(XMaterial.PURPLE_STAINED_GLASS)),
            new ItemStack(MaterialCompat.safe(XMaterial.CRYING_OBSIDIAN)), new ItemStack(MaterialCompat.safe(XMaterial.IRON_BARS)),
            new ItemStack(MaterialCompat.safe(XMaterial.IRON_TRAPDOOR)), new ItemStack(MaterialCompat.safe(XMaterial.IRON_BARS)),
            new ItemStack(MaterialCompat.safe(XMaterial.NETHERITE_BLOCK)), new ItemStack(MaterialCompat.safe(XMaterial.DISPENSER)),
            new ItemStack(MaterialCompat.safe(XMaterial.NETHERITE_BLOCK))}, new ItemStack[0], BlockFace.SELF);
    setGuideType("machines");
  }

  public static RecipeType getMachine() {
    return MACHINE_MAGICAL_FABRICATOR;
  }

  @Override
  public void onInteract(Player p, Block b) {

    Block dispenser = b.getRelative(BlockFace.DOWN);
    if (!dispenser.isEmpty()) {

      Inventory inv = ((Dispenser) dispenser.getState()).getInventory();
      List<ItemStack[]> inputs = RecipeType.getRecipeInputList(this);

      recipe:
      for (ItemStack[] input : inputs) {
        for (int i = 0; i < inv.getContents().length; i++) {
          if (!SlimefunUtils.isItemSimilar(inv.getContents()[i], input[i], false, true)) {
            continue recipe;
          }
        }

        ItemStack output = RecipeType.getRecipeOutputList(this, input);
        SlimefunItem outputItem = SlimefunItem.getByItem(output);

        if (outputItem == null || outputItem.canUse(p, true)) {
          MultiBlockCraftEvent event = new MultiBlockCraftEvent(p, this, input, output.clone());

          Bukkit.getPluginManager().callEvent(event);
          if (event.isCancelled()) {
            return;
          }

          ItemStack crafted = event.getOutput();

          Inventory outputInv = findOutputInventory(crafted, dispenser, inv, contentsAfterCrafting(inv, input));

          if (outputInv == null) {
            Slimefun.getLocalization().sendMessage(p, "machines.full-inventory", true);
            return;
          }

          consumeInputs(inv, input);

          Bukkit.getScheduler().runTaskLater(Supreme.inst(),
              () -> CompatUtils.playSound(dispenser.getLocation(), "BLOCK_LAVA_EXTINGUISH", 1F, 1F), 55L);
          for (int i = 1; i < 7; i++) {
            Bukkit.getScheduler().runTaskLater(Supreme.inst(),
                () -> CompatUtils.playSound(dispenser.getLocation(), "BLOCK_METAL_PLACE", 7F, 1F), i * 5L);
          }

          for (ItemStack rest : outputInv.addItem(crafted).values()) {
            dispenser.getWorld().dropItemNaturally(dispenser.getLocation(), rest);
          }
        }

        return;
      }
    }

    Slimefun.getLocalization().sendMessage(p, "machines.pattern-not-found", true);
  }

  /**
   * The dispenser as it will hold once the recipe's inputs are taken, so the output may use the space they free.
   * An emptied bottle or bucket stays in it, as at the enhanced crafting table.
   */
  private static Inventory contentsAfterCrafting(Inventory inv, ItemStack[] input) {
    Inventory after = Bukkit.createInventory(null, inv.getSize());
    for (int i = 0; i < inv.getSize(); i++) {
      ItemStack item = inv.getItem(i);
      after.setItem(i, item == null ? null : item.clone());
    }
    consumeInputs(after, input);
    return after;
  }

  private static void consumeInputs(Inventory inv, ItemStack[] input) {
    for (int i = 0; i < input.length; i++) {
      if (input[i] != null) {
        InventoryCompat.consumeSlot(inv, i, input[i].getAmount(), true);
      }
    }
  }
}
