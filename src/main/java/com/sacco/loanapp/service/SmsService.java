
package com.sacco.loanapp.service;

import org.springframework.stereotype.Service;

@Service
public class SmsService {

    public void sendSms(String phone, String message) {
        // Africa's Talking SDK here
        System.out.println("SMS to " + phone + ": " + message);
    }
}
