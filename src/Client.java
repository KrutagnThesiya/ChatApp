import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class Client {
    private String username;
    private String currentRoom = "General";
    private String serverAddress = "127.0.0.1";
    private int serverPort = 5000;

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    // GUI Components
    private JFrame frame;
    private JPanel cards;
    private CardLayout cardLayout;
    
    // Auth Panel Components
    private JTextField userField;
    private JPasswordField passField;
    private JButton loginBtn, signupBtn;
    
    // Chat Panel Components
    private JTextPane chatArea;
    private JTextField inputField;
    private JList<String> userList;
    private DefaultListModel<String> userModel;
    private JList<String> roomList;
    
    // State flag
    private boolean isConnected = false;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new Client().setupGUI();
        });
    }

    public void setupGUI() {
        frame = new JFrame("Java real-time Chat App");
        frame.setSize(800, 600);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                disconnect();
            }
        });

        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);

        cards.add(createLoginPanel(), "Login");
        cards.add(createChatPanel(), "Chat");

        frame.add(cards);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(245, 245, 250));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JLabel title = new JLabel("Welcome to ChatApp");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1; gbc.gridy = 1;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        userField = new JTextField(15);
        panel.add(userField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        passField = new JPasswordField(15);
        panel.add(passField, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout());
        btnPanel.setOpaque(false);
        loginBtn = new JButton("Login");
        signupBtn = new JButton("Sign Up");
        btnPanel.add(loginBtn);
        btnPanel.add(signupBtn);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        panel.add(btnPanel, gbc);

        ActionListener authListener = e -> {
            boolean isSignup = e.getSource() == signupBtn;
            attemptAuth(userField.getText(), new String(passField.getPassword()), isSignup);
        };
        loginBtn.addActionListener(authListener);
        signupBtn.addActionListener(authListener);
        passField.addActionListener(authListener);

        return panel;
    }

    private JPanel createChatPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        // Top bar
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topPanel.setBackground(new Color(230, 230, 240));
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> disconnect());
        topPanel.add(logoutBtn);
        panel.add(topPanel, BorderLayout.NORTH);

        // West side: Rooms
        String[] rooms = {"General", "Study", "Gaming"};
        roomList = new JList<>(rooms);
        roomList.setSelectedIndex(0);
        roomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String selected = roomList.getSelectedValue();
                if (selected != null && !selected.equals(currentRoom)) {
                    switchRoom(selected);
                }
            }
        });
        JScrollPane roomScroll = new JScrollPane(roomList);
        roomScroll.setPreferredSize(new Dimension(150, 0));
        roomScroll.setBorder(BorderFactory.createTitledBorder("Rooms"));
        panel.add(roomScroll, BorderLayout.WEST);

        // East side: Online Users
        userModel = new DefaultListModel<>();
        userList = new JList<>(userModel);
        userList.setCellRenderer(new OnlineUserRenderer());
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setPreferredSize(new Dimension(150, 0));
        userScroll.setBorder(BorderFactory.createTitledBorder("Online Here"));
        panel.add(userScroll, BorderLayout.EAST);

        // Center side: Chat area
        chatArea = new JTextPane();
        chatArea.setEditable(false);
        chatArea.setBackground(new Color(250, 250, 255));
        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Chat (" + currentRoom + ")"));
        panel.add(scrollPane, BorderLayout.CENTER);

        // Bottom side: Input
        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        inputField = new JTextField();
        inputField.addActionListener(e -> sendMessage());
        JButton sendBtn = new JButton("Send");
        sendBtn.addActionListener(e -> sendMessage());
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendBtn, BorderLayout.EAST);
        panel.add(inputPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void attemptAuth(String user, String pass, boolean isSignup) {
        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Please enter username and password.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!isConnected) {
            connectToServer();
        }

        try {
            Message.MessageType type = isSignup ? Message.MessageType.SIGNUP : Message.MessageType.LOGIN;
            out.writeObject(new Message(type, user, "Server", pass, ""));
            out.flush();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame, "Failed to communicate with server.", "Connection Error", JOptionPane.ERROR_MESSAGE);
            isConnected = false;
        }
    }

    private void connectToServer() {
        try {
            socket = new Socket(serverAddress, serverPort);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());
            isConnected = true;
            new Thread(new ServerListener()).start();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Unable to connect to server at " + serverAddress + ":" + serverPort, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void switchRoom(String newRoom) {
        try {
            chatArea.setText(""); // clear screen
            currentRoom = newRoom;
            ((javax.swing.border.TitledBorder)((JScrollPane)chatArea.getParent().getParent()).getBorder()).setTitle("Chat (" + currentRoom + ")");
            chatArea.repaint();
            
            out.writeObject(new Message(Message.MessageType.ROOM_JOIN, username, "Server", "", currentRoom));
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;

        try {
            if (text.startsWith("/msg ")) {
                String[] parts = text.split(" ", 3);
                if (parts.length == 3) {
                    out.writeObject(new Message(Message.MessageType.PRIVATE, username, parts[1], parts[2], currentRoom));
                    out.flush();
                } else {
                    appendMessage("Status", "Use format: /msg username text", Color.RED, false);
                }
            } else {
                out.writeObject(new Message(Message.MessageType.BROADCAST, username, "ALL", text, currentRoom));
                out.flush();
            }
            inputField.setText("");
        } catch (IOException e) {
            appendMessage("Error", "Failed to send: " + e.getMessage(), Color.RED, false);
        }
    }

    private void disconnect() {
        try {
            if (out != null && isConnected) {
                out.writeObject(new Message(Message.MessageType.DISCONNECT, username, "Server", "", currentRoom));
                out.flush();
            }
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            // ignore
        }
        System.exit(0);
    }

    private void appendMessage(String sender, String content, Color color, boolean isSelf) {
        SwingUtilities.invokeLater(() -> {
            try {
                Document doc = chatArea.getDocument();
                SimpleAttributeSet attributes = new SimpleAttributeSet();
                StyleConstants.setForeground(attributes, color);
                
                String time = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
                
                // Emulate bubble styling loosely
                if (isSelf) {
                    StyleConstants.setAlignment(attributes, StyleConstants.ALIGN_RIGHT);
                    StyleConstants.setBold(attributes, true);
                    doc.insertString(doc.getLength(), "You [" + time + "]: ", attributes);
                    
                    StyleConstants.setBold(attributes, false);
                    doc.insertString(doc.getLength(), content + "\n\n", attributes);
                } else {
                    StyleConstants.setAlignment(attributes, StyleConstants.ALIGN_LEFT);
                    StyleConstants.setBold(attributes, true);
                    doc.insertString(doc.getLength(), sender + " [" + time + "]: ", attributes);
                    
                    StyleConstants.setBold(attributes, false);
                    doc.insertString(doc.getLength(), content + "\n\n", attributes);
                }
                
                // Apply alignment to paragraph
                doc.putProperty(DefaultEditorKit.EndOfLineStringProperty, "\n");
                ((StyledDocument)doc).setParagraphAttributes(doc.getLength() - content.length() - 5, content.length(), attributes, false);
                
                chatArea.setCaretPosition(doc.getLength());
            } catch (BadLocationException e) {
                e.printStackTrace();
            }
        });
    }

    private class ServerListener implements Runnable {
        @Override
        public void run() {
            try {
                while (true) {
                    Message msg = (Message) in.readObject();
                    
                    switch (msg.getType()) {
                        case SYSTEM:
                            if (msg.getContent().startsWith("AUTH_SUCCESS:")) {
                                String details = msg.getContent().substring(13);
                                if (details.contains("Login")) {
                                    username = userField.getText();
                                    frame.setTitle("Chat App - " + username);
                                    cardLayout.show(cards, "Chat");
                                    switchRoom("General"); // Initial join
                                } else {
                                    JOptionPane.showMessageDialog(frame, details, "Success", JOptionPane.INFORMATION_MESSAGE);
                                }
                            } else if (msg.getContent().startsWith("AUTH_FAIL:")) {
                                JOptionPane.showMessageDialog(frame, msg.getContent().substring(10), "Auth Failed", JOptionPane.ERROR_MESSAGE);
                            } else if (msg.getContent().startsWith("ACTIVE_USERS:")) {
                                updateActiveUsers(msg.getContent().substring(13));
                            } else {
                                appendMessage("System", msg.getContent(), new Color(150, 150, 150), false);
                            }
                            break;
                        case BROADCAST:
                            appendMessage(msg.getSender(), msg.getContent(), Color.BLACK, msg.getSender().equals(username));
                            break;
                        case PRIVATE:
                            if (msg.getSender().equals(username)) {
                                appendMessage("To " + msg.getRecipient() + " (Private)", msg.getContent(), new Color(128, 0, 128), true);
                            } else {
                                appendMessage(msg.getSender() + " (Private)", msg.getContent(), new Color(128, 0, 128), false);
                            }
                            break;
                        case HISTORY:
                            appendMessage(msg.getSender() + " (History)", msg.getContent(), Color.DARK_GRAY, msg.getSender().equals(username));
                            break;
                        default:
                            break;
                    }
                }
            } catch (EOFException e) {
                appendMessage("System", "Disconnected from server.", Color.RED, false);
            } catch (IOException | ClassNotFoundException e) {
                // Ignore disconnect if app is closing
                if (isConnected) {
                    appendMessage("Error", "Connection lost: " + e.getMessage(), Color.RED, false);
                }
            }
        }
        
        private void updateActiveUsers(String usersString) {
            SwingUtilities.invokeLater(() -> {
                userModel.clear();
                if (usersString.isEmpty()) return;
                String[] users = usersString.split(",");
                for (String u : users) {
                    userModel.addElement(u + (u.equals(username) ? " (You)" : ""));
                }
            });
        }
    }

    // Custom ListCellRenderer for online users to show a green dot
    class OnlineUserRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            label.setText("🟢 " + value.toString());
            return label;
        }
    }
}
