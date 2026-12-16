package com.personal.expenses.parser;
import com.personal.expenses.model.Transaction;import org.junit.Test;import static org.junit.Assert.*;

public class PaymentParserTest {
    private Transaction parse(String pkg,String text){return PaymentParser.parse(pkg,"Payment update",text,1734345000000L);}
    @Test public void googlePayDebit(){Transaction t=parse("com.google.android.apps.nbu.paisa.user","You paid ₹120.50 to Green Cafe. UPI transaction ID: ABCD12345678");assertNotNull(t);assertEquals("DEBIT",t.type);assertEquals(12050,t.amountPaise);assertEquals("Google Pay",t.sourceApp);}
    @Test public void phonePeCredit(){Transaction t=parse("com.phonepe.app","₹2,000 received from Riya Sharma. UTR: 123456789012");assertNotNull(t);assertEquals("CREDIT",t.type);assertEquals(200000,t.amountPaise);}
    @Test public void paytmDebit(){Transaction t=parse("net.one97.paytm","Payment successful: Rs. 45 paid to Metro");assertNotNull(t);assertEquals("DEBIT",t.type);assertEquals(4500,t.amountPaise);}
    @Test public void conciseAppPaymentNotices(){Transaction gpay=parse("com.google.android.apps.nbu.paisa.user","Paid ₹80.00 to Cafe");assertNotNull(gpay);assertEquals("DEBIT",gpay.type);Transaction phonepe=parse("com.phonepe.app","Sent ₹125 to Alex");assertNotNull(phonepe);assertEquals("DEBIT",phonepe.type);}
    @Test public void bhimCredit(){Transaction t=parse("in.org.npci.upiapp","INR 500 credited from A Person");assertNotNull(t);assertEquals("CREDIT",t.type);assertEquals(50000,t.amountPaise);}
    @Test public void failuresAndRequestsIgnored(){assertNull(parse("net.one97.paytm","Payment failed ₹200"));assertNull(parse("com.phonepe.app","You have a payment request for ₹500"));assertNull(parse("com.google.android.apps.nbu.paisa.user","OTP 123456 for payment ₹100"));}
    @Test public void refundRemainsSeparate(){Transaction t=parse("net.one97.paytm","Refund successful ₹200 credited to your account");assertNotNull(t);assertEquals("REFUND",t.type);}
    @Test public void kotakDebit(){Transaction t=parse("com.kotak.bank.mobile","A/c XX debited by Rs. 250.00 for UPI transaction. UTR: KTK123456789");assertNotNull(t);assertEquals("DEBIT",t.type);assertEquals("Kotak Bank",t.sourceApp);assertEquals(25000,t.amountPaise);}
    @Test public void mobikwikPayment(){Transaction t=parse("com.mobikwik_new","Payment of ₹75.00 to Shop successful. UPI Ref: MBK123456789");assertNotNull(t);assertEquals("DEBIT",t.type);assertEquals("MobiKwik",t.sourceApp);}
    @Test public void mobikwikWalletWithUnclearDirectionNeedsReview(){Transaction t=parse("com.mobikwik_new","₹500 wallet loaded successfully");assertNotNull(t);assertEquals("UNKNOWN",t.type);assertTrue(t.needsReview);}
    @Test public void idfcCredit(){Transaction t=parse("com.idfcfirstbank.optimus","Your account has been credited with Rs. 1,250.00");assertNotNull(t);assertEquals("CREDIT",t.type);assertEquals("IDFC FIRST Bank",t.sourceApp);assertEquals(125000,t.amountPaise);}
    @Test public void unknownPackagesIgnored(){assertNull(parse("com.example.other","Payment successful ₹100 paid"));}
}
