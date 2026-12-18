package app.liegestuetze;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.liegestuetze.data.Plan;
import app.liegestuetze.data.PlanStore;
import app.liegestuetze.data.Settings;

/** Liste aller Pegel; Tippen wählt, Stift (oder langes Drücken) bearbeitet, "+ Neu" legt einen eigenen an. */
public class LevelActivity extends Activity {
    private Settings settings;
    private String ex;
    private List<Plan> plans = new ArrayList<Plan>();
    private BaseAdapter adapter;
    private ListView list;
    private boolean scrolled;

    @Override protected void onCreate(Bundle b) {
        Ui.init(this);
        super.onCreate(b);
        settings = new Settings(this);
        ex = settings.exercise();
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);
        LinearLayout bar = Ui.topBar(this, L.t("Level wählen", "Choose level"));
        TextView add = Ui.text(this, L.t("+ Neu", "+ New"), 18, Ui.ACCENT_TEXT, true);
        add.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), 0, Ui.dp(this, 4));
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(LevelActivity.this, PlanEditActivity.class)); }
        });
        bar.addView(add);
        root.addView(bar);
        TextView hint = Ui.text(this, L.t("Tippen = wählen · ✎ = bearbeiten · ≈ = geschätzt", "Tap = choose · ✎ = edit · ≈ = estimated"), 13, Ui.MUTED, false);
        hint.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 6));
        root.addView(hint);

        list = new ListView(this);
        list.setDivider(new android.graphics.drawable.ColorDrawable(Ui.BG));
        list.setDividerHeight(Ui.dp(this, 1));
        adapter = new BaseAdapter() {
            @Override public int getCount() { return plans.size(); }
            @Override public Object getItem(int i) { return plans.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(final int i, View convert, ViewGroup parent) {
                return row(plans.get(i), convert);
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                settings.setPlanId(ex, plans.get(position).id);
                // Ein Level wählen heißt: mit dem Standardplan trainieren.
                app.liegestuetze.data.ProgramStore.get(LevelActivity.this).setActive(ex, app.liegestuetze.data.Program.STANDARD);
                finish();
            }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                edit(plans.get(position));
                return true;
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
    }

    private void edit(Plan p) {
        Intent i = new Intent(this, PlanEditActivity.class);
        i.putExtra(PlanEditActivity.EXTRA_ID, p.id);
        startActivity(i);
    }

    private View row(final Plan p, View convert) {
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12));
        boolean sel = p.id.equals(settings.planId(ex));
        int fg = sel ? Ui.ON_ACCENT : Ui.TEXT;
        row.setBackgroundColor(sel ? Ui.ACCENT : (p.custom() ? Ui.ACCENT_SOFT : Ui.SURFACE));
        LinearLayout left = Ui.vertical(this);
        TextView name = Ui.text(this, p.name + (sel ? "  ✓" : ""), 17, fg, p.custom());
        left.addView(name);
        String sub = L.t("Pause ", "Rest ") + Plan.restText(p.restSeconds) + " · " + p.targets.length + L.t(" Sets", " sets")
                + (p.modified ? L.t(" · angepasst", " · modified") : "") + (p.custom() ? L.t(" · eigenes Level", " · own level") : "");
        left.addView(Ui.text(this, sub, 12, sel ? Ui.ON_ACCENT : Ui.MUTED, false));
        row.addView(left, Ui.weight(1));
        TextView targets = Ui.text(this, (p.estimated ? "≈ " : "") + p.targetsText(), 16, fg, false);
        targets.setGravity(Gravity.END);
        targets.setMaxWidth(Ui.dp(this, 170));
        row.addView(targets);
        TextView pen = Ui.text(this, "✎", 22, fg, false);
        pen.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        pen.setFocusable(false);
        pen.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { edit(p); }
        });
        row.addView(pen);
        return row;
    }

    @Override protected void onResume() {
        super.onResume();
        plans = PlanStore.get(this).plans(ex);
        adapter.notifyDataSetChanged();
        if (!scrolled) {
            String cur = settings.planId(ex);
            for (int i = 0; i < plans.size(); i++) {
                if (plans.get(i).id.equals(cur)) { list.setSelection(Math.max(0, i - 2)); break; }
            }
            scrolled = true;
        }
    }
}
