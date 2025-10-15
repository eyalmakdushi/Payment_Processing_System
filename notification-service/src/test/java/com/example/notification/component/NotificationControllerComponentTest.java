package com.example.notification.component;

import com.example.notification.model.NotificationResponse;
import com.example.notification.model.NotificationStatisticsResponse;
import com.example.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = com.example.notification.controller.NotificationController.class)
@AutoConfigureMockMvc
class NotificationControllerComponentTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private com.example.notification.service.NotificationService notificationService;

    @Test
    void getByPayment_returnsList() throws Exception {
        NotificationResponse r = NotificationResponse.builder()
                .notificationId("N1")
                .paymentId("P1")
                .accountId("A1")
                .type("PAYMENT_COMPLETED")
                .channel("EMAIL")
                .createdAt(Instant.now())
                .build();
        when(notificationService.getNotificationsByPaymentId("P1")).thenReturn(List.of(r));

        mockMvc.perform(get("/notifications/payment/{paymentId}", "P1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].paymentId", is("P1")));
    }

    @Test
    void getStatistics_returns200() throws Exception {
        NotificationStatisticsResponse stats = NotificationStatisticsResponse.builder()
                .accountId("A1")
                .period("DAILY")
                .periodStart(Instant.now())
                .periodEnd(Instant.now())
                .totalNotifications(4)
                .sentNotifications(3)
                .failedNotifications(1)
                .emailNotifications(2)
                .smsNotifications(2)
                .build();
        when(notificationService.getStatistics(eq("A1"), eq("DAILY"), any())).thenReturn(stats);

        mockMvc.perform(get("/notifications/account/{accountId}/statistics", "A1")
                        .param("period", "DAILY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalNotifications", is(4)))
                .andExpect(jsonPath("$.sentNotifications", is(3)));
    }
}


