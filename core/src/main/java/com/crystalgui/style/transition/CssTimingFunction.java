package com.crystalgui.style.transition;

import com.crystalgui.style.CssMath;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import javax.annotation.Nullable;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgStepsEasing;
import com.crystalgui.style.CssParsingUtil;

/**
 * {@code step-start}, {@code step-end}, {@code steps()}, {@code linear()} and {@code spring()}: an easing that keeps the
 * CSS it was read from, so a transition writes it back; {@code linear()} is kept with every stop's position, as a browser
 * writes it. {@code spring()} is CrystalGUI's own.
 *
 * <pre>{@code
 * transition: left 1s steps(4);                       // four jumps, the last one at the end
 * transition: left 1s steps(4, jump-both);            // jumps at both ends too
 * transition: left 1s linear(0, 0.8 20%, 0.6, 1);     // straight lines through these points
 * transition: left 400ms spring(0.3);                  // a spring that settles by the end, bouncing a little
 * }</pre>
 *
 * @param css   what was read
 * @param curve what it eases by
 */
public record CssTimingFunction(String css, CgEasing curve) implements CgEasing {

    @Override
    public double ease(double progress) {
        return curve.ease(progress);
    }

    @Override
    public double velocity(double progress) {
        return curve.velocity(progress);
    }

    /** The function {@code token} names, or null for anything else. */
    @Nullable
    static CssTimingFunction parse(String token) {
        String text = token.trim().toLowerCase(Locale.ROOT);
        // Kept as the web writes them back
        if (text.equals("step-start")) return new CssTimingFunction("steps(1, start)", CgEasings.steps(1, CgStepsEasing.Jump.START));
        if (text.equals("step-end")) return new CssTimingFunction("steps(1)", CgEasings.steps(1, CgStepsEasing.Jump.END));
        if (!text.endsWith(")")) return null;
        if (text.startsWith("steps(")) {
            String[] parts = text.substring(6, text.length() - 1).split(",", -1);
            if (parts.length > 2 || !parts[0].trim().matches("\\+?\\d+")) return null;
            int count = Integer.parseInt(parts[0].trim());
            String where = parts.length > 1 ? parts[1].trim() : "end";
            CgStepsEasing.Jump jump = switch (where) {
                case "start", "jump-start" -> CgStepsEasing.Jump.START;
                case "end", "jump-end" -> CgStepsEasing.Jump.END;
                case "jump-none" -> CgStepsEasing.Jump.NONE;
                case "jump-both" -> CgStepsEasing.Jump.BOTH;
                default -> null;
            };
            if (jump == null || count < (jump == CgStepsEasing.Jump.NONE ? 2 : 1)) return null;
            String written = jump != CgStepsEasing.Jump.END ? text : "steps(" + count + ")";
            return new CssTimingFunction(written, CgEasings.steps(count, jump));
        }
        if (text.startsWith("spring(")) {
            CgEasing spring = spring(text.substring(7, text.length() - 1).trim());
            return spring == null ? null : new CssTimingFunction(text, spring);
        }
        if (text.startsWith("linear(")) {
            List<double[]> stops = stops(text.substring(7, text.length() - 1));
            return stops == null ? null : new CssTimingFunction(written(stops), line(stops));
        }
        return null;
    }

    /**
     * {@code spring(<bounce>?)}: a bounce from -1 (creeping in) through 0 (the default: no overshoot) to 1 (bouncing
     * most), or null for anything else.
     */
    @Nullable
    private static CgEasing spring(String body) {
        if (body.isEmpty()) return CgEasings.spring(0);
        double bounce;
        try {
            bounce = Double.parseDouble(body);
        } catch (NumberFormatException malformed) {
            return null;
        }
        return bounce >= -1 && bounce <= 1 ? CgEasings.spring(bounce) : null;
    }

    /** {@code linear()} with every stop's position, as a computed value writes it. */
    private static String written(List<double[]> stops) {
        StringJoiner out = new StringJoiner(", ", "linear(", ")");
        for (double[] stop : stops) out.add(number(stop[1]) + " " + number(stop[0] * 100) + "%");
        return out.toString();
    }

    private static String number(double value) {
        return value == 0 ? "0" : new BigDecimal(value).round(new MathContext(6)).stripTrailingZeros().toPlainString();
    }

    /** {@code <number> && <percentage>{0,2}} stops as (position, value), placed as CSS Easing 2 places them. */
    @Nullable
    private static List<double[]> stops(String body) {
        List<double[]> stops = new ArrayList<>();
        List<String> listed = CssParsingUtil.splitTopLevelCommas(body);
        if (listed.size() < 2) return null;
        for (String stop : listed) {
            Double value = null;
            List<Double> at = new ArrayList<>(2);
            boolean afterPosition = false;
            for (String written : CssParsingUtil.splitTopLevelSpaces(stop.trim())) {
                String word = written.indexOf('(') < 0 ? written : CssMath.fold(written);
                boolean percent = word.endsWith("%");
                double number;
                try {
                    number = Double.parseDouble(percent ? word.substring(0, word.length() - 1) : word);
                } catch (NumberFormatException malformed) {
                    return null;
                }
                // An output goes before its positions or after them, never between
                if (percent && afterPosition) return null;
                if (!percent) afterPosition = !at.isEmpty();
                if (percent) at.add(number / 100.0);
                else if (value == null) value = number;
                else return null;
            }
            if (value == null || at.size() > 2) return null;
            if (at.isEmpty()) stops.add(new double[]{Double.NaN, value});
            for (double position : at) stops.add(new double[]{position, value});
        }
        if (stops.size() < 2) return null;
        if (Double.isNaN(stops.get(0)[0])) stops.get(0)[0] = 0;
        double[] last = stops.get(stops.size() - 1);
        if (Double.isNaN(last[0])) last[0] = Math.max(1, stops.stream().mapToDouble(s -> Double.isNaN(s[0]) ? 0 : s[0]).max().orElse(1));
        // A position is never before the one before it; the unplaced are spread between their neighbours
        double high = stops.get(0)[0];
        for (double[] stop : stops) {
            if (!Double.isNaN(stop[0])) high = stop[0] = Math.max(stop[0], high);
        }
        for (int i = 1; i < stops.size(); i++) {
            if (!Double.isNaN(stops.get(i)[0])) continue;
            int next = i;
            while (Double.isNaN(stops.get(next)[0])) next++;
            double from = stops.get(i - 1)[0], step = (stops.get(next)[0] - from) / (next - i + 1);
            for (int j = i; j < next; j++) stops.get(j)[0] = from + step * (j - i + 1);
        }
        return stops;
    }

    private static CgEasing line(List<double[]> stops) {
        // CgPiecewiseLinear wants x in 0..1 and rising: two at one position, a jump, become two a hair apart
        double[] pairs = new double[stops.size() * 2];
        double previous = -1;
        for (int i = 0; i < stops.size(); i++) {
            double x = Math.max(0, Math.min(1, stops.get(i)[0]));
            if (x <= previous) x = previous + 1e-6;
            pairs[i * 2] = x;
            pairs[i * 2 + 1] = stops.get(i)[1];
            previous = x;
        }
        // A jump at the very end: nudge the ones before it back instead
        if (previous > 1) {
            double next = 1;
            pairs[pairs.length - 2] = next;
            for (int i = pairs.length - 4; i >= 0 && pairs[i] >= next; i -= 2) pairs[i] = next -= 1e-6;
        }
        return pairs.length == 4 && pairs[0] == 0 && pairs[2] == 1
                ? CgEasings.linear(pairs[1], pairs[3]) : CgEasings.linear(pairs);
    }
}
