package com.travel.scheduler;

import com.travel.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PaymentScheduler {

    @Autowired
    private PaymentService paymentService;

    @Scheduled(fixedRate = 60000)
    public void cancelExpiredPayments() {
        paymentService.cancelExpiredOrders();
    }
}
