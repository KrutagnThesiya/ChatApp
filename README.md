# 🌟 Real-Time Java Chat Application (Advanced Edition)

Welcome to the newly upgraded Java Chat Application! Have you ever wondered how modern platforms like Discord or Slack work behind the scenes? This project shows you exactly that. It's a real-time, multi-room chat system built entirely in Java, featuring secure logins, distinct spaces, and live status updates!

---

## 📖 What's New? (Project Overview)

Our basic chat app has graduated into a full-fledged communication hub. We've introduced several major upgrades:

- **Secure Authentication:** You must register an account and log in. No two people can use the same username at once, and passwords are saved securely!
- **Chat Rooms:** Just like Discord channels, you can swap between "General", "Study", or "Gaming". When you speak in Gaming, the people in Study won't hear you!
- **Online Indicators:** See exactly who is online and present in your current room with a helpful green dot (🟢) identifier. 
- **Modern UI:** The interface has been completely overhauled with a sleek login screen, neat room sidebars, and bold, readable text!

---

## ⚙️ How The New Features Work

### 1. The Bouncer (Authentication System)
When you first open the app, you arrive at the **Login Screen**. Think of this as the bouncer outside an exclusive club. The `AuthManager` checks your name and password against a guest list (stored in `data/users.txt`). If you aren't on the list, you can click "Sign Up" to get added. Once approved, the doors open, and the app visually slides you straight into the Main Chat Interface using Java's `CardLayout` architecture!

### 2. Segmented Calling (Chat Rooms)
Before, everyone shouted into one massive room. Now, the Server uses a `RoomManager`. When you click "Study" on the left sidebar:
1. You leave your current room.
2. The `RoomManager` removes you from the "General" list and adds you to the "Study" list.
3. The Server instantly updates the online users list for everyone else to show you've moved!
4. Any messages you send are now tagged with the label `room="Study"`, meaning the Server will uniquely broadcast them to others whose active room is also "Study".

---

## 📁 File Explanation 

Here are the puzzle pieces that make it all work:

### 1. `Server.java` (The Grand Central Station)
- **What it does:** It boots up the chat system, listens for connections, and routes messages. It now holds the `RoomManager` and `AuthManager` to delegate specific tasks.

### 2. `Client.java` (Your Modern Window)
- **What it does:** It uses a smart `CardLayout` structural design to flip seamlessly between the Login Panel and the Chat Panel. It features interactive sidebars to select rooms and view online users. 

### 3. `ClientHandler.java` (The Butler)
- **What it does:** Assigned to each user as soon as they connect. It now demands a successful login *first*. If you fail the password check, it refuses to let you into the actual message-sending loop!

### 4. `Message.java` (The Delivery Box)
- **What it does:** We added a `room` label on the outside of the data envelope so the Server knows exactly which room's members should receive the data package.

### 5. `AuthManager.java` & `RoomManager.java` (The Specialists)
- **What they do:** Independent, modular helper classes. `AuthManager` handles password hashing and saving data to text files. `RoomManager` focuses solely on tracking who is in what room, doing heavy lifting so the main `Server` file stays clean and organized.

---

## 🚀 How to Run the Application

**Step 1: Start the Server**
- Run `Server.java` in your IDE. This must happen first, or the clients will have nowhere to connect!

**Step 2: Sign Up Your First User**
- Run `Client.java`.
- You will be greeted by the new Login Screen.
- Enter a unique username and a password, then click **Sign Up**. (A popup will say "Registration Successful").
- Next, click **Login** to enter the chat!

**Step 3: Connect More Users & Explore Rooms**
- Don't close the first window! Run `Client.java` again to open a second screen.
- Sign up and log in as a completely different user.
- Try sending messages. Then, click the "Gaming" room on the left sidebar for one user, and watch as their messages are now perfectly isolated from the remaining "General" room!
