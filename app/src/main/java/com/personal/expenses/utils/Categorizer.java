package com.personal.expenses.utils;

import java.util.Locale;

public final class Categorizer {
    private Categorizer() {}
    public static String categoryFor(String merchant) {
        String s=merchant==null?"":merchant.toLowerCase(Locale.ROOT);
        if(has(s,"swiggy","zomato","restaurant","cafe","dominos","pizza","food")) return "Food and dining";
        if(has(s,"grocery","grofers","blinkit","zepto","bigbasket","supermarket")) return "Groceries";
        if(has(s,"amazon","flipkart","myntra","shopping","ajio")) return "Shopping";
        if(has(s,"makemytrip","goibibo","irctc","air india","indigo","hotel")) return "Travel";
        if(has(s,"uber","ola","rapido","metro","taxi")) return "Transport";
        if(has(s,"netflix","spotify","movie","bookmyshow","prime video")) return "Entertainment";
        if(has(s,"electricity","bescom","water bill","gas bill","airtel","jio","broadband")) return "Bills and utilities";
        if(has(s,"hospital","pharmacy","apollo","medplus","clinic")) return "Health";
        if(has(s,"school","college","university","education","tuition")) return "Education";
        if(has(s,"rent","landlord")) return "Rent";
        if(has(s,"subscription","membership")) return "Subscriptions";
        if(has(s,"salary","payroll")) return "Salary";
        if(has(s,"transfer","upi/")) return "Personal transfers";
        return "Other";
    }
    private static boolean has(String s,String... words){for(String w:words)if(s.contains(w))return true;return false;}
}
