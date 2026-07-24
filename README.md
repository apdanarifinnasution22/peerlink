# 🚀 PeerLink - Aplikasi Berbagi File Peer-to-Peer (P2P)

![Java](https://img.shields.io/badge/Java-17+-orange)
![Maven](https://img.shields.io/badge/Maven-Build-blue)
![Swing](https://img.shields.io/badge/GUI-Java%20Swing-green)
![Socket](https://img.shields.io/badge/Network-TCP%20Socket-red)

## 📖 Deskripsi

**PeerLink** adalah aplikasi desktop berbasis **Java Swing** yang menerapkan konsep **Peer-to-Peer (P2P) File Sharing** menggunakan **Java Socket Programming**. Aplikasi ini memungkinkan setiap peer untuk saling berbagi file, mencari file, dan mengunduh file secara langsung tanpa melalui server penyimpanan pusat.

Project ini dikembangkan sebagai **Tugas Akhir Mata Kuliah Sistem Terdistribusi**.

---

# 🎯 Tujuan Project

Tujuan dari pengembangan aplikasi ini adalah untuk mengimplementasikan konsep-konsep dasar Sistem Terdistribusi, seperti:

- Arsitektur Peer-to-Peer (P2P)
- Komunikasi menggunakan TCP Socket
- Broadcasting pencarian file
- Transfer file antar peer
- Manajemen file yang dibagikan
- Pemrograman Multithreading
- Pengembangan aplikasi desktop menggunakan Java Swing

---

# ✨ Fitur

## 📁 Berbagi File

- Membagikan file ke jaringan
- Menampilkan daftar file yang dibagikan
- Menghapus file yang dibagikan
- Melihat informasi file

## 🔍 Pencarian File

- Mencari file dari peer lain
- Menggunakan metode Broadcasting
- Menampilkan hasil pencarian

## 📥 Download File

- Download file langsung dari peer
- Progress download
- Menyimpan file hasil download

## 🌐 Manajemen Peer

- Connect ke jaringan
- Disconnect dari jaringan
- Menampilkan daftar peer yang sedang online

## 📄 Manajemen File

- Replace Shared File
- Keep Both (Rename Otomatis)
- Rename File Baru
- Delete Shared File
- File Information

## 📜 Log Aktivitas

- Log koneksi
- Log pencarian
- Log download
- Log proses berbagi file

---

# 🏗 Arsitektur Sistem

```
                  Bootstrap Server
             (Hanya Peer Discovery)

                     │
      ┌──────────────┼──────────────┐
      │              │              │
   Peer A         Peer B         Peer C
      │              │              │
      └────────── TCP Socket ───────┘

Pencarian  : Broadcasting
Transfer   : Peer ke Peer
```

**Catatan**

Bootstrap Server hanya digunakan untuk membantu peer saling mengenali ketika pertama kali terhubung.

Server **tidak menyimpan file** dan **tidak menangani proses transfer file**.

Seluruh proses download dilakukan langsung antar peer.

---

# 🛠 Teknologi yang Digunakan

- Java
- Java Swing
- Java Socket Programming
- TCP/IP
- Maven
- Multithreading
- Object-Oriented Programming (OOP)

---

# 📂 Struktur Project

```
PeerLink
│
├── src
│   ├── file
│   ├── model
│   ├── network
│   ├── service
│   ├── ui
│   └── util
│
├── downloads
├── pom.xml
└── README.md
```

---

# ⚙ Cara Menjalankan

## 1. Clone Repository

```bash
git clone https://github.com/apdanarifinnasution22/PeerLink.git
```

## 2. Masuk ke Folder Project

```bash
cd PeerLink
```

## 3. Build Project

```bash
mvn clean install
```

## 4. Jalankan Program

```bash
mvn exec:java
```

Atau jalankan file `Main.java` melalui IDE seperti:

- Visual Studio Code
- IntelliJ IDEA
- Apache NetBeans

---

# 🔄 Alur Penggunaan

1. Jalankan aplikasi.
2. Hubungkan peer ke Bootstrap Server.
3. Pilih file menggunakan tombol **Browse**.
4. Bagikan file menggunakan tombol **Share**.
5. Peer lain dapat mencari file.
6. Peer lain dapat mengunduh file secara langsung.
7. Kelola file yang dibagikan sesuai kebutuhan.

---

# 🔄 Alur Replace Shared File

```
Pilih File
     │
     ▼
Nama File Sudah Ada?
     │
 ┌───┴───────────────┐
 │                   │
Tidak               Ya
 │                   │
 ▼                   ▼
Share File      Tampilkan Dialog
                     │
      ┌──────────────┼──────────────┐
      │              │              │
 Replace        Keep Both      Rename
      │              │              │
      └──────────────┼──────────────┘
                     │
                  Cancel
```

---

# 📌 Penjelasan Fitur

### Replace Existing Shared File

Mengganti file lama dengan file baru yang memiliki nama sama.

---

### Keep Both

Menyimpan kedua file.

File baru akan otomatis diberi nama:

```
Laporan.pdf

↓

Laporan.pdf
Laporan (1).pdf
```

---

### Rename New File

Pengguna dapat menentukan sendiri nama file baru sebelum dibagikan.

---

### Delete Shared File

Menghapus file dari daftar Shared Files.

---

### File Information

Menampilkan informasi file seperti:

- Nama file
- Lokasi file
- Ukuran file
- Tanggal modifikasi

---

# 📷 Screenshot

Tambahkan screenshot aplikasi pada folder:

```
screenshots/
```

Contoh:

```
screenshots/
├── home.png
├── search.png
├── download.png
├── replace.png
├── info.png
└── peers.png
```

Kemudian tampilkan di README.

---

# 📚 Konsep Sistem Terdistribusi yang Diimplementasikan

Project ini mengimplementasikan beberapa konsep penting pada Sistem Terdistribusi, antara lain:

- Peer-to-Peer (P2P)
- Hybrid Peer Discovery
- TCP Socket Programming
- Broadcasting Search
- File Transfer
- Multithreading
- Object-Oriented Programming
- Desktop Application Development

---

# 👨‍💻 Pengembang

**Apdan Arifin Nasution**

Mahasiswa Teknik Informatika

GitHub:

https://github.com/apdanarifinnasution22

---

# 📄 Lisensi

Project ini dibuat untuk keperluan pembelajaran dan tugas akademik pada mata kuliah **Sistem Terdistribusi**.

Silakan gunakan sebagai referensi belajar dengan tetap menghargai karya dan tidak melakukan plagiarisme.

---

⭐ Jika repository ini bermanfaat, jangan lupa berikan **Star** pada repository GitHub ini.