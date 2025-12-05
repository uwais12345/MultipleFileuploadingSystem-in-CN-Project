import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;

public class AuditEntry implements Serializable {
    public String user;
    public String action;
    public String target;
    public String ipAddress;
    public String status;
    public Date timestamp;

    public AuditEntry(String user, String action, String target, String ipAddress, String status) {
        this.user = user;
        this.action = action;
        this.target = target;
        this.ipAddress = ipAddress;
        this.status = status;
        this.timestamp = new Date();
    }

    @Override
    public String toString() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return user + " - " + action + " " + target + " from " + ipAddress + " (" + status + ") at " + sdf.format(timestamp);
    }
}
