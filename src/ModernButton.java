import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class ModernButton extends JButton {
    public ModernButton(String text) {
        this(text, Theme.ButtonKind.PRIMARY);
    }

    public ModernButton(String text, Theme.ButtonKind kind) {
        super(text);
        Theme.styleButton(this, kind);
        setMinimumSize(new Dimension(80, UITheme.BUTTON_HEIGHT));
        setPreferredSize(new Dimension(Math.max(80, getPreferredSize().width), UITheme.BUTTON_HEIGHT));
    }

    public static ModernButton iconOnly(String accessibleName, Icon icon, ActionListener action) {
        ModernButton button = new ModernButton("", Theme.ButtonKind.SECONDARY);
        button.setIcon(icon);
        button.getAccessibleContext().setAccessibleName(accessibleName);
        button.setToolTipText(accessibleName);
        button.setPreferredSize(new Dimension(UITheme.BUTTON_HEIGHT, UITheme.BUTTON_HEIGHT));
        button.setMinimumSize(new Dimension(UITheme.BUTTON_HEIGHT, UITheme.BUTTON_HEIGHT));
        button.setMaximumSize(new Dimension(UITheme.BUTTON_HEIGHT, UITheme.BUTTON_HEIGHT));
        if (action != null) button.addActionListener(action);
        return button;
    }
}