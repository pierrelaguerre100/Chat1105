const {initializeApp} = require("firebase-admin/app");
const {getFirestore} = require("firebase-admin/firestore");
const {getMessaging} = require("firebase-admin/messaging");
const {onDocumentCreated} = require("firebase-functions/v2/firestore");

initializeApp();

exports.sendChatNotification = onDocumentCreated(
  "messages/{messageId}",
  async (event) => {
    const message = event.data?.data();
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
    const body = message.text || "Sent a message";

    return getMessaging().send({
      token,
      notification: {title, body},
      data: {
        title,
        body,
        chatId: message.chatId || "",
        senderId: message.senderId,
      },
      android: {priority: "high"},
    });
  }
);