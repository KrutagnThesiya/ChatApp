import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum MessageType {
        LOGIN, SIGNUP, DISCONNECT, BROADCAST, PRIVATE, SYSTEM, HISTORY, ROOM_JOIN, ROOM_LEAVE
    }

    private MessageType type;
    private String sender;
    private String recipient;
    private String content;
    private String room;
    private Date timestamp;

    public Message(MessageType type, String sender, String recipient, String content, String room) {
        this.type = type;
        this.sender = sender;
        this.recipient = recipient;
        this.content = content;
        this.room = room;
        this.timestamp = new Date();
    }

    public MessageType getType() { return type; }
    public String getSender() { return sender; }
    public String getRecipient() { return recipient; }
    public String getContent() { return content; }
    public String getRoom() { return room; }
    public Date getTimestamp() { return timestamp; }
    public String getFormattedTimestamp() {
        return new SimpleDateFormat("HH:mm:ss").format(timestamp);
    }

    @Override
    public String toString() {
        String info = "[" + getFormattedTimestamp() + "] " + sender;
        if (room != null && !room.isEmpty()) {
            info += " (" + room + ")";
        }
        return info + ": " + content;
    }
}
