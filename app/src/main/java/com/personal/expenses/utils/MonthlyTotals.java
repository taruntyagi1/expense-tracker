package com.personal.expenses.utils;
import com.personal.expenses.model.Transaction;import java.util.*;

/** Cash movement totals for the dashboard: refunds are incoming cash, and own-account moves are excluded. */
public final class MonthlyTotals {
    private MonthlyTotals(){}
    public static long[] calculate(Iterable<Transaction> txs,long start,long end){long income=0,spent=0,count=0;for(Transaction t:txs){if(t.timestamp<start||t.timestamp>=end||t.selfTransfer||!"SUCCESS".equals(t.status))continue;count++;if("CREDIT".equals(t.type)||"REFUND".equals(t.type))income+=t.amountPaise;else if("DEBIT".equals(t.type))spent+=t.amountPaise;}return new long[]{income,spent,count};}
}
