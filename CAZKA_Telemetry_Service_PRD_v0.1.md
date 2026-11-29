---
document_id: CAZKA-PRD-TEL-001
title: CAZKA Telemetry Service Product Requirements Document
version: "0.1"
status: draft_for_review
language: id-ID
last_updated: 2026-11-22
parent_document:
  document_id: CAZKA-PRD-GEN-ENG-001
  version: "1.1"
related_artifacts:
  - CAZKA_ERD_v0.4.dbml
  - CAZKA_Individual_Repository_PRD_Template_v0.8.md
  - CAZKA_Session_Service_PRD_v0.1.md
  - CAZKA_Core_Service_PRD_v0.1.md
  - CAZKA_Device_Registry_Service_PRD_v0.1.md
  - CAZKA_Integration_Test_PRD_v0.1.md
repository: telemetry-service
service: Telemetry Service
port: 8088
runtime_environment: development
audience:
  - CAZKA project team
  - Backend developers
  - Frontend developers
  - ESP32 firmware developers
  - Session/Core/Integration Test developers
  - AI assistants and coding agents
---

# CAZKA — Telemetry Service PRD

> Dokumen ini menetapkan kebutuhan, data ownership, ingestion telemetry listrik dari ESP32, penyimpanan time-series, dan API power curve untuk repository `telemetry-service`. Dokumen merupakan turunan dari General & Engineering PRD v1.1 dan harus dibaca bersama API Schema, ERD v0.4, Enum Catalog, MQTT Catalog, serta PRD service terkait.

## Instruksi untuk Kontributor dan AI

1. General & Engineering PRD v1.1 merupakan baseline induk CAZKA. PRD ini tidak boleh mengubah product scope atau business rules yang telah disetujui.
2. Telemetry Service memiliki satu tabel bisnis, yaitu `device_telemetries`, di dalam satu database PostgreSQL `cazka`.
3. `device_telemetries` menyimpan pengukuran listrik untuk monitoring dan power curve. Tabel ini bukan sumber penjumlahan billing.
4. Billing memakai snapshot accumulated meter awal dan akhir pada `charging_sessions`, bukan menjumlahkan telemetry periodik.
5. `reading_type` aktif adalah `PERIODIC`, `ENERGY_BASELINE`, dan `ENERGY_FINAL`. Jangan mengaktifkan kategori `FULL_BATTERY` atau `NO_LOAD`.
6. MQTT-03 merupakan jalur telemetry ESP32 → Backend, QoS 0 dan non-retained. Topic dan payload harus mengikuti MQTT Catalog; PRD ini tidak boleh menambahkan field MQTT secara sepihak.
7. Semua Java request/response DTO wajib berupa Java class biasa, bukan `record`. JPA Entity tidak boleh dikembalikan langsung melalui API.
8. Konfigurasi menggunakan YAML dan Spring Cloud Config Client. Telemetry Service tidak mengambil secret langsung dari AWS Secrets Manager dan tidak menerima secret injection terpisah.
9. Logging menggunakan Logback + SLF4J dengan structured JSON dan MDC. Dilarang mencatat private key, certificate private material, password, token, raw RFID UID, atau secret.
10. Database migration dilakukan melalui manual SQL yang direview dan dieksekusi manual. Flyway, Liquibase, dan Hibernate auto-migration tidak digunakan.
11. Gunakan ERD v0.4 sebagai model tabel. Jangan menambah tabel, kolom, message ID, sequence field, atau API baru tanpa reconciliation dan approval.
12. Kontrak handoff energy baseline/final ke Session Service, deduplication key untuk replay MQTT QoS 0, serta kepemilikan koneksi/consumer MQTT harus tetap `PENDING` bila belum disepakati.
13. Jangan mengimplementasikan API threshold lama `API-TEL-02`/`API-TEL-03`, current threshold, grace period, `isBelowThreshold`, battery-full detection, `FULL_BATTERY`, `NO_LOAD`, atau threshold-based relay cut-off.
14. Jangan mengubah aturan keselamatan relay. Door-open relay cut-off dilakukan secara lokal oleh ESP32; Telemetry Service hanya menerima/menyimpan data.
15. Dokumen ini tidak mendefinisikan CI/CD maupun deployment.

## Status Keputusan

| Status | Makna |
|---|---|
| `DISETUJUI` | Sudah ditetapkan pada General & Engineering PRD atau disetujui eksplisit pemilik proyek. |
| `PROPOSAL DISETUJUI` | Rekomendasi engineering yang telah disetujui sebagai standar. |
| `PENDING` | Belum ada keputusan/kontrak final; implementasi yang bergantung padanya tidak boleh mengarang perilaku. |
| `NOT APPLICABLE` | Tidak relevan untuk Telemetry Service; alasan dicantumkan. |
| `OUT OF SCOPE` | Bukan tanggung jawab Telemetry Service atau bukan fitur prototype. |

---

# 1. Kontrol Dokumen dan Riwayat Versi

| Atribut | Nilai |
|---|---|
| Nama dokumen | Telemetry Service PRD |
| Document ID | `CAZKA-PRD-TEL-001` |
| Repository | `telemetry-service` |
| Service | Telemetry Service |
| Versi | `0.1` |
| Status | Draft for Review |
| Parent document | General & Engineering PRD v1.1 |
| ERD baseline | CAZKA ERD v0.4 |
| Individual Repository PRD Template | v0.8 |
| Port runtime lokal | `8088` |
| Application name | `telemetry-service` |
| Runtime environment | `development` |
| Database | PostgreSQL 18, satu database `cazka` |
| Pemilik | Tim proyek CAZKA |
| Format | Markdown |

## 1.1 Riwayat Versi

| Versi | Tanggal | Perubahan | Status |
|---|---|---|---|
| 0.1 | 22 Nov 2026 | PRD individual pertama Telemetry Service berdasarkan General & Engineering PRD v1.1, API Schema, ERD v0.4, Enum Catalog, dan MQTT Catalog. | Draft for Review |

# 2. Referensi dan Source Artifacts

| Artefak | Versi/ID | Bagian yang digunakan | Catatan konsistensi |
|---|---|---|---|
| General & Engineering PRD | v1.1 | Repository boundaries, hardware/energy rules, MQTT-03, PZEM rules, security, engineering conventions, AWS observability, dan testing. | Parent baseline. |
| API Schema | `Teks yang ditempel (1).txt` | `API-TEL-01`, `API-TEL-02`, `API-TEL-03`. | API-TEL-01 masih memuat threshold fields lama; API-TEL-02/03 DROPPED. |
| ERD | `CAZKA_ERD_v0.4.dbml` | `device_telemetries`. | Source of truth untuk persistence fields dan indexes. |
| Enum Catalog | `Markdown yang ditempel (1)(1).md` | Enum yang berkaitan dengan device/telemetry/hardware dan status Session. | Tidak mengaktifkan kembali LoadStatus FULL_BATTERY/NO_LOAD. |
| MQTT Catalog | MQTT-03 pada General & Engineering PRD v1.1 Section 12.4. | Topic, direction, QoS, retained, telemetry purpose. | Topic `chargelocker/v1/up/{device_id}/telemetry`, QoS 0, non-retained. |
| Device Registry Service PRD | v0.1 | `INT-REG-01` untuk resolve device context. | Telemetry tidak query tabel Registry langsung. |
| Session Service PRD | v0.1 | `charging_sessions` energy snapshot ownership. | Session owns initial/final meter fields; telemetry owns measurement history. Handoff contract masih pending. |
| Core Service PRD | v0.1 | Orchestration dan MQTT ingress/transport questions. | Jangan mengambil alih Core orchestration. |
| Integration Test PRD | v0.1 | MQTT contract, PZEM hardware, replay, invalid meter tests. | Parent test strategy. |

Jika API Schema atau Enum Catalog lama bertentangan dengan General & Engineering PRD v1.1, konflik wajib dicatat pada reconciliation table dan tidak boleh diikuti diam-diam.

# 3. Component Overview

Telemetry Service menerima dan menyimpan pengukuran listrik dari ESP32/PZEM-004T serta menyediakan data time-series untuk power curve pada dashboard.

Satu-satunya tabel bisnis milik service adalah `device_telemetries`, yang mencatat:
- `device_id`
- `locker_id`
- `station_id`
- `session_id` jika tersedia
- `voltage_v`
- `current_a`
- `power_w`
- `energy_wh`
- `reading_type`
- `recorded_at`

Data ini digunakan untuk monitoring, histori pengukuran, dan grafik daya. Nilai accumulated energy yang disimpan pada telemetry tidak boleh dijumlahkan untuk menghitung tagihan sesi.

## 3.1 Tujuan

1. Menerima telemetry listrik dari ESP32 sesuai MQTT-03.
2. Memvalidasi dan menyimpan pengukuran voltage, current, power, accumulated energy, dan recorded timestamp.
3. Mengaitkan pengukuran dengan device, locker, station, serta session bila tersedia.
4. Membedakan telemetry periodik, energy baseline, dan energy final melalui `reading_type`.
5. Menyediakan power curve per session kepada dashboard melalui `API-TEL-01`.
6. Menjaga waktu asli pembacaan (`recorded_at`) agar replay setelah koneksi pulih tidak mengubah urutan waktu pengukuran.
7. Memastikan periodic telemetry hanya menjadi monitoring/power-curve data, bukan sumber billing.
8. Menjaga traceability terhadap baseline/final snapshot yang digunakan Session/Billing, melalui kontrak handoff yang harus difinalisasi.
9. Menyediakan structured logs, metrics, traces, dan health information untuk ingestion dan query.

## 3.2 Non-goals

- Menghitung energy cost atau total bill.
- Menentukan tariff Rp/Wh.
- Menentukan rental cost/base fee.
- Menentukan status session atau ownership Tap In/Tap Out.
- Mengendalikan relay atau solenoid.
- Memutus relay berdasarkan current threshold.
- Mendeteksi FULL_BATTERY atau NO_LOAD.
- Mengelola konfigurasi threshold/grace period.
- Menjadi pemilik initial/final meter snapshot di `charging_sessions`; data session tetap dimiliki Session Service.
- Menjadi pemilik master device/locker/station.
- Menjadi dashboard atau analytics aggregation service.
- Menjalankan proses top-up, refund, payment, atau session completion.

# 4. Responsibilities, Scope, dan Boundary

## 4.1 In Scope

1. Menerima electrical telemetry dari MQTT-03 sesuai jalur ingress yang disepakati.
2. Mengambil device context berdasarkan `device_id` melalui Registry contract bila diperlukan untuk mengisi `locker_id` dan `station_id`.
3. Memvalidasi tipe data, required fields, rentang tipe numerik database, dan timestamp.
4. Menyimpan setiap valid reading ke `device_telemetries`.
5. Menetapkan `reading_type` ke nilai yang telah disetujui: `PERIODIC`, `ENERGY_BASELINE`, atau `ENERGY_FINAL`.
6. Menautkan `session_id` bila tersedia pada payload/ingress context yang sah.
7. Menyediakan `API-TEL-01` untuk power curve per session.
8. Mengurutkan hasil query berdasarkan `recorded_at`.
9. Mempertahankan timestamp asli saat device melakukan replay buffered telemetry.
10. Menangani duplicate/replayed message sesuai mekanisme deduplication yang akan disepakati.
11. Menjaga agar invalid/missing/reset meter data tidak menghasilkan klaim billing yang tidak valid.
12. Menyediakan logging, metrics, tracing, dan observability untuk telemetry ingestion/query.

## 4.2 Out of Scope

| Area | Owner | Batas Telemetry |
|---|---|---|
| Charging session, initial/final snapshot authoritative, status session | Session Service | Telemetry menyimpan measurement history dan mengirim snapshot ke Session melalui contract setelah disepakati. |
| Billing formula, energy cost, rental cost, base fee, total bill | Billing Service | Telemetry tidak menghitung atau menyimpan biaya. |
| Tap event classification dan orchestration | Core Service | Telemetry tidak memproses Tap In/Tap Out. |
| Device/locker/station master data dan provisioning | Device Registry | Telemetry menggunakan Registry context contract; tidak mengubah master record. |
| Wallet/card/payment | Card Service | Tidak ada akses ke saldo atau ledger. |
| Door/lock/relay state persistence | Session Service | Telemetry tidak memiliki `locker_operational_states`. |
| Door safety relay cutoff | ESP32 firmware | Door open → relay OFF dilakukan lokal, tidak menunggu telemetry/backend. |
| Billing energy calculation from periodic samples | Billing/Session | Jangan menjumlahkan `device_telemetries.energy_wh`. |
| Battery-full/current-threshold detection | DROPPED | Tidak ada threshold configuration atau load classification. |
| FULL_BATTERY / NO_LOAD enum | DROPPED | Tidak disimpan atau dikembalikan. |
| Automatic relay cut-off based on load/current | DROPPED | Tidak dibuat. |

## 4.3 Data Ownership

<badge color="success">1 tabel dimiliki Telemetry Service</badge>

| Tabel pada database `cazka` | Ownership | Isi |
|---|---|---|
| `device_telemetries` | Telemetry Service | Historical electrical measurements dan energy readings. |

Aturan:
- CAZKA memakai satu database PostgreSQL `cazka`.
- `TableGroup telemetry_service` pada ERD hanya menunjukkan logical table ownership.
- Telemetry Service tidak boleh query langsung `devices`, `lockers`, `stations`, atau `charging_sessions` untuk menyelesaikan logical references.
- Device context didapat melalui `INT-REG-01` atau adapter/contract yang disetujui.
- Validasi keberadaan/ownership `session_id` terhadap Session Service belum memiliki contract final; jangan melakukan cross-table query.
- Database role Telemetry Service direkomendasikan dibatasi hanya ke `device_telemetries`; nama role dan GRANT detail masih mengikuti pending decision General PRD.

## 4.4 Consumers dan Providers

| Consumer/provider | Arah | Kegunaan | Contract |
|---|---|---|---|
| ESP32 | Device → Backend | Mengirim voltage/current/power/accumulated energy/timestamp. | MQTT-03 |
| API Gateway / Dashboard | Client → Telemetry | Mengambil time-series power curve. | API-TEL-01 |
| Device Registry | Telemetry → Registry | Resolve device menjadi locker/station dan validasi metadata. | INT-REG-01 yang tersedia untuk Core dan Telemetry |
| Session Service | Telemetry → Session atau orchestration handoff | Menyampaikan baseline/final energy snapshot ke session record. | PENDING; tidak ada internal API final yang tersedia |
| Core Service / MQTT ingress | Core/ingress → Telemetry | Routing/penerimaan telemetry jika MQTT tidak dikonsumsi langsung oleh Telemetry. | PENDING untuk transport ownership |
| Analytics Service | Telemetry → Analytics | Data agregasi energi tingkat station/periode. | Tidak ada internal contract final yang tersedia; jangan membuat endpoint baru |

# 5. Actors, Roles, dan Access

| Aktor | Hak | Batas |
|---|---|---|
| OWNER | Mengakses API power curve. | Tidak mengubah measurement records melalui public API. |
| OPERATOR | Mengakses API power curve. | Tidak mengubah measurement records melalui public API. |
| ESP32 device | Mengirim MQTT-03 menggunakan device identity yang sah. | Tidak memiliki akses database atau API dashboard. |
| Core / ingress component | Meneruskan telemetry sesuai jalur transport yang disepakati. | Tidak boleh mengubah/merekayasa reading atau timestamp asli. |
| Session Service | Consumer baseline/final handoff bila contract disetujui. | Tidak mengakses tabel telemetry secara langsung; menggunakan contract. |
| Device Registry | Provider device context. | Tidak menjadi pemilik telemetry. |

Public API `API-TEL-01` mengikuti role `OWNER` dan `OPERATOR` di API Schema. Authorization wajib ditegakkan pada backend.

# 6. Architecture dan Dependencies

## 6.1 Architecture Style

Telemetry Service menggunakan Lightweight Hexagonal Architecture dengan package-by-feature.

```text
ESP32 / MQTT-03
       |
       v
MQTT Ingress Adapter
(transport ownership PENDING)
       |
       v
Telemetry Ingestion Use Case
       |
       +------> Registry Context Adapter
       |
       +------> Telemetry Validation / Domain
       |
       v
Telemetry Repository Port
       |
       v
JPA Persistence Adapter
       |
       v
PostgreSQL database: cazka
       |
       v
Power Curve Query Use Case
       |
       v
API-TEL-01 Controller
       |
       v
API Gateway / Dashboard
```

Aturan dependency:
- API layer melakukan binding request dan response.
- Application layer mengatur ingestion dan query use cases.
- Domain layer berisi measurement validation dan reading classification.
- Infrastructure layer mengimplementasikan persistence dan external adapters.
- Domain tidak bergantung pada Spring MVC, JPA, MQTT SDK, atau AWS SDK.
- MQTT transport ownership harus ditentukan sebelum wiring runtime final; business use case tidak boleh bergantung langsung pada client library.

## 6.2 Dependencies

| Dependency | Penggunaan | Status |
|---|---|---|
| Java 25 | Bahasa backend | DISETUJUI |
| Spring Boot 4.1.1 | Framework | DISETUJUI |
| Maven | Build tool | DISETUJUI |
| Spring Web | API-TEL-01 | Standar backend |
| Spring Security | OWNER/OPERATOR authorization | Standar backend |
| Spring Data JPA + Hibernate | Persistence `device_telemetries` | PROPOSAL DISETUJUI |
| PostgreSQL 18 | Database `cazka` tunggal | DISETUJUI |
| Spring Cloud Config Client | YAML dan resolved secret properties | DISETUJUI |
| Logback + SLF4J | Structured JSON logging | DISETUJUI |
| Micrometer + OpenTelemetry | Metrics/tracing | DISETUJUI |
| CloudWatch Logs/Metrics + AWS X-Ray | AWS observability | DISETUJUI |
| MQTT client / AWS IoT adapter | Consume MQTT-03 bila Telemetry menjadi direct subscriber | PENDING transport ownership dan credentials integration |
| HTTP client | Panggil `INT-REG-01` dan future Session contract | HTTP adapter required; client implementation detail mengikuti standard backend |
| Session internal client | Forward baseline/final snapshot | PENDING sampai contract final ada |

# 7. MQTT-03 Telemetry Ingestion

## 7.1 Catalog Contract

| Atribut | Nilai |
|---|---|
| Message ID | `MQTT-03` |
| Topic | `chargelocker/v1/up/{device_id}/telemetry` |
| Direction | ESP32 → Backend |
| QoS | `0` |
| Retained | `No` |
| Tujuan | Mengirim voltage, current, power, accumulated energy, dan timestamp. |
| Frekuensi | Periodik saat session aktif; interval final dikonfigurasi saat implementasi. |

Jangan mengubah topic, direction, QoS, retained, atau menambah payload fields tanpa update dan approval MQTT Catalog.

## 7.2 Payload Data yang Dibutuhkan

Dokumen General PRD menyebut data konseptual berikut:
- Voltage.
- Current.
- Power.
- Accumulated energy.
- Session ID bila terkait sesi.
- Recorded timestamp asli dari device.
- Device ID diidentifikasi melalui `{device_id}` pada topic.

**PENDING:** nama field JSON, format timestamp payload, apakah `readingType` dikirim eksplisit, dan identitas pesan/sequence untuk deduplication perlu dipastikan dari payload schema MQTT Catalog yang final. Jangan mengarang contoh payload sebagai kontrak final jika field exact belum tersedia.

## 7.3 Reading Types

Kolom ERD `reading_type` memiliki nilai aktif:

| `reading_type` | Penggunaan |
|---|---|
| `PERIODIC` | Pengukuran listrik periodik untuk monitoring dan power curve. |
| `ENERGY_BASELINE` | Pembacaan accumulated energy ketika relay benar-benar ON dan menjadi baseline billing. |
| `ENERGY_FINAL` | Pembacaan accumulated energy akhir saat Tap Out. |

Aturan:
- Jika payload/ingress belum menyatakan reading type secara resmi, jangan menebaknya hanya dari nilai current/power.
- Mekanisme mapping event ke `reading_type` harus disepakati dalam MQTT payload contract.
- Jangan membuat kategori seperti `FULL_BATTERY`, `NO_LOAD`, `LOW_CURRENT`, atau `THRESHOLD_REACHED`.

## 7.4 Device Context Enrichment

Topic menyediakan `device_id`. Untuk mengisi `locker_id` dan `station_id`, Telemetry Service menggunakan `INT-REG-01` atau adapter Registry yang setara.

`INT-REG-01` tersedia pada:
- Method: `GET`
- Path: `/internal/v1/devices/{deviceId}/context`
- Provider: Device Registry Service
- Consumer yang dicantumkan: Core dan Telemetry.

Field context yang tersedia:
- `deviceId`
- `deviceStatus`
- `lockerId`
- `lockerLabel`
- `lockerStatus`
- `stationId`
- `stationName`
- `stationStatus`
- `isAllowedToTransact`

Kebijakan penerimaan telemetry untuk device REVOKED dan locker OUT_OF_SERVICE perlu dibedakan dari `isAllowedToTransact`, karena telemetry untuk diagnosis bisa memiliki kebutuhan berbeda dari transaksi Tap In. Aturan accept/reject untuk masing-masing kondisi masih `PENDING`.

## 7.5 QoS 0, Buffer, dan Replay

- MQTT-03 menggunakan QoS 0/non-retained.
- General PRD memperbolehkan telemetry yang belum terkirim disimpan dalam bounded local buffer ESP32 dan dikirim ulang setelah koneksi pulih dengan timestamp asli dan message identity/sequence yang sama.
- Backend harus mempertahankan `recorded_at` asli, bukan menggantinya dengan ingestion time.
- Karena QoS 0 dan replay dapat menyebabkan message hilang atau dikirim ulang oleh mekanisme device, consumer perlu menangani duplicate/replay.
- ERD saat ini belum memiliki `message_id` atau `sequence_number` pada `device_telemetries`.
- Jangan menambah field/index deduplication tanpa revisi ERD dan MQTT Catalog.

**PENDING:** pilih mekanisme deduplication yang tidak mengubah makna record measurement. Pilihan dapat dibahas kemudian, tetapi bukan keputusan final di PRD ini.

## 7.6 Invalid Message Handling

| Kondisi | Expected behavior |
|---|---|
| Payload tidak valid JSON | Tolak ingestion; catat safe error code/log; jangan insert row parsial. |
| Field required hilang | Tolak ingestion; catat field validation issue tanpa dump payload sensitif. |
| Device tidak dikenal | Jangan membuat referensi locker/station palsu; catat invalid device event. |
| Device REVOKED | Jangan menerima sebagai data operasional normal; kebijakan menyimpan data diagnostik dari revoked device masih PENDING. |
| Locker OUT_OF_SERVICE | Telemetry acceptance untuk diagnosis belum ditentukan; jangan menyamakan OOS dengan device revoked. |
| Numeric precision/range melampaui kolom DB | Tolak record; jangan truncate secara diam-diam. |
| `recorded_at` tidak valid | Tolak record; jangan mengganti dengan waktu ingestion untuk berpura-pura sebagai waktu sensor. |
| `energy_wh` turun dibanding reading sebelumnya | Jangan menyimpulkan konsumsi negatif; tandai anomali dan jangan gunakan sebagai billing baseline/final. |
| Session ID tidak tersedia | Simpan `session_id = NULL` jika data valid dan sesuai konteks non-session; aturan ini mengikuti nullable ERD. |
| Session ID tidak dapat divalidasi | Jangan query tabel Session; kontrak validasi session masih PENDING. |

# 8. Energy Meter Rules

## 8.1 Source of Measurement

- Energy meter: PZEM-004T.
- Nilai energi pada `energy_wh` merupakan accumulated meter reading.
- `recorded_at` menyimpan waktu pembacaan asli.
- Resolusi fisik pembacaan bergantung pada varian/revisi PZEM-004T; pada varian yang digunakan dapat terjadi perubahan hanya per 1 Wh.
- Database `NUMERIC(12,2)` tidak meningkatkan ketelitian fisik sensor.

## 8.2 Billing Source of Truth

Telemetry periodik hanya untuk monitoring dan grafik.

Billing menggunakan:
```text
sessionEnergyWh = finalMeterWh - initialMeterWh
```

Ketentuan:
1. Initial baseline hanya diambil ketika relay benar-benar ON.
2. Final reading diambil pada Tap Out.
3. Meter tidak di-reset untuk setiap session.
4. `currentEnergyWh` saat Tap In tidak menjadi initial baseline.
5. Periodic telemetry tidak dijumlahkan untuk mendapatkan session energy.
6. Initial/final snapshot harus dapat ditelusuri melalui `reading_type`.
7. Bila baseline/final missing, invalid, reset, atau final lebih kecil dari initial, billing energy harus ditahan untuk pemeriksaan manual.
8. Telemetry Service tidak boleh mengubah nilai invalid menjadi nol atau melakukan interpolasi untuk billing.

## 8.3 Handoff ke Session Service

ERD v0.4 menyimpan:
- `charging_sessions.energy_started_at`
- `charging_sessions.initial_meter_wh`
- `charging_sessions.final_meter_wh`
- `charging_sessions.final_meter_recorded_at`
- `charging_sessions.total_energy_wh`

Tabel `device_telemetries` juga menyimpan baseline/final snapshots dengan `reading_type`.

**Pembagian ownership:**
- Telemetry Service menyimpan measurement history pada `device_telemetries`.
- Session Service menyimpan snapshot billing/session authority pada `charging_sessions`.
- Telemetry Service tidak boleh update tabel `charging_sessions` langsung.
- Session Service tidak boleh query `device_telemetries` langsung.

**PENDING:** kontrak internal untuk mengirim `ENERGY_BASELINE` dan `ENERGY_FINAL` ke Session Service belum ada di API Schema. Jangan membuat endpoint ID baru atau mengubah ownership tanpa approval.

# 9. Functional Requirements

| Requirement ID | Requirement | Priority | Acceptance criteria |
|---|---|---|---|
| FR-TEL-01 | Telemetry ingestion | MUST | Service menerima MQTT-03 pada jalur yang telah disepakati dan memvalidasi payload. |
| FR-TEL-02 | Device context enrichment | MUST | Setiap row memiliki device, locker, dan station references yang benar; context berasal dari Registry contract, bukan query tabel Registry. |
| FR-TEL-03 | Measurement persistence | MUST | Valid voltage/current/power/energy readings tersimpan dalam `device_telemetries`. |
| FR-TEL-04 | Session association | MUST | `session_id` disimpan bila tersedia dan sah; null diperbolehkan sesuai ERD. |
| FR-TEL-05 | Reading type classification | MUST | Nilai `PERIODIC`, `ENERGY_BASELINE`, dan `ENERGY_FINAL` digunakan sesuai kontrak. |
| FR-TEL-06 | Original timestamp preservation | MUST | `recorded_at` mempertahankan waktu device, termasuk saat replay. |
| FR-TEL-07 | Power curve query | MUST | API-TEL-01 mengembalikan data points untuk session tertentu sesuai kontrak yang telah direkonsiliasi. |
| FR-TEL-08 | Energy data validation | MUST | Negative, invalid, overflow, reset, dan final < initial tidak menghasilkan nilai billing palsu. |
| FR-TEL-09 | Duplicate/replay handling | MUST | Pengiriman ulang tidak boleh merusak hasil monitoring atau menghasilkan duplicate snapshot billing; dedup key design masih PENDING. |
| FR-TEL-10 | Threshold feature removal | MUST | Tidak ada endpoint/field/enum threshold, FULL_BATTERY, NO_LOAD, atau threshold-based cutoff. |
| FR-TEL-11 | Session snapshot handoff | MUST, contract-gated | Baseline/final snapshot dapat dikirim ke Session Service setelah contract disepakati. |
| FR-TEL-12 | Observability | MUST | Ingestion/query failures dapat ditelusuri lewat Logback JSON, metrics, dan tracing. |

# 10. Public API Contract

## 10.1 API-TEL-01 — Session Power Curve

| Atribut | Nilai |
|---|---|
| API ID | `API-TEL-01` |
| Method | `GET` |
| Path | `/api/v1/telemetry/sessions/{sessionId}/power-curve` |
| Provider | Telemetry Service |
| Roles | OWNER, OPERATOR |
| Requirement | `FR-DSH-06` |
| Tujuan | Mengambil time-series daya dan arus untuk grafik daya satu session. |

### Request

Path parameter:
- `sessionId`

Example from API Schema:
- UUID session.

### Response Data yang dipertahankan secara konseptual

- `sessionId`
- `dataPoints[]`
  - `recordedAt`
  - `voltageV`
  - `currentA`
  - `powerW`
  - `energyWh`

### Reconciliation terhadap response lama

| Field API lama | Tindakan | Alasan |
|---|---|---|
| `minCurrentThresholdA` | Hapus | Threshold management dropped. |
| `isBelowThreshold` | Hapus | Bukan data aktif dan menghidupkan kembali threshold classification. |
| `recordedAtWib` | Perlu diselaraskan menjadi timestamp backend UTC, lalu dashboard mengonversi ke Asia/Jakarta. | Global date-time convention. |
| `energyWh` | Pertahankan sebagai accumulated meter reading sesuai ERD. | Jangan ditafsirkan sebagai energi interval atau dijumlahkan untuk billing. |

**PENDING:** apakah `readingType` akan dikembalikan sebagai bagian `dataPoints` perlu diputuskan pada API Schema. ERD sudah memiliki kolomnya, tetapi contoh API lama belum menampilkan field tersebut. Jangan menambahkan field API tanpa reconciliation/approval.

### Success envelope

Mengikuti public API response CAZKA:
- `success`
- `code`
- `message`
- `data`
- `timestamp`

### Error yang sudah ada

| Error code | Kondisi |
|---|---|
| `ERR_TELEMETRY_NOT_FOUND` | Belum ada data measurement untuk session yang diminta. |

Status/semantics untuk session ID tidak dikenal dibanding session yang valid tetapi belum memiliki measurement masih perlu disepakati; jangan query Session Service table secara langsung.

## 10.2 API-TEL-02 dan API-TEL-03

<badge color="danger">DROPPED — JANGAN DIIMPLEMENTASIKAN</badge>

| API ID | Method/path lama | Status |
|---|---|---|
| `API-TEL-02` | `GET /api/v1/telemetry/thresholds` | DROPPED |
| `API-TEL-03` | `PUT /api/v1/telemetry/thresholds` | DROPPED |

Field lama yang tidak aktif:
- `minCurrentThresholdA`
- `gracePeriodSeconds`
- `isBelowThreshold`
- `belowThresholdSince`
- `loadStatus`

Tidak boleh ada CRUD threshold, UI threshold, threshold configuration table, scheduled detection, `FULL_BATTERY`, `NO_LOAD`, atau relay cutoff berbasis current.

# 11. Data Model dan Persistence

## 11.1 Table `device_telemetries`

| Field | Type | Nullability/default | Fungsi |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Internal row ID |
| `device_id` | UUID | NOT NULL | Logical reference ke Registry `devices.id` |
| `locker_id` | UUID | NOT NULL | Logical reference ke Registry `lockers.id` |
| `station_id` | UUID | NOT NULL | Logical reference ke Registry `stations.id` |
| `session_id` | UUID | NULL | Logical reference ke Session `charging_sessions.id` |
| `voltage_v` | NUMERIC(6,2) | NOT NULL | Tegangan |
| `current_a` | NUMERIC(6,3) | NOT NULL | Arus |
| `power_w` | NUMERIC(8,2) | NOT NULL | Daya |
| `energy_wh` | NUMERIC(12,2) | NOT NULL | Accumulated meter reading |
| `reading_type` | VARCHAR(24) | NOT NULL, default `PERIODIC` | PERIODIC, ENERGY_BASELINE, ENERGY_FINAL |
| `recorded_at` | TIMESTAMPTZ | NOT NULL | Waktu asli pengukuran dari perangkat |

## 11.2 Indexes dari ERD v0.4

| Index | Columns | Kegunaan |
|---|---|---|
| `ix_device_telemetries_session_type_recorded` | `(session_id, reading_type, recorded_at)` | Filter session berdasarkan jenis reading dan waktu. |
| `ix_device_telemetries_session_recorded` | `(session_id, recorded_at)` | Power curve per session. |
| `ix_device_telemetries_locker_recorded` | `(locker_id, recorded_at)` | Histori measurement per locker. |
| `ix_device_telemetries_device_recorded` | `(device_id, recorded_at)` | Histori measurement per device. |

Jangan menambahkan index baru sebelum mengukur kebutuhan query dan merekonsiliasi ERD/manual SQL.

## 11.3 Data Validation

Minimal validation sesuai schema:
- UUID valid untuk device/locker/station/session references.
- Voltage/current/power/energy tidak negatif sesuai baseline constraint ERD.
- Numeric values tidak melampaui precision/scale kolom.
- `reading_type` harus salah satu nilai aktif.
- `recorded_at` harus timestamp valid dan merujuk waktu pembacaan device.
- `session_id` dapat NULL.
- Data yang invalid tidak boleh disimpan sebagian.
- Tidak boleh mengubah missing reading menjadi 0.
- Jangan mengubah accumulated energy menjadi interval energy secara diam-diam.

Range fisik maksimum voltage/current/power dan future timestamp skew belum ditetapkan; jangan mengarang hard-coded threshold sebelum spesifikasi varian PZEM dan payload final diverifikasi.

## 11.4 Manual SQL Migration

- Script disimpan pada `src/main/resources/db/manual/`.
- Nama script berurutan, contoh `001__create_device_telemetries.sql`.
- Sertakan tujuan, pre-check, SQL forward, post-check/validation, rollback/recovery note.
- Perubahan harus melalui PR review.
- Migration ke satu database `cazka` dikoordinasikan dengan pemilik service lain.
- Personel berwenang mengeksekusi manual; tidak ada schema migration saat application startup.
- Catat eksekusi di `MANUAL_MIGRATION_LOG.md`.
- Gunakan `spring.jpa.hibernate.ddl-auto: validate`.
- Flyway, Liquibase, dan Hibernate auto-migration tidak digunakan.

# 12. Ingestion, Query, dan Processing Rules

## 12.1 Ingestion Processing

Urutan logis:
1. Terima MQTT-03 melalui ingress adapter.
2. Ambil device ID dari topic.
3. Parse payload menggunakan schema MQTT yang disetujui.
4. Validasi payload fields dan timestamp.
5. Resolve device context dengan Registry contract jika locker/station context belum tersedia.
6. Validasi nilai numerik dan `reading_type`.
7. Simpan satu measurement record secara atomik.
8. Untuk `ENERGY_BASELINE`/`ENERGY_FINAL`, siapkan handoff sesuai internal contract yang akan disepakati dengan Session Service.
9. Catat outcome ingestion dan correlation information secara aman.
10. Jangan menjalankan billing calculation atau session state transition.

## 12.2 Query Power Curve

- Query menggunakan `session_id`.
- Urutkan ascending berdasarkan `recorded_at`.
- Jangan menggabungkan atau menjumlahkan accumulated `energy_wh` untuk menghasilkan billing consumption.
- Data gap akibat QoS 0 atau disconnect dapat muncul; jangan interpolasi untuk billing.
- API response field dan timestamp mengikuti API Schema setelah reconciliation.
- Query tidak boleh membaca tabel `charging_sessions` untuk memvalidasi session existence.
- Label/nama station atau locker tidak dibutuhkan pada API-TEL-01 kecuali kelak ditambahkan melalui schema yang disetujui.

## 12.3 Data Retention dan Volume

Jumlah measurement per device/session berpotensi bertambah seiring interval pengiriman. Namun:
- Retention period belum ditentukan.
- Partitioning PostgreSQL belum ditentukan.
- Archive/purge strategy belum ditentukan.
- Maximum data points per API request belum ditentukan.
- Pagination/downsampling untuk power curve belum didefinisikan pada API Schema.

Semua item tersebut tetap `PENDING`. Jangan menghapus data lama, membuat partitioning, atau membatasi response secara diam-diam.

# 13. Engineering Implementation Convention

## 13.1 Package/Folder Structure

Recommended structure:

```text
telemetry-service/
├── src/
│   ├── main/
│   │   ├── java/com/cazka/telemetry/
│   │   │   ├── TelemetryServiceApplication.java
│   │   │   ├── config/
│   │   │   ├── common/
│   │   │   │   ├── error/
│   │   │   │   ├── response/
│   │   │   │   ├── logging/
│   │   │   │   └── time/
│   │   │   ├── telemetry/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   └── integration/
│   │   │       ├── registry/
│   │   │       ├── mqtt/
│   │   │       └── session/
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── logback-spring.xml
│   │       └── db/manual/
│   └── test/
│       └── java/com/cazka/telemetry/
│           ├── telemetry/
│           ├── integration/
│           └── contract/
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

`integration.mqtt` adalah adapter boundary. Pemakaian direct MQTT client hanya dilakukan bila consumer ownership telah disetujui.

## 13.2 Package Responsibilities

| Package | Tanggung jawab | Batas |
|---|---|---|
| `telemetry.api` | API-TEL-01 controller, response DTO, request/path validation. | Tidak mengandung threshold logic. |
| `telemetry.application` | Ingest measurement, query power curve, orchestration Registry context. | Tidak menghitung billing. |
| `telemetry.domain` | Measurement model, reading type, numeric validation, meter anomaly validation. | Tidak bergantung pada Spring/JPA/MQTT. |
| `telemetry.infrastructure` | JPA entity, repository adapter, persistence query. | Hanya `device_telemetries`. |
| `integration.registry` | Client untuk `INT-REG-01`. | Tidak query tabel Registry. |
| `integration.mqtt` | MQTT-03 inbound adapter/consumer bila transport owner diputuskan. | Tidak memuat business rules. |
| `integration.session` | Port/adapter untuk baseline/final snapshot handoff. | Contract PENDING; jangan membuat endpoint sendiri. |
| `config` | Spring Security, YAML binding, HTTP/MQTT configuration. | Tidak menyimpan secret plaintext. |
| `common` | Error, response, logging, UTC/time utilities. | Tidak menjadi tempat business logic lintas domain. |

## 13.3 Class/Module Responsibilities

| Class/module | Tanggung jawab | Boleh bergantung pada | Tidak boleh dilakukan |
|---|---|---|---|
| `PowerCurveController` | HTTP binding API-TEL-01. | `GetSessionPowerCurveUseCase`, response DTO. | Query JPA langsung. |
| `IngestTelemetryMessageHandler` | Menerima payload dari MQTT adapter dan memulai ingestion use case. | Ingestion use case, validated input. | Memproses billing/session state. |
| `IngestTelemetryUseCase` | Mengorkestrasi parse-normalized input, context enrichment, validation, persistence. | Domain, repository ports, Registry context port. | Mengakses tabel Registry/Session secara langsung. |
| `ValidateMeasurementPolicy` | Validasi numeric type/range, timestamp, dan reading type. | Pure domain model. | Menerapkan threshold current/battery-full. |
| `GetSessionPowerCurveUseCase` | Mengambil point per session dan menyusun response. | Telemetry repository port. | Mengubah data atau menghitung biaya. |
| `ResolveDeviceContextPort` | Abstraksi pemanggilan Registry. | Application layer. | Mengakses tabel Registry. |
| `RegistryContextHttpAdapter` | Memanggil INT-REG-01. | HTTP client/config. | Menyimpan master Registry data lokal. |
| `TelemetryRepositoryPort` | Port akses `device_telemetries`. | Domain/application. | Query tabel service lain. |
| `TelemetryJpaAdapter` | Implementasi persistence/query. | Spring Data JPA. | Menambah fitur threshold. |
| `EnergySnapshotForwarder` | Abstraksi handoff baseline/final ke Session. | Application/integration. | Membuat API contract sendiri; disabled until approval. |
| `Mqtt03ConsumerAdapter` | Consume MQTT-03 jika Telemetry ditetapkan sebagai direct MQTT consumer. | MQTT client library/config. | Mengubah topic/QoS/payload. |
| `TelemetryMapper` | Mapping DTO/domain/entity. | DTO, domain, entity. | Mengubah accumulated energy menjadi delta billing. |

## 13.4 Design Patterns

| Pattern | Penerapan | Alasan/batas |
|---|---|---|
| Repository | `TelemetryRepositoryPort` dan JPA adapter. | Memisahkan domain dari persistence. |
| Adapter | MQTT-03 ingress dan Registry HTTP client. | Mengisolasi external transport. |
| Mapper | DTO/domain/entity mapping. | Mencegah JPA entity keluar dari API. |
| Dependency Injection | Constructor injection. | Standar Spring backend. |
| Strategy/Policy | Measurement validation policy jika variasi PZEM sensor benar-benar membutuhkan aturan terpisah. | Jangan membuat beberapa validator tanpa kebutuhan sensor yang terbukti. |

## 13.5 DTO, Domain Model, Entity, Mapper

- Request/response DTO menggunakan Java class biasa, bukan record.
- API response DTO terpisah dari JPA entity.
- Domain model tidak memakai annotation JPA.
- Mapper mengatur konversi measurement values dan timestamp.
- Jangan mengekspos database primary key jika kontrak tidak membutuhkannya.
- Jangan expose internal AWS/MQTT metadata ke dashboard tanpa schema.
- Jangan menyertakan private key, certificate, raw UID, token, atau secret dalam DTO/log.

## 13.6 Transaction Boundary

- Satu valid telemetry record disimpan dalam satu transaksi lokal.
- Registry HTTP call dilakukan sebelum membuka transaksi database bila memungkinkan; hindari menahan DB transaction saat menunggu jaringan.
- Jika batch insert kelak dibutuhkan, ukuran batch harus dikonfigurasi dan diuji; tidak ditetapkan sekarang.
- Session snapshot handoff lintas service tidak boleh menjadi distributed transaction.
- Transactional Outbox tidak ditambahkan ke ERD tanpa keputusan baru.
- Duplicate/replay harus ditangani sesuai deduplication mechanism yang disetujui; database uniqueness strategy masih PENDING.

# 14. Security dan Privacy

1. `API-TEL-01` hanya tersedia bagi OWNER dan OPERATOR.
2. MQTT-03 diterima hanya dari device identity yang sah berdasarkan trust/authorization path yang disepakati.
3. Device mTLS X.509 tetap mengikuti Registry/device provisioning rules.
4. Telemetry Service tidak mengambil secret langsung dari AWS Secrets Manager.
5. AWS credentials untuk direct IoT client belum diasumsikan; bila dibutuhkan, resolved configuration berasal dari Spring Cloud Config.
6. Jangan log private key, certificate private material, password, token, raw RFID UID, atau full credential bundle.
7. Telemetry tidak membutuhkan raw RFID UID atau card hash.
8. Device ID, locker ID, station ID, dan session ID boleh dipakai sebagai context log dengan pembatasan cardinality jika digunakan pada metrics.
9. Telemetry payload tidak boleh otomatis di-log secara penuh.
10. API output hanya menyertakan field yang diperlukan untuk power curve.

# 15. Error Handling, Resilience, dan Recovery

| Kondisi | Expected handling |
|---|---|
| Invalid JSON/payload | Reject message, structured warning/error; no row insert. |
| Missing device context | No invented locker/station; record safe error outcome. |
| Device unknown | Reject telemetry as untrusted/unknown source; do not create Registry row. |
| Device revoked | Follow final telemetry acceptance policy; no normal operational ingestion unless policy permits diagnostic record. |
| Registry unavailable | Transient retry per standard; do not persist incomplete locker/station context as valid record. |
| Database unavailable | Do not report ingestion success; message replay/retry behavior follows transport buffer and idempotency strategy. |
| Numeric precision overflow | Reject record; no silent truncation. |
| Invalid recordedAt | Reject; do not replace with ingestion time. |
| Duplicate/replay | Deduplicate once an approved identity strategy exists; current schema gap is PENDING. |
| Meter reading reset/decrease | Mark as anomaly for billing handoff; do not produce negative session consumption. |
| MQTT disconnect | Device can buffer bounded telemetry and replay with original timestamp; data gap may remain. |
| API no measurement | Return `ERR_TELEMETRY_NOT_FOUND` per API Schema. |
| Session Service unavailable during snapshot handoff | Keep telemetry record; retry/forward policy and durable handoff mechanism are PENDING. |
| AWS observability unavailable | Application should continue its business function where safe; local logging behavior must not expose secrets. |

Retry follows the General PRD: maximum 3 initial attempts with exponential backoff only for transient failures. Do not retry malformed payload or business/security rejection.

# 16. Configuration dan Single Runtime Environment

Telemetry Service menggunakan satu runtime environment `development`. Developer-local execution dan Testcontainers merupakan mekanisme development/testing, bukan runtime environment terpisah.

## 16.1 Spring YAML

Contoh baseline:

```yaml
server:
  port: ${CAZKA_SERVER_PORT:8088}

spring:
  application:
    name: telemetry-service
  threads:
    virtual:
      enabled: true
  datasource:
    url: jdbc:postgresql://${CAZKA_POSTGRES_HOST:localhost}:${CAZKA_POSTGRES_PORT:5432}/${CAZKA_POSTGRES_DATABASE:cazka}
    username: ${CAZKA_POSTGRES_USERNAME}
    password: ${CAZKA_POSTGRES_PASSWORD}
    hikari:
      maximum-pool-size: 15
      minimum-idle: 5
      connection-timeout: 2000
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
```

Catatan:
- `CAZKA_POSTGRES_USERNAME` dan `CAZKA_POSTGRES_PASSWORD` adalah resolved secret properties yang diberikan Config Server.
- Telemetry Service tidak mengakses AWS Secrets Manager secara langsung.
- `aws.iot` properties hanya ditambahkan bila direct MQTT connection ownership untuk service ini disetujui.
- Jangan menambahkan AWS static access key ke YAML.
- `application.properties` tidak digunakan.

## 16.2 Configuration Ownership

| Property | Tujuan | Source |
|---|---|---|
| `CAZKA_SERVER_PORT` | Port default `8088` | YAML/Config Server |
| `spring.application.name` | `telemetry-service` | YAML |
| `CAZKA_POSTGRES_HOST` | PostgreSQL host | Config Server YAML |
| `CAZKA_POSTGRES_PORT` | PostgreSQL port, default 5432 | Config Server YAML |
| `CAZKA_POSTGRES_DATABASE` | Database name `cazka` | Config Server YAML |
| `CAZKA_POSTGRES_USERNAME` | DB username | AWS Secrets Manager melalui Config Server |
| `CAZKA_POSTGRES_PASSWORD` | DB password | AWS Secrets Manager melalui Config Server |
| HTTP connect/read timeout | Registry and future Session calls | Config Server YAML; exact values ikut timeout convention |
| MQTT endpoint/client properties | MQTT-03 consumer configuration | PENDING direct consumer ownership |
| `CAZKA_AWS_REGION` | AWS region jika direct AWS IoT integration diperlukan | Config Server YAML |

# 17. Logging, Metrics, Tracing, dan Observability

Implementasi log menggunakan Logback + SLF4J dengan structured JSON, `logback-spring.xml`, dan MDC.

## 17.1 Operation Logging Map

| Operation | Success | Rejection/failure | Safe context |
|---|---|---|---|
| `TELEMETRY_INGEST` | DEBUG untuk volume normal; INFO untuk baseline/final snapshot | WARN untuk invalid payload/device; ERROR untuk database/adapter failure | requestId/traceId, deviceId, lockerId, stationId, sessionId, readingType, outcome |
| `DEVICE_CONTEXT_RESOLVE` | DEBUG | WARN untuk unknown/revoked; ERROR untuk Registry unavailable | deviceId, outcome, errorCode |
| `TELEMETRY_PERSIST` | DEBUG | ERROR untuk persistence failure | deviceId, sessionId, readingType, recordedAt |
| `POWER_CURVE_QUERY` | INFO/DEBUG sesuai volume | WARN untuk no data; ERROR untuk DB/query failure | requestId, sessionId, dataPointCount, durationMs |
| `ENERGY_SNAPSHOT_FORWARD` | INFO saat contract final tersedia | WARN/ERROR sesuai retry/failure | sessionId, deviceId, readingType, timestamp |

Jangan log seluruh payload, credentials, private keys, raw UID, atau measurement batch yang besar.

## 17.2 Metrics

Micrometer metrics yang direkomendasikan:
- `cazka_telemetry_messages_received_total`
- `cazka_telemetry_messages_accepted_total`
- `cazka_telemetry_messages_rejected_total`
- `cazka_telemetry_persist_duration`
- `cazka_telemetry_registry_lookup_failures_total`
- `cazka_telemetry_duplicate_or_replay_total` setelah dedup strategy final
- `cazka_telemetry_power_curve_query_duration`
- `cazka_telemetry_power_curve_points_returned`
- `cazka_telemetry_energy_snapshot_forward_failures_total` setelah handoff contract tersedia

Hindari session UUID/device UUID sebagai metrics labels karena high cardinality. Gunakan labels terbatas seperti `outcome`, `reading_type`, dan `error_category`.

## 17.3 Tracing

- Gunakan OpenTelemetry untuk HTTP API dan external calls.
- Propagate `X-Request-Id`, `traceId`, dan `spanId` bila tersedia.
- Stable span names: `telemetry.ingest`, `telemetry.resolve-device-context`, `telemetry.persist`, `telemetry.power-curve-query`, `telemetry.forward-energy-snapshot`.
- AWS observability backend: CloudWatch Logs, CloudWatch Metrics, AWS X-Ray melalui CloudWatch Transaction Search, CloudWatch Agent sebagai collector.
- Retention, alert thresholds, SLO, RTO, dan RPO mengikuti PENDING pada General PRD.

# 18. Non-Functional Requirements

| ID | Kategori | Requirement | Validasi |
|---|---|---|---|
| TEL-NFR-01 | Integrity | Setiap measurement valid disimpan tanpa perubahan numeric/timestamp yang tidak disetujui. | Contract/integration tests. |
| TEL-NFR-02 | Traceability | Device/locker/station/session/readingType/recordedAt dapat ditelusuri. | Database query and log tests. |
| TEL-NFR-03 | Energy safety | Telemetry periodik tidak menjadi billing sum. | Billing reconciliation tests. |
| TEL-NFR-04 | Resilience | Disconnect/replay tidak mengubah original recordedAt. | MQTT disconnect/replay test. |
| TEL-NFR-05 | Security | MQTT input berasal dari identity yang diotorisasi dan API dibatasi OWNER/OPERATOR. | Security/contract tests. |
| TEL-NFR-06 | Maintainability | Domain tidak bergantung pada MQTT/JPA/Spring. | Architecture review. |
| TEL-NFR-07 | Observability | Ingestion/query failure dapat ditelusuri melalui logs/metrics/traces. | Observability verification. |
| TEL-NFR-08 | Performance | API power curve dan ingestion harus diuji pada ukuran data aktual. | Load test; numeric target PENDING. |
| TEL-NFR-09 | Data retention | Data lama tidak dihapus tanpa policy yang disetujui. | Operational/data review. |

Numeric throughput, latency, retention, maximum points per API, and recovery targets belum ditentukan.

# 19. Testing Strategy dan Test Matrix

## 19.1 Unit Tests

Tools: JUnit 5 + Mockito.

Cakupan:
- Measurement field validation.
- Numeric precision/range validation.
- `reading_type` validation.
- Original timestamp preservation.
- Session association mapping.
- Energy accumulated reading semantics.
- Power curve sort ordering.
- Invalid meter/reset anomaly handling.
- Error mapping.

Contoh nama:
- `IngestTelemetryUseCaseTest`
- `ValidateTelemetryMeasurementTest`
- `GetSessionPowerCurveUseCaseTest`
- `TelemetryMapperTest`
- `EnergySnapshotValidationTest`

## 19.2 Integration Tests

Tools: Spring Boot Test + Testcontainers PostgreSQL 18.

Cakupan:
- Manual SQL schema untuk `device_telemetries`.
- JPA mapping dan numeric precision.
- Semua index dari ERD v0.4.
- Insert/query telemetry.
- Query `session_id` + `recorded_at`.
- Multiple reading types.
- Invalid numeric values dan DB constraints.
- Database unavailable/rollback.
- Large data query behavior.

## 19.3 MQTT Contract Tests

Berdasarkan MQTT-03:
- Topic `chargelocker/v1/up/{device_id}/telemetry`.
- Direction ESP32 → Backend.
- QoS 0.
- Non-retained.
- Payload contains agreed voltage/current/power/accumulated energy/timestamp fields.
- Session association bila tersedia.
- Numeric parsing dan timestamp parsing.
- Invalid/missing fields.
- Reconnect/replay preserving original timestamp.
- Duplicate/replayed message handling setelah dedup scheme disepakati.

Jangan menguji atau mengimplementasikan `FULL_BATTERY`, `NO_LOAD`, threshold, grace period, atau relay cut-off.

## 19.4 API Contract Tests

`API-TEL-01`:
- Valid session with measurements.
- Valid session with no measurements → `ERR_TELEMETRY_NOT_FOUND`.
- Invalid/malformed UUID path.
- Unauthorized caller.
- OWNER/OPERATOR authorization.
- Data points ordered by `recorded_at`.
- Response schema no longer includes threshold fields after API Schema reconciliation.
- UTC timestamp serialization setelah response schema diperbarui.

`API-TEL-02` dan `API-TEL-03` harus dipastikan tidak tersedia sebagai active endpoint.

## 19.5 Hardware Integration Tests

Gunakan perangkat nyata:
- ESP32.
- PZEM-004T.
- Relay dan door sensor untuk memverifikasi konteks relay ON/baseline.
- MQTT connection melalui jalur yang disetujui.

Test:
- Read voltage/current/power/accumulated energy.
- Baseline ketika relay benar-benar ON.
- Final reading saat Tap Out.
- Meter read unavailable.
- Meter reset/power-cycle.
- Final accumulated meter lebih kecil dari initial.
- Physical resolution/step sesuai varian PZEM aktual.
- Timestamp asli tetap benar saat buffer/replay.
- Door-open relay cut-off tetap berjalan lokal; Telemetry tidak mengendalikan safety.

Pengujian AC dilakukan personel kompeten dengan electrical protection dan enclosure sesuai.

## 19.6 Required Scenarios Affecting Telemetry

| Test ID | Scenario | Expected result |
|---|---|---|
| TEL-IT-01 | Periodic telemetry valid | Measurement tersimpan sebagai `PERIODIC`. |
| TEL-IT-02 | Relay benar-benar ON, baseline valid | Measurement dapat ditandai `ENERGY_BASELINE`; Session handoff menunggu contract final. |
| TEL-IT-03 | Final meter pada Tap Out | Measurement dapat ditandai `ENERGY_FINAL`; Session handoff menunggu contract final. |
| TEL-IT-04 | `currentEnergyWh` pada Tap In | Tidak dipakai sebagai baseline billing. |
| TEL-IT-05 | Duplicate/replay message | Timestamp asli tetap sama; dedup outcome mengikuti scheme setelah final. |
| TEL-IT-06 | MQTT disconnect/reconnect | Bounded buffer/replay mempertahankan original recordedAt. |
| TEL-IT-07 | Payload invalid/missing fields | Reject message; no partial database row. |
| TEL-IT-08 | Unknown device | No fabricated locker/station references. |
| TEL-IT-09 | Device revoked | Apply approved device acceptance policy; currently pending. |
| TEL-IT-10 | Meter unavailable/reset/final < initial | Invalid reading tidak digunakan sebagai billing snapshot; pemeriksaan manual. |
| TEL-IT-11 | API power curve valid | Data point tersusun berdasarkan recordedAt. |
| TEL-IT-12 | Power curve empty | `ERR_TELEMETRY_NOT_FOUND`. |
| TEL-IT-13 | Service/database restart | Data yang committed tetap tersedia; replay tidak mengubah original timestamps. |
| TEL-IT-14 | Threshold API check | API-TEL-02/03 tidak aktif; no threshold behavior. |

## 19.7 Test Data and Environment

- Hanya satu runtime environment `development`.
- Test menggunakan PostgreSQL Testcontainers dan fixture terisolasi.
- Gunakan device identity dan certificate khusus test bila hardware/MQTT integration membutuhkan resource tersebut.
- Jangan menggunakan secret/device certificate private key live.
- Jangan menggunakan production data atau raw customer identifiers.
- Tidak ada minimum code coverage percentage yang ditetapkan.

# 20. Acceptance Criteria dan Definition of Done

Telemetry Service dianggap memenuhi PRD bila:

1. Tabel `device_telemetries` sesuai ERD v0.4.
2. MQTT-03 diterima lewat transport/consumer path yang sudah difinalisasi.
3. Valid telemetry tersimpan lengkap dengan device/locker/station/session reference yang tersedia.
4. Original `recorded_at` dipertahankan.
5. `reading_type` dibedakan menjadi `PERIODIC`, `ENERGY_BASELINE`, `ENERGY_FINAL` sesuai contract.
6. `API-TEL-01` berjalan sesuai API Schema yang telah direkonsiliasi.
7. Threshold fields/API dan FULL_BATTERY/NO_LOAD tidak aktif.
8. Telemetry periodik tidak dijumlahkan untuk billing.
9. Initial/final meter invalid tidak digunakan untuk billing.
10. Tidak ada akses langsung ke tabel Registry atau Session.
11. Manual SQL migration direview dan dicatat.
12. YAML dan Spring Cloud Config Client digunakan sesuai baseline.
13. DTO Java menggunakan class biasa, bukan record.
14. Logback structured JSON, MDC, metrics, dan tracing diterapkan.
15. Unit/integration/MQTT/API/hardware tests yang relevan lulus.
16. Pending contracts yang menghalangi integrasi baseline/final dan deduplication disepakati sebelum fitur terkait dianggap selesai.

# 21. Risks, Assumptions, dan Constraints

| ID | Risiko/asumsi | Dampak | Mitigasi | Status |
|---|---|---|---|---|
| TEL-R01 | MQTT-03 consumer/connection ownership belum dinyatakan final. | Telemetry dapat tidak diterima atau diterima dua consumer. | Tetapkan direct subscriber atau backend ingress owner. | PENDING |
| TEL-R02 | MQTT-03 payload exact field names belum direkonsiliasi dalam API/contract artifact. | Parser firmware/backend tidak kompatibel. | Finalisasi payload schema. | PENDING |
| TEL-R03 | ERD tidak punya message ID/sequence. | Duplicate/replay dedup sulit. | Putuskan dedup strategy lalu update MQTT/ERD bila perlu. | PENDING |
| TEL-R04 | Baseline/final handoff ke Session belum punya internal API. | Session billing snapshots tidak terisi. | Finalisasi internal contract tanpa DB sharing. | PENDING |
| TEL-R05 | API power curve masih memuat threshold fields lama. | UI/implementation bisa menghidupkan fitur dropped. | Reconcile API Schema dan hapus field. | PENDING |
| TEL-R06 | `energy_wh` adalah accumulated reading. | Salah interpretasi menjadi interval usage atau dijumlahkan untuk billing. | Dokumentasikan accumulated semantics dan test. | Control required |
| TEL-R07 | PZEM resolution tergantung varian hardware. | Decimal DB dapat memberi kesan presisi palsu. | Verifikasi modul aktual di hardware test. | Test required |
| TEL-R08 | Volume telemetry meningkat seiring waktu. | Query power curve/DB storage dapat melambat. | Ukur volume aktual; retention/partition policy masih pending. | PENDING |
| TEL-R09 | Database satu fisik dipakai seluruh service. | Query silang dapat merusak ownership boundary. | DB role/grant least privilege; detail final pending. | PENDING |

# 22. Pending Decisions

| ID | Decision needed | Why needed | Blocks |
|---|---|---|---|
| TEL-P01 | MQTT-03 direct consumer ownership | Menentukan apakah Telemetry connect langsung ke AWS IoT atau menerima forwarded message. | Runtime ingestion |
| TEL-P02 | Exact MQTT-03 JSON payload schema | Field names, readingType, timestamp format, sessionId. | Parser/firmware integration |
| TEL-P03 | Message identity/sequence/dedup strategy | Replay dari bounded device buffer dan duplicate safety. | Reliable ingestion |
| TEL-P04 | Baseline/final snapshot handoff API ke Session | Mengisi charging_sessions initial/final fields tanpa shared DB access. | Billing/session integration |
| TEL-P05 | API-TEL-01 response schema reconciliation | Remove threshold fields, timestamp UTC, readingType exposure. | Dashboard contract |
| TEL-P06 | Device REVOKED/OOS telemetry acceptance policy | Monitoring/diagnostic vs operational telemetry. | Ingestion authorization |
| TEL-P07 | Session ID validation contract | Menjaga logical session reference tanpa direct DB read. | Referential validation |
| TEL-P08 | Telemetry retention/partitioning strategy | Storage growth dan query performance. | Long-running data management |
| TEL-P09 | API pagination/downsampling/maximum point policy | Power curve response size. | Large-session query |
| TEL-P10 | Numeric sensor range/future timestamp tolerance | Avoid reject valid PZEM values or accept impossible values. | Strict payload validation |
| TEL-P11 | DB role/grant for Telemetry table | Least-privilege shared database access. | Database security |
| TEL-P12 | Analytics telemetry/energy data contract | Analytics energy trends may need aggregated source. | Cross-service energy analytics |

# 23. Reconciliation dan Change Impact

| Source artifact | Current issue | Required action | Affected component |
|---|---|---|---|
| API Schema `API-TEL-01` | Response contains `minCurrentThresholdA` and `isBelowThreshold`. | Remove threshold-related response fields. | Dashboard, Telemetry |
| API Schema `API-TEL-01` | `recordedAtWib` example uses Jakarta offset in backend response. | Align backend timestamp with ISO 8601 UTC; frontend renders Asia/Jakarta. | Dashboard, Telemetry |
| API Schema `API-TEL-01` | `readingType` not exposed although ERD has it. | Decide whether response should expose it; do not add silently. | Dashboard, Telemetry |
| API Schema `API-TEL-02` | GET threshold endpoint. | Mark removed/DROPPED. | Dashboard, Telemetry |
| API Schema `API-TEL-03` | PUT threshold endpoint. | Mark removed/DROPPED. | Dashboard, Telemetry |
| MQTT Catalog MQTT-03 | Exact field names/readingType/message identity need confirmation. | Finalize payload contract; no topic/QoS change. | ESP32, Telemetry, Integration Test |
| ERD v0.4 | Single `device_telemetries` table with `reading_type` and indexes. | Keep table; dedup changes need ERD approval. | Telemetry |
| Enum Catalog | Old LoadStatus FULL_BATTERY/NO_LOAD may remain in historic text. | Mark inactive/remove from active catalog. | Telemetry, Session, Dashboard |
| Session Service PRD | Session owns initial/final meter snapshots but handoff contract pending. | Define internal contract and update both PRDs/API artifacts. | Telemetry, Session, Core |
| Integration Test PRD | MQTT replay/dedup and physical meter accuracy required. | Map final contract fields and hardware tests. | Integration Test, ESP32 |

# 24. Glossary

| Istilah | Definisi |
|---|---|
| Telemetry | Pengukuran listrik dari ESP32/PZEM. |
| Accumulated energy | Pembacaan total energi kumulatif dari energy meter. |
| Periodic reading | Sampel pengukuran periodik untuk monitoring/power curve. |
| Energy baseline | Accumulated meter reading saat relay benar-benar ON. |
| Energy final | Accumulated meter reading saat Tap Out. |
| Reading type | Klasifikasi PERIODIC, ENERGY_BASELINE, ENERGY_FINAL. |
| Power curve | Grafik time-series voltage/current/power/energy per session. |
| Recorded timestamp | Waktu asli sensor mengambil pembacaan, bukan waktu backend menerima pesan. |
| Replay | Pengiriman ulang data yang sebelumnya dibuffer device setelah koneksi pulih. |
| QoS 0 | MQTT delivery level sesuai catalog MQTT-03; tidak memiliki protocol acknowledgment delivery. |

# 25. Review Notes

1. PRD ini menggunakan General & Engineering PRD v1.1, API Schema, ERD v0.4, Enum Catalog, dan MQTT Catalog.
2. Telemetry Service memiliki satu tabel bisnis `device_telemetries`.
3. Satu PostgreSQL database `cazka` digunakan seluruh service; ownership tabel tetap dibatasi.
4. MQTT-03 adalah jalur telemetry ESP32 → Backend dengan QoS 0 dan non-retained.
5. `energy_wh` adalah accumulated meter reading, bukan nilai delta interval.
6. Billing hanya menggunakan initial/final meter snapshots yang tervalidasi di Session Service.
7. API-TEL-02/03 dan semua current threshold/battery-full features DROPPED.
8. Handoff snapshot baseline/final, MQTT consumer ownership, exact MQTT payload fields, dan replay deduplication tetap PENDING.
9. Status dokumen adalah Draft for Review sampai pending decisions yang menghalangi integrasi difinalisasi.
