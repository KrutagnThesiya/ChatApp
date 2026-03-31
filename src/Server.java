import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class Server {
    private static final int PORT = 5000;
    private ConcurrentHashMap<String, ClientHandler> activeClients = new ConcurrentHashMap<>();
    
    private AuthManager authManager;
    private RoomManager roomManager;
    
    // Store recent history in memory per room
    private Map<String, List<Message>> roomHistories = new ConcurrentHashMap<>();
    private final int MAX_HISTORY = 100;

    public static void main(String[] args) {
        Server server = new Server();
        server.startServer();
    }

    public void startServer() {
        authManager = new AuthManager();
        roomManager = new RoomManager();
        for(String room : roomManager.getAllRooms()) {
            roomHistories.put(room, Collections.synchronizedList(new ArrayList<>()));
        }

        System.out.println("Starting chat server on port " + PORT + "...");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server is running and listening for connections.");
            while (true) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(clientSocket, this);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    public AuthManager getAuthManager() { return authManager; }
    
    public synchronized boolean registerClientSession(String username, ClientHandler handler) {
        if (activeClients.containsKey(username) || username.equalsIgnoreCase("Server")) {
            return false; // Already logged in
        }
        activeClients.put(username, handler);
        System.out.println(username + " has logged in.");
        return true;
    }

    public synchronized void deregisterClientSession(String username) {
        if (username != null && activeClients.containsKey(username)) {
            activeClients.remove(username);
            roomManager.removeUserFromAllRooms(username);
            System.out.println(username + " has logged out.");
        }
    }

    public void joinRoom(String roomName, String username, ClientHandler handler) {
        roomManager.joinRoom(roomName, username);
        // Send history of that room
        sendRoomHistory(handler, roomName);
        // Broadcast user list of that room to everyone in that room
        broadcastActiveUsersInRoom(roomName);
        // Announce join
        Message joinMsg = new Message(Message.MessageType.SYSTEM, "Server", "ALL", username + " has joined the room.", roomName);
        broadcastMessage(joinMsg);
    }

    public void leaveRoom(String roomName, String username) {
        if (roomName == null || roomName.isEmpty()) return;
        roomManager.leaveRoom(roomName, username);
        Message leaveMsg = new Message(Message.MessageType.SYSTEM, "Server", "ALL", username + " has left the room.", roomName);
        broadcastMessage(leaveMsg);
        broadcastActiveUsersInRoom(roomName);
    }

    public void broadcastMessage(Message message) {
        String room = message.getRoom();
        if (room != null && !room.isEmpty()) {
            if (message.getType() == Message.MessageType.BROADCAST || message.getType() == Message.MessageType.SYSTEM) {
                saveToHistory(message);
            }
            Set<String> usersInRoom = roomManager.getUsersInRoom(room);
            for (String user : usersInRoom) {
                ClientHandler client = activeClients.get(user);
                if (client != null) {
                    client.sendMessage(message);
                }
            }
        }
    }

    public boolean sendPrivateMessage(Message message) {
        String recipient = message.getRecipient();
        ClientHandler handler = activeClients.get(recipient);
        if (handler != null) {
            handler.sendMessage(message);
            return true;
        }
        return false;
    }
    
    private void saveToHistory(Message message) {
        String room = message.getRoom();
        if (room == null || !roomHistories.containsKey(room)) return;
        List<Message> history = roomHistories.get(room);
        history.add(message);
        if (history.size() > MAX_HISTORY) {
            history.remove(0);
        }
    }

    public void sendRoomHistory(ClientHandler handler, String room) {
        if (!roomHistories.containsKey(room)) return;
        List<Message> history = roomHistories.get(room);
        synchronized (history) {
            for (Message msg : history) {
                Message historyMsg = new Message(Message.MessageType.HISTORY, msg.getSender(), handler.getUsername(), msg.getContent(), room);
                handler.sendMessage(historyMsg);
            }
        }
    }

    public void broadcastActiveUsersInRoom(String room) {
        Set<String> users = roomManager.getUsersInRoom(room);
        String usersList = String.join(",", users);
        Message msg = new Message(Message.MessageType.SYSTEM, "Server", "ALL", "ACTIVE_USERS:" + usersList, room);
        broadcastMessage(msg);
    }
}
