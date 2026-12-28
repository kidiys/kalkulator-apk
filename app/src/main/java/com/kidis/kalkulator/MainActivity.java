package com.kidis.kalkulator;

import android.app.*;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import java.math.BigDecimal;
import java.math.MathContext;

public class MainActivity extends Activity {
    private final Parser parser = new Parser();
    private LinearLayout body;
    private EditText input;
    private TextView output;
    private String mode = "Standar";
    private BigDecimal memory = BigDecimal.ZERO;
    private String saved = "", formula = "sin(x)*x";
    private int span = 9;
    private TextView angle;

    private static final int BG = 0xFF0F1320, CARD = 0xFF1A2033, NUM = 0xFF283049,
            FUN = 0xFF1D4A55, OP = 0xFF3D5AFE, EQ = 0xFFFF7A1A, DEL = 0xFFD6455D;

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
    private GradientDrawable round(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(18));
        return d;
    }
    private void paint(Button b, int color) {
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), round(color), null));
    }
    private int colorOf(String k) {
        if (k.equals("=")) return EQ;
        if (k.equals("C") || k.equals("⌫")) return DEL;
        if (k.equals("+") || k.equals("−") || k.equals("×") || k.equals("÷")) return OP;
        if (k.trim().matches("[0-9A-F]|00|\\.")) return NUM;
        return FUN;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        LinearLayout root = column();
        root.setBackgroundColor(BG);
        root.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout tabs = new LinearLayout(this);
        for (String m : new String[]{"Standar", "Ilmiah", "Program", "Konversi", "Grafik"})
        {
            Button b = button(m, () -> {
                show(m);
                for (int i = 0; i < tabs.getChildCount(); i++) {
                    Button other = (Button) tabs.getChildAt(i);
                    paint(other, other.getText().toString().equals(mode) ? OP : CARD);
                }
            });
            paint(b, m.equals(mode) ? OP : CARD);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(44));
            lp.setMargins(dp(3), 0, dp(3), dp(10));
            tabs.addView(b, lp);
        }
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.addView(tabs);
        root.addView(scroll);
        body = column();
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView version = new TextView(this);
        version.setText("Versi 10");
        version.setTextColor(0xFF66708C);
        version.setGravity(Gravity.CENTER);
        root.addView(version);
        setContentView(root);
        show(mode);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private Button button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setStateListAnimator(null);
        b.setOnClickListener(v -> action.run());
        return b;
    }
    private void row(String... keys) {
        LinearLayout r = new LinearLayout(this);
        for (String k : keys) {
            Button b = button(k, () -> press(k));
            b.setPadding(0, 0, 0, 0);
            b.setTextSize(k.length() > 2 ? 15 : 22);
            paint(b, colorOf(k));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            r.addView(b, lp);
        }
        body.addView(r, new LinearLayout.LayoutParams(-1, 0, 1));
    }
    private void watch(EditText e, Runnable action) {
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { action.run(); }
        });
    }

    private void show(String m) {
        if (input != null && !mode.equals("Program")) saved = input.getText().toString();
        mode = m;
        body.removeAllViews();
        if (m.equals("Konversi")) { converter(); return; }
        if (m.equals("Grafik")) { graph(); return; }
        input = new EditText(this);
        input.setTextSize(24);
        input.setTextColor(0xFFAAB4D0);
        input.setHintTextColor(0xFF66708C);
        input.setHint("0");
        input.setBackground(null);
        input.setMaxLines(2);
        input.setGravity(Gravity.END);
        input.setShowSoftInputOnFocus(false);
        output = new TextView(this);
        output.setTextSize(m.equals("Program") ? 16 : 40);
        output.setTextColor(0xFFFFFFFF);
        output.setGravity(Gravity.END);
        output.setTextIsSelectable(true);
        output.setPadding(16, 8, 16, 16);
        LinearLayout screen = column();
        screen.setBackground(round(CARD));
        screen.setPadding(dp(12), dp(8), dp(12), dp(8));
        if (!m.equals("Program")) {
            angle = new TextView(this);
            angle.setText(parser.deg ? "DEG (derajat)" : "RAD (radian)");
            angle.setTextColor(EQ);
            screen.addView(angle);
        }
        screen.addView(input);
        ScrollView long_ = new ScrollView(this);
        long_.addView(output);
        screen.addView(long_, new LinearLayout.LayoutParams(-1, dp(m.equals("Program") ? 100 : 110)));
        LinearLayout.LayoutParams card = new LinearLayout.LayoutParams(-1, -2);
        card.setMargins(dp(3), 0, dp(3), dp(8));
        body.addView(screen, card);
        watch(input, () -> calculate(false));
        if (!m.equals("Program")) {
            input.setText(saved);
            input.setSelection(input.length());
        }
        if (m.equals("Program")) {
            Spinner s = spinner("DEC", "HEX", "OCT", "BIN");
            onSelect(s, () -> {
                int b = new int[]{10, 16, 8, 2}[s.getSelectedItemPosition()];
                if (b != parser.base) { parser.base = b; input.setText(""); }
            });
            parser.base = 10;
            body.addView(s);
            row("AND", "OR", "XOR", "NOT", "<<", ">>");
            row("A", "B", "C ", "D", "E", "F");
            row("7", "8", "9", "(", ")", "⌫");
            row("4", "5", "6", "×", "÷", "mod");
            row("1", "2", "3", "+", "−", "C");
            row("0", "00", "=");
        } else {
            if (m.equals("Ilmiah")) {
                row("sin", "cos", "tan", "ln", "log");
                row("asin", "acos", "atan", "exp", "cbrt");
                row("^", "!", "nCr", "nPr", "abs");
                row("π", "e", "EXP", "mod", "DEG/RAD");
            }
            row("MC", "MR", "M+", "M−", "Riwayat");
            row("C", "⌫", "(", ")", "÷");
            row("7", "8", "9", "√", "×");
            row("4", "5", "6", "%", "−");
            row("1", "2", "3", "Ans", "+");
            row("0", "00", ".", "=");
        }
    }

    private static String format(BigDecimal v) {
        if (v.signum() == 0) return "0";
        if (v.stripTrailingZeros().scale() > 0) {
            long whole = (long) v.precision() - v.scale();
            v = v.round(new MathContext((int) Math.max(40, whole + 20)));
        }
        return v.stripTrailingZeros().toPlainString();
    }

    private static String wrap(String r) {
        return r.startsWith("-") || r.contains("×") ? "(" + r + ")" : r;
    }

    private String calculate(boolean finalResult) {
        String s = input.getText().toString();
        if (s.isEmpty()) { output.setText("0"); return null; }
        try {
            if (mode.equals("Program")) {
                long v = parser.prog(s);
                String shown = parser.base == 10 ? Long.toString(v)
                        : Long.toUnsignedString(v, parser.base).toUpperCase();
                output.setText(shown);
                output.append("\nHEX " + Long.toHexString(v).toUpperCase()
                        + "\nDEC " + v
                        + "\nOCT " + Long.toOctalString(v)
                        + "\nBIN " + Long.toBinaryString(v));
                return shown;
            }
            BigDecimal v = parser.sci(s);
            String shown = format(v);
            output.setText(shown);
            if (finalResult) parser.ans = v;
            return shown;
        } catch (RuntimeException e) {
            String msg = e.getMessage();
            if (e instanceof NumberFormatException) msg = "Angka tidak cocok basis atau lebih dari 64-bit";
            else if (mode.equals("Program") && "divide by zero".equals(msg)) msg = "Tidak bisa dibagi nol";
            output.setText(finalResult ? msg : "…");
            return null;
        }
    }

    private void insert(String s) {
        int a = Math.max(0, input.getSelectionStart()), b = Math.max(0, input.getSelectionEnd());
        input.getText().replace(Math.min(a, b), Math.max(a, b), s);
    }

    private void press(String k) {
        switch (k) {
            case "C": input.setText(""); break;
            case "⌫": {
                int a = Math.max(0, input.getSelectionStart()), b = Math.max(0, input.getSelectionEnd());
                if (a != b) input.getText().delete(Math.min(a, b), Math.max(a, b));
                else if (a > 0) input.getText().delete(a - 1, a);
                break;
            }
            case "=": {
                String s = input.getText().toString(), r = calculate(true);
                if (r == null) return;
                String old = getPreferences(0).getString("h", "");
                StringBuilder all = new StringBuilder(s + " = " + r + "\n");
                int count = 1;
                for (String line : old.split("\n")) {
                    if (line.isEmpty() || count >= 30 || all.length() + line.length() > 60000) break;
                    all.append(line).append('\n');
                    count++;
                }
                getPreferences(0).edit().putString("h", all.toString()).apply();
                input.setText(mode.equals("Program") ? r : wrap(r));
                input.setSelection(input.length());
                break;
            }
            case "Riwayat":
                new AlertDialog.Builder(this).setTitle("Riwayat")
                        .setMessage(getPreferences(0).getString("h", ""))
                        .setPositiveButton("Tutup", null)
                        .setNegativeButton("Hapus", (d, w) -> getPreferences(0).edit().clear().apply())
                        .show();
                break;
            case "DEG/RAD":
                parser.deg = !parser.deg;
                angle.setText(parser.deg ? "DEG (derajat)" : "RAD (radian)");
                Toast.makeText(this, parser.deg ? "Derajat" : "Radian", Toast.LENGTH_SHORT).show();
                calculate(false);
                break;
            case "MC": memory = BigDecimal.ZERO; break;
            case "MR": insert(wrap(format(memory))); break;
            case "M+": case "M−": {
                try {
                    BigDecimal v = parser.sci(input.getText().toString());
                    memory = k.equals("M+") ? memory.add(v) : memory.subtract(v);
                } catch (RuntimeException e) {
                    output.setText(e.getMessage());
                }
                break;
            }
            case "sin": case "cos": case "tan": case "asin": case "acos": case "atan":
            case "ln": case "log": case "exp": case "cbrt": case "abs":
                insert(k + "("); break;
            case "EXP": insert("E"); break;
            case "mod": case "nCr": case "nPr": case "AND": case "OR": case "XOR": case "<<": case ">>":
                insert(" " + k + " "); break;
            case "NOT": insert("NOT "); break;
            default: insert(k.trim());
        }
    }

    private Spinner spinner(String... items) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));
        return s;
    }
    private void onSelect(Spinner s, Runnable action) {
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { action.run(); }
            public void onNothingSelected(AdapterView<?> p) {}
        });
    }

    // nama satuan, lalu nilainya dalam satuan dasar
    private static final String[][] UNITS = {
        {"Panjang", "mm:0.001", "cm:0.01", "m:1", "km:1000", "inci:0.0254", "kaki:0.3048", "mil:1609.344"},
        {"Berat", "gram:0.001", "kg:1", "ton:1000", "pon:0.45359237"},
        {"Data", "bit:0.125", "byte:1", "KB:1024", "MB:1048576", "GB:1073741824", "TB:1099511627776"},
        {"Kecepatan", "m/s:1", "km/jam:0.2777777777777778", "mph:0.44704", "knot:0.5144444444444445"},
        {"Waktu", "detik:1", "menit:60", "jam:3600", "hari:86400", "minggu:604800"},
        {"Suhu", "°C:0", "°F:0", "K:0"}
    };

    private void converter() {
        String[] names = new String[UNITS.length];
        for (int i = 0; i < names.length; i++) names[i] = UNITS[i][0];
        Spinner cat = spinner(names), from = spinner(), to = spinner();
        EditText value = new EditText(this);
        value.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                | InputType.TYPE_NUMBER_FLAG_SIGNED);
        value.setText("1");
        value.setTextColor(0xFFFFFFFF);
        TextView result = new TextView(this);
        result.setTextSize(24);
        result.setTextColor(0xFFFFFFFF);
        result.setBackground(round(CARD));
        result.setPadding(16, 16, 16, 16);
        Runnable convert = () -> {
            String[] u = UNITS[cat.getSelectedItemPosition()];
            int f = from.getSelectedItemPosition() + 1, t = to.getSelectedItemPosition() + 1;
            if (f < 1 || t < 1 || f >= u.length || t >= u.length) return;
            try {
                double v = Double.parseDouble(value.getText().toString()), r;
                String a = u[f].split(":")[0], b = u[t].split(":")[0];
                if (u[0].equals("Suhu")) {
                    double c = a.equals("°F") ? (v - 32) * 5 / 9 : a.equals("K") ? v - 273.15 : v;
                    r = b.equals("°F") ? c * 9 / 5 + 32 : b.equals("K") ? c + 273.15 : c;
                } else {
                    r = v * Double.parseDouble(u[f].split(":")[1]) / Double.parseDouble(u[t].split(":")[1]);
                }
                MathContext mc = new MathContext(12);
                result.setText(format(new BigDecimal(v).round(mc)) + " " + a + " = "
                        + format(new BigDecimal(r).round(mc)) + " " + b);
            } catch (NumberFormatException e) {
                result.setText("Isi nilainya dulu");
            }
        };
        onSelect(cat, () -> {
            String[] u = UNITS[cat.getSelectedItemPosition()];
            String[] list = new String[u.length - 1];
            for (int i = 1; i < u.length; i++) list[i - 1] = u[i].split(":")[0];
            for (Spinner s : new Spinner[]{from, to})
                s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, list));
            to.setSelection(1);
        });
        onSelect(from, convert);
        onSelect(to, convert);
        watch(value, convert);
        for (View v : new View[]{cat, value, from, to, result}) body.addView(v);
    }

    private void graph() {
        EditText f = new EditText(this);
        f.setSingleLine();
        f.setText(formula);
        f.setTextColor(0xFFFFFFFF);
        SeekBar range = new SeekBar(this);
        range.setMax(49);
        range.setProgress(span);
        TextView label = new TextView(this);
        label.setText("Rentang x: ±10 (radian)");
        label.setTextColor(0xFFAAB4D0);
        GraphView g = new GraphView(this);
        Runnable draw = () -> {
            span = range.getProgress();
            formula = f.getText().toString();
            int r = span + 1;
            label.setText("Rentang x: ±" + r + " (radian)");
            g.set(f.getText().toString(), r);
        };
        watch(f, draw);
        range.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) { draw.run(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        body.addView(f);
        body.addView(label);
        body.addView(range);
        body.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
        draw.run();
    }
}
