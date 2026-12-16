package com.personal.expenses.parser;

import com.personal.expenses.model.Transaction;
import com.personal.expenses.utils.Categorizer;
import java.text.*;
import java.util.*;
import java.util.regex.*;

/** Parsers deliberately require explicit success language and a recognizable amount. */
public final class PaymentParser {
    private static final Pattern AMOUNT=Pattern.compile("(?i)(?:₹|rs\\.?\\s*|INR\\s*)([0-9,]+(?:\\.[0-9]{1,2})?)|([0-9,]+(?:\\.[0-9]{1,2})?)\\s*(?:INR|rupees)");
    private static final Pattern REF=Pattern.compile("(?i)(?:UTR|UPI\\s*(?:ref(?:erence)?|ID)|transaction\\s*id|txn\\s*id)\\s*[:#-]?\\s*([A-Z0-9]{8,})");
    private static final Pattern PERSON=Pattern.compile("(?i)(?:to|from|paid to|received from|sent to|credited by)\\s+([\\p{L}][\\p{L} .'-]{1,50}?)(?=\\s+(?:on|at|via|using|ref|upi|₹|rs\\.?|\\d)|[.,;]|$)");
    private static final Pattern GPAY_SUCCESS=Pattern.compile("(?i)(?:you paid|\\bpaid\\b|\\bsent\\b|payment successful|paid successfully|received|credited|debited|refund|reversed|completed)");
    private static final Pattern PHONEPE_SUCCESS=Pattern.compile("(?i)(?:payment successful|successfully paid|\\bpaid\\b|\\bsent\\b|received|credited|debited|refund|reversed|completed)");
    private static final Pattern PAYTM_SUCCESS=Pattern.compile("(?i)(?:payment successful|paid successfully|\\bpaid\\b|money received|credited|debited|refund|reversed|completed)");
    private static final Pattern BHIM_SUCCESS=Pattern.compile("(?i)(?:transaction successful|payment successful|sent successfully|\\bpaid\\b|\\bsent\\b|received|credited|debited|refund|reversed|completed)");
    private static final Pattern KOTAK_SUCCESS=Pattern.compile("(?i)(?:debited|credited|upi.{0,24}successful|payment.{0,24}successful|refund|reversed|transfer.{0,24}successful|completed)");
    private static final Pattern MOBIKWIK_SUCCESS=Pattern.compile("(?i)(?:paid|payment.{0,24}successful|successfully|received|credited|debited|wallet.{0,24}(?:loaded|added|credited)|refund|reversed|completed)");
    private static final Pattern IDFC_SUCCESS=Pattern.compile("(?i)(?:debited|credited|upi.{0,24}successful|payment.{0,24}successful|refund|reversed|transfer.{0,24}successful|completed)");
    private static final Pattern PAYMENT_SUCCESS=Pattern.compile("(?i)(?:payment|transaction).{0,24}successful|successfully.{0,24}paid");
    private static final Pattern EXPLICIT_DEBIT=Pattern.compile("(?i)\\b(?:paid|sent|debited|withdrawn|deducted)\\b");
    private PaymentParser() {}
    public static Transaction parse(String packageName,String title,String body,long postedAt) {
        String app=appName(packageName); if(app==null)return null;
        String all=((title==null?"":title)+" "+(body==null?"":body)).trim();
        String l=all.toLowerCase(Locale.ROOT);
        if(l.isEmpty() || containsAny(l,"otp","one time password","payment request","collect request","requested you to pay","pending","processing","failed","declined","unsuccessful","promotional","cashback offer","scratch card","reminder")) return null;
        Pattern appSuccess=successPattern(app);
        if(!appSuccess.matcher(all).find())return null;
        boolean credit=containsAny(l,"received","credited","added to your account","money from","refund","reversed","deposit successful");
        boolean explicitDebit=EXPLICIT_DEBIT.matcher(all).find();
        boolean debit=explicitDebit||(!credit&&PAYMENT_SUCCESS.matcher(all).find());
        if(!containsAny(l,"success","successful","received","credited","paid","sent","debited","refund","reversed","completed","loaded","added")) return null;
        boolean ambiguousWallet=app.equals("MobiKwik")&&containsAny(l,"wallet loaded","wallet top up","wallet top-up","added money to wallet","wallet balance added")&&!credit&&!debit;
        if(credit==debit&&!ambiguousWallet) return null;
        Matcher m=AMOUNT.matcher(all); if(!m.find())return null;
        String raw=m.group(1)!=null?m.group(1):m.group(2); long paise;
        try { paise=new java.math.BigDecimal(raw.replace(",","")).movePointRight(2).setScale(0,java.math.RoundingMode.HALF_UP).longValueExact(); } catch(Exception e){return null;}
        if(paise<=0)return null;
        Transaction t=new Transaction(); t.amountPaise=paise; t.type=ambiguousWallet?"UNKNOWN":credit?"CREDIT":"DEBIT";
        Matcher p=PERSON.matcher(all); t.counterparty=p.find()?p.group(1).trim():"";
        Matcher r=REF.matcher(all); t.referenceId=r.find()?r.group(1):"";
        t.timestamp=postedAt; t.sourceApp=app; t.sourceType="NOTIFICATION"; t.status="SUCCESS";
        t.category=Categorizer.categoryFor(t.counterparty); t.needsReview=ambiguousWallet||t.counterparty.isEmpty() || t.referenceId.isEmpty();
        if(containsAny(l,"refund","reversed")){t.type="REFUND";t.category="Other";}
        return t;
    }
    private static Pattern successPattern(String app){switch(app){case "Google Pay":return GPAY_SUCCESS;case "PhonePe":return PHONEPE_SUCCESS;case "Paytm":return PAYTM_SUCCESS;case "BHIM":return BHIM_SUCCESS;case "Kotak Bank":return KOTAK_SUCCESS;case "MobiKwik":return MOBIKWIK_SUCCESS;case "IDFC FIRST Bank":return IDFC_SUCCESS;default:return Pattern.compile("(?!)");}}
    public static String appName(String pkg){if(pkg==null)return null;String p=pkg.toLowerCase(Locale.ROOT);if(p.equals("com.google.android.apps.nbu.paisa.user"))return "Google Pay";if(p.equals("com.phonepe.app"))return "PhonePe";if(p.equals("net.one97.paytm"))return "Paytm";if(p.equals("in.org.npci.upiapp"))return "BHIM";if(p.equals("com.kotak.bank.mobile")||p.equals("com.msf.kbank.mobile"))return "Kotak Bank";if(p.equals("com.mobikwik_new"))return "MobiKwik";if(p.equals("com.idfcfirstbank.optimus"))return "IDFC FIRST Bank";return null;}
    private static boolean containsAny(String s,String... terms){for(String term:terms)if(s.contains(term))return true;return false;}
}
