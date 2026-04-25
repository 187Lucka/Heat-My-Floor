package ca.ulaval.glo2004.utils;

/**
 * Outils de conversion pour les valeurs impériales.
 *
 * Représentation interne : float en POUCES.
 *
 * Exemples acceptés par parseToInches :
 *  - "10"              -> 10"
 *  - "10.5"            -> 10.5"
 *  - "5'"              -> 60"
 *  - "5' 3\""          -> 63"
 *  - "5'3"             -> 63"
 *  - "5' 3 1/4\""      -> 63.25"
 *  - "3 1/2\""         -> 3.5"
 *  - "3 1/2"           -> 3.5"
 */
public class ImperialUtils {

    private ImperialUtils() {}

    /** Convertit une chaîne impériale vers un float en pouces. */
    public static float parseToInches(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Valeur nulle");
        }

        String input = raw.trim()
                          .toLowerCase()
                          .replace("\"", "")
                          .replace("in", "")
                          .replace("inch", "")
                          .replace("pouce", "")
                          .replace("pouces", "");

        if (input.isEmpty()) {
            throw new IllegalArgumentException("Chaîne vide");
        }

        int feet = 0;
        float inchesPart = 0f;

        String rest = input;
        int feetIndex = input.indexOf('\'');
        if (feetIndex >= 0) {
            String feetStr = input.substring(0, feetIndex).trim();
            if (!feetStr.isEmpty()) {
                feet = Integer.parseInt(feetStr);
            }
            rest = input.substring(feetIndex + 1).trim();
        }

        if (rest.isEmpty()) {
            return feet * 12f;
        }

        if (rest.contains("/")) {
            // Formes "3 1/4", "1/2", "3 1/4 po", etc.
            String[] parts = rest.split("\\s+");
            int wholeInches = 0;
            String fractionPart = null;

            if (parts.length == 1) {
                // "1/2"
                fractionPart = parts[0];
            } else {
                // "3 1/4" ou "3 1/4 extra" (on ignore le reste)
                wholeInches = Integer.parseInt(parts[0]);
                fractionPart = parts[1];
            }

            String[] frac = fractionPart.split("/");
            if (frac.length != 2) {
                throw new IllegalArgumentException("Fraction invalide : " + raw);
            }
            int num = Integer.parseInt(frac[0]);
            int den = Integer.parseInt(frac[1]);
            if (den == 0) {
                throw new IllegalArgumentException("Dénominateur nul : " + raw);
            }

            inchesPart = wholeInches + (float) num / (float) den;
        } else {
            // pas de fraction : on laisse la possibilité à du décimal
            inchesPart = Float.parseFloat(rest.replace(',', '.'));
        }

        return feet * 12f + inchesPart;
    }

    /** Formate un float en pouces sous forme X' Y Z/W" (arrondi au 1/16"). */
    public static String formatInches(float inches) {
        if (inches < 0) {
            return "-" + formatInches(-inches);
        }

        // on travaille en seizièmes de pouce pour gérer les fractions
        int totalSixteenths = Math.round(inches * 16f);

        int feet = totalSixteenths / (12 * 16);
        int remaining = totalSixteenths % (12 * 16);

        int wholeInches = remaining / 16;
        int fracSixteenths = remaining % 16;

        int num = fracSixteenths;
        int den = 16;

        if (num != 0) {
            int g = gcd(num, den);
            num /= g;
            den /= g;
        }

        StringBuilder sb = new StringBuilder();

        if (feet > 0) {
            sb.append(feet).append("' ");
        }

        sb.append(wholeInches);

        if (num != 0) {
            sb.append(" ").append(num).append("/").append(den);
        }

        sb.append("\"");
        return sb.toString();
    }

    /** Conversion simple cm -> pouces. */
    public static float cmToInches(float cm) {
        return cm / 2.54f;
    }

    /** Conversion simple pouces -> cm. */
    public static float inchesToCm(float inches) {
        return inches * 2.54f;
    }

    private static int gcd(int a, int b) {
        a = Math.abs(a);
        b = Math.abs(b);
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        return a == 0 ? 1 : a;
    }
}
