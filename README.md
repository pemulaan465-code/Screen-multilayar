# Split 4

Menjalankan hingga 4 aplikasi sekaligus dalam jendela freeform (kuadran layar).

- **Otomatis**: layar dibagi 4 sama besar sesuai resolusi perangkat.
- **Manual**: atur X, Y, lebar, tinggi tiap jendela (slider).
- **Peluncur**: simpan kombinasi, jalankan ulang, atau pasang shortcut ke layar utama.

## Syarat di ponsel
Opsi Pengembang → aktifkan **Enable freeform windows** dan **Force activities to be resizable**, lalu restart.

## Build lewat GitHub
1. Buat repo baru di GitHub, upload seluruh isi folder ini (termasuk `.github`).
2. Buka tab **Actions** → workflow **Build APK** (berjalan otomatis saat push).
3. Setelah hijau, unduh artifact **Split4-debug-apk** → ekstrak → install `app-debug.apk`.
