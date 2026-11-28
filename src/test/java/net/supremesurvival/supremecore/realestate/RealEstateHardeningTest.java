package net.supremesurvival.supremecore.realestate;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RealEstateHardeningTest {

    public static class FakeWorldCoord {
        private final String worldName;
        private final int x;
        private final int z;

        public FakeWorldCoord(String worldName, int x, int z) {
            this.worldName = worldName;
            this.x = x;
            this.z = z;
        }

        public String getWorldName() { return worldName; }
        public int getX() { return x; }
        public int getZ() { return z; }
    }

    public static class FakeTownBlock {
        private final boolean forSale;
        private final double price;
        private final FakeWorldCoord coord;

        public FakeTownBlock(boolean forSale, double price, FakeWorldCoord coord) {
            this.forSale = forSale;
            this.price = price;
            this.coord = coord;
        }

        public boolean isForSale() { return forSale; }
        public double getPlotPrice() { return price; }
        public FakeWorldCoord getWorldCoord() { return coord; }
    }

    public static class FakeTown {
        private final String name;
        private final Set<FakeTownBlock> blocks;

        public FakeTown(String name, Set<FakeTownBlock> blocks) {
            this.name = name;
            this.blocks = blocks;
        }

        public String getName() { return name; }
        public Collection<FakeTownBlock> getTownBlocks() { return blocks; }
    }

    public static class FakeUniverse {
        private final Set<FakeTown> towns;

        public FakeUniverse(Set<FakeTown> towns) {
            this.towns = towns;
        }

        public Collection<FakeTown> getTowns() { return towns; }
    }

    @Test
    void handlesNonListCollectionsAndAssignsIdsAfterSorting() throws Exception {
        Set<FakeTownBlock> b1 = new LinkedHashSet<>();
        b1.add(new FakeTownBlock(true, 500.0, new FakeWorldCoord("world", 2, 3)));
        b1.add(new FakeTownBlock(false, 10.0, new FakeWorldCoord("world", 0, 0)));

        Set<FakeTownBlock> b2 = new LinkedHashSet<>();
        b2.add(new FakeTownBlock(true, 100.0, new FakeWorldCoord("world", 1, 1)));

        Set<FakeTown> towns = new LinkedHashSet<>();
        towns.add(new FakeTown("ExpensiveTown", b1));
        towns.add(new FakeTown("CheapTown", b2));

        RealEstateManager manager = new RealEstateManager();
        List<RealEstateListing> listings = manager.collectListingsFromUniverse(new FakeUniverse(towns));

        assertEquals(2, listings.size());
        assertEquals(1, listings.get(0).id());
        assertEquals("CheapTown", listings.get(0).townName());
        assertEquals(100.0, listings.get(0).price());
        assertEquals(2, listings.get(1).id());
        assertEquals("ExpensiveTown", listings.get(1).townName());
        assertEquals(500.0, listings.get(1).price());
    }

    @Test
    void rejectsHazardousGroundAndNetherRoofAndAcceptsSafeSurface() {
        RealEstateManager manager = new RealEstateManager();

        // Safe overworld surface
        World safeWorld = mockWorldAt(World.Environment.NORMAL, 64, Material.GRASS_BLOCK, Material.AIR, true, Material.AIR, true);
        Location loc = manager.resolveSafeLocation(safeWorld, 10, 20);
        assertNotNull(loc);
        assertEquals(10.5, loc.getX());
        assertEquals(65.0, loc.getY());
        assertEquals(20.5, loc.getZ());

        // Lava ground rejected
        World lavaWorld = mockWorldAt(World.Environment.NORMAL, 64, Material.LAVA, Material.AIR, true, Material.AIR, true);
        assertNull(manager.resolveSafeLocation(lavaWorld, 10, 20));

        // Nether bedrock roof rejected
        World netherWorld = mockWorldAt(World.Environment.NETHER, 127, Material.BEDROCK, Material.AIR, true, Material.AIR, true);
        assertNull(manager.resolveSafeLocation(netherWorld, 10, 20));

        // Obstructed head rejected
        World blockedWorld = mockWorldAt(World.Environment.NORMAL, 64, Material.STONE, Material.AIR, true, Material.STONE, false);
        assertNull(manager.resolveSafeLocation(blockedWorld, 10, 20));
    }

    private static World mockWorldAt(World.Environment env, int y, Material groundMat,
                                     Material feetMat, boolean feetPassable,
                                     Material headMat, boolean headPassable) {
        World world = mock(World.class);
        when(world.getEnvironment()).thenReturn(env);
        when(world.getHighestBlockYAt(10, 20)).thenReturn(y);

        Block ground = mock(Block.class);
        when(ground.getType()).thenReturn(groundMat);

        Block feet = mock(Block.class);
        when(feet.getType()).thenReturn(feetMat);
        when(feet.isPassable()).thenReturn(feetPassable);

        Block head = mock(Block.class);
        when(head.getType()).thenReturn(headMat);
        when(head.isPassable()).thenReturn(headPassable);

        when(world.getBlockAt(10, y, 20)).thenReturn(ground);
        when(world.getBlockAt(10, y + 1, 20)).thenReturn(feet);
        when(world.getBlockAt(10, y + 2, 20)).thenReturn(head);
        return world;
    }
}
