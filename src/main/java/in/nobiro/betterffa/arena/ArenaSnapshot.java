package in.nobiro.betterffa.arena;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;

/**
 * Full block-state copy of an arena region. Restoring compares the live world against this,
 * so anything that changed (water, webs, fire, pistons, falling blocks...) is put back,
 * regardless of which event caused it.
 */
public final class ArenaSnapshot {
   public static final long MAX_CELLS = 67108864L;
   private static final int MAGIC = 0x42465341;
   private static final int VERSION = 1;

   private final String worldName;
   private final int minX;
   private final int minY;
   private final int minZ;
   private final int maxX;
   private final int maxY;
   private final int maxZ;
   private final int sizeX;
   private final int sizeY;
   private final int sizeZ;
   private final short[] cells;
   private final List<BlockData> palette = new ArrayList<>();
   private final Map<BlockData, Integer> lookup = new HashMap<>();

   public ArenaSnapshot(String worldName, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
      this.worldName = worldName;
      this.minX = minX;
      this.minY = minY;
      this.minZ = minZ;
      this.maxX = maxX;
      this.maxY = maxY;
      this.maxZ = maxZ;
      long sx = (long)maxX - minX + 1L;
      long sy = (long)maxY - minY + 1L;
      long sz = (long)maxZ - minZ + 1L;
      long total = sx * sy * sz;
      if (sx <= 0L || sy <= 0L || sz <= 0L || total > MAX_CELLS) {
         throw new IllegalArgumentException("invalid snapshot region size");
      }
      this.sizeX = (int)sx;
      this.sizeY = (int)sy;
      this.sizeZ = (int)sz;
      this.cells = new short[(int)total];
   }

   public String getWorldName() { return this.worldName; }
   public int getMinX() { return this.minX; }
   public int getMinY() { return this.minY; }
   public int getMinZ() { return this.minZ; }
   public int getMaxX() { return this.maxX; }
   public int getMaxY() { return this.maxY; }
   public int getMaxZ() { return this.maxZ; }

   public boolean matches(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
      return this.worldName.equals(world) && this.minX == minX && this.minY == minY && this.minZ == minZ
         && this.maxX == maxX && this.maxY == maxY && this.maxZ == maxZ;
   }

   public boolean contains(int x, int y, int z) {
      return x >= this.minX && x <= this.maxX && y >= this.minY && y <= this.maxY && z >= this.minZ && z <= this.maxZ;
   }

   private int index(int x, int y, int z) {
      return ((y - this.minY) * this.sizeZ + (z - this.minZ)) * this.sizeX + (x - this.minX);
   }

   /** Returns the palette index for the state, or -1 if the palette is full (65535 states). */
   public int intern(BlockData data) {
      Integer existing = this.lookup.get(data);
      if (existing != null) {
         return existing;
      }
      if (this.palette.size() >= 65535) {
         return -1;
      }
      int idx = this.palette.size();
      this.palette.add(data);
      this.lookup.put(data, idx);
      return idx;
   }

   public void setCell(int x, int y, int z, int paletteIndex) {
      this.cells[this.index(x, y, z)] = (short)paletteIndex;
   }

   public BlockData expected(int x, int y, int z) {
      return this.palette.get(this.cells[this.index(x, y, z)] & 0xFFFF);
   }

   public void save(File file) throws IOException {
      File parent = file.getParentFile();
      if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
         throw new IOException("cannot create " + parent);
      }
      File tmp = new File(file.getPath() + ".tmp");
      try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp.toPath()))))) {
         out.writeInt(MAGIC);
         out.writeInt(VERSION);
         out.writeUTF(this.worldName);
         out.writeInt(this.minX);
         out.writeInt(this.minY);
         out.writeInt(this.minZ);
         out.writeInt(this.maxX);
         out.writeInt(this.maxY);
         out.writeInt(this.maxZ);
         out.writeInt(this.palette.size());
         for (BlockData d : this.palette) {
            out.writeUTF(d.getAsString(false));
         }
         out.writeInt(this.cells.length);
         int i = 0;
         while (i < this.cells.length) {
            short v = this.cells[i];
            int j = i + 1;
            while (j < this.cells.length && this.cells[j] == v) {
               ++j;
            }
            out.writeInt(j - i);
            out.writeShort(v);
            i = j;
         }
      }
      Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
   }

   public static ArenaSnapshot load(File file) throws IOException {
      try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file.toPath()))))) {
         if (in.readInt() != MAGIC) {
            throw new IOException("not a snapshot file");
         }
         if (in.readInt() != VERSION) {
            throw new IOException("unsupported snapshot version");
         }
         String world = in.readUTF();
         int nx = in.readInt();
         int ny = in.readInt();
         int nz = in.readInt();
         int xx = in.readInt();
         int xy = in.readInt();
         int xz = in.readInt();
         ArenaSnapshot s;
         try {
            s = new ArenaSnapshot(world, nx, ny, nz, xx, xy, xz);
         } catch (IllegalArgumentException ex) {
            throw new IOException(ex.getMessage());
         }
         int paletteSize = in.readInt();
         if (paletteSize < 0 || paletteSize > 65535) {
            throw new IOException("bad palette size");
         }
         for (int i = 0; i < paletteSize; ++i) {
            BlockData d = Bukkit.createBlockData(in.readUTF());
            s.palette.add(d);
            s.lookup.putIfAbsent(d, i);
         }
         int len = in.readInt();
         if (len != s.cells.length) {
            throw new IOException("cell count mismatch");
         }
         int pos = 0;
         while (pos < len) {
            int run = in.readInt();
            int v = in.readShort() & 0xFFFF;
            if (run <= 0 || run > len - pos || v >= paletteSize) {
               throw new IOException("corrupt run data");
            }
            java.util.Arrays.fill(s.cells, pos, pos + run, (short)v);
            pos += run;
         }
         return s;
      }
   }
}
