package net.supremesurvival.supremecore.realestate;

import net.supremesurvival.supremecore.commonUtils.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reflection-based Towny listing adapter so we can iterate quickly across Towny API versions.
 */
public class RealEstateManager {

    private static final long CACHE_MS = 20_000L;
    private static final String HANDLE = "RealEstate";

    private static final Comparator<RealEstateListing> LISTING_ORDER = Comparator
            .comparingDouble(RealEstateListing::price)
            .thenComparing(RealEstateListing::townName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(RealEstateListing::worldName, String.CASE_INSENSITIVE_ORDER)
            .thenComparingInt(RealEstateListing::centerX)
            .thenComparingInt(RealEstateListing::centerZ);

    /** Ground materials a player must never spawn on top of. */
    private static final Set<Material> UNSAFE_GROUND = EnumSet.of(
            Material.LAVA, Material.FIRE, Material.SOUL_FIRE, Material.CACTUS,
            Material.MAGMA_BLOCK, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.SWEET_BERRY_BUSH, Material.POWDER_SNOW, Material.VOID_AIR,
            Material.AIR, Material.CAVE_AIR, Material.WATER);

    /** Block contents at feet/head level that make a spot hazardous. */
    private static final Set<Material> HAZARD_BODY = EnumSet.of(
            Material.LAVA, Material.FIRE, Material.SOUL_FIRE, Material.WATER,
            Material.POWDER_SNOW, Material.SWEET_BERRY_BUSH, Material.CACTUS,
            Material.CAMPFIRE, Material.SOUL_CAMPFIRE);

    private List<RealEstateListing> cachedListings = new ArrayList<>();
    private long lastRefresh = 0L;

    public List<RealEstateListing> getListings(String townFilter) {
        if (System.currentTimeMillis() - lastRefresh > CACHE_MS || cachedListings.isEmpty()) {
            cachedListings = fetchTownyListings();
            lastRefresh = System.currentTimeMillis();
        }

        if (townFilter == null || townFilter.isBlank()) {
            return cachedListings;
        }

        String needle = townFilter.toLowerCase(Locale.ROOT);
        List<RealEstateListing> out = new ArrayList<>();
        for (RealEstateListing listing : cachedListings) {
            if (listing.townName().toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(listing);
            }
        }
        return out;
    }

    public RealEstateListing getListingById(int id) {
        for (RealEstateListing listing : getListings(null)) {
            if (listing.id() == id) return listing;
        }
        return null;
    }

    public Location resolveTeleportLocation(RealEstateListing listing) {
        World world = Bukkit.getWorld(listing.worldName());
        if (world == null) return null;
        return resolveSafeLocation(world, listing.centerX(), listing.centerZ());
    }

    Location resolveSafeLocation(World world, int x, int z) {
        if (world == null) return null;

        int highestY = world.getHighestBlockYAt(x, z);

        // Never drop players onto the bedrock roof of the Nether.
        if (world.getEnvironment() == World.Environment.NETHER && highestY >= 127) {
            Block highest = world.getBlockAt(x, highestY, z);
            if (highest.getType() == Material.BEDROCK) {
                return null;
            }
        }

        Block ground = world.getBlockAt(x, highestY, z);
        if (UNSAFE_GROUND.contains(ground.getType())) {
            return null;
        }

        Block feet = world.getBlockAt(x, highestY + 1, z);
        Block head = world.getBlockAt(x, highestY + 2, z);
        for (Block body : List.of(feet, head)) {
            boolean passable = body.isPassable() || body.getType().isAir();
            if (!passable || HAZARD_BODY.contains(body.getType())) {
                return null;
            }
        }

        return new Location(world, x + 0.5, highestY + 1, z + 0.5);
    }

    private List<RealEstateListing> fetchTownyListings() {
        try {
            Class<?> universeClass = Class.forName("com.palmergames.bukkit.towny.TownyUniverse");
            Object universe = invokeStatic(universeClass, "getInstance");
            return collectListingsFromUniverse(universe);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            Logger.sendMessage("Towny reflection lookup failed: " + ex.getMessage(), Logger.LogType.WARN, HANDLE);
            return Collections.emptyList();
        }
    }

    /**
     * Collects for-sale plots from a Towny universe instance. Accepts any
     * Iterable the Towny API version returns for towns/town blocks (List, Set,
     * Collection, ...) and skips anything null or non-iterable gracefully.
     * Sorting is deterministic and IDs are assigned 1..N in sorted order.
     */
    List<RealEstateListing> collectListingsFromUniverse(Object universe) throws ReflectiveOperationException {
        List<RealEstateListing> out = new ArrayList<>();
        if (universe == null) return out;

        Object townsObj = invoke(universe, "getTowns");
        if (!(townsObj instanceof Iterable<?> towns)) return out;

        for (Object town : towns) {
            if (town == null) continue;
            String townName = String.valueOf(invoke(town, "getName"));

            Object blocksObj = invoke(town, "getTownBlocks");
            if (!(blocksObj instanceof Iterable<?> townBlocks)) continue;

            for (Object townBlock : townBlocks) {
                RealEstateListing listing = toListing(townName, townBlock);
                if (listing != null) out.add(listing);
            }
        }

        out.sort(LISTING_ORDER);
        List<RealEstateListing> assigned = new ArrayList<>(out.size());
        int id = 1;
        for (RealEstateListing listing : out) {
            assigned.add(new RealEstateListing(id++, listing.townName(), listing.worldName(),
                    listing.centerX(), listing.centerZ(), listing.price()));
        }
        return assigned;
    }

    private RealEstateListing toListing(String townName, Object townBlock) throws ReflectiveOperationException {
        boolean forSale = asBoolean(invoke(townBlock, "isForSale"));
        if (!forSale) return null;

        Double price = asDouble(invokeSafe(townBlock, "getPlotPrice"));
        if (price == null) {
            price = asDouble(invokeSafe(townBlock, "getPrice"));
        }
        if (price == null) price = 0.0;

        Object worldCoord = invokeSafe(townBlock, "getWorldCoord");
        String worldName = "world";
        int blockX = 0;
        int blockZ = 0;

        if (worldCoord != null) {
            String wn = asString(invokeSafe(worldCoord, "getWorldName"));
            if (wn != null) worldName = wn;

            Integer x = asInt(invokeSafe(worldCoord, "getX"));
            Integer z = asInt(invokeSafe(worldCoord, "getZ"));
            if (x != null && z != null) {
                // Towny Coord units are 16x16 by default
                blockX = x * 16 + 8;
                blockZ = z * 16 + 8;
            }
        }

        if (blockX == 0 && blockZ == 0) {
            // Try alternate method names across versions
            Object coord = invokeSafe(townBlock, "getCoord");
            if (coord != null) {
                Integer x = asInt(invokeSafe(coord, "getX"));
                Integer z = asInt(invokeSafe(coord, "getZ"));
                if (x != null && z != null) {
                    blockX = x * 16 + 8;
                    blockZ = z * 16 + 8;
                }
            }
        }

        return new RealEstateListing(0, townName, worldName, blockX, blockZ, price);
    }

    private static Object invoke(Object target, String method) throws ReflectiveOperationException {
        Method m = target.getClass().getMethod(method);
        return m.invoke(target);
    }

    private static Object invokeStatic(Class<?> target, String method) throws ReflectiveOperationException {
        Method m = target.getMethod(method);
        return m.invoke(null);
    }

    private static Object invokeSafe(Object target, String method) {
        if (target == null) return null;
        try {
            Method m = target.getClass().getMethod(method);
            return m.invoke(target);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static boolean asBoolean(Object o) {
        return o instanceof Boolean b && b;
    }

    private static Double asDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        return null;
    }

    private static Integer asInt(Object o) {
        if (o instanceof Number n) return n.intValue();
        return null;
    }

    private static String asString(Object o) {
        if (o == null) return null;
        return String.valueOf(o);
    }
}
