const {initializeApp} = require("firebase-admin/app");
const {getFirestore} = require("firebase-admin/firestore");
const {getMessaging} = require("firebase-admin/messaging");
const {onValueCreated} = require("firebase-functions/v2/database");

initializeApp();

exports.sendChatNotification = onValueCreated(
  "/chats/{chatId}/messages/{messageId}",
  async (event) => {
    const message = event.data.val();
    if (!message || !message.senderId || !message.receiverId) return null;

    const firestore = getFirestore();
    const [senderSnapshot, receiverSnapshot] = await Promise.all([
      firestore.collection("users").doc(message.senderId).get(),
      firestore.collection("users").doc(message.receiverId).get(),
    ]);

    const token = receiverSnapshot.data()?.fcmToken;
    if (!token) return null;

    const sender = senderSnapshot.data();
    const title = sender?.name || sender?.email || "New message";

    return getMessaging().send({
      token,
      notification: {title, body: message.text || "Sent a message"},
      data: {
        title,
        body: message.text || "Sent a message",
        chatId: event.params.chatId,
        senderId: message.senderId,
      },
      android: {priority: "high"},
    });
  }
);

