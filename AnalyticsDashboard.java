import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class AnalyticsDashboard extends JFrame {
    private static final String ANALYTICS_FILE = "analytics.dat";
    private static final String AUDIT_LOG_FILE = "audit_log.dat";
    
    private JLabel totalFilesLabel, totalUsersLabel, totalStorageLabel;
    private JLabel todayUploadsLabel, todayDownloadsLabel, activeUsersLabel;
    private JTable popularFilesTable, userActivityTable, auditLogTable;
    private DefaultTableModel popularFilesModel, userActivityModel, auditLogModel;
    private JTextArea statsArea;
    
    private Map<String, Integer> uploadCounts = new HashMap<>();
    private Map<String, Integer> downloadCounts = new HashMap<>();
    private Map<String, Long> userStorage = new HashMap<>();
    private List<AuditEntry> auditLog = new ArrayList<>();

    public AnalyticsDashboard() {
        setTitle("Analytics & Monitoring Dashboard");
        setSize(1200, 800);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        loadAnalytics();

        // Create tabbed pane
        JTabbedPane tabbedPane = new JTabbedPane();
        
        tabbedPane.addTab("Dashboard", createDashboardPanel());
        tabbedPane.addTab("Charts", createChartsPanel());
        tabbedPane.addTab("Statistics", createStatisticsPanel());
        tabbedPane.addTab("Audit Log", createAuditLogPanel());
        tabbedPane.addTab("User Activity", createUserActivityPanel());

        add(tabbedPane, BorderLayout.CENTER);

        // Refresh button at bottom
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton refreshBtn = new JButton("Refresh Data");
        JButton exportBtn = new JButton("Export to CSV");
        JButton clearLogBtn = new JButton("Clear Audit Log");
        JButton generateSampleBtn = new JButton("Generate Sample Data");
        JButton exportChartsBtn = new JButton("Export Charts as Images");
        
        refreshBtn.addActionListener(e -> refreshData());
        exportBtn.addActionListener(e -> exportToCSV());
        clearLogBtn.addActionListener(e -> clearAuditLog());
        generateSampleBtn.addActionListener(e -> generateSampleData());
        exportChartsBtn.addActionListener(e -> exportChartsAsImages());
        
        bottomPanel.add(generateSampleBtn);
        bottomPanel.add(refreshBtn);
        bottomPanel.add(exportBtn);
        bottomPanel.add(exportChartsBtn);
        bottomPanel.add(clearLogBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        refreshData();
    }

    private JPanel createChartsPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Upload/Download Bar Chart
        panel.add(createUploadDownloadChart());

        // Storage Pie Chart
        panel.add(createStoragePieChart());

        // Activity Timeline
        panel.add(createActivityTimelineChart());

        // Hourly Activity Heatmap
        panel.add(createHourlyActivityChart());

        return panel;
    }

    private JPanel createUploadDownloadChart() {
        JPanel chartPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int width = getWidth();
                int height = getHeight();
                int padding = 50;
                int chartWidth = width - 2 * padding;
                int chartHeight = height - 2 * padding;

                // Title
                g2.setFont(new Font("Arial", Font.BOLD, 16));
                g2.setColor(Color.BLACK);
                g2.drawString("Upload vs Download Activity", padding, 30);

                // Get top 10 files
                List<Map.Entry<String, Integer>> downloads = new ArrayList<>(downloadCounts.entrySet());
                downloads.sort((a, b) -> b.getValue().compareTo(a.getValue()));
                
                int maxItems = Math.min(10, downloads.size());
                if (maxItems == 0) {
                    g2.setFont(new Font("Arial", Font.PLAIN, 14));
                    g2.drawString("No data available - upload/download files to see chart", padding, height / 2);
                    return;
                }

                // Find max value
                int maxValue = 0;
                for (int i = 0; i < maxItems; i++) {
                    String file = downloads.get(i).getKey();
                    int down = downloadCounts.getOrDefault(file, 0);
                    int up = uploadCounts.getOrDefault(file, 0);
                    maxValue = Math.max(maxValue, Math.max(down, up));
                }

                // Draw bars
                int barWidth = chartWidth / (maxItems * 2 + maxItems);
                int spacing = barWidth / 2;

                for (int i = 0; i < maxItems; i++) {
                    String file = downloads.get(i).getKey();
                    int downCount = downloadCounts.getOrDefault(file, 0);
                    int upCount = uploadCounts.getOrDefault(file, 0);

                    int x = padding + i * (barWidth * 2 + spacing);
                    
                    // Upload bar (blue)
                    int upHeight = maxValue > 0 ? (upCount * chartHeight) / maxValue : 0;
                    g2.setColor(new Color(52, 152, 219));
                    g2.fillRect(x, height - padding - upHeight, barWidth, upHeight);
                    g2.setColor(Color.BLACK);
                    g2.drawRect(x, height - padding - upHeight, barWidth, upHeight);

                    // Download bar (green)
                    int downHeight = maxValue > 0 ? (downCount * chartHeight) / maxValue : 0;
                    g2.setColor(new Color(46, 204, 113));
                    g2.fillRect(x + barWidth, height - padding - downHeight, barWidth, downHeight);
                    g2.setColor(Color.BLACK);
                    g2.drawRect(x + barWidth, height - padding - downHeight, barWidth, downHeight);

                    // File name (truncated)
                    g2.setFont(new Font("Arial", Font.PLAIN, 9));
                    String displayName = file.length() > 10 ? file.substring(0, 10) + "..." : file;
                    g2.drawString(displayName, x, height - padding + 15);

                    // Values
                    g2.setFont(new Font("Arial", Font.PLAIN, 10));
                    if (upHeight > 15) {
                        g2.setColor(Color.WHITE);
                        g2.drawString(String.valueOf(upCount), x + 5, height - padding - upHeight + 15);
                    }
                    if (downHeight > 15) {
                        g2.setColor(Color.WHITE);
                        g2.drawString(String.valueOf(downCount), x + barWidth + 5, height - padding - downHeight + 15);
                    }
                }

                // Legend
                g2.setFont(new Font("Arial", Font.PLAIN, 12));
                g2.setColor(new Color(52, 152, 219));
                g2.fillRect(padding, height - 25, 15, 15);
                g2.setColor(Color.BLACK);
                g2.drawString("Uploads", padding + 20, height - 12);
                
                g2.setColor(new Color(46, 204, 113));
                g2.fillRect(padding + 100, height - 25, 15, 15);
                g2.setColor(Color.BLACK);
                g2.drawString("Downloads", padding + 120, height - 12);
            }
        };
        chartPanel.setBorder(BorderFactory.createTitledBorder("Upload/Download Comparison"));
        chartPanel.setPreferredSize(new Dimension(400, 300));
        return chartPanel;
    }

    private JPanel createStoragePieChart() {
        JPanel chartPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int width = getWidth();
                int height = getHeight();

                // Title
                g2.setFont(new Font("Arial", Font.BOLD, 16));
                g2.setColor(Color.BLACK);
                g2.drawString("Storage Distribution by User", 20, 30);

                if (userStorage.isEmpty()) {
                    g2.setFont(new Font("Arial", Font.PLAIN, 14));
                    g2.drawString("No storage data available", 20, height / 2);
                    return;
                }

                // Calculate total
                long total = userStorage.values().stream().mapToLong(Long::longValue).sum();
                if (total == 0) {
                    g2.setFont(new Font("Arial", Font.PLAIN, 14));
                    g2.drawString("No storage used yet", 20, height / 2);
                    return;
                }

                // Pie chart
                int centerX = width / 2 - 50;
                int centerY = height / 2 + 20;
                int radius = Math.min(width, height) / 3;

                Color[] colors = {
                    new Color(52, 152, 219),
                    new Color(46, 204, 113),
                    new Color(155, 89, 182),
                    new Color(230, 126, 34),
                    new Color(231, 76, 60),
                    new Color(52, 73, 94)
                };

                int startAngle = 0;
                int colorIndex = 0;
                int legendY = 60;

                for (Map.Entry<String, Long> entry : userStorage.entrySet()) {
                    String user = entry.getKey();
                    long storage = entry.getValue();
                    int angle = (int) ((storage * 360.0) / total);

                    // Draw pie slice
                    g2.setColor(colors[colorIndex % colors.length]);
                    g2.fillArc(centerX - radius, centerY - radius, radius * 2, radius * 2, 
                              startAngle, angle);
                    g2.setColor(Color.BLACK);
                    g2.drawArc(centerX - radius, centerY - radius, radius * 2, radius * 2, 
                              startAngle, angle);

                    // Legend
                    g2.setColor(colors[colorIndex % colors.length]);
                    g2.fillRect(width - 150, legendY, 15, 15);
                    g2.setColor(Color.BLACK);
                    g2.setFont(new Font("Arial", Font.PLAIN, 11));
                    double percentage = (storage * 100.0) / total;
                    g2.drawString(String.format("%s (%.1f%%)", user, percentage), 
                                 width - 130, legendY + 12);

                    startAngle += angle;
                    legendY += 25;
                    colorIndex++;
                }

                // Center text
                g2.setFont(new Font("Arial", Font.BOLD, 12));
                g2.drawString("Total:", centerX - 20, centerY - 5);
                g2.setFont(new Font("Arial", Font.PLAIN, 11));
                g2.drawString(String.format("%.1f MB", total / 1024.0 / 1024.0), 
                             centerX - 25, centerY + 10);
            }
        };
        chartPanel.setBorder(BorderFactory.createTitledBorder("Storage Usage"));
        chartPanel.setPreferredSize(new Dimension(400, 300));
        return chartPanel;
    }

    private JPanel createActivityTimelineChart() {
        JPanel chartPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int width = getWidth();
                int height = getHeight();
                int padding = 50;

                // Title
                g2.setFont(new Font("Arial", Font.BOLD, 16));
                g2.setColor(Color.BLACK);
                g2.drawString("Activity Timeline (Last 7 Days)", padding, 30);

                if (auditLog.isEmpty()) {
                    g2.setFont(new Font("Arial", Font.PLAIN, 14));
                    g2.drawString("No activity data - generate sample data to see chart", padding, height / 2);
                    return;
                }

                // Group by day
                Map<String, Integer> dailyActivity = new HashMap<>();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Calendar cal = Calendar.getInstance();
                
                // Initialize last 7 days
                for (int i = 6; i >= 0; i--) {
                    cal = Calendar.getInstance();
                    cal.add(Calendar.DAY_OF_MONTH, -i);
                    dailyActivity.put(sdf.format(cal.getTime()), 0);
                }

                // Count activities
                for (AuditEntry entry : auditLog) {
                    String day = sdf.format(entry.timestamp);
                    if (dailyActivity.containsKey(day)) {
                        dailyActivity.put(day, dailyActivity.get(day) + 1);
                    }
                }

                // Draw line chart
                List<String> days = new ArrayList<>(dailyActivity.keySet());
                Collections.sort(days);

                int chartWidth = width - 2 * padding;
                int chartHeight = height - 2 * padding - 40;
                int maxActivity = dailyActivity.values().stream().max(Integer::compareTo).orElse(1);

                // Axes
                g2.setColor(Color.BLACK);
                g2.drawLine(padding, height - padding, width - padding, height - padding); // X-axis
                g2.drawLine(padding, padding + 40, padding, height - padding); // Y-axis

                // Plot line
                int prevX = -1, prevY = -1;
                g2.setColor(new Color(52, 152, 219));
                g2.setStroke(new BasicStroke(3));

                for (int i = 0; i < days.size(); i++) {
                    String day = days.get(i);
                    int count = dailyActivity.get(day);
                    
                    int x = padding + (i * chartWidth) / (days.size() - 1);
                    int y = height - padding - (count * chartHeight) / maxActivity;

                    // Draw point
                    g2.fillOval(x - 5, y - 5, 10, 10);

                    // Draw line
                    if (prevX != -1) {
                        g2.drawLine(prevX, prevY, x, y);
                    }

                    // Label
                    g2.setColor(Color.BLACK);
                    g2.setFont(new Font("Arial", Font.PLAIN, 9));
                    String label = day.substring(5); // MM-DD
                    g2.drawString(label, x - 15, height - padding + 15);
                    
                    // Count
                    g2.setFont(new Font("Arial", Font.BOLD, 10));
                    g2.drawString(String.valueOf(count), x - 5, y - 10);

                    g2.setColor(new Color(52, 152, 219));
                    prevX = x;
                    prevY = y;
                }
            }
        };
        chartPanel.setBorder(BorderFactory.createTitledBorder("Activity Trend"));
        chartPanel.setPreferredSize(new Dimension(400, 300));
        return chartPanel;
    }

    private JPanel createHourlyActivityChart() {
        JPanel chartPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int width = getWidth();
                int height = getHeight();
                int padding = 40;

                // Title
                g2.setFont(new Font("Arial", Font.BOLD, 16));
                g2.setColor(Color.BLACK);
                g2.drawString("Peak Usage Hours", padding, 30);

                if (auditLog.isEmpty()) {
                    g2.setFont(new Font("Arial", Font.PLAIN, 14));
                    g2.drawString("No activity data available", padding, height / 2);
                    return;
                }

                // Group by hour
                Map<Integer, Integer> hourlyActivity = new HashMap<>();
                for (int i = 0; i < 24; i++) {
                    hourlyActivity.put(i, 0);
                }

                for (AuditEntry entry : auditLog) {
                    Calendar cal = Calendar.getInstance();
                    cal.setTime(entry.timestamp);
                    int hour = cal.get(Calendar.HOUR_OF_DAY);
                    hourlyActivity.put(hour, hourlyActivity.get(hour) + 1);
                }

                int maxActivity = hourlyActivity.values().stream().max(Integer::compareTo).orElse(1);
                int chartWidth = width - 2 * padding;
                int chartHeight = height - 2 * padding - 40;
                int barWidth = chartWidth / 24;

                // Color gradient
                Color lowColor = new Color(46, 204, 113, 100);
                Color highColor = new Color(231, 76, 60);

                for (int hour = 0; hour < 24; hour++) {
                    int count = hourlyActivity.get(hour);
                    int barHeight = maxActivity > 0 ? (count * chartHeight) / maxActivity : 0;
                    int x = padding + hour * barWidth;
                    int y = height - padding - barHeight;

                    // Color based on activity
                    float ratio = maxActivity > 0 ? (float) count / maxActivity : 0;
                    Color barColor = blendColors(lowColor, highColor, ratio);
                    g2.setColor(barColor);
                    g2.fillRect(x, y, barWidth - 2, barHeight);
                    g2.setColor(Color.BLACK);
                    g2.drawRect(x, y, barWidth - 2, barHeight);

                    // Hour label
                    if (hour % 2 == 0) {
                        g2.setFont(new Font("Arial", Font.PLAIN, 9));
                        g2.drawString(String.format("%02d", hour), x, height - padding + 15);
                    }

                    // Count
                    if (count > 0 && barHeight > 15) {
                        g2.setColor(Color.WHITE);
                        g2.setFont(new Font("Arial", Font.BOLD, 9));
                        g2.drawString(String.valueOf(count), x + 2, y + 12);
                    }
                }

                // Legend
                g2.setFont(new Font("Arial", Font.PLAIN, 10));
                g2.setColor(Color.BLACK);
                g2.drawString("Hour of Day (24h format)", padding, height - 5);
            }

            private Color blendColors(Color c1, Color c2, float ratio) {
                int r = (int) (c1.getRed() * (1 - ratio) + c2.getRed() * ratio);
                int g = (int) (c1.getGreen() * (1 - ratio) + c2.getGreen() * ratio);
                int b = (int) (c1.getBlue() * (1 - ratio) + c2.getBlue() * ratio);
                return new Color(r, g, b);
            }
        };
        chartPanel.setBorder(BorderFactory.createTitledBorder("Hourly Heatmap"));
        chartPanel.setPreferredSize(new Dimension(400, 300));
        return chartPanel;
    }

    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Top metrics panel
        JPanel metricsPanel = new JPanel(new GridLayout(2, 3, 15, 15));
        metricsPanel.setBorder(BorderFactory.createTitledBorder("Key Metrics"));

        totalFilesLabel = createMetricCard("Total Files", "0", new Color(52, 152, 219));
        totalUsersLabel = createMetricCard("Total Users", "0", new Color(46, 204, 113));
        totalStorageLabel = createMetricCard("Total Storage", "0 KB", new Color(155, 89, 182));
        todayUploadsLabel = createMetricCard("Today's Uploads", "0", new Color(230, 126, 34));
        todayDownloadsLabel = createMetricCard("Today's Downloads", "0", new Color(231, 76, 60));
        activeUsersLabel = createMetricCard("Active Users", "0", new Color(52, 73, 94));

        metricsPanel.add(totalFilesLabel);
        metricsPanel.add(totalUsersLabel);
        metricsPanel.add(totalStorageLabel);
        metricsPanel.add(todayUploadsLabel);
        metricsPanel.add(todayDownloadsLabel);
        metricsPanel.add(activeUsersLabel);

        panel.add(metricsPanel, BorderLayout.NORTH);

        // Center - Popular files
        JPanel popularPanel = new JPanel(new BorderLayout(5, 5));
        popularPanel.setBorder(BorderFactory.createTitledBorder("Most Popular Files"));

        String[] cols = {"Rank", "File Name", "Downloads", "Uploads", "Total Activity"};
        popularFilesModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        popularFilesTable = new JTable(popularFilesModel);
        popularFilesTable.setRowHeight(25);
        
        JScrollPane scroll = new JScrollPane(popularFilesTable);
        popularPanel.add(scroll, BorderLayout.CENTER);

        panel.add(popularPanel, BorderLayout.CENTER);

        return panel;
    }

    private JLabel createMetricCard(String title, String value, Color color) {
        JPanel card = new JPanel(new BorderLayout(5, 5));
        card.setBackground(color);
        card.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setForeground(Color.WHITE);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 24));
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);

        JLabel wrapper = new JLabel();
        wrapper.setLayout(new BorderLayout());
        wrapper.add(card);
        return wrapper;
    }

    private JPanel createStatisticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Storage usage per user
        JPanel storagePanel = new JPanel(new BorderLayout(5, 5));
        storagePanel.setBorder(BorderFactory.createTitledBorder("Storage Usage by User"));

        statsArea = new JTextArea(15, 50);
        statsArea.setEditable(false);
        statsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(statsArea);
        storagePanel.add(scroll, BorderLayout.CENTER);

        panel.add(storagePanel, BorderLayout.CENTER);

        // Peak usage times
        JPanel peakPanel = new JPanel(new BorderLayout(5, 5));
        peakPanel.setBorder(BorderFactory.createTitledBorder("Peak Usage Analysis"));
        
        JTextArea peakArea = new JTextArea(8, 50);
        peakArea.setEditable(false);
        peakArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        peakArea.setText(generatePeakUsageReport());
        JScrollPane peakScroll = new JScrollPane(peakArea);
        peakPanel.add(peakScroll, BorderLayout.CENTER);

        panel.add(peakPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createAuditLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Filter panel
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Filters"));

        filterPanel.add(new JLabel("User:"));
        JTextField userFilter = new JTextField(10);
        filterPanel.add(userFilter);

        filterPanel.add(new JLabel("Action:"));
        String[] actions = {"All", "LOGIN", "UPLOAD", "DOWNLOAD", "DELETE", "RENAME"};
        JComboBox<String> actionFilter = new JComboBox<>(actions);
        filterPanel.add(actionFilter);

        filterPanel.add(new JLabel("Date:"));
        JTextField dateFilter = new JTextField(10);
        dateFilter.setToolTipText("Format: yyyy-MM-dd");
        filterPanel.add(dateFilter);

        JButton applyFilterBtn = new JButton("Apply Filter");
        applyFilterBtn.addActionListener(e -> {
            String user = userFilter.getText().trim();
            String action = (String) actionFilter.getSelectedItem();
            String date = dateFilter.getText().trim();
            filterAuditLog(user, action, date);
        });
        filterPanel.add(applyFilterBtn);

        JButton clearFilterBtn = new JButton("Clear");
        clearFilterBtn.addActionListener(e -> {
            userFilter.setText("");
            actionFilter.setSelectedIndex(0);
            dateFilter.setText("");
            loadAuditLogTable();
        });
        filterPanel.add(clearFilterBtn);

        panel.add(filterPanel, BorderLayout.NORTH);

        // Audit log table
        String[] cols = {"Timestamp", "User", "Action", "Target", "IP Address", "Status"};
        auditLogModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        auditLogTable = new JTable(auditLogModel);
        auditLogTable.setRowHeight(22);
        
        JScrollPane scroll = new JScrollPane(auditLogTable);
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createUserActivityPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        String[] cols = {"User", "Total Uploads", "Total Downloads", "Storage Used (KB)", "Last Activity"};
        userActivityModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        userActivityTable = new JTable(userActivityModel);
        userActivityTable.setRowHeight(25);
        
        JScrollPane scroll = new JScrollPane(userActivityTable);
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private void refreshData() {
        loadAnalytics();
        updateDashboard();
        updateStatistics();
        loadAuditLogTable();
        updateUserActivity();
    }

    private void updateDashboard() {
        // Calculate metrics
        int totalFiles = uploadCounts.values().stream().mapToInt(Integer::intValue).sum();
        int totalUsers = userStorage.size();
        long totalStorage = userStorage.values().stream().mapToLong(Long::longValue).sum();
        
        int todayUploads = getTodayCount(true);
        int todayDownloads = getTodayCount(false);
        int activeUsers = getActiveUsersToday();

        // Show message if no data
        if (totalFiles == 0 && auditLog.isEmpty()) {
            int result = JOptionPane.showConfirmDialog(this,
                "No analytics data found!\n\n" +
                "Would you like to:\n" +
                "1. Generate sample data for testing, OR\n" +
                "2. Use the system and data will collect automatically\n\n" +
                "Generate sample data now?",
                "No Data Available",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE);
            
            if (result == JOptionPane.YES_OPTION) {
                generateSampleData();
                return;
            }
        }

        // Update labels
        updateMetricCard(totalFilesLabel, String.valueOf(totalFiles));
        updateMetricCard(totalUsersLabel, String.valueOf(totalUsers));
        updateMetricCard(totalStorageLabel, String.format("%.2f KB", totalStorage / 1024.0));
        updateMetricCard(todayUploadsLabel, String.valueOf(todayUploads));
        updateMetricCard(todayDownloadsLabel, String.valueOf(todayDownloads));
        updateMetricCard(activeUsersLabel, String.valueOf(activeUsers));

        // Update popular files
        popularFilesModel.setRowCount(0);
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(downloadCounts.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        int rank = 1;
        for (Map.Entry<String, Integer> entry : sorted) {
            if (rank > 10) break;
            String fileName = entry.getKey();
            int downloads = entry.getValue();
            int uploads = uploadCounts.getOrDefault(fileName, 0);
            int total = downloads + uploads;
            
            popularFilesModel.addRow(new Object[]{rank++, fileName, downloads, uploads, total});
        }
        
        if (sorted.isEmpty()) {
            popularFilesModel.addRow(new Object[]{"", "No data yet - upload/download files to see statistics", "", "", ""});
        }
    }

    private void updateMetricCard(JLabel card, String value) {
        JPanel panel = (JPanel) card.getComponent(0);
        JLabel valueLabel = (JLabel) panel.getComponent(1);
        valueLabel.setText(value);
    }

    private void updateStatistics() {
        StringBuilder sb = new StringBuilder();
        sb.append("STORAGE USAGE BY USER\n");
        sb.append("=".repeat(60)).append("\n\n");

        List<Map.Entry<String, Long>> sortedStorage = new ArrayList<>(userStorage.entrySet());
        sortedStorage.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        for (Map.Entry<String, Long> entry : sortedStorage) {
            String user = entry.getKey();
            long storage = entry.getValue();
            double kb = storage / 1024.0;
            double mb = kb / 1024.0;
            
            String bar = createProgressBar(storage, getTotalStorage());
            
            sb.append(String.format("%-15s: %6.2f KB (%6.2f MB) %s\n", 
                user, kb, mb, bar));
        }

        sb.append("\n").append("=".repeat(60)).append("\n");
        sb.append(String.format("TOTAL STORAGE: %.2f MB\n", getTotalStorage() / 1024.0 / 1024.0));

        statsArea.setText(sb.toString());
    }

    private String createProgressBar(long value, long max) {
        int barLength = 20;
        int filled = max > 0 ? (int) ((value * barLength) / max) : 0;
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < barLength; i++) {
            bar.append(i < filled ? "=" : " ");
        }
        bar.append("]");
        return bar.toString();
    }

    private long getTotalStorage() {
        return userStorage.values().stream().mapToLong(Long::longValue).sum();
    }

    private String generatePeakUsageReport() {
        Map<Integer, Integer> hourlyActivity = new HashMap<>();
        
        for (AuditEntry entry : auditLog) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(entry.timestamp);
            int hour = cal.get(Calendar.HOUR_OF_DAY);
            hourlyActivity.put(hour, hourlyActivity.getOrDefault(hour, 0) + 1);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("PEAK USAGE TIMES (by hour)\n");
        sb.append("=".repeat(50)).append("\n\n");

        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(hourlyActivity.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        for (int i = 0; i < Math.min(5, sorted.size()); i++) {
            Map.Entry<Integer, Integer> entry = sorted.get(i);
            sb.append(String.format("%02d:00 - %02d:59 : %d activities\n", 
                entry.getKey(), entry.getKey(), entry.getValue()));
        }

        return sb.toString();
    }

    private void loadAuditLogTable() {
        auditLogModel.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        
        for (AuditEntry entry : auditLog) {
            auditLogModel.addRow(new Object[]{
                sdf.format(entry.timestamp),
                entry.user,
                entry.action,
                entry.target,
                entry.ipAddress,
                entry.status
            });
        }
    }

    private void filterAuditLog(String userFilter, String actionFilter, String dateFilter) {
        auditLogModel.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        SimpleDateFormat dateOnly = new SimpleDateFormat("yyyy-MM-dd");
        
        for (AuditEntry entry : auditLog) {
            boolean matchUser = userFilter.isEmpty() || entry.user.contains(userFilter);
            boolean matchAction = actionFilter.equals("All") || entry.action.equals(actionFilter);
            boolean matchDate = dateFilter.isEmpty() || dateOnly.format(entry.timestamp).equals(dateFilter);
            
            if (matchUser && matchAction && matchDate) {
                auditLogModel.addRow(new Object[]{
                    sdf.format(entry.timestamp),
                    entry.user,
                    entry.action,
                    entry.target,
                    entry.ipAddress,
                    entry.status
                });
            }
        }
    }

    private void updateUserActivity() {
        userActivityModel.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        
        Map<String, Date> lastActivity = new HashMap<>();
        
        for (AuditEntry entry : auditLog) {
            if (!lastActivity.containsKey(entry.user) || 
                entry.timestamp.after(lastActivity.get(entry.user))) {
                lastActivity.put(entry.user, entry.timestamp);
            }
        }

        for (String user : userStorage.keySet()) {
            int uploads = uploadCounts.getOrDefault(user, 0);
            int downloads = downloadCounts.getOrDefault(user, 0);
            long storage = userStorage.getOrDefault(user, 0L);
            Date lastAct = lastActivity.get(user);
            String lastActStr = lastAct != null ? sdf.format(lastAct) : "Never";
            
            userActivityModel.addRow(new Object[]{
                user,
                uploads,
                downloads,
                String.format("%.2f", storage / 1024.0),
                lastActStr
            });
        }
    }

    private int getTodayCount(boolean isUpload) {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        
        int count = 0;
        for (AuditEntry entry : auditLog) {
            if (entry.timestamp.after(today.getTime())) {
                if ((isUpload && entry.action.equals("UPLOAD")) || 
                    (!isUpload && entry.action.equals("DOWNLOAD"))) {
                    count++;
                }
            }
        }
        return count;
    }

    private int getActiveUsersToday() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        
        Set<String> activeUsers = new HashSet<>();
        for (AuditEntry entry : auditLog) {
            if (entry.timestamp.after(today.getTime())) {
                activeUsers.add(entry.user);
            }
        }
        return activeUsers.size();
    }

    private void exportToCSV() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save Audit Log as CSV");
        chooser.setSelectedFile(new File("audit_log_" + System.currentTimeMillis() + ".csv"));
        
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter writer = new PrintWriter(chooser.getSelectedFile())) {
                writer.println("Timestamp,User,Action,Target,IP Address,Status");
                
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                for (AuditEntry entry : auditLog) {
                    writer.printf("%s,%s,%s,%s,%s,%s\n",
                        sdf.format(entry.timestamp),
                        entry.user,
                        entry.action,
                        entry.target,
                        entry.ipAddress,
                        entry.status);
                }
                
                JOptionPane.showMessageDialog(this, 
                    "Audit log exported successfully!",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, 
                    "Export failed: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void clearAuditLog() {
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to clear the entire audit log?\nThis cannot be undone.",
            "Confirm Clear", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            auditLog.clear();
            saveAuditLog();
            loadAuditLogTable();
            JOptionPane.showMessageDialog(this, "Audit log cleared successfully!");
        }
    }

    private void generateSampleData() {
        int confirm = JOptionPane.showConfirmDialog(this,
            "Generate sample analytics data for testing?\nThis will add sample uploads, downloads, and audit entries.",
            "Generate Sample Data", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        // Sample files
        String[] files = {"project-report.pdf", "presentation.pptx", "image.jpg", 
                         "document.docx", "spreadsheet.xlsx", "video.mp4", 
                         "code.java", "database.sql", "design.png", "notes.txt"};
        
        String[] users = {"admin", "user1", "user2", "uwais", "john", "sarah"};
        String[] actions = {"LOGIN", "UPLOAD", "DOWNLOAD", "DELETE", "RENAME"};
        
        Random rand = new Random();
        Calendar cal = Calendar.getInstance();
        
        // Generate upload counts
        for (String file : files) {
            uploadCounts.put(file, rand.nextInt(10) + 1);
            downloadCounts.put(file, rand.nextInt(50) + 5);
        }
        
        // Generate user storage
        for (String user : users) {
            userStorage.put(user, (long)(rand.nextInt(5000) + 500) * 1024); // 500KB - 5MB
        }
        
        // Generate audit log entries (last 7 days)
        for (int day = 7; day >= 0; day--) {
            cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -day);
            
            int entriesPerDay = rand.nextInt(20) + 10;
            for (int i = 0; i < entriesPerDay; i++) {
                cal.set(Calendar.HOUR_OF_DAY, rand.nextInt(24));
                cal.set(Calendar.MINUTE, rand.nextInt(60));
                cal.set(Calendar.SECOND, rand.nextInt(60));
                
                String user = users[rand.nextInt(users.length)];
                String action = actions[rand.nextInt(actions.length)];
                String target = files[rand.nextInt(files.length)];
                String status = rand.nextInt(10) > 1 ? "SUCCESS" : "FAILED";
                
                AuditEntry entry = new AuditEntry(user, action, target, "127.0.0.1", status);
                entry.timestamp = cal.getTime();
                auditLog.add(entry);
            }
        }
        
        // Sort by timestamp
        auditLog.sort((a, b) -> b.timestamp.compareTo(a.timestamp));
        
        saveAnalytics();
        saveAuditLog();
        refreshData();
        
        JOptionPane.showMessageDialog(this, 
            "Sample data generated successfully!\n\n" +
            "- " + files.length + " files with upload/download counts\n" +
            "- " + users.length + " users with storage data\n" +
            "- " + auditLog.size() + " audit log entries\n" +
            "- Data spans last 7 days\n\n" +
            "Check the 'Charts' tab to see visualizations!",
            "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void exportChartsAsImages() {
        JOptionPane.showMessageDialog(this,
            "Chart export feature:\n\n" +
            "To save charts as images:\n" +
            "1. Go to 'Charts' tab\n" +
            "2. Take a screenshot (Windows: Win+Shift+S)\n" +
            "3. Or use 'Print Screen' button\n\n" +
            "Advanced export will be added in future updates!",
            "Export Charts", JOptionPane.INFORMATION_MESSAGE);
    }

    private void loadAnalytics() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(ANALYTICS_FILE))) {
            uploadCounts = (Map<String, Integer>) ois.readObject();
            downloadCounts = (Map<String, Integer>) ois.readObject();
            userStorage = (Map<String, Long>) ois.readObject();
        } catch (Exception e) {
            // Initialize with default data if file doesn't exist
            uploadCounts = new HashMap<>();
            downloadCounts = new HashMap<>();
            userStorage = new HashMap<>();
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(AUDIT_LOG_FILE))) {
            auditLog = (List<AuditEntry>) ois.readObject();
        } catch (Exception e) {
            auditLog = new ArrayList<>();
        }
    }

    private void saveAnalytics() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(ANALYTICS_FILE))) {
            oos.writeObject(uploadCounts);
            oos.writeObject(downloadCounts);
            oos.writeObject(userStorage);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveAuditLog() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(AUDIT_LOG_FILE))) {
            oos.writeObject(auditLog);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            AnalyticsDashboard dashboard = new AnalyticsDashboard();
            dashboard.setVisible(true);
        });
    }
}