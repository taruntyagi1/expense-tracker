package com.personal.expenses.utils;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

public final class Money {
    private Money() {}
    public static String format(long paise) {
        NumberFormat f=NumberFormat.getCurrencyInstance(new Locale("en","IN"));
        f.setCurrency(Currency.getInstance("INR")); f.setMinimumFractionDigits(2); f.setMaximumFractionDigits(2);
        return f.format(paise / 100.0);
    }
}
