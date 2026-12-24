package com.casfms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import com.casfms.domain.Notification;
import com.casfms.domain.User;
import com.casfms.repository.NotificationRepository;
import com.casfms.repository.UserRepository;

/** Integration test: bildirimlerin sayfalanması ve filtrelenmesi (REQ-NOTIF-02). */
@Tag("REQ-NOTIF-02")
class NotificationPageIT extends ApiTestSupport {

    @Autowired private NotificationRepository notificationRepository;
    @Autowired private UserRepository userRepository;

    private MockHttpSession pilot;

    /** Pilota 25 bildirim: ilk 10'u okunmuş, sonraki 15'i okunmamış. Başka kullanıcıya 1 bildirim. */
    @BeforeEach
    void setUp() throws Exception {
        for (int i = 1; i <= 25; i++) {
            save(PILOT, "Bildirim " + i, i <= 10);
        }
        save(PLANNER, "Başkasının bildirimi", false);
        pilot = sessionOf(PILOT);
    }

    private void save(String serviceNumber, String message, boolean read) {
        User recipient = userRepository.findByServiceNumber(serviceNumber).orElseThrow();
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setMessage(message);
        notification.setRead(read);
        notificationRepository.save(notification);
    }

    private ResultActions list(String query) throws Exception {
        return mockMvc.perform(get("/api/notifications" + query).session(pilot));
    }

    @Test
    @DisplayName("REQ-NOTIF-02: 25 bildirim → ilk sayfada 20, ikinci sayfada 5 kayıt, yeniden eskiye")
    void pages() throws Exception {
        // 25 kayıt / sayfa boyu 20 → 2 sayfa: 25..6 ve 5..1
        list("?page=0&size=20")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items.length()").value(20))
            .andExpect(jsonPath("$.items[0].message").value("Bildirim 25"))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(25))
            .andExpect(jsonPath("$.totalPages").value(2));
        list("?page=1&size=20")
            .andExpect(jsonPath("$.items.length()").value(5))
            .andExpect(jsonPath("$.items[0].message").value("Bildirim 5"))
            .andExpect(jsonPath("$.items[4].message").value("Bildirim 1"));
    }

    @Test
    @DisplayName("REQ-NOTIF-02: Parametresiz istek ilk 20 kaydı döner")
    void defaults() throws Exception {
        list("").andExpect(jsonPath("$.items.length()").value(20)).andExpect(jsonPath("$.page").value(0));
    }

    @Test
    @DisplayName("REQ-NOTIF-02: read=false yalnızca okunmamışları (15), read=true yalnızca okunmuşları (10) döner")
    void readFilter() throws Exception {
        list("?read=false")
            .andExpect(jsonPath("$.totalElements").value(15))
            .andExpect(jsonPath("$.items.length()").value(15))
            .andExpect(jsonPath("$.items[?(@.read == true)]").isEmpty());
        list("?read=true")
            .andExpect(jsonPath("$.totalElements").value(10))
            .andExpect(jsonPath("$.items.length()").value(10))
            .andExpect(jsonPath("$.items[?(@.read == false)]").isEmpty());
    }

    @ParameterizedTest(name = "{0} → 400")
    @ValueSource(strings = {"?page=-1", "?size=0", "?size=101", "?read=belki"})
    @DisplayName("REQ-NOTIF-02: Geçersiz sayfa, boyut veya filtre → 400")
    void invalidParameters(String query) throws Exception {
        list(query).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Geçersiz istek"));
    }
}
