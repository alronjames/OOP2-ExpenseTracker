import javax.swing.*;
import java.awt.*;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

public final class AnimatedDialog {
    private AnimatedDialog() { }

    public static void showMessageDialog(Component parent, Object message, String title, int messageType) {
        ModernDialog.showMessageDialog(parent, message, title, messageType);
    }

    public static int showConfirmDialog(Component parent, Object message, String title,
                                        int optionType, int messageType) {
        return ModernDialog.showConfirmDialog(parent, message, title, optionType, messageType);
    }

    public static int showValidatedConfirmDialog(Component parent, Object message, String title,
                                                 int optionType, int messageType, BooleanSupplier validator) {
        return ModernDialog.showValidatedConfirmDialog(parent, message, title, optionType, messageType, validator);
    }

    public static String showInputDialog(Component parent, Object message, String title, int messageType) {
        return ModernDialog.showInputDialog(parent, message, title, messageType);
    }

    public static String showInputDialog(Component parent, Object message, Object initialValue) {
        return ModernDialog.showInputDialog(parent, message, initialValue);
    }

    public static String showValidatedInputDialog(Component parent, String prompt, String title,
                                                  String initialValue, Function<String, String> validator) {
        return ModernDialog.showValidatedInputDialog(parent, prompt, title, initialValue, validator);
    }

    public static String showValidatedInputDialog(Component parent, String prompt, String title,
                                                  String initialValue, Function<String, String> validator,
                                                  int maxLength, String helperText) {
        return ModernDialog.showValidatedInputDialog(parent, prompt, title, initialValue, validator,
                maxLength, helperText);
    }
}