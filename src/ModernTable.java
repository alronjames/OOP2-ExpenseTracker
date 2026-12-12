import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class ModernTable extends JTable {
    private int hoveredRow = -1;
    private String emptyTitle = "No records yet";
    private String emptyHelper = "Your information will appear here when available.";
    private final List<RowAction> rowActions = new ArrayList<>();
    private String rowActionsColumn;

    public ModernTable() {
        super();
        configure();
    }

    public ModernTable(TableModel model) {
        super(model);
        configure();
    }

    private void configure() {
        applyStyle(this);
        getAccessibleContext().setAccessibleDescription("Financial data table. Select a row to view available actions.");
        addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent event) { updateHoveredRow(rowAtPoint(event.getPoint())); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent event) { updateHoveredRow(-1); }
            @Override public void mouseClicked(MouseEvent event) { dispatchRowAction(event); }
        });
    }

    public static void applyStyle(JTable table) {
        table.setRowHeight(48);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(UITheme.SURFACE);
        table.setForeground(Theme.NAVY);
        table.setSelectionBackground(UITheme.MINT);
        table.setSelectionForeground(Theme.NAVY);
        table.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        table.setBorder(BorderFactory.createEmptyBorder());
        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setBackground(UITheme.SURFACE);
            header.setForeground(UITheme.MUTED_TEXT);
            header.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
            header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
            header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER));
            header.setReorderingAllowed(false);
            header.setDefaultRenderer(new HeaderRenderer());
        }
        table.setDefaultRenderer(Object.class, new DataRenderer());
        table.setDefaultRenderer(Number.class, new DataRenderer());
        table.setDefaultRenderer(LocalDate.class, new DataRenderer());
    }

    public void setEmptyState(String title, String helper) {
        emptyTitle = title == null || title.isBlank() ? "No records yet" : title;
        emptyHelper = helper == null ? "" : helper;
        repaint();
    }

    public void setRowActions(RowAction... actions) {
        rowActions.clear();
        if (actions != null) {
            for (RowAction action : actions) if (action != null) rowActions.add(action);
        }
        getAccessibleContext().setAccessibleDescription(rowActions.isEmpty()
                ? "Financial data table." : "Financial data table. Use Alt plus the action number on the selected row to activate a row action.");
        installActionKeys();
        repaint();
    }

    public void setRowActionsColumn(String columnName) {
        rowActionsColumn = columnName == null || columnName.isBlank() ? null : columnName;
        repaint();
    }

    @Override
    public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
        Component component = super.prepareRenderer(renderer, row, column);
        boolean selected = isRowSelected(row);
        component.setBackground(selected ? UITheme.MINT : row == hoveredRow ? new Color(248, 250, 252) : UITheme.SURFACE);
        if (!(component instanceof DataRenderer)) {
            component.setForeground(Theme.NAVY);
            if (isAmountColumn(column)) {
                double signed = signedAmount(row, column);
                component.setForeground(isSpendingColumn(column) || signed < 0 ? UITheme.SPENDING : UITheme.INCOME);
                if (component instanceof JLabel label && getValueAt(row, column) instanceof Number) {
                    label.setText(shouldSignAmountColumn(this, column)
                            ? (signed < 0 ? "−" : "+") + AppStyle.currency(Math.abs(signed))
                            : AppStyle.currency(Math.abs(signed)));
                    label.setHorizontalAlignment(SwingConstants.RIGHT);
                }
            }
        }
        if (component instanceof DataRenderer dataRenderer) dataRenderer.setOpaque(!dataRenderer.badge);
        else if (component instanceof JComponent swingComponent) swingComponent.setOpaque(true);
        return component;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getRowCount() != 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        UITheme.applyRenderingHints(g);
        Font titleFont = Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE);
        Font helperFont = Theme.font(Font.PLAIN, UITheme.BODY_SIZE);
        FontMetrics titleMetrics = g.getFontMetrics(titleFont);
        FontMetrics helperMetrics = g.getFontMetrics(helperFont);
        int centerX = getWidth() / 2;
        List<String> helperLines = wrapText(emptyHelper, helperMetrics, Math.max(100, getWidth() - 48));
        int contentHeight = 56 + 12 + titleMetrics.getHeight() + 5 + helperLines.size() * helperMetrics.getHeight();
        int top = Math.max(12, (getHeight() - contentHeight) / 2);
        EmptyState.paintIllustration(g, centerX, top);
        int titleY = top + 56 + 12 + titleMetrics.getAscent();
        g.setFont(titleFont);
        g.setColor(Theme.NAVY);
        g.drawString(emptyTitle, centerX - titleMetrics.stringWidth(emptyTitle) / 2, titleY);
        g.setFont(helperFont);
        g.setColor(UITheme.MUTED_TEXT);
        int helperY = titleY + 5 + helperMetrics.getAscent();
        for (String line : helperLines) {
            g.drawString(line, centerX - helperMetrics.stringWidth(line) / 2, helperY);
            helperY += helperMetrics.getHeight();
        }
        g.dispose();
    }

    @Override
    public void paint(Graphics graphics) {
        super.paint(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        UITheme.applyRenderingHints(g);
        int selected = getSelectedRow();
        if (selected >= 0 && selected < getRowCount()) {
            Rectangle rowBounds = visibleRowBounds(selected);
            if (rowBounds != null) {
                g.setColor(UITheme.TEAL);
                g.fillRoundRect(rowBounds.x, rowBounds.y + 8, 3, Math.max(0, rowBounds.height - 16), 3, 3);
            }
        }
        if (!rowActions.isEmpty()) {
            int row = hoveredRow >= 0 ? hoveredRow : selected;
            if (row >= 0 && row < getRowCount()) paintRowActions(g, row);
        }
        g.dispose();
    }

    private void updateHoveredRow(int row) {
        if (hoveredRow == row) return;
        int previous = hoveredRow;
        hoveredRow = row;
        repaintRow(previous);
        repaintRow(row);
    }

    private void repaintRow(int row) {
        if (row >= 0 && row < getRowCount()) {
            Rectangle bounds = visibleRowBounds(row);
            if (bounds != null) repaint(bounds);
        }
    }

    private Rectangle visibleRowBounds(int row) {
        if (getColumnCount() == 0) return null;
        Rectangle first = getCellRect(row, 0, true);
        Rectangle last = getCellRect(row, getColumnCount() - 1, true);
        return first.union(last);
    }

    private boolean isAmountColumn(int viewColumn) {
        int modelColumn = convertColumnIndexToModel(viewColumn);
        String name = getModel().getColumnName(modelColumn).toLowerCase();
        return name.contains("amount") || name.contains("spent") || name.contains("balance") || name.contains("limit");
    }

    private boolean isSpendingColumn(int viewColumn) {
        int modelColumn = convertColumnIndexToModel(viewColumn);
        String name = getModel().getColumnName(modelColumn).toLowerCase();
        return name.contains("spent") || name.contains("expense");
    }

    private static boolean shouldSignAmountColumn(JTable table, int viewColumn) {
        int modelColumn = table.convertColumnIndexToModel(viewColumn);
        return table.getModel().getColumnName(modelColumn).toLowerCase().contains("amount");
    }

    private double signedAmount(int viewRow, int viewColumn) {
        Object value = getValueAt(viewRow, viewColumn);
        if (!(value instanceof Number number)) return 0;
        double amount = number.doubleValue();
        int modelRow = convertRowIndexToModel(viewRow);
        for (int column = 0; column < getModel().getColumnCount(); column++) {
            String name = getModel().getColumnName(column).toLowerCase();
            if (name.contains("type")) {
                Object type = getModel().getValueAt(modelRow, column);
                if (type != null && type.toString().equalsIgnoreCase("expense")) return -Math.abs(amount);
                if (type != null && type.toString().equalsIgnoreCase("income")) return Math.abs(amount);
            }
        }
        return amount;
    }

    private void paintRowActions(Graphics2D graphics, int row) {
        Rectangle bounds = rowActionBounds(row);
        if (bounds == null) return;
        FontMetrics metrics = graphics.getFontMetrics(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
        int x = rowActionStart(bounds, metrics);
        for (RowAction action : rowActions) {
            int width = Math.max(38, metrics.stringWidth(action.label) + 18);
            int y = bounds.y + (bounds.height - 28) / 2;
            boolean destructive = action.label.toLowerCase().contains("delete") || action.label.toLowerCase().contains("remove");
            graphics.setColor(destructive ? new Color(254, 226, 226) : UITheme.MINT);
            graphics.fill(new RoundRectangle2D.Float(x, y, width, 28, 10, 10));
            graphics.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
            graphics.setColor(destructive ? UITheme.SPENDING : UITheme.TEAL);
            graphics.drawString(action.label, x + 9, y + (28 - metrics.getHeight()) / 2 + metrics.getAscent());
            x += width + 6;
        }
    }

    private boolean rowActionsVisible(int row) {
        return !rowActions.isEmpty() && (row == hoveredRow || isRowSelected(row));
    }

    private int actionAreaWidth(FontMetrics metrics) {
        int width = 8;
        for (RowAction action : rowActions) width += Math.max(38, metrics.stringWidth(action.label) + 18) + 6;
        return width;
    }

    private Rectangle rowActionBounds(int row) {
        if (rowActionsColumn != null) {
            for (int modelColumn = 0; modelColumn < getModel().getColumnCount(); modelColumn++) {
                if (!getModel().getColumnName(modelColumn).equalsIgnoreCase(rowActionsColumn)) continue;
                int viewColumn = convertColumnIndexToView(modelColumn);
                if (viewColumn >= 0) return getCellRect(row, viewColumn, true);
            }
        }
        return visibleRowBounds(row);
    }

    private int rowActionStart(Rectangle bounds, FontMetrics metrics) {
        int total = actionAreaWidth(metrics);
        return rowActionsColumn == null
                ? bounds.x + bounds.width - total - 8
                : bounds.x + Math.max(0, (bounds.width - total) / 2);
    }

    private void dispatchRowAction(MouseEvent event) {
        if (rowActions.isEmpty() || event.getClickCount() != 1) return;
        int row = rowAtPoint(event.getPoint());
        if (row < 0) return;
        Rectangle bounds = rowActionBounds(row);
        if (bounds == null) return;
        FontMetrics metrics = getFontMetrics(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
        int x = rowActionStart(bounds, metrics);
        for (RowAction action : rowActions) {
            int width = Math.max(38, metrics.stringWidth(action.label) + 18);
            if (event.getX() >= x && event.getX() <= x + width) {
                setRowSelectionInterval(row, row);
                action.handler.accept(convertRowIndexToModel(row));
                event.consume();
                return;
            }
            x += width + 6;
        }
    }

    private void installActionKeys() {
        InputMap input = getInputMap(WHEN_FOCUSED);
        ActionMap actions = getActionMap();
        for (int i = 0; i < rowActions.size(); i++) {
            String key = "modernTable.rowAction." + i;
            input.put(KeyStroke.getKeyStroke("alt " + (i + 1)), key);
            int actionIndex = i;
            actions.put(key, new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent event) {
                    int row = getSelectedRow();
                    if (row >= 0 && actionIndex < rowActions.size()) {
                        rowActions.get(actionIndex).handler.accept(convertRowIndexToModel(row));
                    }
                }
            });
        }
    }

    private static List<String> wrapText(String text, FontMetrics metrics, int width) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank()) return lines;
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && metrics.stringWidth(candidate) > width) {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            } else {
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        private HeaderRenderer() {
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setText(value == null ? "" : value.toString().toUpperCase());
            setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
            setForeground(UITheme.MUTED_TEXT);
            setBackground(UITheme.SURFACE);
            setHorizontalAlignment(value != null && (value.toString().toLowerCase().contains("amount")
                    || value.toString().toLowerCase().contains("spent")
                    || value.toString().toLowerCase().contains("balance")
                    || value.toString().toLowerCase().contains("limit"))
                    ? SwingConstants.RIGHT : SwingConstants.LEFT);
            return this;
        }
    }

    private static final class DataRenderer extends JLabel implements TableCellRenderer {
        private boolean badge;
        private Color badgeColor;

        private DataRenderer() {
            setOpaque(true);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            int modelColumn = table.convertColumnIndexToModel(column);
            String name = table.getModel().getColumnName(modelColumn).toLowerCase();
            String text = value == null ? "" : value.toString();
            setHorizontalAlignment(name.contains("amount") || name.contains("spent") || name.contains("balance")
                    || name.contains("limit") ? SwingConstants.RIGHT : SwingConstants.LEFT);
            badge = !text.isBlank() && (name.contains("type") || name.contains("category") || name.contains("role")
                    || text.equalsIgnoreCase("income") || text.equalsIgnoreCase("expense"));
            badgeColor = text.equalsIgnoreCase("income") ? UITheme.INCOME
                    : text.equalsIgnoreCase("expense") ? UITheme.SPENDING : UITheme.TEAL;
            if (value instanceof LocalDate date) text = AppStyle.date(date);
            if (value instanceof Number number && (name.contains("amount") || name.contains("spent")
                    || name.contains("balance") || name.contains("limit"))) {
                double amount = number.doubleValue();
                double signed = amount;
                int modelRow = table.convertRowIndexToModel(row);
                for (int index = 0; index < table.getModel().getColumnCount(); index++) {
                    if (table.getModel().getColumnName(index).toLowerCase().contains("type")) {
                        Object type = table.getModel().getValueAt(modelRow, index);
                        if (type != null && type.toString().equalsIgnoreCase("expense")) signed = -Math.abs(amount);
                        else if (type != null && type.toString().equalsIgnoreCase("income")) signed = Math.abs(amount);
                    }
                }
                badge = false;
                text = shouldSignAmountColumn(table, column)
                        ? (signed < 0 ? "−" : "+") + AppStyle.currency(Math.abs(signed))
                        : AppStyle.currency(Math.abs(signed));
                setForeground(name.contains("spent") || name.contains("expense") || signed < 0
                        ? UITheme.SPENDING : UITheme.INCOME);
            } else {
                setForeground(badge ? badgeColor : Theme.NAVY);
            }
            setText(text);
            setBackground(selected ? UITheme.MINT : UITheme.SURFACE);
            int rightPadding = 8;
            if (table instanceof ModernTable modernTable && modernTable.rowActionsColumn == null
                    && column == table.getColumnCount() - 1
                    && modernTable.rowActionsVisible(row)) {
                rightPadding += modernTable.actionAreaWidth(table.getFontMetrics(Theme.font(Font.BOLD, UITheme.HELPER_SIZE)));
            }
            setBorder(new EmptyBorder(0, 8, 0, rightPadding));
            setOpaque(!badge);
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            if (badge) {
                g.setColor(getBackground());
                g.fillRect(0, 0, getWidth(), getHeight());
                FontMetrics metrics = g.getFontMetrics(getFont());
                Insets insets = getInsets();
                int textWidth = Math.min(getWidth() - insets.left - insets.right, metrics.stringWidth(getText()));
                int width = textWidth + 12;
                int x = getHorizontalAlignment() == SwingConstants.RIGHT
                        ? getWidth() - insets.right - width : insets.left;
                int y = Math.max(4, (getHeight() - 24) / 2);
                g.setColor(badgeColor == UITheme.SPENDING ? new Color(254, 226, 226)
                        : badgeColor == UITheme.INCOME ? new Color(220, 252, 231) : UITheme.MINT);
                g.fill(new RoundRectangle2D.Float(x, y, Math.max(24, width), 24, 12, 12));
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    public static final class RowAction {
        private final String label;
        private final IntConsumer handler;

        public RowAction(String label, IntConsumer handler) {
            this.label = label == null ? "Action" : label;
            this.handler = handler == null ? row -> { } : handler;
        }
    }
}