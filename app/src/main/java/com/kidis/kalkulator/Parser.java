package com.kidis.kalkulator;

import java.math.*;
import java.util.*;
import java.util.regex.*;

/** Penghitung ekspresi: mode ilmiah (double) dan programmer (long 64-bit). */
class Parser {
    private final List<String> t = new ArrayList<>();
    private int i;
    boolean deg = true;
    private boolean pct, inexact;
    BigDecimal ans = BigDecimal.ZERO, x = BigDecimal.ZERO;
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

    private static final int MAX = 20000;

    BigDecimal sci(String src) {
        split(src, "\\s*(mod|nCr|nPr|Ans|[a-z]+|π|(?:\\d+\\.?\\d*|\\.\\d+)(?:E[+-]?\\d+)?|\\S)");
        inexact = false;
        BigDecimal r = sum();
        end();
        return r;
    }
    private static long intDigits(BigDecimal v) { return (long) v.precision() - v.scale(); }
    private static BigDecimal check(BigDecimal v) {
        if (v.signum() != 0 && (v.precision() > MAX || Math.abs(intDigits(v)) > MAX))
            throw new ArithmeticException("Angka terlalu besar (maks " + MAX + " digit)");
        return v;
    }
    private BigDecimal sum() {
        BigDecimal a = product();
        while (true) {
            boolean plus = eat("+");
            if (!plus && !eat("−") && !eat("-")) return a;
            BigDecimal b = product();
            if (pct) b = check(a.multiply(b));
            BigDecimal r = check(plus ? a.add(b) : a.subtract(b));
            // sisa pembulatan dari bagi/akar dianggap nol
            if (inexact && r.signum() != 0 && intDigits(r) < Math.max(intDigits(a), intDigits(b)) - 40)
                r = BigDecimal.ZERO;
            a = r;
        }
    }
    private BigDecimal product() {
        BigDecimal a = unary();
        boolean only = pct;
        while (true) {
            int before = i;
            if (eat("×") || eat("*")) a = check(a.multiply(unary()));
            else if (eat("÷") || eat("/")) a = divide(a, unary());
            else if (eat("mod")) {
                BigDecimal b = unary();
                if (b.signum() == 0) throw new ArithmeticException("Tidak bisa dibagi nol");
                a = a.remainder(b);
            }
            else if (eat("nCr")) a = choose(a, unary(), true);
            else if (eat("nPr")) a = choose(a, unary(), false);
            else if (peek().matches("[a-zπ(√].*|Ans")
                    || (peek().matches("\\.?\\d.*") && t.get(i - 1).matches("\\)|π|e|x|Ans|!|%")))
                a = check(a.multiply(unary()));
            else { pct = only; return a; }
            if (i > before) only = false;
        }
    }
    private BigDecimal divide(BigDecimal a, BigDecimal b) {
        if (b.signum() == 0) throw new ArithmeticException("Tidak bisa dibagi nol");
        int digits = 50 + (int) Math.max(0, intDigits(a) - intDigits(b));
        BigDecimal q = check(a.divide(b, new MathContext(digits)));
        if (q.multiply(b).compareTo(a) != 0) inexact = true;
        return q;
    }
    private BigDecimal unary() {
        if (eat("−") || eat("-")) return unary().negate();
        BigDecimal a = atom();
        pct = false;
        while (true) {
            if (eat("!")) a = check(new BigDecimal(fact(a)));
            else if (eat("%")) { a = a.movePointLeft(2); pct = true; }
            else break;
        }
        if (eat("^")) { a = power(a, unary()); pct = false; }
        return a;
    }
    private BigDecimal power(BigDecimal a, BigDecimal b) {
        if (b.stripTrailingZeros().scale() > 0)
            return of(Math.pow(a.doubleValue(), b.doubleValue()));
        if (b.abs().compareTo(BigDecimal.valueOf(100000)) > 0)
            throw new ArithmeticException("Pangkat terlalu besar");
        int n = b.intValue();
        if ((long) a.precision() * Math.abs(n) > MAX * 2L
                || Math.abs(intDigits(a) - 1) * Math.abs(n) > MAX)
            throw new ArithmeticException("Angka terlalu besar (maks " + MAX + " digit)");
        BigDecimal r = check(a.pow(Math.abs(n)));
        return n < 0 ? divide(BigDecimal.ONE, r) : r;
    }
    private static BigDecimal of(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d))
            throw new ArithmeticException("Tidak terdefinisi atau di luar jangkauan");
        if (d == 0) return BigDecimal.ZERO;
        return new BigDecimal(d).round(new MathContext(15));
    }
    private BigDecimal root(BigDecimal a) {
        if (a.signum() < 0) throw new ArithmeticException("Akar dari angka minus");
        int k = 50 + Math.max(0, a.scale());
        BigInteger n = a.movePointRight(2 * k).toBigInteger();
        if (n.signum() == 0) return BigDecimal.ZERO;
        BigInteger g = BigInteger.ONE.shiftLeft((n.bitLength() + 1) / 2);
        BigInteger h = g.add(n.divide(g)).shiftRight(1);
        while (h.compareTo(g) < 0) {
            g = h;
            h = g.add(n.divide(g)).shiftRight(1);
        }
        if (!g.multiply(g).equals(n)) inexact = true;
        return new BigDecimal(g, k);
    }
    private static double log10(BigDecimal v) {
        if (v.signum() <= 0) throw new ArithmeticException("Log hanya untuk angka positif");
        int e = (int) intDigits(v) - 1;
        return Math.log10(v.movePointLeft(e).doubleValue()) + e;
    }
    private BigDecimal group() {
        BigDecimal v = sum();
        eat(")");
        return v;
    }
    private BigDecimal atom() {
        String k = next();
        if (k.equals("(")) return group();
        if (k.equals("π")) return new BigDecimal("3.14159265358979323846264338327950288");
        if (k.equals("e")) return new BigDecimal("2.71828182845904523536028747135266250");
        if (k.equals("x")) return x;
        if (k.equals("Ans")) return ans;
        if (k.equals("√")) return root(unary());
        if (k.matches("\\.?\\d.*")) return check(new BigDecimal(k));
        if (!eat("(")) throw new ArithmeticException("Tidak dikenal: " + k);
        BigDecimal v = group();
        if (k.equals("abs")) return v.abs();
        if (k.equals("log")) return of(log10(v));
        if (k.equals("ln")) return of(log10(v) * Math.log(10));
        double d = v.doubleValue(), r = deg ? Math.toRadians(d) : d;
        switch (k) {
            case "sin": return trig(Math.sin(r), r);
            case "cos": return trig(Math.cos(r), r);
            case "tan":
                if (Math.abs(Math.cos(r)) < 1e-12) throw new ArithmeticException("tan tidak terdefinisi");
                return trig(Math.tan(r), r);
            case "asin": return angle(Math.asin(d));
            case "acos": return angle(Math.acos(d));
            case "atan": return angle(Math.atan(d));
            case "cbrt": return of(Math.cbrt(d));
            case "exp": return of(Math.exp(d));
            default: throw new ArithmeticException("Fungsi tidak dikenal: " + k);
        }
    }
    private static BigDecimal trig(double v, double in) {
        return of(Math.abs(v) < 1e-12 && Math.abs(in) > 1e-6 ? 0 : v);
    }
    private BigDecimal angle(double r) { return of(deg ? Math.toDegrees(r) : r); }
    private static int whole(BigDecimal n, int max) {
        if (n.signum() < 0 || n.stripTrailingZeros().scale() > 0 || n.compareTo(BigDecimal.valueOf(max)) > 0)
            throw new ArithmeticException("Harus bilangan bulat 0-" + max);
        return n.intValue();
    }
    private static BigInteger fact(BigDecimal v) {
        int n = whole(v, 5000);
        BigInteger r = BigInteger.ONE;
        for (int k = 2; k <= n; k++) r = r.multiply(BigInteger.valueOf(k));
        return r;
    }
    private static BigDecimal choose(BigDecimal a, BigDecimal b, boolean combination) {
        BigInteger r = fact(a).divide(fact(a.subtract(b)));
        if (combination) r = r.divide(fact(b));
        return new BigDecimal(r);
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
            if ((o.equals("<<") || o.equals(">>")) && (b < 0 || b > 63))
                throw new ArithmeticException("Geser bit harus 0-63");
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
