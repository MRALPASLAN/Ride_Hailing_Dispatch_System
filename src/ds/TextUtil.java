package ds;

public class TextUtil {
    public static String toUpperAscii(String text) {
        char[] chars = text.trim().toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if (chars[i] >= 'a' && chars[i] <= 'z') {
                chars[i] = (char) (chars[i] - 32);
            }
        }
        return new String(chars);
    }

    public static String format2(double value) {
        long scaled = Math.round(Math.abs(value) * 100.0);
        long wholePart = scaled / 100;
        long decimalPart = scaled % 100;

        String sign = "";
        if (value < 0 && scaled > 0) {
            sign = "-";
        }

        String decimalText;
        if (decimalPart < 10) {
            decimalText = "0" + decimalPart;
        } else {
            decimalText = "" + decimalPart;
        }

        return sign + wholePart + "." + decimalText;
    }
}
