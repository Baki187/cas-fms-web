# Başlangıç Verisi

> **Tüm değerler kurgusaldır; hesaplama testlerinin beklenen değerleri bu tablolardan türetilir.**
>
> Kaynak: `backend/src/main/resources/db/migration/V3__seed_data.sql`. Süper Yönetici ve sistem ayarları `V7__super_admin_and_settings.sql` ile gelir. Bu dosya ile SQL her zaman aynı olmalıdır.

Birimler: ağırlık ve yakıt **lb**, yakıt akışı **lb/saat**, hız **knot**, mesafe **NM**.

## Üsler

| Ad | ICAO | Enlem | Boylam |
|---|---|---|---|
| Malatya Erhaç | LTAT | 38.4353 | 38.0909 |
| Diyarbakır | LTCC | 37.8940 | 40.2010 |

## Filolar

| Filo | Üs |
|---|---|
| 101. Filo | LTAT (Malatya Erhaç) |
| 102. Filo | LTAT (Malatya Erhaç) |
| 201. Filo | LTCC (Diyarbakır) |

## Uçak Tipleri

| Tip | Kategori | Boş ağırlık (lb) | MTOW (lb) | İç yakıt (lb) | Taban yakıt akışı (lb/saat) | Seyir hızı (kt) | Model |
|---|---|---:|---:|---:|---:|---:|---|
| F-16C Blok 50 | MULTIROLE | 19000 | 42000 | 7000 | 3000 | 450 | f16.glb |
| F-16D Blok 40 | MULTIROLE | 19600 | 42000 | 6200 | 3100 | 440 | f16.glb |
| F-4E 2020 | ATTACK | 30000 | 61000 | 13000 | 5500 | 420 | f4e.glb |

## Uçaklar

| Kuyruk no | Tip | Filo |
|---|---|---|
| 91-0011 | F-16C Blok 50 | 101. Filo |
| 91-0012 | F-16C Blok 50 | 101. Filo |
| 92-0021 | F-16D Blok 40 | 102. Filo |
| 92-0022 | F-16D Blok 40 | 102. Filo |
| 77-0301 | F-4E 2020 | 201. Filo |
| 77-0302 | F-4E 2020 | 201. Filo |

## İstasyonlar (Hardpoint)

3D konumlar (pos_x, pos_y, pos_z) V6 ile gelir: 3D modeldeki askı noktası, metre (+X burun, +Y yukarı, +Z sağ kanat; istasyon 1 sol kanadın en dışında). Gözle kontrol: görev ekranının adresine `?debug=1` ekleyin.

**F-16C Blok 50 ve F-16D Blok 40** (aynı düzen, her biri 9 istasyon)

| İstasyon | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Azami yük (lb) | 450 | 700 | 3500 | 2500 | 2200 | 2500 | 3500 | 700 | 450 |

**F-4E 2020** (5 istasyon)

| İstasyon | 1 | 2 | 3 | 4 | 5 |
|---|---:|---:|---:|---:|---:|
| Azami yük (lb) | 3000 | 3000 | 4000 | 3000 | 3000 |

Toplam: 9 + 9 + 5 = **23 istasyon**.

## Mühimmatlar

| Ad | Kategori | Ağırlık (lb) | Drag index | Model |
|---|---|---:|---:|---|
| Mk-82 | BOMB | 500 | 6 | mk82.glb |
| Mk-84 | BOMB | 2000 | 13 | mk84.glb |
| GBU-12 | BOMB | 610 | 8 | gbu12.glb |
| GBU-31 | BOMB | 2100 | 15 | gbu31.glb |
| ASELPOD Hedefleme Podu | POD | 450 | 4 | aselpod.glb |
| EW Podu | POD | 400 | 3 | ewpod.glb |
| Karşı Tedbir Fırlatıcı | COUNTERMEASURE | 200 | 2 | cmd.glb |
| AIM-9 | OTHER | 190 | 2 | aim9.glb |

## İstasyon Uyumluluğu

**F-16C Blok 50 ve F-16D Blok 40**

| İstasyon | Takılabilen mühimmatlar | Adet |
|---|---|---:|
| 1, 9 | AIM-9 | 1 + 1 |
| 2, 8 | AIM-9, Karşı Tedbir Fırlatıcı | 2 + 2 |
| 3, 7 | Mk-82, Mk-84, GBU-12, GBU-31 | 4 + 4 |
| 4, 6 | Mk-82, GBU-12, EW Podu | 3 + 3 |
| 5 | ASELPOD Hedefleme Podu, EW Podu | 2 |

Tip başına 22 satır → iki tip için **44**.

**F-4E 2020**

| İstasyon | Takılabilen mühimmatlar | Adet |
|---|---|---:|
| 1, 2, 4, 5 | Mk-82, Mk-84, GBU-12, GBU-31 | 4 × 4 = 16 |
| 3 | ASELPOD Hedefleme Podu, EW Podu, Karşı Tedbir Fırlatıcı | 3 |

**19** satır. Genel toplam: 44 + 19 = **63**.

## SAM Tehdit Tipleri

| Sistem | Angajman yarıçapı (NM) |
|---|---:|
| SA-6 | 13 |
| SA-8 | 6 |
| SA-11 | 19 |
| SA-15 | 7 |

## Demo Kullanıcılar

Hepsinin parolası: **`Test1234!`** (veritabanında yalnızca BCrypt hash'i saklanır).

| Sicil no | Ad soyad | Rütbe | Rol | Durum |
|---|---|---|---|---|
| 900001 | Süper Yönetici | Bnb. | SUPER_ADMIN | aktif |
| 100001 | Sistem Yöneticisi | Yzb. | ADMIN | aktif |
| 200001 | Planlama Subayı Bir | Bnb. | PLANNER | aktif |
| 200002 | Planlama Subayı İki | Yzb. | PLANNER | aktif |
| 300001 | Pilot Bir | Ütğm. | PILOT | aktif |
| 300002 | Pilot İki | Ütğm. | PILOT | aktif |
| 300003 | Pilot Askıda | Ütğm. | PILOT | askıda |

Toplam: **7 kullanıcı**.

## Sistem Ayarları

| Anahtar (`setting_key`) | Başlangıç değeri | Anlamı |
|---|---|---|
| announcement_text | "" (boş) | Duyuru metni, en fazla 200 karakter |
| announcement_active | "false" | Duyuru bandı görünür mü |
| maintenance_mode | "false" | Bakım modu açık mı |

Toplam: **3 ayar**.

Görev, rota noktası, tehdit konumu, hava durumu ve hesap tablolarında başlangıç verisi yoktur.
