package com.personal.expenses.utils;
import com.personal.expenses.model.Transaction;import java.util.Arrays;import org.junit.Test;import static org.junit.Assert.*;

public class UtilitiesTest {
    @Test public void indianCurrency(){assertEquals("₹12,34,567.89",Money.format(123456789));assertEquals("₹-12,34,567.89",Money.format(-123456789));assertEquals("₹0.05",Money.format(5));}
    @Test public void categoryRules(){assertEquals("Food and dining",Categorizer.categoryFor("Swiggy order"));assertEquals("Groceries",Categorizer.categoryFor("Blinkit"));assertEquals("Other",Categorizer.categoryFor("Unknown merchant"));}
    @Test public void conservativeDuplicates(){Transaction a=new Transaction(10000,"DEBIT","Coffee House","Other","PhonePe",1000000);Transaction b=new Transaction(10000,"DEBIT","Coffee House","Other","Statement",1000500);assertTrue(DuplicateMatcher.same(a,b));b.counterparty="Different shop";assertFalse(DuplicateMatcher.same(a,b));b.referenceId="UPI12345678";a.referenceId="UPI12345678";b.amountPaise=900;assertTrue(DuplicateMatcher.same(a,b));}
    @Test public void monthlyIncomeAndExpenseCalculations(){Transaction credit=new Transaction(90000,"CREDIT","Salary","Salary","Manual",100);Transaction debit=new Transaction(45000,"DEBIT","Cafe","Food and dining","Manual",200);Transaction refund=new Transaction(5000,"REFUND","Shop","Other","Manual",300);Transaction own=new Transaction(30000,"DEBIT","Own account","Other","Manual",400);own.selfTransfer=true;long[] totals=MonthlyTotals.calculate(Arrays.asList(credit,debit,refund,own),0,1000);assertArrayEquals(new long[]{95000,45000,3},totals);}
}
