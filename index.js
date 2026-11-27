const readline = require("readline");
const pino = require("pino");
const qrcode = require("qrcode-terminal");
const {
  default: makeWASocket,
  useMultiFileAuthState,
  DisconnectReason
} = require("@whiskeysockets/baileys");
const config = require("./config");

const rl = readline.createInterface({ input: process.stdin, output: process.stdout });
const ask = (question) => new Promise((resolve) => rl.question(question, resolve));

async function startBot() {
  console.log("\n=== " + config.botName + " ===");
  console.log("1. Pairing Code");
  console.log("2. QR Code");
  const mode = (await ask("Pilih metode (1/2): ")).trim();

  let phoneNumber = "";
  if (mode === "1") {
    phoneNumber = (await ask("Nomor WhatsApp (contoh 6281234567890): ")).replace(/\D/g, "");
    if (!/^\d{8,15}$/.test(phoneNumber)) {
      throw new Error("Nomor tidak valid. Gunakan kode negara, tanpa + atau spasi.");
    }
  } else if (mode !== "2") {
    throw new Error("Pilihan tidak valid.");
  }
  rl.close();

  const { state, saveCreds } = await useMultiFileAuthState(config.sessionDir);
  const sock = makeWASocket({
    auth: state,
    logger: pino({ level: "silent" }),
    printQRInTerminal: false,
    browser: ["KyassasinDev", "Chrome", "1.0.0"],
    markOnlineOnConnect: false,
    connectTimeoutMs: 60000,
    defaultQueryTimeoutMs: 60000
  });

  sock.ev.on("creds.update", saveCreds);
  let pairingRequested = false;
  sock.ev.on("connection.update", async ({ connection, lastDisconnect, qr }) => {
    if (qr && mode === "2") {
      console.log("\nScan QR ini melalui WhatsApp > Perangkat tertaut > Tautkan perangkat:");
      qrcode.generate(qr, { small: true });
    }

    if (connection === "connecting") console.log("Menghubungkan ke WhatsApp...");
    if (connection === "open") console.log(config.botName + " berhasil terhubung!");

    if (connection === "connecting" && mode === "1" && !pairingRequested && !state.creds.registered) {
      pairingRequested = true;
      try {
        await new Promise((resolve) => setTimeout(resolve, 2500));
        const code = await sock.requestPairingCode(phoneNumber);
        console.log("\nKODE PAIRING:", code);
        console.log("Masukkan di WhatsApp > Perangkat tertaut > Tautkan perangkat > Tautkan dengan nomor telepon.");
      } catch (error) {
        console.error("Gagal meminta pairing code:", error.message);
      }
    }

    if (connection === "close") {
      const status = lastDisconnect?.error?.output?.statusCode;
      console.error("Koneksi terputus. Status:", status || "tidak diketahui");
      if (status === DisconnectReason.loggedOut) {
        console.error("Sesi logout. Hapus folder session hanya jika memang ingin menautkan ulang.");
      } else {
        console.log("Jalankan npm start untuk mencoba menyambungkan kembali.");
      }
    }
  });

  sock.ev.on("messages.upsert", async ({ messages, type }) => {
    if (type !== "notify") return;
    for (const msg of messages) {
      if (!msg.message || msg.key.fromMe) continue;
      const jid = msg.key.remoteJid;
      if (!jid || jid === "status@broadcast" || jid.endsWith("@g.us")) continue;
      const body = msg.message.conversation ||
        msg.message.extendedTextMessage?.text ||
        msg.message.imageMessage?.caption ||
        msg.message.videoMessage?.caption || "";
      if (!body.startsWith(config.prefix)) continue;

      const [command] = body.slice(config.prefix.length).trim().split(/\s+/);
      const sender = (msg.key.participant || jid).split("@")[0].split(":")[0];
      const isOwner = sender === config.ownerNumber;

      if (command === "menu" || command === "help") {
        await sock.sendMessage(jid, { text:
          "*" + config.botName + "*\n\n" +
          config.prefix + "menu - Tampilkan menu\n" +
          config.prefix + "ping - Cek respons bot\n" +
          (isOwner ? config.prefix + "owner - Info owner\n" : "")
        }, { quoted: msg });
      } else if (command === "ping") {
        await sock.sendMessage(jid, { text: "Pong! " + config.botName + " aktif." }, { quoted: msg });
      } else if (command === "owner" && isOwner) {
        await sock.sendMessage(jid, { text: "Owner: wa.me/" + config.ownerNumber }, { quoted: msg });
      }
    }
  });
}

startBot().catch((error) => {
  console.error("Gagal menjalankan bot:", error.stack || error);
  process.exit(1);
});
