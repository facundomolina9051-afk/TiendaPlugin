package com.ejemplo.tiendaplugin;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

public class TiendaPlugin extends JavaPlugin implements Listener {
    private Economy econ = null;
    private final Map<String, List<Material>> categorias = new HashMap<>();
    private final Map<UUID, Material> selMaterial = new HashMap<>();
    private final Map<UUID, Integer> selCantidad = new HashMap<>();
    private final Map<UUID, String> selVolver = new HashMap<>();

    private static final Set<String> GRANJA_EXTRA = Set.of(
        "WHEAT","SUGAR_CANE","BAMBOO","CACTUS","KELP","DRIED_KELP_BLOCK","COCOA_BEANS","NETHER_WART",
        "BROWN_MUSHROOM","RED_MUSHROOM","PUMPKIN","CARVED_PUMPKIN","MELON","HAY_BLOCK","HONEYCOMB",
        "HONEY_BLOCK","HONEYCOMB_BLOCK","EGG","MILK_BUCKET","BONE_MEAL","SWEET_BERRIES","GLOW_BERRIES"
    );

    private static final Set<String> MINERALES_LISTA = Set.of(
        "COAL","CHARCOAL","COAL_BLOCK","RAW_COPPER","COPPER_INGOT","COPPER_BLOCK",
        "RAW_IRON","IRON_INGOT","IRON_BLOCK","RAW_GOLD","GOLD_INGOT","GOLD_BLOCK",
        "REDSTONE","REDSTONE_BLOCK","LAPIS_LAZULI","LAPIS_BLOCK",
        "DIAMOND","DIAMOND_BLOCK","EMERALD","EMERALD_BLOCK",
        "QUARTZ","QUARTZ_BLOCK","AMETHYST_SHARD","AMETHYST_BLOCK",
        "ANCIENT_DEBRIS","NETHERITE_SCRAP","NETHERITE_INGOT","NETHERITE_BLOCK"
    );

    @Override
    public void onEnable() {
        if (!setupEconomy()) { getServer().getPluginManager().disablePlugin(this); return; }
        saveDefaultConfig();
        cargarCategorias();
        getServer().getPluginManager().registerEvents(this, this);
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        econ = rsp.getProvider();
        return econ != null;
    }

    private void cargarCategorias() {
        List<Material> madera = new ArrayList<>(), lanas = new ArrayList<>(), concreto = new ArrayList<>(),
                cemento = new ArrayList<>(), vidrio = new ArrayList<>(), camas = new ArrayList<>(),
                granja = new ArrayList<>(), minerales = new ArrayList<>();
        for (Material mat : Material.values()) {
            if (!mat.isItem() || mat.isLegacy()) continue;
            String n = mat.name();
            if (esMadera(n)) madera.add(mat);
            else if (n.endsWith("_WOOL")) lanas.add(mat);
            else if (n.endsWith("_CONCRETE")) concreto.add(mat);
            else if (n.endsWith("_CONCRETE_POWDER")) cemento.add(mat);
            else if (n.equals("GLASS") || n.endsWith("_STAINED_GLASS") || n.equals("GLASS_PANE") || n.endsWith("_STAINED_GLASS_PANE")) vidrio.add(mat);
            else if (n.endsWith("_BED")) camas.add(mat);
            else if (esMineral(n)) minerales.add(mat);
            else if (esGranja(mat)) granja.add(mat);
        }
        categorias.put("MADERA", madera); categorias.put("LANAS", lanas); categorias.put("CONCRETO", concreto);
        categorias.put("CEMENTO", cemento); categorias.put("VIDRIO", vidrio); categorias.put("CAMAS", camas);
        categorias.put("GRANJA", granja); categorias.put("MINERALES", minerales);
    }

    private boolean esMadera(String n) {
        if (n.endsWith("_LOG") || n.endsWith("_WOOD") || n.endsWith("_STEM") || n.endsWith("_HYPHAE") || n.endsWith("_PLANKS") || n.equals("BAMBOO_BLOCK") || n.equals("STRIPPED_BAMBOO_BLOCK")) return true;
        for (String t : List.of("OAK","SPRUCE","BIRCH","JUNGLE","ACACIA","DARK_OAK","MANGROVE","CHERRY","CRIMSON","WARPED","PALE_OAK")) {
            if (n.startsWith(t + "_STAIRS") || n.startsWith(t + "_SLAB")) return true;
        }
        return false;
    }

    private boolean esMineral(String n) {
        return n.endsWith("_ORE") || MINERALES_LISTA.contains(n);
    }

    private boolean esGranja(Material mat) {
        String n = mat.name();
        if (Set.of("ROTTEN_FLESH","SPIDER_EYE","PUFFERFISH","POISONOUS_POTATO","ENCHANTED_GOLDEN_APPLE","CHORUS_FRUIT","OMINOUS_BOTTLE").contains(n)) return false;
        return mat.isEdible() || n.endsWith("_SEEDS") || GRANJA_EXTRA.contains(n);
    }

    private String clavePrecio(Material mat) {
        String n = mat.name();
        if (n.endsWith("_SWORD") || n.endsWith("_AXE") || n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL") || n.endsWith("_HOE")
                || n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS")
                || n.equals("BOW") || n.equals("CROSSBOW") || n.equals("SHIELD") || n.equals("TRIDENT") || n.equals("MACE")) return null;
        if (n.endsWith("_LOG") || n.endsWith("_WOOD") || n.endsWith("_STEM") || n.endsWith("_HYPHAE") || n.contains("BAMBOO_BLOCK")) return "troncos";
        if (n.endsWith("_PLANKS")) return "maderas";
        if (n.endsWith("_STAIRS")) return "escaleras";
        if (n.endsWith("_SLAB")) return "slabs";
        if (n.endsWith("_WOOL")) return "lanas";
        if (n.endsWith("_CONCRETE")) return "concreto";
        if (n.endsWith("_CONCRETE_POWDER")) return "cemento";
        if (n.contains("GLASS")) return "vidrio";
        if (n.endsWith("_BED")) return "camas";
        if (esMineral(n)) {
            if (n.equals("NETHERITE_BLOCK")) return "netherite-bloque";
            if (n.contains("NETHERITE") || n.equals("ANCIENT_DEBRIS")) return "netherite";
            if (n.contains("DIAMOND") || n.contains("EMERALD") || n.contains("GOLD")) return "minerales-raros";
            return "minerales";
        }
        if (mat.isEdible()) return "comida";
        if (n.endsWith("_SEEDS") || GRANJA_EXTRA.contains(n)) return "granja";
        return null;
    }

    private double getCompra(Material m) {
        String c = clavePrecio(m);
        if (c == null) return -1;
        double base = getConfig().getDouble("precios." + c + ".compra", -1);
        if (base > 0 && esMineral(m.name()) && m.name().endsWith("_BLOCK") && !m.name().equals("NETHERITE_BLOCK")) return base * 9;
        return base;
    }

    private double getVenta(Material m) {
        String c = clavePrecio(m);
        if (c == null) return -1;
        double base = getConfig().getDouble("precios." + c + ".venta", -1);
        if (base > 0 && esMineral(m.name()) && m.name().endsWith("_BLOCK") && !m.name().equals("NETHERITE_BLOCK")) return base * 9;
        return base;
    }

    private String color(String t) { return ChatColor.translateAlternateColorCodes('&', t); }

    private ItemStack boton(Material mat, int cant, String nombre, String... lore) {
        ItemStack item = new ItemStack(mat, Math.max(1, Math.min(64, cant)));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(nombre));
            List<String> l = new ArrayList<>();
            for (String s : lore) l.add(color(s));
            meta.setLore(l);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void abrirPrincipal(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, color(getConfig().getString("titulo-menu", "&8&lTienda del Servidor")));
        inv.setItem(10, boton(Material.OAK_LOG, 1, "&6&lTroncos, Maderas, Escaleras y Slabs", "&7Clic para abrir"));
        inv.setItem(11, boton(Material.RED_WOOL, 1, "&f&lLanas de Colores", "&7Clic para abrir"));
        inv.setItem(12, boton(Material.LIGHT_BLUE_CONCRETE, 1, "&b&lConcreto de Colores", "&7Clic para abrir"));
        inv.setItem(13, boton(Material.YELLOW_CONCRETE_POWDER, 1, "&e&lCemento (Polvo)", "&7Clic para abrir"));
        inv.setItem(14, boton(Material.GLASS, 1, "&3&lVidrios y Paneles", "&7Clic para abrir"));
        inv.setItem(15, boton(Material.RED_BED, 1, "&c&lCamas de Colores", "&7Clic para abrir"));
        inv.setItem(16, boton(Material.GOLDEN_CARROT, 1, "&a&lComidas y Granja", "&7Clic para abrir"));
        inv.setItem(22, boton(Material.DIAMOND, 1, "&b&lMinerales", "&7Clic para abrir"));
        p.openInventory(inv);
    }

    private void abrirCategoria(Player p, String cat, int pag) {
        List<Material> lista = categorias.getOrDefault(cat, List.of());
        int totalPag = Math.max(1, (int) Math.ceil(lista.size() / 45.0));
        pag = Math.max(1, Math.min(pag, totalPag));
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_GRAY + "Tienda: " + cat + " #" + pag);
        int ini = (pag - 1) * 45, fin = Math.min(ini + 45, lista.size());
        for (int i = ini; i < fin; i++) {
            Material m = lista.get(i);
            double c = getCompra(m), v = getVenta(m);
            inv.setItem(i - ini, boton(m, 1, "&f" + m.name(), "&7----------------", "&aCompra (1x): &f$" + c, "&eVenta (1x): &f$" + v, "&7----------------", "&bClic para elegir cantidad"));
        }
        if (pag > 1) inv.setItem(45, boton(Material.ARROW, 1, "&e<- Anterior"));
        inv.setItem(49, boton(Material.BARRIER, 1, "&cVolver al Menú"));
        if (pag < totalPag) inv.setItem(53, boton(Material.ARROW, 1, "&eSiguiente ->"));
        p.openInventory(inv);
    }

    private void abrirSelector(Player p) {
        Material mat = selMaterial.get(p.getUniqueId());
        int cant = selCantidad.getOrDefault(p.getUniqueId(), 1);
        double unitario = getCompra(mat);
        double total = unitario * cant;

        Inventory inv = Bukkit.createInventory(null, 27, ChatColor.DARK_GRAY + "Seleccionar Cantidad");
        inv.setItem(10, boton(Material.RED_STAINED_GLASS_PANE, 16, "&c&l-16", "&7Quitar 16 unidades"));
        inv.setItem(11, boton(Material.RED_STAINED_GLASS_PANE, 1, "&c&l-1", "&7Quitar 1 unidad"));
        inv.setItem(13, boton(mat, cant, "&e&l" + mat.name(), "&7----------------", "&fCantidad: &a" + cant, "&fPrecio unitario: &e$" + unitario, "&fTotal a pagar: &6&l$" + total, "&7----------------"));
        inv.setItem(15, boton(Material.LIME_STAINED_GLASS_PANE, 1, "&a&l+1", "&7Agregar 1 unidad"));
        inv.setItem(16, boton(Material.LIME_STAINED_GLASS_PANE, 16, "&a&l+16", "&7Agregar 16 unidades"));
        inv.setItem(21, boton(Material.LIME_WOOL, 1, "&a&lCOMPRAR (" + cant + "x)", "&7Total: &6$" + total, "&eClic para confirmar compra"));
        inv.setItem(23, boton(Material.RED_WOOL, 1, "&c&lNO COMPRAR", "&7Cancelar y volver atrás"));
        p.openInventory(inv);
    }

    @EventHandler
    public void alClick(InventoryClickEvent e) {
        String titulo = e.getView().getTitle(), titPrin = color(getConfig().getString("titulo-menu", "&8&lTienda del Servidor"));
        String titSel = ChatColor.DARK_GRAY + "Seleccionar Cantidad";
        if (!titulo.equals(titPrin) && !titulo.startsWith(ChatColor.DARK_GRAY + "Tienda: ") && !titulo.equals(titSel)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getCurrentItem() == null || e.getCurrentItem().getType() == Material.AIR) return;
        int slot = e.getRawSlot();

        if (titulo.equals(titSel)) {
            UUID id = p.getUniqueId();
            Material mat = selMaterial.get(id);
            if (mat == null) { p.closeInventory(); return; }
            int cant = selCantidad.getOrDefault(id, 1);

            if (slot == 10) { selCantidad.put(id, Math.max(1, cant - 16)); abrirSelector(p); }
            else if (slot == 11) { selCantidad.put(id, Math.max(1, cant - 1)); abrirSelector(p); }
            else if (slot == 15) { selCantidad.put(id, Math.min(64, cant + 1)); abrirSelector(p); }
            else if (slot == 16) { selCantidad.put(id, Math.min(64, cant + 16)); abrirSelector(p); }
            else if (slot == 21) {
                double total = getCompra(mat) * cant;
                if (!econ.has(p, total)) { p.sendMessage(ChatColor.RED + "No tienes suficiente dinero ($" + total + ")."); return; }
                if (p.getInventory().firstEmpty() == -1) { p.sendMessage(ChatColor.RED + "Tu inventario está lleno."); return; }
                econ.withdrawPlayer(p, total);
                p.getInventory().addItem(new ItemStack(mat, cant));
                p.sendMessage(ChatColor.GREEN + "Compraste " + ChatColor.YELLOW + cant + "x " + mat.name() + ChatColor.GREEN + " por $" + total);
                p.closeInventory();
            } else if (slot == 23) {
                String[] volver = selVolver.getOrDefault(id, "MADERA#1").split("#");
                abrirCategoria(p, volver[0], Integer.parseInt(volver[1]));
            }
            return;
        }

        if (titulo.equals(titPrin)) {
            if (slot == 10) abrirCategoria(p, "MADERA", 1); else if (slot == 11) abrirCategoria(p, "LANAS", 1);
            else if (slot == 12) abrirCategoria(p, "CONCRETO", 1); else if (slot == 13) abrirCategoria(p, "CEMENTO", 1);
            else if (slot == 14) abrirCategoria(p, "VIDRIO", 1); else if (slot == 15) abrirCategoria(p, "CAMAS", 1);
            else if (slot == 16) abrirCategoria(p, "GRANJA", 1); else if (slot == 22) abrirCategoria(p, "MINERALES", 1);
            return;
        }

        List<String> partes = Arrays.asList(titulo.replace(ChatColor.DARK_GRAY + "Tienda: ", "").split(" #"));
        String cat = partes.get(0);
        int pag = Integer.parseInt(partes.get(1));
        if (slot == 49) { abrirPrincipal(p); return; }
        if (slot == 45 && e.getCurrentItem().getType() == Material.ARROW) { abrirCategoria(p, cat, pag - 1); return; }
        if (slot == 53 && e.getCurrentItem().getType() == Material.ARROW) { abrirCategoria(p, cat, pag + 1); return; }
        if (slot >= 45) return;

        Material mat = e.getCurrentItem().getType();
        if (getCompra(mat) <= 0) return;
        selMaterial.put(p.getUniqueId(), mat);
        selCantidad.put(p.getUniqueId(), 1);
        selVolver.put(p.getUniqueId(), cat + "#" + pag);
        abrirSelector(p);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();
        if (cmd.equals("tiendareload")) {
            if (!sender.hasPermission("tiendaplugin.admin")) return true;
            reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "¡Precios recargados!");
            return true;
        }
        if (!(sender instanceof Player p)) return true;
        if (cmd.equals("shop")) { abrirPrincipal(p); return true; }
        if (cmd.equals("sell")) {
            ItemStack mano = p.getInventory().getItemInMainHand();
            double v = mano.getType() == Material.AIR ? -1 : getVenta(mano.getType());
            if (v <= 0) { p.sendMessage(ChatColor.RED + "Este ítem no se puede vender."); return true; }
            double ganancia = v * mano.getAmount();
            p.getInventory().setItemInMainHand(null);
            econ.depositPlayer(p, ganancia);
            p.sendMessage(ChatColor.GREEN + "Vendiste todo por $" + ganancia);
            return true;
        }
        if (cmd.equals("sellall")) {
            double total = 0; int count = 0;
            List<ItemStack> inv = Arrays.asList(p.getInventory().getStorageContents());
            for (int i = 0; i < inv.size(); i++) {
                ItemStack it = inv.get(i);
                if (it == null || it.getType() == Material.AIR) continue;
                double v = getVenta(it.getType());
                if (v > 0) { total += v * it.getAmount(); count += it.getAmount(); inv.set(i, null); }
            }
            if (count == 0) { p.sendMessage(ChatColor.RED + "No tienes ítems vendibles."); return true; }
            p.getInventory().setStorageContents(inv.toArray(ItemStack[]::new));
            econ.depositPlayer(p, total);
            p.sendMessage(ChatColor.GREEN + "¡Vendiste " + count + " ítems por $" + total + "!");
            return true;
        }
        return false;
    }
}
