# KK1 and KK2 archive · 2 December 2026

Use **cohort-analysis.zip** for research. It contains all 50 invitations from the MAIN cohort **3DMKleinklasse**, their recorded interactions and private forms, and the material each participant received. It can be analyzed offline. **database-recovery.zip** is a separate, full logical backup of the attached Heroku JawsDB instance, including other datasets and operational tables. Keep recovery access restricted to people responsible for the database.

| File | Contents |
|---|---|
| [cohort-analysis.zip](cohort-analysis.zip) | Original operator JSON and assessment CSV, wave index, analysis tables, v7 materials and interface, coding documents, original wave findings, surviving router sample, collection metadata, offline replay script and per-member hashes. |
| [database-recovery.zip](database-recovery.zip) | A fresh consistent MySQL dump containing schema and data, table counts, capture times and hashes. Restore only into a newly created empty database. The archive was tested with a full local restore. |
| [verification.json](verification.json) | SHA-256 and size of both ZIPs, coverage counts, source revisions, restore checks and independent archive checks. |

## Open and analyze

1. Open the research ZIP with **7-Zip** or another reader supporting WinZip AES-256. Its password is in `%LOCALAPPDATA%\Prometheus\ArchiveKeys\experiment_02_12\cohort-analysis.key` under the Windows user who created the archive. The recovery ZIP has its own `database-recovery.key` in the same user-restricted folder. The keys are portable and stored separately from these files.
2. Extract the research archive into a restricted working directory. Read `analysis/data-dictionary.md`, then open `tables/attempt-index.csv` for task, consent, inferred wave, stage and ending. Join other tables on `attemptId`. `exports/cohort.json` is the verbatim reference; it retains private text, timestamps, receipts, canonical events and saved agreements. Invite credentials are unnecessary for analysis.
3. From the extracted directory run `python analysis/replay.py` with Python 3.9 or later. It reproduces `analysis/wave-summary.json` offline using the standard library. For human coding, use the frozen materials, submitted predictions and the communication and execution evidence for the same attempt.
4. To keep an independent copy before resetting the live system, copy this directory to approved restricted storage and save the two key files separately in the study's password manager or key vault. Compare the copied ZIP hashes with `verification.json`. On Windows, run `Get-FileHash -Algorithm SHA256 *.zip` in the copied directory. Retain the ability to locate exported records by attempt or participant ID if a deletion request is received.

## Wave membership

Both waves used **hri-text-v7** and shared one database cohort. The wave index records the inference from consent time on 2 December in Europe/Zurich. The original export retains the UTC timestamps.

| Group | Invitations / attempts | Accepted an initial agreement | Submitted post questionnaire |
|---|---:|---:|---:|
| KK1 · 14:15–14:25 | 20 | 14 | 20 |
| KK2 · 16:02–16:08 | 13 | 11 | 12 |
| Between windows · 14:58 | 1 | 0 | 1 |
| No recorded consent | 16 | 0 | 0 |

One KK2 participant withdrew. The archive preserves the session status and previously saved evidence. For wave comparisons, use the 33 in-window consents. The intermediate case and the 16 unused invitations retain their own classifications.

## Coverage and verification

Data were collected on 2 December and archived on 3 December 2026. The research export was obtained around 06:42 Europe/Zurich. The acquisition build was `f57c1564d3f5cb2bcee02626639ee39e083c51e4`. The later build that generated the export was `bc3e6e0e723058f0b7cee1da589c8115ab644cfe`. The archive records both versions. Newer computed fields should be interpreted using the historical v7 instruments.

The cohort archive reconciled with the locally restored backup across **9,193 journal records, 4,127 request receipts, 196 saved forms, 623 answer items and 27 acceptance snapshots**. The original CSV contains 639 rows including one placeholder for each of 16 attempts without answers. The application reported zero unresolved receipts and no manifest issues. The full restore reproduced the row counts of all **29 database tables**, totaling 36,825 rows across the instance.

The 582 retained router entries cover study paths only from **16:49 to 17:29 local time** on 2 December. They cannot describe all of either wave. Use the participant-linked browser and server records for the comparison. Camera data consist of recorded detector observations; the study did not record raw audio or video.
