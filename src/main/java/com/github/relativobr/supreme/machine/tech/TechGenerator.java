package com.github.relativobr.supreme.machine.tech;

import com.github.relativobr.supreme.util.CompatUtils;
import com.github.relativobr.supreme.util.MaterialCompat;
import io.github.thebusybiscuit.slimefun5.libraries.xseries.XMaterial;
import com.github.relativobr.supreme.Supreme;
import com.github.relativobr.supreme.generic.machine.SimpleItemContainerMachine;
import com.github.relativobr.supreme.generic.recipe.AbstractItemRecipe;
import com.github.relativobr.supreme.generic.recipe.InventoryRecipe;
import com.github.relativobr.supreme.machine.tech.MobTechGeneric.MobTechType;
import com.github.relativobr.supreme.resource.SupremeComponents;
import com.github.relativobr.supreme.resource.mobtech.MobTech;
import com.github.relativobr.supreme.util.ItemGroups;
import com.github.relativobr.supreme.util.SupremeItemStack;
import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun5.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun5.core.attributes.MachineTier;
import io.github.thebusybiscuit.slimefun5.core.attributes.MachineType;
import io.github.thebusybiscuit.slimefun5.core.attributes.Radioactive;
import io.github.thebusybiscuit.slimefun5.core.attributes.Radioactivity;
import io.github.thebusybiscuit.slimefun5.implementation.SlimefunItems;
import io.github.thebusybiscuit.slimefun5.implementation.items.blocks.UnplaceableBlock;
import io.github.thebusybiscuit.slimefun5.libraries.commons.lang.Validate;
import io.github.thebusybiscuit.slimefun5.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun5.libraries.keys.NamespacedKey;
import io.github.thebusybiscuit.slimefun5.utils.ChestMenuUtils;
import io.github.thebusybiscuit.slimefun5.utils.SlimefunUtils;
import io.github.thebusybiscuit.slimefun5.utils.compatibility.PdcCompat;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.CSCoreLibPlugin.general.Inventory.ChestMenu;
import me.mrCookieSlime.CSCoreLibPlugin.general.Inventory.ClickAction;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.inventory.InventoryFit;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class TechGenerator extends SimpleItemContainerMachine implements Radioactive {

  public static final SlimefunItemStack TECH_GENERATOR = new SupremeItemStack("SUPREME_TECH_GENERATOR", MaterialCompat.safe(XMaterial.LOOM));

  public static final ItemStack[] RECIPE_TECH_GENERATOR = {SupremeComponents.INDUCTIVE_MACHINE.item(),
      SupremeComponents.SYNTHETIC_RUBY.item(), SupremeComponents.INDUCTIVE_MACHINE.item(),
      SlimefunItems.REINFORCED_ALLOY_INGOT.item(),
      MaterialCompat.stack(XMaterial.LOOM), SlimefunItems.REINFORCED_ALLOY_INGOT.item(),
      SupremeComponents.CARRIAGE_MACHINE.item(),
      SlimefunItems.HEATING_COIL.item(), SupremeComponents.CARRIAGE_MACHINE.item()};

  public static final List<AbstractItemRecipe> receitasParaProduzir = new ArrayList<>();
  private static final int PILE_SIZE = 32;
  private static final double PILE_RADIUS = 2;
  private Map<Block, ItemStack> processing = new ConcurrentHashMap<>();
  private Map<Block, Integer> progressTime = new ConcurrentHashMap<>();
  private int speed = 1;

  public TechGenerator(SlimefunItemStack item, ItemStack[] recipe) {
    super(ItemGroups.MACHINES_CATEGORY, item, RecipeType.ENHANCED_CRAFTING_TABLE, recipe);
  }

  public static void addRecipesToProcess(ItemStack input, ItemStack output) {
    receitasParaProduzir.add(new AbstractItemRecipe(input, output));
  }

  public static void preSetup(Supreme plugin, SlimefunItemStack item, Material input,
      Material output) {
    preSetup(plugin, 1, item, new ItemStack(input), new ItemStack(output));
  }

  public static void preSetup(Supreme plugin, SlimefunItemStack item, ItemStack input,
      ItemStack output) {
    preSetup(plugin, 1, item, input, output);
  }

  public static void preSetup(Supreme plugin, int tierCard, SlimefunItemStack item, ItemStack input,
      ItemStack output) {
    preSetup(plugin, tierCard, item, input, input, output);
  }

  public static void preSetup(Supreme plugin, int tierCard, SlimefunItemStack item,
      ItemStack input1, ItemStack input2,
      ItemStack output) {
    new UnplaceableBlock(ItemGroups.CARDS_CATEGORY, item, RecipeType.ENHANCED_CRAFTING_TABLE,
        new ItemStack[]{new ItemStack(input1), new ItemStack(input2), new ItemStack(input1),
            new ItemStack(input2),
            getCardTier(tierCard), new ItemStack(input2), new ItemStack(input1),
            new ItemStack(input2),
            new ItemStack(input1)}).register(plugin);
    TechGenerator.addRecipesToProcess(item.item(), output);
  }

  @Nonnull
  private static ItemStack getCardTier(int tierCard) {
    if (tierCard >= 3) {
      return SupremeComponents.CENTER_CARD_ULTIMATE.item();
    } else if (tierCard == 2) {
      return SupremeComponents.CENTER_CARD_ADVANCED.item();
    } else {
      return SupremeComponents.CENTER_CARD_SIMPLE.item();
    }
  }

  private static void invalidStatus(BlockMenu menu, String txt) {
    for (int i : InventoryRecipe.TECH_GENERATOR_PROGRESS_BAR_SLOT) {
      menu.replaceExistingItem(i, CustomItemStack.create(MaterialCompat.safe(XMaterial.RED_STAINED_GLASS_PANE), txt));
    }
  }

  private static void invalidStatus(BlockMenu menu, Material material, String txt) {
    for (int i : InventoryRecipe.TECH_GENERATOR_PROGRESS_BAR_SLOT) {
      menu.replaceExistingItem(i, CustomItemStack.create(material, txt));
    }
  }

  public List<AbstractItemRecipe> getRecipeShow() {

    return receitasParaProduzir.stream().filter(o -> o.getInput() != null)
        .sorted((o1, o2) -> Integer.compare(o1.getInput().length, o2.getInput().length))
        .collect(Collectors.toList());
  }

  public List<AbstractItemRecipe> getRecipeProcess() {

    return receitasParaProduzir.stream().filter(o -> o.getInput() != null)
        .sorted((o1, o2) -> Integer.compare(o2.getInput().length, o1.getInput().length))
        .collect(Collectors.toList());
  }

  @Override
  public int[] getInputSlots() {
    return InventoryRecipe.TECH_GENERATOR_INPUT_SLOTS;
  }

  @Override
  public int[] getOutputSlots() {
    return InventoryRecipe.TECH_GENERATOR_OUTPUT_SLOTS;
  }

  @Override
  protected void constructMenu(BlockMenuPreset preset) {

    for (int i : InventoryRecipe.TECH_GENERATOR_BORDER) {
      preset.addItem(i, CustomItemStack.create(MaterialCompat.safe(XMaterial.GRAY_STAINED_GLASS_PANE), " ", new String[0]),
          ChestMenuUtils.getEmptyClickHandler());
    }

    for (int i : InventoryRecipe.TECH_GENERATOR_BORDER_IN) {
      preset.addItem(i, CustomItemStack.create(MaterialCompat.safe(XMaterial.BLUE_STAINED_GLASS_PANE), " ", new String[0]),
          ChestMenuUtils.getEmptyClickHandler());
    }

    for (int i : InventoryRecipe.TECH_GENERATOR_BORDER_OUT) {
      preset.addItem(i, CustomItemStack.create(MaterialCompat.safe(XMaterial.ORANGE_STAINED_GLASS_PANE), " ", new String[0]),
          ChestMenuUtils.getEmptyClickHandler());
    }

    for (int i : InventoryRecipe.TECH_GENERATOR_PROGRESS_BAR_SLOT) {
      preset.addItem(i, CustomItemStack.create(MaterialCompat.safe(XMaterial.BLACK_STAINED_GLASS_PANE), " ", new String[0]),
          ChestMenuUtils.getEmptyClickHandler());
    }

    for (int i : InventoryRecipe.TECH_GENERATOR_OUTPUT_SLOTS) {
      preset.addMenuClickHandler(i, new ChestMenu.AdvancedMenuClickHandler() {
        @Override
        public boolean onClick(Player p, int slot, ItemStack cursor, ClickAction action) {
          return false;
        }

        @Override
        public boolean onClick(InventoryClickEvent e, Player p, int slot, ItemStack cursor,
            ClickAction action) {
          if (cursor == null) {
            return true;
          }
          return cursor.getType() == MaterialCompat.safe(XMaterial.AIR);
        }
      });
    }

  }

  @Override
  public void preRegister() {
    this.addItemHandler(new BlockTicker() {
      @Override
      public void tick(Block b, SlimefunItem sf, Config data) {
        TechGenerator.this.tick(b);
      }

      public boolean isSynchronized() {
        return false;
      }
    });
  }

  public void tick(Block b) {

    BlockMenu inv = BlockStorage.getInventory(b);

    // Unlikely but blockmenus can be null
    if (inv == null) {
      return;
    }

    final ItemStack itemProduction = processing.get(b);
    if (itemProduction == null) {
      final ItemStack validRecipeItem = validRecipeItem(inv);

      if (validRecipeItem != null) {

        invalidStatus(inv, validRecipeItem.getType(), " ");

        processing.put(b, validRecipeItem);
        progressTime.put(b, (getTimeProcess() * 2));

      } else {

        invalidStatus(inv, "&cCards unidentified");

      }

    } else {

      if (this.getProgressTime(b) <= 0) {

        finishProduction(b, inv, itemProduction);

      } else {
        final ItemStack validRecipeItem = validRecipeItem(inv);

        if (SlimefunUtils.isItemSimilar(validRecipeItem, itemProduction, false, false)) {

          this.processTicks(b, inv, itemProduction);

        } else {

          processing.remove(b);
          progressTime.put(b, 0);
          invalidStatus(inv, MaterialCompat.safe(XMaterial.BLACK_STAINED_GLASS_PANE), " ");
        }
      }
    }
  }

  /**
   * @implNote What does not fit is dropped on the main thread, where that is allowed. Until then the production stays
   *           finished, so this may be called again and does nothing the second time. With clone cards one production is
   *           over a thousand items every few seconds, which is why it waits beside a pile of them.
   */
  private void finishProduction(Block b, BlockMenu inv, ItemStack production) {
    if (processing.get(b) != production || getProgressTime(b) > 0 || !equals(BlockStorage.check(b))) {
      return;
    }

    ItemStack[] outputs = outputsOf(inv, production);

    if (!InventoryFit.fitAll(inv.toInventory(), outputs, getOutputSlots())) {
      if (!Bukkit.isPrimaryThread()) {
        Bukkit.getScheduler().runTask(Supreme.inst(), () -> finishProduction(b, inv, production));
        return;
      } else if (isPiledUp(b, production)) {
        invalidStatus(inv, "&cOutput full");
        return;
      }
    }

    for (ItemStack output : outputs) {
      ItemStack rest = inv.pushItem(output, getOutputSlots());

      if (rest != null) {
        drop(b, rest);
      }
    }

    processing.remove(b);
    progressTime.put(b, 0);
    invalidStatus(inv, MaterialCompat.safe(XMaterial.BLACK_STAINED_GLASS_PANE), " ");
  }

  /** @implNote At once where that is allowed, since a task planned for the next tick is lost when the server stops. */
  private static void drop(Block b, ItemStack rest) {
    if (Bukkit.isPrimaryThread()) {
      b.getWorld().dropItemNaturally(b.getLocation(), rest);
    } else {
      Bukkit.getScheduler().runTask(Supreme.inst(), () -> b.getWorld().dropItemNaturally(b.getLocation(), rest));
    }
  }

  private static boolean isPiledUp(Block b, ItemStack production) {
    return b.getWorld().getNearbyEntities(b.getLocation(), PILE_RADIUS, PILE_RADIUS, PILE_RADIUS).stream()
        .filter(entity -> entity instanceof Item && ((Item) entity).getItemStack().getType() == production.getType())
        .count() >= PILE_SIZE;
  }

  private ItemStack[] outputsOf(BlockMenu inv, ItemStack production) {
    List<ItemStack> outputs = new ArrayList<>();
    outputs.add(CustomItemStack.create(production, Supreme.getSupremeOptions().getMaxAmountTechGenerator()));

    for (int card = 1; card <= 4; card++) {
      addClones(outputs, inv.getItemInSlot(getInputSlots()[card]), production);
    }

    return outputs.toArray(new ItemStack[0]);
  }

  private void addClones(List<ItemStack> outputs, ItemStack card, ItemStack production) {
    SlimefunItem slimefunItem = card == null ? null : SlimefunItem.getByItem(card);

    if (slimefunItem instanceof MobTech) {
      MobTech mobTech = (MobTech) slimefunItem;

      if (mobTech.getMobTechType() == MobTechType.ROBOTIC_CLONING || mobTech.getMobTechType() == MobTechType.MUTATION_LUCK) {
        int tier = mobTech.getMobTechTier();
        int amount = Math.min(card.getAmount() * tier, Supreme.getSupremeOptions().getMaxAmountTechGenerator());
        int copies = 1 + (tier >= 4 ? 1 : 0) + (tier >= 6 ? 1 : 0) + (tier >= 9 ? 1 : 0);

        for (int copy = 0; copy < copies && amount > 0; copy++) {
          outputs.add(CustomItemStack.create(production, amount));
        }
      }
    }
  }

  public int getProgressTime(Block b) {
    return progressTime.get(b) != null ? progressTime.get(b) : (getTimeProcess() * 2);
  }

  private void processTicks(Block b, BlockMenu inv, ItemStack result) {
    int ticksLeft = this.getProgressTime(b);
    if (ticksLeft > 0) {

      if (takeCharge(b.getLocation(), inv)) {

        int time = checkUpTime(ticksLeft, inv);

        if (time < 0) {
          time = 0;
        }
        progressTime.put(b, time);

        int ticksTotal = getTimeProcess() * 2;

        for (int i : InventoryRecipe.TECH_GENERATOR_PROGRESS_BAR_SLOT) {
          ChestMenuUtils.updateProgressbar(inv, i, Math.round(ticksLeft / this.getSpeed()),
              Math.round(ticksTotal / this.getSpeed()), result);
        }
      } else {
        final int downConsumption = checkDownConsumption(this.getEnergyConsumption(), inv);
        invalidStatus(inv, "&cNo power on the machine (" + downConsumption + " J/tick)");
      }
    } else {
      invalidStatus(inv, "&cMachine time failure");
    }
  }

  private int checkUpTime(int time, BlockMenu inv) {

    time = time - this.getSpeed();

    time = checkTimeSlot(inv.getItemInSlot(getInputSlots()[1]), time);
    time = checkTimeSlot(inv.getItemInSlot(getInputSlots()[2]), time);
    time = checkTimeSlot(inv.getItemInSlot(getInputSlots()[3]), time);
    time = checkTimeSlot(inv.getItemInSlot(getInputSlots()[4]), time);

    return time;
  }

  private int checkTimeSlot(ItemStack input, int time) {
    if (input != null) {
      SlimefunItem slimefunItem = SlimefunItem.getByItem(input);
      if (slimefunItem instanceof MobTech) {
        int roundTimeAmount = Math.round(input.getAmount() * 0.015625F);
        final MobTech mobTech = (MobTech) slimefunItem;
        if (mobTech.getMobTechType() == MobTechType.ROBOTIC_ACCELERATION
            || mobTech.getMobTechType() == MobTechType.MUTATION_BERSERK) {
          time = time - (mobTech.getMobTechTier() + 1) * roundTimeAmount;
        } else {
          time = time - roundTimeAmount;
        }
      }
    }
    return time;
  }

  protected boolean takeCharge(@Nonnull Location l, BlockMenu inv) {
    Validate.notNull(l, "Can't attempt to take charge from a null location!");
    if (this.isChargeable()) {
      int charge = this.getCharge(l);
      int consumption = checkDownConsumption(this.getEnergyConsumption(), inv);
      if (charge < consumption) {
        return false;
      } else {
        this.setCharge(l, charge - consumption);
        return true;
      }
    } else {
      return true;
    }
  }

  private int checkDownConsumption(int consumption, BlockMenu inv) {
    consumption = checkConsumptionSlot(inv.getItemInSlot(getInputSlots()[1]), consumption);
    consumption = checkConsumptionSlot(inv.getItemInSlot(getInputSlots()[2]), consumption);
    consumption = checkConsumptionSlot(inv.getItemInSlot(getInputSlots()[3]), consumption);
    consumption = checkConsumptionSlot(inv.getItemInSlot(getInputSlots()[4]), consumption);
    return Math.max(consumption, 1);
  }

  private int checkConsumptionSlot(ItemStack input, int consumption) {
    if (input != null && !CompatUtils.isAir(input.getType()) && input.getItemMeta() != null) {
      NamespacedKey tier = new NamespacedKey(Supreme.inst(), "mob_tech_tier");
      NamespacedKey type = new NamespacedKey(Supreme.inst(), "mob_tech_type");
      ItemMeta itemMeta = input.getItemMeta();
      if (PdcCompat.has(itemMeta, tier, "INTEGER") && PdcCompat.has(itemMeta, type, "STRING")) {
        MobTechType mobTechType = MobTechType.valueOf(PdcCompat.getString(itemMeta, type));
        int mobTechTier = PdcCompat.getInt(itemMeta, tier);
        float perceptual = (mobTechTier + 1) * input.getAmount() * 0.15625F;
        if (mobTechType == MobTechType.ROBOTIC_EFFICIENCY || mobTechType == MobTechType.MUTATION_INTELLIGENCE) {
          int adjustEnergy = Math.round(consumption / 100F * perceptual);
          consumption = consumption - adjustEnergy;
        }
        if (mobTechType == MobTechType.ROBOTIC_ACCELERATION || mobTechType == MobTechType.MUTATION_BERSERK) {
          int adjustEnergy = Math.round(consumption / 100F * perceptual);
          consumption = consumption + adjustEnergy;
        }
      } else {
          SlimefunItem slimefunItem = SlimefunItem.getByItem(input);
          if (slimefunItem instanceof MobTech) {
            PdcCompat.setInt(itemMeta, tier, ((MobTech) slimefunItem).getMobTechTier());
            PdcCompat.setString(itemMeta, type, ((MobTech) slimefunItem).getMobTechType().name());
            input.setItemMeta(itemMeta);
          }
      }
    }
    return consumption;
  }

  @Nullable
  private ItemStack validRecipeItem(BlockMenu inv) {

    for (AbstractItemRecipe produce : this.getRecipeProcess()) {
      if (SlimefunUtils.isItemSimilar(inv.getItemInSlot(getInputSlots()[0]),
          produce.getFirstItemInput(), false, true)) {
        return produce.getFirstItemOutput();
      }

    }
    return null;
  }

  @Nonnull
  @Override
  public List<ItemStack> getDisplayRecipes() {
    List<ItemStack> displayRecipes = new ArrayList();
    for (AbstractItemRecipe recipe : this.getRecipeShow()) {
      if (recipe != null) {
        ItemStack itemStack = recipe.getFirstItemOutput().clone();
        itemStack.setAmount(Supreme.getSupremeOptions().getMaxAmountTechGenerator());
        displayRecipes.add(recipe.getFirstItemInput());
        displayRecipes.add(itemStack);
      }
    }
    return displayRecipes;
  }

  public int getSpeed() {
    return speed;
  }

  public TechGenerator setSpeed(int speed) {
    this.speed = speed;
    return this;
  }

  @Nonnull
  @Override
  public Radioactivity getRadioactivity() {
    return Radioactivity.LOW;
  }
}