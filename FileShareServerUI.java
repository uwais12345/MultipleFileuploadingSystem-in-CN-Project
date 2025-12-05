import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class FileShareServerUI extends JFrame {
    private static final int PORT = 5000;
    private static final String SHARED_FOLDER = "shared_files/";
    private static final String USERS_FILE = "users.dat";
    private static final String ANALYTICS_FILE = "analytics.dat";
    private static final String AUDIT_LOG_FILE = "audit_log.dat";

    private JTextArea logArea;
    private JTable fileTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private JLabel clientCountLabel;
    private JLabel storageLabel;
    private JLabel totalClientsLabel;
    private ServerSocket serverSocket;
    private int activeClients = 0;
    private int totalClientsServed = 0;
    private Map<String, String> users = new HashMap<>();
    private Map<String, Integer> uploadCounts = new HashMap<>();
    private Map<String, Integer> downloadCounts = new HashMap<>();
    private Map<String, Long> userStorage = new HashMap<>();
    private List<AuditEntry> auditLog = new ArrayList<>();

    public FileShareServerUI() {
        setTitle("Cloud File Share Server");
        setSize(900, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        new File(SHARED_FOLDER).mkdirs();
        loadUsers();

        // Top Panel - Status
        JPanel topPanel = new JPanel(new GridLayout(4, 1, 5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));

        statusLabel = new JLabel("Server Status: Running on Port " + PORT);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusLabel.setForeground(new Color(0, 150, 0));

        clientCountLabel = new JLabel("Active Connections: 0");
        clientCountLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        totalClientsLabel = new JLabel("Total Clients Served: 0");
        totalClientsLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        storageLabel = new JLabel("Storage Used: 0 KB");
        storageLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        topPanel.add(statusLabel);
        topPanel.add(clientCountLabel);
        topPanel.add(totalClientsLabel);
        topPanel.add(storageLabel);

        // Center Panel - Split View
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setResizeWeight(0.5);

        // File Table
        JPanel filePanel = new JPanel(new BorderLayout(5, 5));
        filePanel.setBorder(BorderFactory.createTitledBorder("Shared Files"));

        String[] columns = {"File Name", "Size (KB)", "Date Added", "Type", "Owner"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        fileTable = new JTable(tableModel);
        fileTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane tableScroll = new JScrollPane(fileTable);
        filePanel.add(tableScroll, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        JButton refreshBtn = new JButton("Refresh");
        JButton deleteBtn = new JButton("Delete Selected");
        JButton clearAllBtn = new JButton("Clear All Files");
        JButton manageUsersBtn = new JButton("Manage Users");
        JButton analyticsBtn = new JButton("Analytics Dashboard");
        
        refreshBtn.addActionListener(e -> refreshFileList());
        deleteBtn.addActionListener(e -> deleteSelectedFile());
        clearAllBtn.addActionListener(e -> clearAllFiles());
        manageUsersBtn.addActionListener(e -> manageUsers());
        analyticsBtn.addActionListener(e -> openAnalyticsDashboard());
        
        btnPanel.add(refreshBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(clearAllBtn);
        btnPanel.add(manageUsersBtn);
        btnPanel.add(analyticsBtn);
        filePanel.add(btnPanel, BorderLayout.SOUTH);

        // Log Area
        JPanel logPanel = new JPanel(new BorderLayout(5, 5));
        logPanel.setBorder(BorderFactory.createTitledBorder("Server Log"));

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane logScroll = new JScrollPane(logArea);
        logPanel.add(logScroll, BorderLayout.CENTER);

        splitPane.setTopComponent(filePanel);
        splitPane.setBottomComponent(logPanel);

        add(topPanel, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        refreshFileList();
        log("Server started successfully on port " + PORT);
        log("Registered users: " + users.size());
        loadAnalytics();
        analyzeExistingFiles(); // Analyze existing files on startup
        startServer();
    }

    private void analyzeExistingFiles() {
        // Scan existing files and populate analytics
        File folder = new File(SHARED_FOLDER);
        File[] files = folder.listFiles();
        
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    String fileName = file.getName();
                    String owner = extractOwnerFromFileName(fileName);
                    long fileSize = file.length();
                    
                    // Initialize analytics for existing files
                    if (!uploadCounts.containsKey(fileName)) {
                        uploadCounts.put(fileName, 1);
                    }
                    if (!downloadCounts.containsKey(fileName)) {
                        downloadCounts.put(fileName, 0);
                    }
                    
                    // Add to user storage
                    userStorage.put(owner, userStorage.getOrDefault(owner, 0L) + fileSize);
                }
            }
            saveAnalytics();
            log("Analyzed " + files.length + " existing files for analytics");
        }
    }

    private void loadAnalytics() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(ANALYTICS_FILE))) {
            uploadCounts = (Map<String, Integer>) ois.readObject();
            downloadCounts = (Map<String, Integer>) ois.readObject();
            userStorage = (Map<String, Long>) ois.readObject();
        } catch (Exception e) {
            // Initialize if file doesn't exist
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(AUDIT_LOG_FILE))) {
            auditLog = (List<AuditEntry>) ois.readObject();
        } catch (Exception e) {
            // Initialize if file doesn't exist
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

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(AUDIT_LOG_FILE))) {
            oos.writeObject(auditLog);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void addAuditEntry(String user, String action, String target, String ipAddress, String status) {
        AuditEntry entry = new AuditEntry(user, action, target, ipAddress, status);
        auditLog.add(entry);
        saveAnalytics();
    }

    private void openAnalyticsDashboard() {
        saveAnalytics(); // Ensure latest data is saved
        SwingUtilities.invokeLater(() -> {
            AnalyticsDashboard dashboard = new AnalyticsDashboard();
            dashboard.setVisible(true);
        });
    }

    private void loadUsers() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(USERS_FILE))) {
            users = (Map<String, String>) ois.readObject();
        } catch (Exception e) {
            // Create default users
            users.put("admin", "admin123");
            users.put("user1", "pass123");
            users.put("user2", "pass123");
            users.put("uwais", "uwais123");
            saveUsers();
        }
    }

    private void saveUsers() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(USERS_FILE))) {
            oos.writeObject(users);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void manageUsers() {
        JDialog dialog = new JDialog(this, "User Management", true);
        dialog.setSize(550, 450);
        dialog.setLayout(new BorderLayout(10, 10));

        // Header
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(new Color(52, 73, 94));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        JLabel headerLabel = new JLabel("Manage User Accounts");
        headerLabel.setFont(new Font("Arial", Font.BOLD, 16));
        headerLabel.setForeground(Color.WHITE);
        headerPanel.add(headerLabel);
        dialog.add(headerPanel, BorderLayout.NORTH);

        // Table Panel
        JPanel tablePanel = new JPanel(new BorderLayout(5, 5));
        tablePanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        String[] cols = {"Username", "Password", "Status"};
        DefaultTableModel userModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable userTable = new JTable(userModel);
        userTable.setRowHeight(25);
        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        for (Map.Entry<String, String> entry : users.entrySet()) {
            userModel.addRow(new Object[]{entry.getKey(), "******", "Active"});
        }

        JScrollPane scroll = new JScrollPane(userTable);
        tablePanel.add(scroll, BorderLayout.CENTER);

        JLabel infoLabel = new JLabel("Total Users: " + users.size());
        infoLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        infoLabel.setForeground(Color.GRAY);
        tablePanel.add(infoLabel, BorderLayout.SOUTH);

        dialog.add(tablePanel, BorderLayout.CENTER);

        // Button Panel
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        btnPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 15, 10));

        JButton addBtn = new JButton("Add User");
        JButton deleteBtn = new JButton("Delete Selected");
        JButton closeBtn = new JButton("Close");

        addBtn.setPreferredSize(new Dimension(130, 32));
        deleteBtn.setPreferredSize(new Dimension(150, 32));
        closeBtn.setPreferredSize(new Dimension(100, 32));

        addBtn.addActionListener(e -> {
            JTextField userField = new JTextField(15);
            JPasswordField passField = new JPasswordField(15);
            Object[] message = {
                "Username:", userField,
                "Password:", passField
            };
            int option = JOptionPane.showConfirmDialog(dialog, message, "Add New User", JOptionPane.OK_CANCEL_OPTION);
            if (option == JOptionPane.OK_OPTION) {
                String username = userField.getText().trim();
                String password = new String(passField.getPassword());
                if (!username.isEmpty() && !password.isEmpty()) {
                    if (users.containsKey(username)) {
                        JOptionPane.showMessageDialog(dialog, "Username already exists!", "Error", JOptionPane.ERROR_MESSAGE);
                    } else {
                        users.put(username, password);
                        saveUsers();
                        userModel.addRow(new Object[]{username, "******", "Active"});
                        infoLabel.setText("Total Users: " + users.size());
                        log("New user added: " + username);
                        JOptionPane.showMessageDialog(dialog, "User added successfully!");
                    }
                } else {
                    JOptionPane.showMessageDialog(dialog, "Username and password cannot be empty!", "Error", JOptionPane.WARNING_MESSAGE);
                }
            }
        });

        deleteBtn.addActionListener(e -> {
            int row = userTable.getSelectedRow();
            if (row != -1) {
                String username = (String) userModel.getValueAt(row, 0);
                int confirm = JOptionPane.showConfirmDialog(dialog, 
                    "Delete user: " + username + "?", 
                    "Confirm Delete", 
                    JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    users.remove(username);
                    saveUsers();
                    userModel.removeRow(row);
                    infoLabel.setText("Total Users: " + users.size());
                    log("User deleted: " + username);
                }
            } else {
                JOptionPane.showMessageDialog(dialog, "Please select a user to delete", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        closeBtn.addActionListener(e -> dialog.dispose());

        btnPanel.add(addBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(closeBtn);
        dialog.add(btnPanel, BorderLayout.SOUTH);

        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(PORT);
                while (true) {
                    Socket clientSocket = serverSocket.accept();
                    totalClientsServed++;
                    activeClients++;
                    updateClientCount();
                    log("Client #" + totalClientsServed + " connected: " + clientSocket.getInetAddress().getHostAddress());
                    new Thread(new ClientHandler(clientSocket)).start();
                }
            } catch (IOException e) {
                log("Server error: " + e.getMessage());
            }
        }).start();
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
            logArea.append("[" + timestamp + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void updateClientCount() {
        SwingUtilities.invokeLater(() -> {
            clientCountLabel.setText("Active Connections: " + activeClients);
            totalClientsLabel.setText("Total Clients Served: " + totalClientsServed);
        });
    }

    private void updateStorageInfo() {
        File folder = new File(SHARED_FOLDER);
        File[] files = folder.listFiles();
        long totalSize = 0;
        
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    totalSize += file.length();
                }
            }
        }
        
        final long size = totalSize;
        final int fileCount = (files != null) ? files.length : 0;
        SwingUtilities.invokeLater(() -> 
            storageLabel.setText(String.format("Storage Used: %.2f KB (%d files)", 
                size / 1024.0, fileCount))
        );
    }

    private void refreshFileList() {
        tableModel.setRowCount(0);
        File folder = new File(SHARED_FOLDER);
        File[] files = folder.listFiles();

        if (files != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            for (File file : files) {
                if (file.isFile()) {
                    String ext = getFileExtension(file.getName());
                    String owner = extractOwnerFromFileName(file.getName());
                    Object[] row = {
                            file.getName(),
                            String.format("%.2f", file.length() / 1024.0),
                            sdf.format(new Date(file.lastModified())),
                            ext.toUpperCase(),
                            owner
                    };
                    tableModel.addRow(row);
                }
            }
        }
        updateStorageInfo();
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex > 0) ? fileName.substring(dotIndex + 1) : "FILE";
    }

    private String extractOwnerFromFileName(String fileName) {
        if (fileName.contains("_")) {
            return fileName.substring(0, fileName.indexOf("_"));
        }
        return "unknown";
    }

    private String getFileOwner(String fileName) {
        // Extract owner from filename pattern: username_filename
        if (fileName.contains("_")) {
            return fileName.substring(0, fileName.indexOf("_"));
        }
        return "unknown";
    }

    private void deleteSelectedFile() {
        int selectedRow = fileTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a file to delete", 
                "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String fileName = (String) tableModel.getValueAt(selectedRow, 0);
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete: " + fileName + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            File file = new File(SHARED_FOLDER + fileName);
            if (file.delete()) {
                log("File deleted: " + fileName);
                refreshFileList();
                JOptionPane.showMessageDialog(this, "File deleted successfully!");
            } else {
                log("Failed to delete: " + fileName);
                JOptionPane.showMessageDialog(this, "Failed to delete file", 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void clearAllFiles() {
        File folder = new File(SHARED_FOLDER);
        File[] files = folder.listFiles();
        
        if (files == null || files.length == 0) {
            JOptionPane.showMessageDialog(this, "No files to delete", 
                "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, 
            "Delete all " + files.length + " files?",
            "Confirm Clear All", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            int deleted = 0;
            for (File file : files) {
                if (file.isFile() && file.delete()) {
                    deleted++;
                }
            }
            log("Cleared " + deleted + " files from server");
            refreshFileList();
            JOptionPane.showMessageDialog(this, deleted + " files deleted successfully!");
        }
    }

    class ClientHandler implements Runnable {
        private Socket socket;
        private String currentUser = null;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            String clientIP = socket.getInetAddress().getHostAddress();
            try (DataInputStream dis = new DataInputStream(socket.getInputStream());
                 DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {

                String command = dis.readUTF();

                // Handle LOGIN command
                if (command.equals("LOGIN")) {
                    handleLogin(dis, dos);
                    if (currentUser == null) return;
                    
                    // After successful login, wait for next command
                    command = dis.readUTF();
                }

                log("Client " + clientIP + " requested: " + command);

                switch (command) {
                    case "UPLOAD":
                        handleUpload(dis, dos);
                        break;
                    case "DOWNLOAD":
                        handleDownload(dis, dos);
                        break;
                    case "LIST":
                        handleList(dos);
                        break;
                    case "DELETE":
                        handleDelete(dis, dos);
                        break;
                    case "RENAME":
                        handleRename(dis, dos);
                        break;
                }

            } catch (IOException e) {
                log("Client handler error (" + clientIP + "): " + e.getMessage());
            } finally {
                try {
                    socket.close();
                    activeClients--;
                    updateClientCount();
                    log("Client disconnected: " + clientIP);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        private void handleLogin(DataInputStream dis, DataOutputStream dos) throws IOException {
            String username = dis.readUTF();
            String password = dis.readUTF();
            String clientIP = socket.getInetAddress().getHostAddress();

            if (users.containsKey(username) && users.get(username).equals(password)) {
                dos.writeUTF("SUCCESS");
                currentUser = username;
                log("+ User logged in: " + username);
                addAuditEntry(username, "LOGIN", "System", clientIP, "SUCCESS");
            } else {
                dos.writeUTF("FAILED");
                log("x Failed login attempt: " + username);
                addAuditEntry(username != null ? username : "unknown", "LOGIN", "System", clientIP, "FAILED");
            }
        }

        private void handleUpload(DataInputStream dis, DataOutputStream dos) throws IOException {
            String fileName = dis.readUTF();
            long fileSize = dis.readLong();
            String clientIP = socket.getInetAddress().getHostAddress();

            // Add username prefix to filename if user is logged in
            String serverFileName = (currentUser != null) ? currentUser + "_" + fileName : fileName;

            log("Receiving file: " + serverFileName + " (" + String.format("%.2f KB", fileSize / 1024.0) + ")");

            try (FileOutputStream fos = new FileOutputStream(SHARED_FOLDER + serverFileName)) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                long remaining = fileSize;

                while (remaining > 0 && (bytesRead = dis.read(buffer, 0,
                        (int) Math.min(buffer.length, remaining))) != -1) {
                    fos.write(buffer, 0, bytesRead);
                    remaining -= bytesRead;
                }

                dos.writeUTF("SUCCESS: File uploaded successfully");
                log("+ File uploaded: " + serverFileName);
                
                // Update analytics
                String user = currentUser != null ? currentUser : "anonymous";
                uploadCounts.put(fileName, uploadCounts.getOrDefault(fileName, 0) + 1);
                userStorage.put(user, userStorage.getOrDefault(user, 0L) + fileSize);
                addAuditEntry(user, "UPLOAD", fileName, clientIP, "SUCCESS");
                saveAnalytics();
                
                SwingUtilities.invokeLater(() -> refreshFileList());
            } catch (IOException e) {
                dos.writeUTF("ERROR: " + e.getMessage());
                log("x Upload failed: " + e.getMessage());
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "UPLOAD", fileName, clientIP, "FAILED");
            }
        }

        private void handleDownload(DataInputStream dis, DataOutputStream dos) throws IOException {
            String fileName = dis.readUTF();
            String clientIP = socket.getInetAddress().getHostAddress();
            File file = new File(SHARED_FOLDER + fileName);

            if (!file.exists()) {
                dos.writeUTF("ERROR");
                dos.writeUTF("File not found");
                log("x Download failed: File not found - " + fileName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "DOWNLOAD", fileName, clientIP, "FAILED");
                return;
            }

            dos.writeUTF("SUCCESS");
            dos.writeLong(file.length());

            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] buffer = new byte[4096];
                int bytesRead;

                while ((bytesRead = fis.read(buffer)) != -1) {
                    dos.write(buffer, 0, bytesRead);
                }

                log("+ File downloaded by " + (currentUser != null ? currentUser : "anonymous") + ": " + fileName);
                
                // Update analytics
                downloadCounts.put(fileName, downloadCounts.getOrDefault(fileName, 0) + 1);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "DOWNLOAD", fileName, clientIP, "SUCCESS");
                saveAnalytics();
            }
        }

        private void handleDelete(DataInputStream dis, DataOutputStream dos) throws IOException {
            String fileName = dis.readUTF();
            String clientIP = socket.getInetAddress().getHostAddress();
            File file = new File(SHARED_FOLDER + fileName);

            if (!file.exists()) {
                dos.writeUTF("ERROR: File not found");
                log("x Delete failed: File not found - " + fileName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "DELETE", fileName, clientIP, "FAILED");
                return;
            }

            if (file.delete()) {
                dos.writeUTF("SUCCESS: File deleted");
                log("+ File deleted by " + (currentUser != null ? currentUser : "anonymous") + ": " + fileName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "DELETE", fileName, clientIP, "SUCCESS");
                saveAnalytics();
                SwingUtilities.invokeLater(() -> refreshFileList());
            } else {
                dos.writeUTF("ERROR: Could not delete file");
                log("x Delete failed: " + fileName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "DELETE", fileName, clientIP, "FAILED");
            }
        }

        private void handleRename(DataInputStream dis, DataOutputStream dos) throws IOException {
            String oldName = dis.readUTF();
            String newName = dis.readUTF();
            String clientIP = socket.getInetAddress().getHostAddress();
            
            File oldFile = new File(SHARED_FOLDER + oldName);
            
            // Preserve username prefix if exists
            if (currentUser != null && oldName.startsWith(currentUser + "_")) {
                newName = currentUser + "_" + newName;
            }
            
            File newFile = new File(SHARED_FOLDER + newName);

            if (!oldFile.exists()) {
                dos.writeUTF("ERROR: File not found");
                log("x Rename failed: File not found - " + oldName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "RENAME", oldName, clientIP, "FAILED");
                return;
            }

            if (newFile.exists()) {
                dos.writeUTF("ERROR: File with new name already exists");
                log("x Rename failed: New name already exists - " + newName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "RENAME", oldName + " -> " + newName, clientIP, "FAILED");
                return;
            }

            if (oldFile.renameTo(newFile)) {
                dos.writeUTF("SUCCESS: File renamed");
                log("+ File renamed by " + (currentUser != null ? currentUser : "anonymous") + ": " + oldName + " -> " + newName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "RENAME", oldName + " -> " + newName, clientIP, "SUCCESS");
                saveAnalytics();
                SwingUtilities.invokeLater(() -> refreshFileList());
            } else {
                dos.writeUTF("ERROR: Could not rename file");
                log("x Rename failed: " + oldName);
                addAuditEntry(currentUser != null ? currentUser : "anonymous", "RENAME", oldName, clientIP, "FAILED");
            }
        }

        private void handleList(DataOutputStream dos) throws IOException {
            File folder = new File(SHARED_FOLDER);
            File[] files = folder.listFiles();

            if (files == null || files.length == 0) {
                dos.writeInt(0);
                return;
            }

            dos.writeInt(files.length);

            for (File file : files) {
                if (file.isFile()) {
                    dos.writeUTF(file.getName());
                    dos.writeLong(file.length());
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            FileShareServerUI server = new FileShareServerUI();
            server.setVisible(true);
        });
    }
}