import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;

public class AuthManager {
    private final String CREDENTIALS_FILE = "../data/users.txt";
    private Map<String, String> userDatabase;

    public AuthManager() {
        userDatabase = new HashMap<>();
        loadUsers();
    }

    private synchronized void loadUsers() {
        File file = new File(CREDENTIALS_FILE);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                System.err.println("Failed to create users.txt: " + e.getMessage());
            }
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(":", 2);
                if (parts.length == 2) {
                    userDatabase.put(parts[0], parts[1]);
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading users: " + e.getMessage());
        }
    }

    private synchronized void saveUser(String username, String hashedPassword) {
        userDatabase.put(username, hashedPassword);
        try (PrintWriter writer = new PrintWriter(new FileWriter(CREDENTIALS_FILE, true))) {
            writer.println(username + ":" + hashedPassword);
        } catch (IOException e) {
            System.err.println("Error saving user: " + e.getMessage());
        }
    }

    public boolean register(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty() || username.equalsIgnoreCase("Server")) {
            return false;
        }
        username = username.trim();
        if (userDatabase.containsKey(username)) {
            return false; // User already exists
        }
        saveUser(username, hashPassword(password));
        return true;
    }

    public boolean authenticate(String username, String password) {
        if (username == null || password == null) return false;
        username = username.trim();
        String storedHash = userDatabase.get(username);
        if (storedHash != null) {
            return storedHash.equals(hashPassword(password));
        }
        return false;
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            // Fallback for simplicity if SHA-256 missing, though extremely rare
            return Integer.toString(password.hashCode());
        }
    }
}
