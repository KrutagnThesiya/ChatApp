import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RoomManager {
    // Maps RoomName -> Set of Usernames
    private Map<String, Set<String>> roomUsers;

    public RoomManager() {
        roomUsers = new ConcurrentHashMap<>();
        // Initialize default rooms
        roomUsers.put("General", Collections.synchronizedSet(new HashSet<>()));
        roomUsers.put("Study", Collections.synchronizedSet(new HashSet<>()));
        roomUsers.put("Gaming", Collections.synchronizedSet(new HashSet<>()));
    }

    public synchronized void joinRoom(String roomName, String username) {
        roomUsers.putIfAbsent(roomName, Collections.synchronizedSet(new HashSet<>()));
        roomUsers.get(roomName).add(username);
    }

    public synchronized void leaveRoom(String roomName, String username) {
        if (roomUsers.containsKey(roomName)) {
            roomUsers.get(roomName).remove(username);
        }
    }

    public synchronized void removeUserFromAllRooms(String username) {
        for (Set<String> users : roomUsers.values()) {
            users.remove(username);
        }
    }

    // Returns a copy to prevent ConcurrentModificationException
    public Set<String> getUsersInRoom(String roomName) {
        Set<String> users = roomUsers.getOrDefault(roomName, new HashSet<>());
        synchronized (users) {
            return new HashSet<>(users);
        }
    }
    
    public Set<String> getAllRooms() {
        return roomUsers.keySet();
    }
}
