package com.example.smarttourismapp.ui.traveller.map;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.modules.SqlTileWriter;

import java.io.File;

/**
 * The map tiles osmdroid keeps on the device (its SQLite tile cache), for the Profile screen's
 * "Offline map data" row: the real size on disk, and a way to free it.
 */
public final class MapTileCache {

    private MapTileCache() {
    }

    /** Bytes the tile cache uses on disk (database plus its journal files). */
    @WorkerThread
    public static long sizeBytes(@NonNull Context context) {
        File dir = cacheDir(context);
        long total = 0;
        File[] files = dir == null ? null : dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().startsWith(SqlTileWriter.DATABASE_FILENAME)) {
                    total += f.length();
                }
            }
        }
        return total;
    }

    /**
     * Deletes every cached tile and compacts the database so the space is really returned.
     * The map downloads tiles again as they are needed.
     */
    @WorkerThread
    public static boolean clear(@NonNull Context context) {
        cacheDir(context);
        Writer writer = new Writer();
        boolean purged = writer.purgeCache();
        writer.vacuum();
        return purged;
    }

    private static File cacheDir(@NonNull Context context) {
        Context app = context.getApplicationContext();
        Configuration.getInstance().load(app, app.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        return Configuration.getInstance().getOsmdroidTileCache();
    }

    /** Gives access to osmdroid's shared database to compact it after a purge. */
    private static final class Writer extends SqlTileWriter {
        void vacuum() {
            try {
                android.database.sqlite.SQLiteDatabase db = getDb();
                if (db != null) {
                    db.execSQL("VACUUM");
                }
            } catch (RuntimeException ignored) {
                // The rows are gone either way; the file shrinks on a later compaction.
            }
        }
    }
}
