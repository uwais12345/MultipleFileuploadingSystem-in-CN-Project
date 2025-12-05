# 📂 File Sharing & Analytics System

A complete client-server application for secure file sharing with a powerful analytics dashboard.

## 🚀 Quick Start

### Option 1: Using the Script (Recommended)
If you have Git Bash or a compatible shell:
```bash
./run.sh
```
This will compile everything and start both the Server and Client automatically.

### Option 2: Manual Setup

**1. Compile the System**
```bash
javac FileShareServerUI.java FileShareClientUI.java AnalyticsDashboard.java
```

**2. Start the Server**
```bash
java FileShareServerUI
```
*The server must be running before clients can connect.*

**3. Start the Client**
```bash
java FileShareClientUI
```
*You can run multiple clients to simulate different users.*

---

## 🖥️ Application Overview

### 1. File Share Server (`FileShareServerUI`)
The central hub that manages files and users.
- **Log**: Displays real-time server events.
- **Users**: Manage registered users (Add/Delete).
- **Files**: View and manage hosted files.
- **Analytics**: Launch the dashboard.

### 2. File Share Client (`FileShareClientUI`)
The user interface for sharing files.
- **Login**: Connect with your username/password.
- **Upload**: Select and upload files to the server.
- **Download**: Download shared files to your local `downloads/` folder.
- **Delete/Rename**: Manage your own files.
- **Search**: Filter the file list by name or owner.

### 3. Analytics Dashboard (`AnalyticsDashboard`)
A visual tool to monitor system usage.
- **Metrics**: Real-time stats on files, users, and storage.
- **Charts**: Visual breakdown of uploads, downloads, and activity.
- **Audit Log**: Detailed history of all actions for security and tracking.

---

## 📊 Analytics Features

### **Dashboard & Statistics**
- ✅ **Real-time Metrics** - Total files, users, storage, uploads, downloads
- ✅ **Popular Files** - Top 10 most downloaded files
- ✅ **Storage Analysis** - Usage breakdown per user
- ✅ **Peak Usage Times** - Hourly activity analysis
- ✅ **User Activity** - Complete history per user

### **Audit Log**
- ✅ **Complete History** - Every action logged (LOGIN, UPLOAD, DOWNLOAD, etc.)
- ✅ **Advanced Filters** - Filter by user, action, or date
- ✅ **Export to CSV** - Download logs for external analysis
- ✅ **Security** - Track failed logins and suspicious activity

---

## 💡 How to Use

### **Client Actions**
1. **Login**: Default credentials are `admin` / `admin123`. New users can be added via the Server UI.
2. **Upload**: Click "Upload File" or "Multi-Upload" to share documents.
3. **Download**: Select a file and click "Download". Files are saved to the `downloads` folder.
4. **Manage**: You can only delete or rename files that **you** uploaded.

### **Server Management**
1. **User Management**: Go to the "Users" tab to add new users or reset passwords.
2. **File Management**: Admins can force-delete any file from the server list.
3. **Monitoring**: Keep the server window open to see the live event log.

### **Viewing Analytics**
1. Click **"Analytics Dashboard"** on the Server UI.
2. **First Time?** Click **"Generate Sample Data"** in the Settings tab to see a demo!
3. Explore the tabs: **Dashboard**, **Statistics**, **Audit Log**, and **User Activity**.

---

## 📁 Data Storage
- **Shared Files**: Stored in `shared_files/` directory.
- **Downloads**: Client downloads go to `downloads/` directory.
- **Data Files**:
    - `users.dat`: User credentials.
    - `analytics.dat`: Usage statistics.
    - `audit_log.dat`: Security logs.

---

## 🐛 Troubleshooting

**Client can't connect?**
- Ensure the Server is running first.
- Check if the port `5000` is free.

**Analytics not updating?**
- Click the "Refresh" button in the dashboard.
- Ensure `analytics.dat` is writable.

**Compilation Errors?**
- Make sure you have Java installed (JDK 8+).
- Run `javac *.java` to recompile all files.