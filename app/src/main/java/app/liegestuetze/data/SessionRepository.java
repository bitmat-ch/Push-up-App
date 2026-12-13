package app.liegestuetze.data;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lokale Speicherung aller Sessions als JSON-Datei im App-Speicher.
 * Singleton: SessionRepository.get(context).
 */
public final class SessionRepository {
    public interface Listener { void onChanged(); }

    private static SessionRepository instance;

    public static synchronized SessionRepository get(Context c) {
        if (instance == null) instance = new SessionRepository(c.getApplicationContext());
        return instance;
    }

    private final Context context;
    private final File file;
    private final List<Session> sessions = new ArrayList<Session>();
    private final List<Listener> listeners = new ArrayList<Listener>();

    private SessionRepository(Context c) {
        context = c;
        file = new File(c.getFilesDir(), "sessions.json");
        load();
    }

    public synchronized List<Session> getSessions() {
        return new ArrayList<Session>(sessions);
    }

    public void add(Session s) {
        synchronized (this) {
            sessions.add(s);
            save();
        }
        notifyListeners();
        Exporter.autoExport(context, s);
    }

    /** Alle Trainings löschen. */
    public void clear() {
        synchronized (this) {
            sessions.clear();
            save();
        }
        notifyListeners();
    }

    public synchronized void addListener(Listener l) { listeners.add(l); }

    public synchronized void removeListener(Listener l) { listeners.remove(l); }

    private void notifyListeners() {
        List<Listener> copy;
        synchronized (this) { copy = new ArrayList<Listener>(listeners); }
        for (Listener l : copy) l.onChanged();
    }

    private void load() {
        if (!file.exists()) return;
        try {
            FileInputStream in = new FileInputStream(file);
            byte[] buf = new byte[(int) file.length()];
            int off = 0;
            while (off < buf.length) {
                int r = in.read(buf, off, buf.length - off);
                if (r < 0) break;
                off += r;
            }
            in.close();
            JSONArray arr = new JSONArray(new String(buf, 0, off, StandardCharsets.UTF_8));
            for (int i = 0; i < arr.length(); i++) sessions.add(Session.fromJson(arr.getJSONObject(i)));
        } catch (IOException | JSONException e) {
            Log.e("SessionRepository", "load failed", e);
        }
    }

    private void save() {
        try {
            JSONArray arr = new JSONArray();
            for (Session s : sessions) arr.put(s.toJson());
            File tmp = new File(file.getPath() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(arr.toString().getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
            out.close();
            if (!tmp.renameTo(file)) Log.e("SessionRepository", "rename failed");
        } catch (IOException | JSONException e) {
            Log.e("SessionRepository", "save failed", e);
        }
    }
}
