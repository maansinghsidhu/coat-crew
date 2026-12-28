# Kebijakan Privasi — CoatCrew

**Tanggal Efektif:** 28 Desember 2026  
**Penerbit:** Northfield Software LTD (`89 Queens Head Road, Birmingham, UK`)  
**Kontak:** `maanindersinghsidhu@gmail.com`

## 1. Operasi Lokal-Pertama & Offline
CoatCrew menyimpan penawaran pengecatan, pengukuran ruangan, pengaturan substrat, dan preset SKU kustom Anda secara lokal di perangkat Anda menggunakan Room dan Jetpack DataStore. Tidak ada akun atau koneksi internet yang diperlukan untuk kalkulator estimasi inti, ekspor daftar warna CSV, atau timer pekerjaan.

## 2. Sinkronisasi Awan Opsional & Fitur AI (Pro)
- **Masuk Google Opsional & Sinkronisasi Awan:** Jika Anda memilih untuk masuk dengan Google di Pengaturan, penawaran dan preset Anda disinkronkan secara eksklusif di bawah catatan pengguna pribadi Anda di database Cloud Firestore terisolasi penyewa kami (`coat-crew` di proyek Firebase `fleet-04-maani`).
- **Penilaian Persiapan Foto AI:** Saat Anda memilih foto melalui Pemilih Foto tanpa izin Android untuk inspeksi AI Pro, gambar yang disesuaikan dikirim dengan aman ke Firebase AI Logic (`gemini-2.5-flash`) semata-mata untuk mengembalikan perkiraan lapisan dan persiapan terstruktur. CoatCrew tidak pernah membaca pustaka foto Anda di latar belakang.
- **Penagihan Google Play:** Langganan dan pembukaan kunci seumur hidup diproses langsung oleh Google Play. CoatCrew tidak mengumpulkan atau menyimpan nomor kartu pembayaran.

## 3. Izin & Penghapusan Data
CoatCrew meminta nol izin runtime berbahaya (tanpa lokasi latar belakang, tanpa kontak, tanpa izin kamera). Anda dapat menghapus penawaran lokal kapan saja di Penawaran Tersimpan, keluar di Pengaturan, atau mengirim email ke `maanindersinghsidhu@gmail.com` untuk meminta penghapusan catatan awan.