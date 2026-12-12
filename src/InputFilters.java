import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import java.awt.Toolkit;
import java.util.regex.Pattern;

// Blocks invalid typing and pasting. The whole text must match the pattern after every edit.
public final class InputFilters {
    private InputFilters() {}

    private static class RegexFilter extends DocumentFilter {
        private final Pattern pattern;

        RegexFilter(String regex) { this.pattern = Pattern.compile(regex); }

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                throws BadLocationException {
            replace(fb, offset, 0, text, attrs);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            String current = fb.getDocument().getText(0, fb.getDocument().getLength());
            String next = current.substring(0, offset) + (text == null ? "" : text)
                    + current.substring(offset + length);
            if (pattern.matcher(next).matches()) {
                super.replace(fb, offset, length, text, attrs);
            } else {
                Toolkit.getDefaultToolkit().beep();
            }
        }
    }

    private static void apply(JTextComponent field, String regex) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new RegexFilter(regex));
    }

    public static void integerOnly(JTextComponent field, int maxDigits) { apply(field, "\\d{0," + maxDigits + "}"); }
    public static void amountOnly(JTextComponent field) { apply(field, "\\d{0,9}(\\.\\d{0,2})?"); }
    public static void monthOnly(JTextComponent field) { apply(field, "\\d{0,4}(-\\d{0,2})?"); }
    public static void dateOnly(JTextComponent field) { apply(field, "\\d{0,4}(-\\d{0,2}(-\\d{0,2})?)?"); }
    public static void maxLength(JTextComponent field, int max) { apply(field, "(?s).{0," + max + "}"); }
}