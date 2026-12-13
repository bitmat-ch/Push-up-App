package app.liegestuetze.data;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.util.Log;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Schreibt Exportdateien in einen vom Nutzer gewählten Ordner (Storage Access Framework).
 * Automatischer Export: nach jeder gespeicherten Session (Einstellung), im Hintergrund.
 */
public final class Exporter {
    public static final String CSV_NAME = "liegestuetze-trainings.csv";
    public static final String DETAIL_NAME = "liegestuetze-details.csv";

    /** Datei im Ordner anlegen oder überschreiben. */
    public static void writeToTree(Context c, Uri tree, String name, String mime, byte[] bytes) throws IOException {
        ContentResolver cr = c.getContentResolver();
        String treeId = DocumentsContract.getTreeDocumentId(tree);
        Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, treeId);
        Uri existing = find(cr, tree, treeId, name);
        Uri target = existing != null ? existing : DocumentsContract.createDocument(cr, dir, mime, name);
        if (target == null) throw new IOException("createDocument failed");
        OutputStream out;
        try {
            out = cr.openOutputStream(target, "wt");
        } catch (IllegalArgumentException | java.io.FileNotFoundException e) {
            out = cr.openOutputStream(target);
        }
        if (out == null) throw new IOException("no stream");
        out.write(bytes);
        out.close();
    }

    public static boolean exists(Context c, Uri tree, String name) {
        try {
            return find(c.getContentResolver(), tree, DocumentsContract.getTreeDocumentId(tree), name) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static Uri find(ContentResolver cr, Uri tree, String treeId, String name) {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId);
        Cursor cur = null;
        try {
            cur = cr.query(children, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null);
            if (cur == null) return null;
            while (cur.moveToNext()) {
                if (name.equals(cur.getString(1))) return DocumentsContract.buildDocumentUriUsingTree(tree, cur.getString(0));
            }
        } finally {
            if (cur != null) cur.close();
        }
        return null;
    }

    /** Wird nach jeder neuen Session aufgerufen. Fehler werden nur geloggt und als Status gemerkt. */
    public static void autoExport(final Context c, final Session s) {
        final Settings st = new Settings(c);
        final String tree = st.exportTree();
        if (tree == null) return;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Uri t = Uri.parse(tree);
                    List<Session> all = SessionRepository.get(c).getSessions();
                    if (st.autoCsv()) writeToTree(c, t, CSV_NAME, "text/csv", CsvExport.build(c, all).getBytes(StandardCharsets.UTF_8));
                    if (st.autoDetail()) writeToTree(c, t, DETAIL_NAME, "text/csv", CsvExport.buildDetail(c, all).getBytes(StandardCharsets.UTF_8));
                    if (st.autoFit() && s != null) writeToTree(c, t, FitWriter.fileName(s), "application/octet-stream", FitWriter.write(s));
                    st.setExportStatus(System.currentTimeMillis(), null);
                } catch (Exception e) {
                    Log.e("Exporter", "auto export failed", e);
                    st.setExportStatus(System.currentTimeMillis(), String.valueOf(e.getMessage()));
                }
            }
        }).start();
    }

    private Exporter() {}
}
