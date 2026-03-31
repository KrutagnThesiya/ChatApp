import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {
    private Socket socket;
    private Server server;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private String username;
    private String currentRoom = "";

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            boolean authenticated = false;
            while (!authenticated) {
                Message msg = (Message) in.readObject();
                String reqUsername = msg.getSender();
                String pwd = msg.getContent();

                if (msg.getType() == Message.MessageType.SIGNUP) {
                    if (server.getAuthManager().register(reqUsername, pwd)) {
                        sendMessage(new Message(Message.MessageType.SYSTEM, "Server", reqUsername, "AUTH_SUCCESS:Registration successful. Please login.", ""));
                    } else {
                        sendMessage(new Message(Message.MessageType.SYSTEM, "Server", reqUsername, "AUTH_FAIL:Username already taken or invalid.", ""));
                    }
                } else if (msg.getType() == Message.MessageType.LOGIN) {
                    if (server.getAuthManager().authenticate(reqUsername, pwd)) {
                        if (server.registerClientSession(reqUsername, this)) {
                            this.username = reqUsername;
                            authenticated = true;
                            sendMessage(new Message(Message.MessageType.SYSTEM, "Server", reqUsername, "AUTH_SUCCESS:Login successful.", ""));
                        } else {
                            sendMessage(new Message(Message.MessageType.SYSTEM, "Server", reqUsername, "AUTH_FAIL:User is already logged in.", ""));
                        }
                    } else {
                        sendMessage(new Message(Message.MessageType.SYSTEM, "Server", reqUsername, "AUTH_FAIL:Invalid username or password.", ""));
                    }
                }
            }

            // Main message handling loop
            while (true) {
                Message msg = (Message) in.readObject();
                if (msg.getType() == Message.MessageType.DISCONNECT) {
                    break;
                } else if (msg.getType() == Message.MessageType.ROOM_JOIN) {
                    String roomToJoin = msg.getRoom();
                    if (!currentRoom.isEmpty()) {
                        server.leaveRoom(currentRoom, username);
                    }
                    currentRoom = roomToJoin;
                    server.joinRoom(currentRoom, username, this);
                } else if (msg.getType() == Message.MessageType.BROADCAST) {
                    server.broadcastMessage(msg);
                } else if (msg.getType() == Message.MessageType.PRIVATE) {
                    boolean success = server.sendPrivateMessage(msg);
                    if (!success) {
                        sendMessage(new Message(Message.MessageType.SYSTEM, "Server", username, "User " + msg.getRecipient() + " not found.", msg.getRoom()));
                    } else {
                        // Echo private message back to sender
                        sendMessage(new Message(Message.MessageType.PRIVATE, username, msg.getRecipient(), msg.getContent(), msg.getRoom()));
                    }
                }
            }
        } catch (EOFException e) {
            // Normal client disconnect
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Connection error for " + (username != null ? username : "unknown client") + ": " + e.getMessage());
        } finally {
            closeEverything();
        }
    }

    public void sendMessage(Message message) {
        try {
            if (out != null) {
                out.writeObject(message);
                out.flush();
                out.reset();
            }
        } catch (IOException e) {
            System.err.println("Failed to send message to " + username + ": " + e.getMessage());
            closeEverything();
        }
    }

    public String getUsername() { return username; }

    private void closeEverything() {
        if (username != null) {
            if (!currentRoom.isEmpty()) {
                server.leaveRoom(currentRoom, username);
            }
            server.deregisterClientSession(username);
        }
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
