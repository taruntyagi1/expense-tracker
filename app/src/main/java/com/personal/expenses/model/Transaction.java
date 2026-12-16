package com.personal.expenses.model;

public class Transaction {
    public long id, amountPaise, timestamp;
    public String type="DEBIT", status="SUCCESS", counterparty="", category="Other", sourceApp="Manual", sourceType="MANUAL", referenceId="", notes="";
    public boolean selfTransfer, needsReview, categoryManual;
    public Transaction() {}
    public Transaction(long amount, String type, String person, String category, String app, long when) { this.amountPaise=amount; this.type=type; this.counterparty=person; this.category=category; this.sourceApp=app; this.timestamp=when; }
}
