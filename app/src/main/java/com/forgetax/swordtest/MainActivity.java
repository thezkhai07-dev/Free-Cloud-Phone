package com.forgetax.swordtest;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PREF = "records";
    private static final int CREATE_CSV = 71;
    private final ArrayList<JSONObject> records = new ArrayList<>();
    private EditText apk, group, sword, level, breakShown, notes;
    private Spinner outcome;
    private TextView summary, history;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFF123B5D);
        getWindow().setNavigationBarColor(0xFF123B5D);
        load();
        build();
        refresh();
    }

    private int dp(float x) {
        return (int)(x * getResources().getDisplayMetrics().density + .5f);
    }

    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(0xFF172B3A);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setPadding(dp(12), dp(8), dp(12), dp(8));
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF7895A8));
        return e;
    }

    private void add(LinearLayout box, View v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(8);
        box.addView(v, p);
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        return b;
    }

    private void build() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(16), dp(16), dp(16), dp(24));
        page.setBackgroundColor(0xFFF3F7FA);
        scroll.addView(page);
        setContentView(scroll);

        TextView title = text("FORGETAX VN", 23, true);
        title.setTextColor(0xFF123B5D);
        add(page, title);
        add(page, text("SWORD TEST • Ghi nhận tỷ lệ phá hủy", 14, false));

        apk = field("Phiên bản APK: Gốc hoặc Đã chỉnh sửa", android.text.InputType.TYPE_CLASS_TEXT);
        apk.setText("Gốc");
        add(page, apk);
        group = field("Mã nhóm thử (ví dụ: +10-kiếm-sắt)", android.text.InputType.TYPE_CLASS_TEXT);
        add(page, group);
        sword = field("Loại kiếm", android.text.InputType.TYPE_CLASS_TEXT);
        add(page, sword);
        level = field("Cấp kiếm", android.text.InputType.TYPE_CLASS_NUMBER);
        add(page, level);

        add(page, text("Kết quả lần thử", 14, true));
        outcome = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"Không phá hủy", "Phá hủy"});
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        outcome.setAdapter(ad);
        add(page, outcome);

        breakShown = field("Tỷ lệ Break hiển thị (%) – nếu có",
                android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        add(page, breakShown);
        notes = field("Ghi chú / điều kiện thử", android.text.InputType.TYPE_CLASS_TEXT);
        add(page, notes);

        Button save = button("LƯU KẾT QUẢ");
        save.setTextColor(0xFFFFFFFF);
        save.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF1769AA));
        save.setOnClickListener(v -> saveRecord());
        add(page, save);

        Button export = button("XUẤT FILE CSV");
        export.setOnClickListener(v -> exportCsv());
        add(page, export);

        Button clear = button("XÓA TOÀN BỘ DỮ LIỆU");
        clear.setOnClickListener(v -> confirmClear());
        add(page, clear);

        add(page, text("TỔNG HỢP", 18, true));
        summary = text("", 14, false);
        add(page, summary);
        add(page, text("LỊCH SỬ GẦN ĐÂY", 18, true));
        history = text("", 13, false);
        add(page, history);
    }

    private void saveRecord() {
        String version = apk.getText().toString().trim();
        if (version.isEmpty()) {
            apk.setError("Nhập phiên bản APK");
            return;
        }
        JSONObject o = new JSONObject();
        try {
            o.put("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
            o.put("apk", version);
            o.put("group", group.getText().toString().trim());
            o.put("sword", sword.getText().toString().trim());
            o.put("level", level.getText().toString().trim());
            o.put("outcome", outcome.getSelectedItem().toString());
            o.put("breakShown", breakShown.getText().toString().trim());
            o.put("notes", notes.getText().toString().trim());
            records.add(0, o);
            persist();
            refresh();
            Toast.makeText(this, "Đã lưu kết quả", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Không lưu được: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void load() {
        try {
            JSONArray a = new JSONArray(getSharedPreferences(PREF, 0).getString("data", "[]"));
            for (int i = 0; i < a.length(); i++) records.add(a.getJSONObject(i));
        } catch (Exception ignored) { }
    }

    private void persist() {
        JSONArray a = new JSONArray();
        for (JSONObject o : records) a.put(o);
        getSharedPreferences(PREF, 0).edit().putString("data", a.toString()).apply();
    }

    private int count(String version, boolean broken) {
        int n = 0;
        for (JSONObject o : records) {
            if (!version.equalsIgnoreCase(o.optString("apk"))) continue;
            if (broken == "Phá hủy".equals(o.optString("outcome"))) n++;
        }
        return n;
    }

    private String rate(String version) {
        int total = count(version, true) + count(version, false);
        return total == 0 ? "Chưa có dữ liệu" :
                String.format(Locale.getDefault(), "%.2f%% (%d/%d)",
                        100.0 * count(version, true) / total, count(version, true), total);
    }

    private void refresh() {
        if (summary == null) return;
        int oldTotal = count("Gốc", true) + count("Gốc", false);
        int newTotal = count("Đã chỉnh sửa", true) + count("Đã chỉnh sửa", false);
        String reduction = "Chưa tính";
        if (oldTotal > 0 && newTotal > 0) {
            double oldRate = 100.0 * count("Gốc", true) / oldTotal;
            double newRate = 100.0 * count("Đã chỉnh sửa", true) / newTotal;
            reduction = oldRate == 0 ? "Không tính được (tỷ lệ gốc = 0%)" :
                    String.format(Locale.getDefault(), "%.2f%%", 100.0 * (oldRate - newRate) / oldRate);
        }
        summary.setText("APK gốc: " + rate("Gốc") +
                "\nAPK Đã chỉnh sửa: " + rate("Đã chỉnh sửa") +
                "\nMức giảm tương đối: " + reduction +
                "\n\nChỉ so sánh khi cùng loại kiếm, cấp kiếm và điều kiện thử.");

        StringBuilder sb = new StringBuilder();
        int lim = Math.min(records.size(), 30);
        for (int i = 0; i < lim; i++) {
            JSONObject o = records.get(i);
            sb.append(o.optString("time")).append(" | ").append(o.optString("apk"))
                    .append(" | ").append(o.optString("sword")).append(" +").append(o.optString("level"))
                    .append(" | ").append(o.optString("outcome")).append("\n");
        }
        if (records.isEmpty()) sb.append("Chưa có bản ghi.");
        history.setText(sb.toString());
    }

    private void exportCsv() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/csv");
        i.putExtra(Intent.EXTRA_TITLE, "Forgetax_Sword_Test.csv");
        startActivityForResult(i, CREATE_CSV);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == CREATE_CSV && res == RESULT_OK && data != null) {
            try {
                StringBuilder s = new StringBuilder("time,apk,group,sword,level,outcome,breakShown,notes\n");
                for (JSONObject o : records) {
                    String[] keys = {"time", "apk", "group", "sword", "level", "outcome", "breakShown", "notes"};
                    for (int j = 0; j < keys.length; j++) {
                        if (j > 0) s.append(",");
                        String v = o.optString(keys[j]).replace("\"", "\"\"");
                        s.append("\"").append(v).append("\"");
                    }
                    s.append("\n");
                }
                java.io.OutputStream out = getContentResolver().openOutputStream(data.getData());
                if (out == null) throw new Exception("Không mở được file đích");
                out.write(s.toString().getBytes("UTF-8"));
                out.close();
                Toast.makeText(this, "Đã xuất CSV", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Xuất lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void confirmClear() {
        new AlertDialog.Builder(this).setTitle("Xóa dữ liệu?")
                .setMessage("Tất cả kết quả đã lưu trên thiết bị sẽ bị xóa.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) -> {
                    records.clear();
                    persist();
                    refresh();
                }).show();
    }
}