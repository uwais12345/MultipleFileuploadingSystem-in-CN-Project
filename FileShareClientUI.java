import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;

public class FileShareClientUI extends JFrame {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 5000;
    private static final String DOWNLOAD_FOLDER = "downloads/";
    private static final int AUTO_REFRESH_MS = 30000; // 30 seconds

    private JTable fileTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextArea logArea;
    private JProgressBar progressBar;
    private JButton uploadBtn, multiUploadBtn, downloadBtn, deleteBtn, renameBtn, refreshBtn;
    private JTextField serverField, searchField;
    private JComboBox<String> categoryFilter;
    private JLabel statusLabel, userLabel;
    private Timer autoRefreshTimer;
    private String currentUser = null;

    public FileShareClientUI() {
        setTitle("Cloud File Share Client");
        setSize(1100, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        new File(DOWNLOAD_FOLDER).mkdirs();

        // Show login first
        if (!showLoginDialog()) {
            System.exit(0);
        }

        initializeUI();
        startAutoRefresh();
    }

    private boolean showLoginDialog() {
        JDialog loginDialog = new JDialog(this, "Cloud File Share - Login", true);
        loginDialog.setSize(450, 300);
        loginDialog.setLayout(new BorderLayout(15, 15));
        loginDialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        // Header Panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(41, 128, 185));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Login Required");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel subtitleLabel = new JLabel("Enter your credentials to access the file server");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        subtitleLabel.setForeground(new Color(236, 240, 241));
        subtitleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel titlePanel = new JPanel(new GridLayout(2, 1, 0, 5));
        titlePanel.setOpaque(false);
        titlePanel.add(titleLabel);
        titlePanel.add(subtitleLabel);

        headerPanel.add(titlePanel, BorderLayout.CENTER);

        // Form Panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 20, 40));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 5, 8, 5);

        JLabel userLabel = new JLabel("Username:");
        userLabel.setFont(new Font("Arial", Font.BOLD, 12));
        JTextField userField = new JTextField("admin");
        userField.setFont(new Font("Arial", Font.PLAIN, 13));
        userField.setPreferredSize(new Dimension(250, 30));

        JLabel passLabel = new JLabel("Password:");
        passLabel.setFont(new Font("Arial", Font.BOLD, 12));
        JPasswordField passField = new JPasswordField("admin123");
        passField.setFont(new Font("Arial", Font.PLAIN, 13));
        passField.setPreferredSize(new Dimension(250, 30));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(userLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(userField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        formPanel.add(passLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(passField, gbc);

        // Info Panel
        JPanel infoPanel = new JPanel();
        infoPanel.setBorder(BorderFactory.createEmptyBorder(5, 40, 10, 40));
        JLabel infoLabel = new JLabel("<html><center><i>Default accounts: admin/admin123, user1/pass123, uwais/uwais123</i></center></html>");
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        infoLabel.setForeground(new Color(127, 140, 141));
        infoPanel.add(infoLabel);

        // Button Panel
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        btnPanel.setBorder(BorderFactory.createEmptyBorder(0, 20, 20, 20));

        JButton loginBtn = new JButton("Login");
        loginBtn.setFont(new Font("Arial", Font.BOLD, 13));
        loginBtn.setPreferredSize(new Dimension(120, 35));
        loginBtn.setBackground(new Color(46, 204, 113));
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFocusPainted(false);
        loginBtn.setBorderPainted(false);

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.setFont(new Font("Arial", Font.PLAIN, 13));
        cancelBtn.setPreferredSize(new Dimension(120, 35));
        cancelBtn.setBackground(new Color(231, 76, 60));
        cancelBtn.setForeground(Color.WHITE);
        cancelBtn.setFocusPainted(false);
        cancelBtn.setBorderPainted(false);

        final boolean[] loginSuccess = {false};

        loginBtn.addActionListener(e -> {
            String username = userField.getText().trim();
            String password = new String(passField.getPassword());

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(loginDialog,
                    "Please enter both username and password",
                    "Missing Information",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            loginBtn.setEnabled(false);
            loginBtn.setText("Connecting...");

            new Thread(() -> {
                if (authenticate(username, password)) {
                    currentUser = username;
                    loginSuccess[0] = true;
                    SwingUtilities.invokeLater(() -> loginDialog.dispose());
                } else {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(loginDialog,
                            "<html><b>Invalid credentials!</b><br><br>" +
                            "Available accounts:<br>" +
                            "• admin / admin123<br>" +
                            "• user1 / pass123<br>" +
                            "• user2 / pass123<br>" +
                            "• uwais / uwais123</html>",
                            "Login Failed",
                            JOptionPane.ERROR_MESSAGE);
                        loginBtn.setEnabled(true);
                        loginBtn.setText("Login");
                    });
                }
            }).start();
        });

        cancelBtn.addActionListener(e -> loginDialog.dispose());

        // Enter key to login
        passField.addActionListener(e -> loginBtn.doClick());
        userField.addActionListener(e -> passField.requestFocus());

        btnPanel.add(loginBtn);
        btnPanel.add(cancelBtn);

        // Assemble dialog
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(formPanel, BorderLayout.CENTER);
        centerPanel.add(infoPanel, BorderLayout.SOUTH);

        loginDialog.add(headerPanel, BorderLayout.NORTH);
        loginDialog.add(centerPanel, BorderLayout.CENTER);
        loginDialog.add(btnPanel, BorderLayout.SOUTH);

        loginDialog.setLocationRelativeTo(null);
        loginDialog.setVisible(true);

        return loginSuccess[0];
    }

    private boolean authenticate(String username, String password) {
        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
             DataInputStream dis = new DataInputStream(socket.getInputStream());
             DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {

            dos.writeUTF("LOGIN");
            dos.writeUTF(username);
            dos.writeUTF(password);

            String response = dis.readUTF();
            return response.equals("SUCCESS");

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Cannot connect to server!",
                "Connection Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void initializeUI() {
        // Top Panel - User Info & Status
        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));

        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));

        serverField = new JTextField(SERVER_HOST + ":" + SERVER_PORT, 15);
        serverField.setEditable(false);
        serverField.setBorder(BorderFactory.createEmptyBorder());
        serverField.setBackground(topPanel.getBackground());
        serverField.setFont(new Font("Arial", Font.BOLD, 12));

        JLabel serverIcon = new JLabel("Server:");
        infoPanel.add(serverIcon);
        infoPanel.add(serverField);

        userLabel = new JLabel("User: " + currentUser);
        userLabel.setFont(new Font("Arial", Font.BOLD, 13));
        userLabel.setForeground(new Color(41, 128, 185));
        infoPanel.add(Box.createHorizontalStrut(20));
        infoPanel.add(userLabel);

        statusLabel = new JLabel("[Connected]");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 12));
        statusLabel.setForeground(new Color(46, 204, 113));
        infoPanel.add(Box.createHorizontalStrut(10));
        infoPanel.add(statusLabel);

        topPanel.add(infoPanel, BorderLayout.NORTH);

        // Search and Filter Panel
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.add(new JLabel("Search:"));
        searchField = new JTextField(20);
        searchField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                filterTable();
            }
        });
        searchPanel.add(searchField);

        searchPanel.add(new JLabel("Category:"));
        String[] categories = {"All Files", "Documents", "Images", "Videos", "Archives", "My Files", "Others"};
        categoryFilter = new JComboBox<>(categories);
        categoryFilter.addActionListener(e -> filterTable());
        searchPanel.add(categoryFilter);

        JButton clearFilterBtn = new JButton("Clear Filters");
        clearFilterBtn.addActionListener(e -> {
            searchField.setText("");
            categoryFilter.setSelectedIndex(0);
            filterTable();
        });
        searchPanel.add(clearFilterBtn);

        topPanel.add(searchPanel, BorderLayout.SOUTH);

        // Center Panel - File Table
        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

        String[] columns = {"File Name", "Size (KB)", "Type", "Owner"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        fileTable = new JTable(tableModel);
        fileTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        fileTable.getTableHeader().setReorderingAllowed(false);
        fileTable.setRowHeight(25);

        sorter = new TableRowSorter<>(tableModel);
        fileTable.setRowSorter(sorter);

        JScrollPane tableScroll = new JScrollPane(fileTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Available Files (Auto-refresh: 30s)"));
        tableScroll.setPreferredSize(new Dimension(1050, 350));
        centerPanel.add(tableScroll, BorderLayout.CENTER);

        // Button Panel
        JPanel buttonPanel = new JPanel(new GridLayout(2, 3, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        uploadBtn = new JButton("Upload File");
        uploadBtn.setPreferredSize(new Dimension(150, 40));
        uploadBtn.setFont(new Font("Arial", Font.BOLD, 12));
        uploadBtn.setToolTipText("Upload a single file");
        uploadBtn.addActionListener(e -> uploadFile());

        multiUploadBtn = new JButton("Multi Upload");
        multiUploadBtn.setPreferredSize(new Dimension(150, 40));
        multiUploadBtn.setFont(new Font("Arial", Font.BOLD, 12));
        multiUploadBtn.setToolTipText("Upload multiple files at once");
        multiUploadBtn.addActionListener(e -> multiUploadFiles());

        downloadBtn = new JButton("Download");
        downloadBtn.setPreferredSize(new Dimension(150, 40));
        downloadBtn.setFont(new Font("Arial", Font.BOLD, 12));
        downloadBtn.setToolTipText("Download selected file");
        downloadBtn.addActionListener(e -> downloadFile());
        downloadBtn.setEnabled(false);

        deleteBtn = new JButton("Delete");
        deleteBtn.setPreferredSize(new Dimension(150, 40));
        deleteBtn.setFont(new Font("Arial", Font.BOLD, 12));
        deleteBtn.setToolTipText("Delete selected file from server");
        deleteBtn.addActionListener(e -> deleteFile());
        deleteBtn.setEnabled(false);

        renameBtn = new JButton("Rename");
        renameBtn.setPreferredSize(new Dimension(150, 40));
        renameBtn.setFont(new Font("Arial", Font.BOLD, 12));
        renameBtn.setToolTipText("Rename selected file");
        renameBtn.addActionListener(e -> renameFile());
        renameBtn.setEnabled(false);

        refreshBtn = new JButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(150, 40));
        refreshBtn.setFont(new Font("Arial", Font.BOLD, 12));
        refreshBtn.setToolTipText("Refresh file list");
        refreshBtn.addActionListener(e -> refreshFileList());

        buttonPanel.add(uploadBtn);
        buttonPanel.add(multiUploadBtn);
        buttonPanel.add(downloadBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(renameBtn);
        buttonPanel.add(refreshBtn);

        centerPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Bottom Panel - Progress and Log
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        // Progress Bar
        JPanel progressPanel = new JPanel(new BorderLayout(5, 5));
        progressPanel.setBorder(BorderFactory.createTitledBorder("Transfer Progress"));
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("Ready");
        progressPanel.add(progressBar, BorderLayout.CENTER);

        // Log Area
        JPanel logPanel = new JPanel(new BorderLayout(5, 5));
        logPanel.setBorder(BorderFactory.createTitledBorder("Activity Log"));

        logArea = new JTextArea(6, 50);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane logScroll = new JScrollPane(logArea);
        logPanel.add(logScroll, BorderLayout.CENTER);

        JButton clearLogBtn = new JButton("Clear Log");
        clearLogBtn.addActionListener(e -> logArea.setText(""));
        logPanel.add(clearLogBtn, BorderLayout.SOUTH);

        bottomPanel.add(progressPanel, BorderLayout.NORTH);
        bottomPanel.add(logPanel, BorderLayout.CENTER);

        // Add panels to frame
        add(topPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // Enable buttons when row selected
        fileTable.getSelectionModel().addListSelectionListener(e -> {
            boolean hasSelection = fileTable.getSelectedRow() != -1;
            downloadBtn.setEnabled(hasSelection);
            deleteBtn.setEnabled(hasSelection);
            renameBtn.setEnabled(hasSelection);
        });

        log("+ Logged in as: " + currentUser);
        log("+ Auto-refresh enabled (every 30 seconds)");
        refreshFileList();
    }

    private void startAutoRefresh() {
        autoRefreshTimer = new Timer(AUTO_REFRESH_MS, e -> refreshFileList());
        autoRefreshTimer.start();
    }

    private void filterTable() {
        String searchText = searchField.getText().toLowerCase();
        String category = (String) categoryFilter.getSelectedItem();

        List<RowFilter<Object, Object>> filters = new ArrayList<>();

        if (!searchText.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + searchText));
        }

        if (!category.equals("All Files")) {
            RowFilter<Object, Object> categoryFilter = new RowFilter<Object, Object>() {
                public boolean include(Entry<? extends Object, ? extends Object> entry) {
                    String type = entry.getStringValue(2).toLowerCase();
                    String owner = entry.getStringValue(3);

                    switch (category) {
                        case "Documents":
                            return type.matches("doc|docx|pdf|txt|xls|xlsx|ppt|pptx");
                        case "Images":
                            return type.matches("jpg|jpeg|png|gif|bmp|svg");
                        case "Videos":
                            return type.matches("mp4|avi|mkv|mov|wmv");
                        case "Archives":
                            return type.matches("zip|rar|7z|tar|gz");
                        case "My Files":
                            return owner.equals(currentUser);
                        case "Others":
                            return !type.matches("doc|docx|pdf|txt|xls|xlsx|ppt|pptx|jpg|jpeg|png|gif|bmp|svg|mp4|avi|mkv|mov|wmv|zip|rar|7z|tar|gz");
                        default:
                            return true;
                    }
                }
            };
            filters.add(categoryFilter);
        }

        if (filters.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.andFilter(filters));
        }
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void setProgress(int value, String text) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setValue(value);
            progressBar.setString(text);
        });
    }

    private void updateConnectionStatus(boolean connected) {
        SwingUtilities.invokeLater(() -> {
            if (connected) {
                statusLabel.setText("[Connected]");
                statusLabel.setForeground(new Color(46, 204, 113));
            } else {
                statusLabel.setText("[Disconnected]");
                statusLabel.setForeground(new Color(231, 76, 60));
            }
        });
    }

    private void refreshFileList() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
                 DataInputStream dis = new DataInputStream(socket.getInputStream());
                 DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {

                dos.writeUTF("LIST");
                int fileCount = dis.readInt();

                SwingUtilities.invokeLater(() -> tableModel.setRowCount(0));

                if (fileCount == 0) {
                    updateConnectionStatus(true);
                    return;
                }

                for (int i = 0; i < fileCount; i++) {
                    String fileName = dis.readUTF();
                    long fileSize = dis.readLong();
                    String ext = getFileExtension(fileName);
                    String owner = getFileOwner(fileName);

                    Object[] row = {fileName, String.format("%.2f", fileSize / 1024.0), ext.toUpperCase(), owner};
                    SwingUtilities.invokeLater(() -> tableModel.addRow(row));
                }

                updateConnectionStatus(true);

            } catch (IOException e) {
                updateConnectionStatus(false);
            }
        }).start();
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex > 0) ? fileName.substring(dotIndex + 1) : "FILE";
    }

    private String getFileOwner(String fileName) {
        if (fileName.contains("_")) {
            return fileName.substring(0, fileName.indexOf("_"));
        }
        return "unknown";
    }

    private void uploadFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select File to Upload");

        int result = fileChooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = fileChooser.getSelectedFile();
        uploadSingleFile(file);
    }

    private void multiUploadFiles() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Multiple Files to Upload");
        fileChooser.setMultiSelectionEnabled(true);

        int result = fileChooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File[] files = fileChooser.getSelectedFiles();
        if (files.length == 0) {
            return;
        }

        log("Multi-file upload started: " + files.length + " files");

        new Thread(() -> {
            setButtonsEnabled(false);
            int success = 0;
            int failed = 0;

            for (int i = 0; i < files.length; i++) {
                File file = files[i];
                log("Uploading " + (i + 1) + "/" + files.length + ": " + file.getName());

                if (uploadSingleFileSync(file)) {
                    success++;
                } else {
                    failed++;
                }
            }

            setProgress(0, "Ready");
            refreshFileList();
            setButtonsEnabled(true);

            String message = String.format("Upload Complete!\n+ Success: %d\nx Failed: %d", success, failed);
            log(message);
            JOptionPane.showMessageDialog(this, message, "Multi-Upload Complete",
                JOptionPane.INFORMATION_MESSAGE);
        }).start();
    }

    private void uploadSingleFile(File file) {
        new Thread(() -> {
            setButtonsEnabled(false);
            if (uploadSingleFileSync(file)) {
                refreshFileList();
                JOptionPane.showMessageDialog(this,
                        "File uploaded successfully!",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
            }
            setButtonsEnabled(true);
        }).start();
    }

    private boolean uploadSingleFileSync(File file) {
        setProgress(0, "Uploading: " + file.getName());

        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
             DataInputStream dis = new DataInputStream(socket.getInputStream());
             DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
             FileInputStream fis = new FileInputStream(file)) {

            dos.writeUTF("UPLOAD");
            dos.writeUTF(file.getName());
            dos.writeLong(file.length());

            byte[] buffer = new byte[4096];
            int bytesRead;
            long totalSent = 0;

            while ((bytesRead = fis.read(buffer)) != -1) {
                dos.write(buffer, 0, bytesRead);
                totalSent += bytesRead;

                int progress = (int) ((totalSent * 100) / file.length());
                setProgress(progress, "Uploading: " + progress + "%");
            }

            String response = dis.readUTF();
            log("+ " + response);
            setProgress(0, "Ready");
            return true;

        } catch (IOException e) {
            log("x Upload error: " + e.getMessage());
            setProgress(0, "Ready");
            return false;
        }
    }

    private void downloadFile() {
        int selectedRow = fileTable.getSelectedRow();
        if (selectedRow == -1) {
            return;
        }

        int modelRow = fileTable.convertRowIndexToModel(selectedRow);
        String fileName = (String) tableModel.getValueAt(modelRow, 0);

        new Thread(() -> {
            setButtonsEnabled(false);
            setProgress(0, "Downloading...");

            try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
                 DataInputStream dis = new DataInputStream(socket.getInputStream());
                 DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {

                dos.writeUTF("DOWNLOAD");
                dos.writeUTF(fileName);

                String status = dis.readUTF();

                if (status.equals("ERROR")) {
                    String message = dis.readUTF();
                    log("x Error: " + message);
                    JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                long fileSize = dis.readLong();
                String displayName = fileName.contains("_") ? fileName.substring(fileName.indexOf("_") + 1) : fileName;

                try (FileOutputStream fos = new FileOutputStream(DOWNLOAD_FOLDER + displayName)) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    long remaining = fileSize;
                    long totalReceived = 0;

                    while (remaining > 0 && (bytesRead = dis.read(buffer, 0,
                            (int) Math.min(buffer.length, remaining))) != -1) {
                        fos.write(buffer, 0, bytesRead);
                        remaining -= bytesRead;
                        totalReceived += bytesRead;

                        int progress = (int) ((totalReceived * 100) / fileSize);
                        setProgress(progress, "Downloading: " + progress + "%");
                    }

                    log("+ Downloaded: " + displayName + " to " + DOWNLOAD_FOLDER);
                    setProgress(0, "Ready");

                    JOptionPane.showMessageDialog(this,
                            "File downloaded successfully to:\n" + DOWNLOAD_FOLDER,
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                }

            } catch (IOException e) {
                log("x Download error: " + e.getMessage());
                JOptionPane.showMessageDialog(this,
                        "Download failed: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            } finally {
                setProgress(0, "Ready");
                setButtonsEnabled(true);
            }
        }).start();
    }

    private void deleteFile() {
        int selectedRow = fileTable.getSelectedRow();
        if (selectedRow == -1) {
            return;
        }

        int modelRow = fileTable.convertRowIndexToModel(selectedRow);
        String fileName = (String) tableModel.getValueAt(modelRow, 0);
        String owner = (String) tableModel.getValueAt(modelRow, 3);

        if (!owner.equals(currentUser)) {
            JOptionPane.showMessageDialog(this,
                "You can only delete your own files!",
                "Permission Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete:\n" + fileName + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
                 DataInputStream dis = new DataInputStream(socket.getInputStream());
                 DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {

                dos.writeUTF("DELETE");
                dos.writeUTF(fileName);

                String response = dis.readUTF();

                if (response.startsWith("SUCCESS")) {
                    log("+ " + response);
                    refreshFileList();
                    JOptionPane.showMessageDialog(this, "File deleted successfully!");
                } else {
                    log("x " + response);
                    JOptionPane.showMessageDialog(this, response, "Error", JOptionPane.ERROR_MESSAGE);
                }

            } catch (IOException e) {
                log("x Delete error: " + e.getMessage());
                JOptionPane.showMessageDialog(this,
                        "Delete failed: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }).start();
    }

    private void renameFile() {
        int selectedRow = fileTable.getSelectedRow();
        if (selectedRow == -1) {
            return;
        }

        int modelRow = fileTable.convertRowIndexToModel(selectedRow);
        String oldName = (String) tableModel.getValueAt(modelRow, 0);
        String owner = (String) tableModel.getValueAt(modelRow, 3);

        if (!owner.equals(currentUser)) {
            JOptionPane.showMessageDialog(this,
                "You can only rename your own files!",
                "Permission Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String displayName = oldName.contains("_") ? oldName.substring(oldName.indexOf("_") + 1) : oldName;
        String newName = JOptionPane.showInputDialog(this,
                "Enter new name for file:",
                displayName);

        if (newName == null || newName.trim().isEmpty() || newName.equals(displayName)) {
            return;
        }

        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
                 DataInputStream dis = new DataInputStream(socket.getInputStream());
                 DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {

                dos.writeUTF("RENAME");
                dos.writeUTF(oldName);
                dos.writeUTF(newName.trim());

                String response = dis.readUTF();

                if (response.startsWith("SUCCESS")) {
                    log("+ File renamed: " + displayName + " -> " + newName);
                    refreshFileList();
                    JOptionPane.showMessageDialog(this, "File renamed successfully!");
                } else {
                    log("x " + response);
                    JOptionPane.showMessageDialog(this, response, "Error", JOptionPane.ERROR_MESSAGE);
                }

            } catch (IOException e) {
                log("x Rename error: " + e.getMessage());
                JOptionPane.showMessageDialog(this,
                        "Rename failed: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }).start();
    }

    private void setButtonsEnabled(boolean enabled) {
        SwingUtilities.invokeLater(() -> {
            uploadBtn.setEnabled(enabled);
            multiUploadBtn.setEnabled(enabled);
            int selectedRow = fileTable.getSelectedRow();
            downloadBtn.setEnabled(enabled && selectedRow != -1);
            deleteBtn.setEnabled(enabled && selectedRow != -1);
            renameBtn.setEnabled(enabled && selectedRow != -1);
            refreshBtn.setEnabled(enabled);
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            FileShareClientUI client = new FileShareClientUI();
            client.setVisible(true);
        });
    }
}
