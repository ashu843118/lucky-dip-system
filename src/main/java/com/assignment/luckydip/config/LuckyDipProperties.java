package com.assignment.luckydip.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "lucky-dip")
public class LuckyDipProperties {

    private String aadhaarSalt = "change-this-secret-salt";
    private int paymentExpiryMinutes = 5;
}
