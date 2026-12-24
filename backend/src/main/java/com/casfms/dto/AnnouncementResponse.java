package com.casfms.dto;

/** Sistem duyurusu (REQ-SYS-01). Duyuru aktif değilse metin boştur. */
public record AnnouncementResponse(String text) {
}
