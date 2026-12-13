package ru.magmaworld.alchanvil;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.Directional;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BrewingStartEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class MagmaAlchAnvil extends JavaPlugin implements Listener {
    private NamespacedKey customKey;
    private File blocksFile;
    private YamlConfiguration blocksConfig;
    private final Set<String> anvils = new HashSet<>();
    private final Set<String> brewers = new HashSet<>();
    private final Map<Enchantment, Integer> limits = Map.of(
            Enchantment.EFFICIENCY, 10, Enchantment.FORTUNE, 5,
            Enchantment.UNBREAKING, 5, Enchantment.PROTECTION, 5, Enchantment.SHARPNESS, 7
    );

    @Override
    public void onEnable() {
        customKey = new NamespacedKey(this, "custom_block");
        blocksFile = new File(getDataFolder(), "blocks.yml");
        if (!blocksFile.exists()) blocksFile.getParentFile().mkdirs();
        blocksConfig = YamlConfiguration.loadConfiguration(blocksFile);
        anvils.addAll(blocksConfig.getStringList("anvils"));
        brewers.addAll(blocksConfig.getStringList("brewers"));
        getServer().getPluginManager().registerEvents(this, this);
    }

    private String locKey(Location l) { return l.getWorld().getName() + ":" + l.getBlockX() + ":" + l.getBlockY() + ":" + l.getBlockZ(); }
    private void saveBlocks() {
        blocksConfig.set("anvils", new ArrayList<>(anvils));
        blocksConfig.set("brewers", new ArrayList<>(brewers));
        try { blocksConfig.save(blocksFile); } catch (IOException ignored) {}
    }
    private Component txt(String s, NamedTextColor c, boolean bold) {
        Component comp = Component.text(s, c).decoration(TextDecoration.ITALIC, false);
        return bold ? comp.decoration(TextDecoration.BOLD, true) : comp;
    }

    public ItemStack getAnvilItem() {
        ItemStack it = new ItemStack(Material.ANVIL);
        ItemMeta m = it.getItemMeta();
        m.displayName(txt("Наковальня Древних", NamedTextColor.GOLD, true));
        m.lore(List.of(
                txt("• Нерушимая наковальня", NamedTextColor.GRAY, false),
                txt("• Лимиты чар: Острота VII, Эфф. X, Удача V", NamedTextColor.GRAY, false),
                txt("• Скрещивает зелья II уровня в III", NamedTextColor.GRAY, false)
        ));
        m.getPersistentDataContainer().set(customKey, PersistentDataType.STRING, "ANVIL");
        it.setItemMeta(m);
        return it;
    }

    public ItemStack getBrewerItem() {
        ItemStack it = new ItemStack(Material.BREWING_STAND);
        ItemMeta m = it.getItemMeta();
        m.displayName(txt("Алхимический котёл", NamedTextColor.LIGHT_PURPLE, true));
        m.lore(List.of(txt("• Варит зелья в 2 раза быстрее", NamedTextColor.GRAY, false)));
        m.getPersistentDataContainer().set(customKey, PersistentDataType.STRING, "BREWER");
        it.setItemMeta(m);
        return it;
    }
      @Override
    public boolean onCommand(CommandSender s, Command cmd, String lbl, String[] args) {
        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            s.sendMessage(txt("/magmaalch give <игрок> <anvil|brewer> [кол-во]", NamedTextColor.RED, false));
            return true;
        }
        Player p = Bukkit.getPlayer(args[1]);
        if (p == null) { s.sendMessage(txt("Игрок не в сети.", NamedTextColor.RED, false)); return true; }
        int amt = 1;
        if (args.length >= 4) { try { amt = Integer.parseInt(args[3]); } catch (NumberFormatException ignored) {} }
        ItemStack it = args[2].equalsIgnoreCase("anvil") ? getAnvilItem() : args[2].equalsIgnoreCase("brewer") ? getBrewerItem() : null;
        if (it == null) return true;
        it.setAmount(amt);
        p.getInventory().addItem(it);
        s.sendMessage(txt("Выдано!", NamedTextColor.GREEN, false));
        return true;
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        ItemMeta m = e.getItemInHand().getItemMeta();
        if (m == null) return;
        String t = m.getPersistentDataContainer().get(customKey, PersistentDataType.STRING);
        if ("ANVIL".equals(t)) { anvils.add(locKey(e.getBlock().getLocation())); saveBlocks(); }
        if ("BREWER".equals(t)) { brewers.add(locKey(e.getBlock().getLocation())); saveBlocks(); }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        String k = locKey(e.getBlock().getLocation());
        if (anvils.remove(k)) { saveBlocks(); e.setDropItems(false); e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation(), getAnvilItem()); }
        else if (brewers.remove(k)) { saveBlocks(); e.setDropItems(false); e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation(), getBrewerItem()); }
    }

    @EventHandler
    public void onBrew(BrewingStartEvent e) { if (brewers.contains(locKey(e.getBlock().getLocation()))) e.setTotalBrewTime(200); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PrepareAnvilEvent e) {
        AnvilInventory inv = e.getInventory();
        if (inv.getLocation() == null || !anvils.contains(locKey(inv.getLocation()))) return;
        ItemStack l = inv.getItem(0), r = inv.getItem(1);
        if (l == null || r == null) return;
        if (l.getType() == Material.POTION && r.getType() == Material.POTION) {
            PotionEffectType t1 = getLvl2(l), t2 = getLvl2(r);
            if (t1 != null && t1.equals(t2)) {
                int c = Math.min(l.getAmount(), r.getAmount());
                e.setResult(makeLvl3(t1, c));
                inv.setRepairCost(c * 10);
                return;
            }
        }
        ItemStack res = l.clone();
        Map<Enchantment, Integer> le = getEnch(l), re = getEnch(r);
        if (re.isEmpty()) return;
        boolean ok = false;
        int cost = 0;
        for (var en : re.entrySet()) {
            Enchantment ench = en.getKey();
            int rl = en.getValue(), ll = le.getOrDefault(ench, 0);
            if (l.getType() != Material.ENCHANTED_BOOK && !ench.canEnchantItem(l)) continue;
            int max = limits.getOrDefault(ench, ench.getMaxLevel());
            int nl = (ll == rl) ? Math.min(ll + 1, max) : Math.min(Math.max(ll, rl), max);
            if (nl > ll) { setEnch(res, ench, nl); ok = true; cost += nl * 2; }
        }
        if (ok) { e.setResult(res); inv.setRepairCost(Math.max(1, cost)); }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory() instanceof AnvilInventory inv)) return;
        if (inv.getLocation() == null || !anvils.contains(locKey(inv.getLocation()))) return;
        Block b = inv.getLocation().getBlock();
        Bukkit.getScheduler().runTask(this, () -> {
            if (b.getType() == Material.CHIPPED_ANVIL || b.getType() == Material.DAMAGED_ANVIL) {
                if (b.getBlockData() instanceof Directional old) { Directional nd = (Directional) Material.ANVIL.createBlockData(); nd.setFacing(old.getFacing()); b.setBlockData(nd); }
                else b.setType(Material.ANVIL);
            }
        });
        if (e.getRawSlot() == 2) {
            ItemStack l = inv.getItem(0), r = inv.getItem(1), res = inv.getItem(2);
            if (l != null && r != null && res != null && l.getType() == Material.POTION && r.getType() == Material.POTION) {
                Player p = (Player) e.getWhoClicked();
                int cost = inv.getRepairCost();
                if (p.getGameMode() != GameMode.CREATIVE && p.getLevel() < cost) return;
                e.setCancelled(true);
                int used = res.getAmount();
                if (p.getGameMode() != GameMode.CREATIVE) p.setLevel(p.getLevel() - cost);
                if (e.isShiftClick()) p.getInventory().addItem(res.clone()); else p.setItemOnCursor(res.clone());
                l.setAmount(l.getAmount() - used); r.setAmount(r.getAmount() - used);
                inv.setItem(0, l.getAmount() > 0 ? l : null); inv.setItem(1, r.getAmount() > 0 ? r : null); inv.setItem(2, null);
                p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1f);
            }
        }
    }

    private PotionEffectType getLvl2(ItemStack it) {
        if (!(it.getItemMeta() instanceof PotionMeta m)) return null;
        for (PotionEffect ef : m.getCustomEffects())
            if (ef.getAmplifier() == 1 && (ef.getType().equals(PotionEffectType.STRENGTH) || ef.getType().equals(PotionEffectType.SPEED))) return ef.getType();
        if (m.getBasePotionType() == PotionType.STRONG_STRENGTH) return PotionEffectType.STRENGTH;
        if (m.getBasePotionType() == PotionType.STRONG_SWIFTNESS) return PotionEffectType.SPEED;
        return null;
    }

    private ItemStack makeLvl3(PotionEffectType t, int amt) {
        ItemStack it = new ItemStack(Material.POTION, amt);
        PotionMeta m = (PotionMeta) it.getItemMeta();
        m.clearCustomEffects();
        m.addCustomEffect(new PotionEffect(t, 3600, 2), true);
        if (t.equals(PotionEffectType.STRENGTH)) { m.setColor(Color.fromRGB(147, 36, 35)); m.displayName(txt("Зелье силы III", NamedTextColor.RED, false)); }
        else { m.setColor(Color.fromRGB(124, 175, 198)); m.displayName(txt("Зелье стремительности III", NamedTextColor.AQUA, false)); }
        it.setItemMeta(m);
        return it;
    }

    private Map<Enchantment, Integer> getEnch(ItemStack it) { return (it.getItemMeta() instanceof EnchantmentStorageMeta bm) ? bm.getStoredEnchants() : it.getEnchantments(); }
    private void setEnch(ItemStack it, Enchantment e, int l) {
        if (it.getItemMeta() instanceof EnchantmentStorageMeta bm) { bm.addStoredEnchant(e, l, true); it.setItemMeta(bm); }
        else it.addUnsafeEnchantment(e, l);
    }
    }
