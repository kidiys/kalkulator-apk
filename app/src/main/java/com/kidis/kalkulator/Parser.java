package com.kidis.kalkulator;

import java.util.*;
import java.util.regex.*;

/** Penghitung ekspresi: mode ilmiah (double) dan programmer (long 64-bit). */
class Parser {
    private final List<String> t = new ArrayList<>();
    private int i;
    boolean deg = true;
    double ans, x;
    int base = 10;

    private void split(String src, String regex) {
        t.clear();
        i = 0;
        Matcher m = Pattern.compile(regex).matcher(src);
        while (m.find()) t.add(m.group(1));
    }
    private String peek() { return i < t.size() ? t.get(i) : ""; }
    private boolean eat(String k) {
        if (!peek().equals(k)) return false;
        i++;
        return true;
    }
    private String next() {
        if (i >= t.size()) throw new ArithmeticException("Hitungan belum lengkap");
        return t.get(i++);
    }
    private void end() {
        if (i < t.size()) throw new ArithmeticException("Cek bagian: " + peek());
    }

    double sci(String src) {
        split(src, "\\s*(mod|nCr|nPr|Ans|[a-z]+|π|(?:\\d+\\.?\\d*|\\.\\d+)(?:E[+-]?\\d+)?|\\S)");
        double r = sum();
        end();
        if (Double.isNaN(r)) throw new ArithmeticException("Tidak terdefinisi");
        return r;
    }
    private double sum() {
        double a = product();
        while (true) {
            if (eat("+")) a += product();
            else if (eat("−") || eat("-")) a -= product();
            else return a;
        }
    }
    private double product() {
        double a = unary();
        while (true) {
            if (eat("×") || eat("*")) a *= unary();
            else if (eat("÷") || eat("/")) a /= unary();
            else if (eat("mod")) a %= unary();
            else if (eat("nCr")) { double b = unary(); a = fact(a) / (fact(b) * fact(a - b)); }
            else if (eat("nPr")) { double b = unary(); a = fact(a) / fact(a - b); }
            else if (peek().matches("[a-zπ(√].*|Ans")) a *= unary();
            else return a;
        }
    }
    private double unary() {
        if (eat("−") || eat("-")) return -unary();
        double a = atom();
        while (true) {
            if (eat("!")) a = fact(a);
            else if (eat("%")) a /= 100;
            else break;
        }
        if (eat("^")) a = Math.pow(a, unary());
        return a;
    }
    private double group() {
        double v = sum();
        eat(")");
        return v;
    }
    private double atom() {
        String k = next();
        if (k.equals("(")) return group();
        if (k.equals("π")) return Math.PI;
        if (k.equals("e")) return Math.E;
        if (k.equals("x")) return x;
        if (k.equals("Ans")) return ans;
        if (k.equals("√")) return Math.sqrt(unary());
        if (k.matches("\\.?\\d.*")) return Double.parseDouble(k);
        if (!eat("(")) throw new ArithmeticException("Tidak dikenal: " + k);
        double v = group(), r = deg ? Math.toRadians(v) : v;
        switch (k) {
            case "sin": return tidy(Math.sin(r));
            case "cos": return tidy(Math.cos(r));
            case "tan": return tidy(Math.tan(r));
            case "asin": return angle(Math.asin(v));
            case "acos": return angle(Math.acos(v));
            case "atan": return angle(Math.atan(v));
            case "ln": return Math.log(v);
            case "log": return Math.log10(v);
            case "cbrt": return Math.cbrt(v);
            case "abs": return Math.abs(v);
            case "exp": return Math.exp(v);
            default: throw new ArithmeticException("Fungsi tidak dikenal: " + k);
        }
    }
    private double angle(double r) { return deg ? Math.toDegrees(r) : r; }
    private static double tidy(double v) { return Math.abs(v) < 1e-12 ? 0 : v; }
    private static double fact(double n) {
        if (n < 0 || n != Math.floor(n) || n > 170)
            throw new ArithmeticException("Faktorial: bilangan bulat 0-170");
        double r = 1;
        for (int k = 2; k <= n; k++) r *= k;
        return r;
    }

    long prog(String src) {
        split(src, "\\s*(AND|XOR|OR|NOT|mod|<<|>>|[0-9A-F]+|\\S)");
        long r = level(0);
        end();
        return r;
    }
    private static final String[][] OPS = {
        {"OR"}, {"XOR"}, {"AND"}, {"<<", ">>"}, {"+", "−", "-"}, {"×", "*", "÷", "/", "mod"}
    };
    private long level(int l) {
        if (l == OPS.length) return signed();
        long a = level(l + 1);
        while (Arrays.asList(OPS[l]).contains(peek())) {
            String o = next();
            long b = level(l + 1);
            switch (o) {
                case "OR": a |= b; break;
                case "XOR": a ^= b; break;
                case "AND": a &= b; break;
                case "<<": a <<= b; break;
                case ">>": a >>= b; break;
                case "+": a += b; break;
                case "−": case "-": a -= b; break;
                case "×": case "*": a *= b; break;
                case "mod": a %= b; break;
                default: a /= b;
            }
        }
        return a;
    }
    private long signed() {
        if (eat("−") || eat("-")) return -signed();
        if (eat("NOT")) return ~signed();
        String k = next();
        if (k.equals("(")) {
            long v = level(0);
            eat(")");
            return v;
        }
        return Long.parseUnsignedLong(k, base);
    }
}
