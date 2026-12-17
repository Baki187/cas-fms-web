-- Revizyon bildirimi "Revizyon talebi: {görev adı} — {not}" biçimindedir (REQ-NOTIF-01).
-- Görev adı en fazla 100, not en fazla 500 karakter → mesaj 620 karaktere kadar çıkabilir; 500 yetmez.
ALTER TABLE notification ALTER COLUMN message TYPE VARCHAR(1000);
