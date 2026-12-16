package com.personal.expenses.utils;
import com.personal.expenses.model.Transaction;

public final class DuplicateMatcher {
    private DuplicateMatcher(){}
    public static boolean same(Transaction a,Transaction b){if(a.referenceId!=null&&!a.referenceId.isEmpty()&&b.referenceId!=null&&!b.referenceId.isEmpty())return a.referenceId.equalsIgnoreCase(b.referenceId);if(a.amountPaise!=b.amountPaise||!a.type.equals(b.type)||Math.abs(a.timestamp-b.timestamp)>10*60*1000L)return false;String x=norm(a.counterparty),y=norm(b.counterparty);if(x.isEmpty()||y.isEmpty())return false;return x.equals(y);}
    private static String norm(String s){return s==null?"":s.trim().toLowerCase(java.util.Locale.ROOT);}
}
