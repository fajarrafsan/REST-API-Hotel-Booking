package com.roomly.invoice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "invoice")
public class InvoiceProperties {

    private String numberPrefix = "INV";

    private int numberPadding = 4;
}
